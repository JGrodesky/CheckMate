package com.checkmate.ui;

import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.MoveRecord;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/**
 * The timeline above the move list on the review screens: one tick per move, coloured by the stored
 * prediction, with a gold dot on the moves that flipped the advantage. Clicking a tick selects that
 * move.
 */
public final class AnalysisBar extends JComponent {

    private static final int HEIGHT = 58;

    private final List<MoveRecord> records = new ArrayList<>();
    private int selectedPly = -1;
    private IntConsumer selectionListener;

    public AnalysisBar() {
        setOpaque(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int ply = plyAt(e.getX());
                if (ply > 0 && selectionListener != null) {
                    selectionListener.accept(ply);
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                setCursor(plyAt(e.getX()) > 0 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                        : Cursor.getDefaultCursor());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    public void setMoves(List<MoveRecord> moves) {
        records.clear();
        records.addAll(moves);
        repaint();
    }

    public void setSelectedPly(int ply) {
        selectedPly = ply;
        repaint();
    }

    public void setSelectionListener(IntConsumer listener) {
        this.selectionListener = listener;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(240, HEIGHT);
    }

    private int plyAt(int x) {
        if (records.isEmpty()) {
            return -1;
        }
        int left = 2;
        int usable = Math.max(1, getWidth() - 4);
        int index = (int) Math.floor((x - left) / (usable / (double) records.size()));
        if (index < 0 || index >= records.size()) {
            return -1;
        }
        return index + 1;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.prepare((Graphics2D) graphics.create());

        int left = 2;
        int usable = Math.max(1, getWidth() - 4);
        int baseline = 34;

        // Background track
        g.setColor(Theme.TRACK);
        g.fill(new RoundRectangle2D.Double(left, baseline, usable, 3, 3, 3));

        if (records.isEmpty()) {
            g.setColor(Theme.FAINT);
            g.setFont(Theme.regular(11));
            g.drawString("No analysis stored for this game.", left, baseline - 12);
            g.dispose();
            return;
        }

        double step = usable / (double) records.size();
        double barWidth = Math.max(2, Math.min(10, step - 1));

        for (int i = 0; i < records.size(); i++) {
            MoveRecord record = records.get(i);
            double x = left + i * step + (step - barWidth) / 2;
            Advantage label = record.afterEval() == null ? null : record.afterEval().label();

            g.setColor(colorFor(label));
            g.fill(new RoundRectangle2D.Double(x, baseline - 12, barWidth, 14, 3, 3));

            if (record.gameChanging()) {
                g.setColor(Theme.ACCENT);
                g.fill(new Ellipse2D.Double(x + barWidth / 2 - 2.5, baseline - 24, 5, 5));
            }
            if (i + 1 == selectedPly) {
                g.setColor(Theme.TEXT);
                g.fill(new RoundRectangle2D.Double(x - 1, baseline - 18, barWidth + 2, 26, 4, 4));
                g.setColor(colorFor(label));
                g.fill(new RoundRectangle2D.Double(x, baseline - 17, barWidth, 24, 3, 3));
            }
        }
        g.dispose();
    }

    private java.awt.Color colorFor(Advantage label) {
        if (label == null) {
            return Theme.FAINT;
        }
        return switch (label) {
            case WHITE -> Theme.WHITE_SIDE;
            case BLACK -> Theme.BLACK_SIDE;
            case NEUTRAL -> Theme.MUTED;
        };
    }

    /** Text used by the legend under the bar. */
    public static String describe(EvaluationResult result) {
        if (result == null) {
            return "not evaluated";
        }
        if (result.hasLabel()) {
            return result.label().displayName() + " is ahead";
        }
        return "prediction unavailable";
    }
}
