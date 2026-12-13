package com.checkmate.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

/**
 * Draws one chess piece from its Unicode glyph. The board and the captured-piece trays both use it,
 * so a piece looks the same everywhere. The glyph is filled and outlined by hand, because normal
 * text rendering changes its shape from one size to the next.
 */
final class Pieces {

    private Pieces() {
    }

    /**
     * Paints one piece centred on a point.
     *
     * @param piece FEN character, upper case for White
     * @param size  the square size the piece should fit inside
     */
    static void paint(Graphics2D g, char piece, double cx, double cy, double size) {
        boolean white = Character.isUpperCase(piece);
        int index = "kqrbnp".indexOf(Character.toLowerCase(piece));
        int codePoint = 0x265A + Math.max(0, index);
        Font font = Theme.symbols((float) size);

        if (!font.canDisplay(codePoint)) {
            paintLetter(g, piece, white, cx, cy, size);
            return;
        }

        GlyphVector glyph = font.createGlyphVector(g.getFontRenderContext(),
                new String(Character.toChars(codePoint)));
        Shape outline = glyph.getOutline();
        Rectangle2D bounds = outline.getBounds2D();
        double scale = (size * 0.82) / Math.max(bounds.getWidth(), bounds.getHeight());

        AffineTransform place = AffineTransform.getTranslateInstance(cx, cy);
        place.scale(scale, scale);
        place.translate(-bounds.getCenterX(), -bounds.getCenterY());
        Shape shape = place.createTransformedShape(outline);

        Shape shadow = AffineTransform.getTranslateInstance(0, size * 0.035)
                .createTransformedShape(shape);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(shadow);

        g.setColor(white ? Theme.WHITE_PIECE : Theme.BLACK_PIECE);
        g.fill(shape);
        g.setStroke(new BasicStroke(Math.max(1.1f, (float) size / 46f)));
        g.setColor(white ? Theme.WHITE_PIECE_EDGE : Theme.BLACK_PIECE_EDGE);
        g.draw(shape);
    }

    /** For systems whose fonts have no chess glyphs: draws a plain letter instead of an empty box. */
    private static void paintLetter(Graphics2D g, char piece, boolean white,
                                    double cx, double cy, double size) {
        g.setFont(Theme.bold((int) (size * 0.52)));
        g.setColor(white ? Theme.WHITE_PIECE : Theme.BLACK_PIECE);
        String letter = String.valueOf(Character.toUpperCase(piece));
        int width = g.getFontMetrics().stringWidth(letter);
        g.drawString(letter, (float) (cx - width / 2.0), (float) (cy + size * 0.18));
    }
}
