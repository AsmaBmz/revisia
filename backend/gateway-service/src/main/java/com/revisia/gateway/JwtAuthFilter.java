package com.revisia.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Filtre global de sécurité :
 * 1. laisse passer les routes publiques (login, inscription, images de couverture) ;
 * 2. sinon exige un JWT valide (en-tête "Authorization: Bearer ..." ou paramètre ?token=) ;
 * 3. transmet l'identité aux microservices via X-User-Id / X-User-Role / X-User-Name.
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {

    private static final Pattern COVER_URL = Pattern.compile("^/api/courses/\\d+/cover$");

    private final SecretKey key;

    public JwtAuthFilter(@Value("${revisia.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // On supprime toujours les en-têtes d'identité envoyés par le client (anti-usurpation)
        ServerHttpRequest.Builder cleaned = request.mutate().headers(h -> {
            h.remove("X-User-Id");
            h.remove("X-User-Role");
            h.remove("X-User-Name");
        });

        if (isPublic(request.getMethod(), path)) {
            return chain.filter(exchange.mutate().request(cleaned.build()).build());
        }

        String token = extractToken(request);
        if (token == null) {
            return reject(exchange);
        }
        try {
            Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            String role = String.valueOf(claims.get("role"));
            // Le tableau de bord (GraphQL) est réservé aux enseignants
            if (path.startsWith("/api/stats") && !"TEACHER".equals(role)) {
                exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                return exchange.getResponse().setComplete();
            }
            String name = URLEncoder.encode(String.valueOf(claims.get("name")), StandardCharsets.UTF_8);
            ServerHttpRequest authenticated = cleaned
                    .header("X-User-Id", claims.getSubject())
                    .header("X-User-Role", role)
                    .header("X-User-Name", name)
                    .build();
            return chain.filter(exchange.mutate().request(authenticated).build());
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange);
        }
    }

    private boolean isPublic(HttpMethod method, String path) {
        if (HttpMethod.OPTIONS.equals(method)) return true;
        if (path.equals("/api/auth/login") || path.equals("/api/auth/register")) return true;
        return HttpMethod.GET.equals(method) && COVER_URL.matcher(path).matches();
    }

    private String extractToken(ServerHttpRequest request) {
        String header = request.getHeaders().getFirst("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        // Utile pour les liens directs (<a href>) comme l'ouverture du PDF d'un cours
        return request.getQueryParams().getFirst("token");
    }

    private Mono<Void> reject(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
