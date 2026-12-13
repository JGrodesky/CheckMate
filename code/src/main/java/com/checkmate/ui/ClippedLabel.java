package com.checkmate.ui;

import java.awt.Dimension;
import javax.swing.JLabel;

/**
 * A label that may be squeezed narrower than its text.
 *
 * A plain JLabel will not shrink below the width of its text, so one long game title pushed the
 * whole row (or the whole side panel) wider than the window and the end was cut off. This one gives
 * up its width instead and Swing shows the text ending in "...".
 *
 * It sets no tooltip of its own: a tooltip makes a label take the mouse clicks, and the labels in
 * a clickable row must leave them to the row. Where the full text matters the row sets the tooltip.
 */
final class ClippedLabel extends JLabel {

    ClippedLabel() {
        super();
    }

    ClippedLabel(String text) {
        super(text);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(0, super.getMinimumSize().height);
    }
}
