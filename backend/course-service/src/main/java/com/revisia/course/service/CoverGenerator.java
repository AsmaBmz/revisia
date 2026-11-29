package com.revisia.course.service;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Génère une image de couverture (PNG 800x450) quand l'enseignant n'en fournit pas :
 * dégradé de couleur déterminé par le titre + titre du cours + motif décoratif.
 */
@Service
public class CoverGenerator {

    private static final Color[][] PALETTES = {
            {new Color(0x4F46E5), new Color(0x7C3AED)},
            {new Color(0x0EA5E9), new Color(0x2563EB)},
            {new Color(0x059669), new Color(0x0D9488)},
            {new Color(0xDB2777), new Color(0x9333EA)},
            {new Color(0xEA580C), new Color(0xDC2626)},
            {new Color(0x0F766E), new Color(0x1D4ED8)},
    };

    public void generate(Path target, String title) throws IOException {
        int w = 800, h = 450;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Color[] p = PALETTES[Math.floorMod(title.hashCode(), PALETTES.length)];
        g.setPaint(new GradientPaint(0, 0, p[0], w, h, p[1]));
        g.fillRect(0, 0, w, h);

        // Cercles décoratifs semi-transparents
        g.setColor(new Color(255, 255, 255, 28));
        g.fillOval(w - 260, -120, 420, 420);
        g.fillOval(-140, h - 170, 320, 320);
        g.setColor(new Color(255, 255, 255, 18));
        g.fillOval(w - 420, h - 160, 240, 240);

        // Étiquette
        g.setColor(new Color(255, 255, 255, 220));
        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.drawString("RévisIA · Cours", 48, 70);

        // Titre (retour à la ligne automatique)
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 46));
        FontMetrics fm = g.getFontMetrics();
        int y = 190;
        StringBuilder line = new StringBuilder();
        for (String word : title.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(candidate) > w - 96 && !line.isEmpty()) {
                g.drawString(line.toString(), 48, y);
                y += fm.getHeight();
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        g.drawString(line.toString(), 48, y);
        g.dispose();
        ImageIO.write(img, "png", target.toFile());
    }
}
