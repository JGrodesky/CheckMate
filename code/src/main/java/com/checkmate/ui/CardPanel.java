package com.checkmate.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * A rounded block with an optional heading. Every group of content in the app sits on one.
 *
 * The background is painted instead of using a border, because a border gives jagged corners on
 * the dark background.
 */
public class CardPanel extends JPanel {

    private final Color fill;
    private String heading;
    private JLabel headingLabel;
    private final JPanel head;

    public CardPanel() {
        this(Theme.SURFACE);
    }

    public CardPanel(Color fill) {
        this.fill = fill;
        setOpaque(false);
        setLayout(new BorderLayout());
        head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        add(head, BorderLayout.NORTH);
    }

    /** Sets the small heading shown at the top of the card. */
    public void setHeading(String heading) {
        this.heading = heading;
        if (headingLabel == null) {
            headingLabel = new JLabel();
            headingLabel.setFont(Theme.label(11));
            headingLabel.setForeground(Theme.MUTED);
            head.add(headingLabel, BorderLayout.WEST);
        }
        headingLabel.setText(heading.toUpperCase());
    }

    /** Adds a control to the right of the heading (a toggle, a count, anything small). */
    public void addHeadingControl(java.awt.Component component) {
        head.add(component, BorderLayout.EAST);
    }

    /** Content area of the card. */
    public JPanel body() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));
        add(body, BorderLayout.CENTER);
        return body;
    }

    /** Replaces the content area layout with one of your own and returns it. */
    public JPanel body(LayoutManager layout) {
        JPanel body = new JPanel(layout);
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(0, 16, 16, 16));
        add(body, BorderLayout.CENTER);
        return body;
    }

    public String heading() {
        return heading;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
        Theme.fillCard(g, 0, 0, getWidth(), getHeight(), fill);
        Theme.strokeCard(g, 0, 0, getWidth(), getHeight(), Theme.BORDER);
        g.dispose();
        super.paintComponent(graphics);
    }
}
