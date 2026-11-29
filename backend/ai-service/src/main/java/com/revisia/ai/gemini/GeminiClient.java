package com.revisia.ai.gemini;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.function.Consumer;

/**
 * Client HTTP minimal pour l'API REST de Google Gemini (generativelanguage.googleapis.com).
 * - generate()       : réponse complète (utilisée pour la génération de quiz, au format JSON) ;
 * - stream()         : réponse en flux (Server-Sent Events) pour l'explication mot après mot.
 */
@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey;
    private final String model;
    private final String baseUrl;

    public GeminiClient(@Value("${revisia.gemini.api-key:}") String apiKey,
                        @Value("${revisia.gemini.model:gemini-2.5-flash}") String model,
                        @Value("${revisia.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.baseUrl = baseUrl;
        log.info(isConfigured() ? "Gemini configuré (modèle {})" : "Aucune clé GEMINI_API_KEY : mode démo activé ({})", model);
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public String model() {
        return model;
    }

    /** Appel non-streamé. Si json = true, Gemini doit répondre avec du JSON valide. */
    public String generate(String prompt, boolean json) throws Exception {
        HttpRequest request = request(":generateContent", body(prompt, json), Duration.ofMinutes(4));
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Gemini a répondu " + response.statusCode() + " : " + shorten(response.body()));
        }
        return extractText(mapper.readTree(response.body()));
    }

    /** Appel streamé : chaque morceau de texte reçu est transmis à onChunk dès son arrivée. */
    public void stream(String prompt, Consumer<String> onChunk) throws Exception {
        HttpRequest request = request(":streamGenerateContent?alt=sse", body(prompt, false), Duration.ofMinutes(2));
        HttpResponse<java.io.InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() != 200) {
            String err = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
            throw new IllegalStateException("Gemini a répondu " + response.statusCode() + " : " + shorten(err));
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data:")) {
                    String text = extractText(mapper.readTree(line.substring(5).trim()));
                    if (!text.isEmpty()) onChunk.accept(text);
                }
            }
        }
    }

    private HttpRequest request(String action, String body, Duration timeout) {
        return HttpRequest.newBuilder(URI.create(baseUrl + "/models/" + model + action))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
    }

    private String body(String prompt, boolean json) throws Exception {
        ObjectNode root = mapper.createObjectNode();
        ObjectNode content = root.putArray("contents").addObject();
        content.put("role", "user");
        content.putArray("parts").addObject().put("text", prompt);
        ObjectNode config = root.putObject("generationConfig");
        config.put("temperature", 0.7);
        if (json) config.put("responseMimeType", "application/json");
        return mapper.writeValueAsString(root);
    }

    private String extractText(JsonNode root) {
        StringBuilder sb = new StringBuilder();
        JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
        for (JsonNode part : parts) {
            if (!part.path("thought").asBoolean(false)) sb.append(part.path("text").asText(""));
        }
        return sb.toString();
    }

    private static String shorten(String s) {
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
