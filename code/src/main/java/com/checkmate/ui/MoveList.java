package com.checkmate.ui;

import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.MoveRecord;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/**
 * A two-column move list that looks like a score sheet.
 *
 * It is painted by hand so the columns stay lined up at any width. With {@code showAnalysis} on,
 * each move also shows the stored prediction for the position it produced. The play screen leaves
 * that off, so nothing on it says who is winning.
 */
public final class MoveList extends JComponent {

    private static final int ROW_HEIGHT = 30;
    private static final int NUMBER_WIDTH = 34;
    private static final int PADDING = 10;
    /** Height of the "White / Black" captions shown in the review screens. */
    private static final int HEADER_HEIGHT = 20;

    private final List<MoveRecord> records = new ArrayList<>();
    /** Display rows as {whitePly, blackPly}; -1 means that column is empty for this row. */
    private final List<int[]> rows = new ArrayList<>();
    private final Map<Integer, String> san = new HashMap<>();
    private boolean showAnalysis;
    private int selectedPly = -1;
    private int hoveredPly = -1;
    private IntConsumer selectionListener;

    public MoveList() {
        setOpaque(false);
        setFont(Theme.regular(13));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int ply = plyAt(e.getX(), e.getY());
                if (ply != hoveredPly) {
                    hoveredPly = ply;
                    setCursor(ply > 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoveredPly = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int ply = plyAt(e.getX(), e.getY());
                if (ply > 0 && selectionListener != null) {
                    selectionListener.accept(ply);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /** Replaces the content. {@code sanByPly} holds the readable move text, keyed by ply. */
    public void setMoves(List<MoveRecord> moves, Map<Integer, String> sanByPly, boolean showAnalysis) {
        records.clear();
        records.addAll(moves);
        san.clear();
        san.putAll(sanByPly);
        this.showAnalysis = showAnalysis;
        rebuildRows();
        revalidate();
        repaint();
    }

    /**
     * Groups moves into rows by the side that played them, not by whether the ply is odd or even.
     * Normally White opens a row and Black closes it, but a game that starts with Black to move has
     * a first row with only a Black move. Reading the side from the position handles both.
     */
    private void rebuildRows() {
        rows.clear();
        for (MoveRecord record : records) {
            if (record.whiteMoved()) {
                rows.add(new int[]{record.ply(), -1});
                continue;
            }
            if (!rows.isEmpty() && rows.get(rows.size() - 1)[1] == -1
                    && rows.get(rows.size() - 1)[0] != -1) {
                rows.get(rows.size() - 1)[1] = record.ply();
            } else {
                rows.add(new int[]{-1, record.ply()});
            }
        }
    }

    /** Display rows as {whitePly, blackPly}; package-private so a test can check the grouping. */
    int[][] displayRows() {
        return rows.toArray(new int[0][]);
    }

    /** Extra space taken by the White/Black captions in review mode. */
    private int headerHeight() {
        return showAnalysis ? HEADER_HEIGHT : 0;
    }

    public void setSelectedPly(int ply) {
        selectedPly = ply;
        repaint();
    }

    public void setSelectionListener(IntConsumer listener) {
        this.selectionListener = listener;
    }

    private int rowCount() {
        return rows.size();
    }

    @Override
    public Dimension getPreferredSize() {
        int height = headerHeight() + PADDING * 2 + Math.max(1, rowCount()) * ROW_HEIGHT;
        return new Dimension(280, height);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(200, 80);
    }

    /** Which ply sits under a point; -1 when the point is on empty space. */
    private int plyAt(int x, int y) {
        int row = (y - headerHeight() - PADDING) / ROW_HEIGHT;
        if (row < 0 || row >= rowCount()) {
            return -1;
        }
        int columnWidth = Math.max(40, (getWidth() - NUMBER_WIDTH - PADDING * 2) / 2);
        boolean secondColumn = x >= PADDING + NUMBER_WIDTH + columnWidth;
        return rows.get(row)[secondColumn ? 1 : 0];
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
        int width = getWidth();
        int columnWidth = Math.max(40, (width - NUMBER_WIDTH - PADDING * 2) / 2);

        if (records.isEmpty()) {
            g.setFont(Theme.regular(13));
            g.setColor(Theme.FAINT);
            g.drawString("No moves yet.", PADDING, PADDING + 18);
            g.dispose();
            return;
        }

        // The captions name the side, which matters when a game starts with Black to move.
        if (showAnalysis) {
            g.setFont(Theme.label(10));
            g.setColor(Theme.FAINT);
            int x = PADDING + NUMBER_WIDTH;
            g.drawString("WHITE", x + 9, PADDING + 9);
            g.drawString("BLACK", x + columnWidth + 9, PADDING + 9);
        }

        int top = headerHeight() + PADDING;
        for (int row = 0; row < rowCount(); row++) {
            int y = top + row * ROW_HEIGHT;
            int firstPly = rows.get(row)[0];
            int secondPly = rows.get(row)[1];

            if (isSelected(firstPly) || isSelected(secondPly)) {
                g.setColor(Theme.TRACK);
                g.fill(new RoundRectangle2D.Double(0, y + 1, width, ROW_HEIGHT - 2, 10, 10));
            } else if (hoveredPly == firstPly || hoveredPly == secondPly) {
                g.setColor(new Color(40, 55, 79, 140));
                g.fill(new RoundRectangle2D.Double(0, y + 1, width, ROW_HEIGHT - 2, 10, 10));
            }

            g.setFont(Theme.regular(12));
            g.setColor(Theme.FAINT);
            String number = String.valueOf(row + 1) + ".";
            g.drawString(number, PADDING, y + 20);

            int x = PADDING + NUMBER_WIDTH;
            paintCell(g, firstPly, x, y, columnWidth);
            paintCell(g, secondPly, x + columnWidth, y, columnWidth);
        }
        g.dispose();
    }

    private boolean isSelected(int ply) {
        return ply == selectedPly;
    }

    private void paintCell(Graphics2D g, int ply, int x, int y, int columnWidth) {
        if (ply < 1 || ply > records.size()) {
            return;
        }
        MoveRecord record = records.get(ply - 1);
        String text = san.getOrDefault(ply, record.move().coordinates());

        g.setFont(Theme.label(13));
        g.setColor(Theme.TEXT);

        // A flagged move gets a gold bar on its left (the timeline marks it with a gold dot).
        if (showAnalysis && record.gameChanging()) {
            g.setColor(Theme.ACCENT);
            g.fill(new RoundRectangle2D.Double(x, y + 7, 3, ROW_HEIGHT - 14, 3, 3));
        }

        int textX = x + 9;
        int available = columnWidth - 16;
        String shown = text;
        FontMetrics fm = g.getFontMetrics();
        while (fm.stringWidth(shown) > available && shown.length() > 1) {
            shown = shown.substring(0, shown.length() - 1);
        }
        if (!shown.equals(text) && shown.length() > 1) {
            shown = shown.substring(0, shown.length() - 1) + "\u2026";
        }
        g.setColor(Theme.TEXT);
        g.drawString(shown, textX, y + 20);

        if (showAnalysis) {
            EvaluationResult evaluation = record.afterEval();
            String tag = "";
            Color color = Theme.FAINT;
            if (evaluation != null && evaluation.hasLabel()) {
                tag = shortLabel(evaluation.label());
                color = Theme.forAdvantage(evaluation.label());
            } else if (evaluation != null) {
                tag = "n/a";
            }
            if (!tag.isEmpty() && fm.stringWidth(shown) + 8 + g.getFontMetrics(Theme.regular(11))
                    .stringWidth(tag) < available) {
                g.setFont(Theme.regular(11));
                g.setColor(color);
                g.drawString(tag, textX + fm.stringWidth(shown) + 7, y + 20);
            }
        }
    }

    private String shortLabel(Advantage label) {
        return switch (label) {
            case WHITE -> "W";
            case BLACK -> "B";
            case NEUTRAL -> "=";
        };
    }

    /** Draws a thin line under the header, matching the cards elsewhere in the app. */
    public void paintBottomBorder(Graphics2D g) {
        g.setColor(Theme.BORDER);
        g.setStroke(new BasicStroke(1f));
        g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
    }
}
