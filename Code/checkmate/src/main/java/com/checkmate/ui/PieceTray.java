package com.checkmate.ui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/**
 * The row of pieces one side has captured, plus its material lead. Pieces are drawn the same way as
 * on the board. The tray keeps its height when it is empty, so the card does not jump during a game.
 */
final class PieceTray extends JComponent {

    private static final int SLOT = 22;

    private final List<Character> pieces = new ArrayList<>();
    private boolean white;
    private int lead;

    PieceTray(boolean white) {
        this.white = white;
        setOpaque(false);
    }

    /** Sets the captured pieces (FEN characters) and this side's material lead in pawns. */
    void setPieces(List<Character> captured, int lead) {
        pieces.clear();
        pieces.addAll(captured);
        this.lead = lead;
        repaint();
    }

    void setWhite(boolean white) {
        this.white = white;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(200, 30);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(120, 30);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
        int x = SLOT / 2;
        int y = getHeight() / 2;

        if (pieces.isEmpty()) {
            g.setFont(Theme.regular(12));
            g.setColor(Theme.FAINT);
            g.drawString(white ? "White has captured nothing" : "Black has captured nothing",
                    x, y + 4);
            g.dispose();
            return;
        }

        int drawn = 0;
        for (char piece : pieces) {
            if (x + SLOT > getWidth() - 26) {
                g.setFont(Theme.regular(11));
                g.setColor(Theme.MUTED);
                g.drawString("+" + (pieces.size() - drawn), x, y + 4);
                break;
            }
            Pieces.paint(g, piece, x + SLOT / 2.0, y, SLOT * 0.92);
            x += SLOT - 2;
            drawn++;
        }

        if (lead > 0) {
            g.setFont(Theme.label(12));
            g.setColor(Theme.ACCENT);
            String text = "+" + lead;
            g.drawString(text, getWidth() - g.getFontMetrics().stringWidth(text) - 2, y + 4);
        }
        g.dispose();
    }
}
