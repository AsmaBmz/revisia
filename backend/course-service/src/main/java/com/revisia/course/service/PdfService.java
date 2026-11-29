package com.revisia.course.service;

import com.revisia.common.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Lecture (extraction de texte) et écriture (cours de démonstration) de PDF avec Apache PDFBox. */
@Service
public class PdfService {

    public record Extracted(String text, int pages) {
    }

    public Extracted extract(byte[] pdf) {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(doc)
                    .replaceAll("[ \\t]+", " ")
                    .replaceAll("\\n{3,}", "\n\n")
                    .trim();
            return new Extracted(text, doc.getNumberOfPages());
        } catch (IOException e) {
            throw ApiException.badRequest("Le fichier n'est pas un PDF lisible");
        }
    }

    /** Génère un PDF simple (titre + paragraphes) : utilisé pour créer les cours de démonstration. */
    public void writeSimplePdf(Path target, String title, String body) throws IOException {
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        float margin = 56, width = PDRectangle.A4.getWidth() - 2 * margin, leading = 15;

        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);
            float y = PDRectangle.A4.getHeight() - margin;

            cs.beginText();
            cs.setFont(bold, 18);
            cs.newLineAtOffset(margin, y);
            cs.showText(clean(title));
            cs.endText();
            y -= 34;

            for (String paragraph : body.split("\n")) {
                for (String line : wrap(clean(paragraph), regular, 11, width)) {
                    if (y < margin) {
                        cs.close();
                        page = new PDPage(PDRectangle.A4);
                        doc.addPage(page);
                        cs = new PDPageContentStream(doc, page);
                        y = PDRectangle.A4.getHeight() - margin;
                    }
                    cs.beginText();
                    cs.setFont(regular, 11);
                    cs.newLineAtOffset(margin, y);
                    cs.showText(line);
                    cs.endText();
                    y -= leading;
                }
                y -= 6;
            }
            cs.close();
            doc.save(target.toFile());
        }
    }

    private List<String> wrap(String text, PDType1Font font, float size, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (font.getStringWidth(candidate) / 1000 * size > maxWidth && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }

    /** Les polices standard PDF ne gèrent que WinAnsi : on remplace les caractères non supportés. */
    private String clean(String s) {
        return s.replace("’", "'").replace("œ", "oe").replace("…", "...")
                .replace("–", "-").replace("—", "-").replace("→", "->")
                .replaceAll("[^\\x20-\\x7E\\u00A0-\\u00FF]", "");
    }
}
