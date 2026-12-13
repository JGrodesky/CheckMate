package com.checkmate.ui;

import com.checkmate.application.RulesAdapter;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.Recommendation;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import java.util.List;
import java.util.UUID;

/**
 * The "Suggested moves" list, used on the two Match history review screens.
 *
 * Each row shows a move in chess notation and which side the classifier expects to be ahead after
 * it. The dialog returns the move the player picked, or null if they cancel, and the caller decides
 * what to do with it, which is to try the move in a branch of the game being reviewed.
 */
final class SuggestionDialog {

    private SuggestionDialog() {
    }

    static Move choose(Component parent, GuidanceController guidance, RulesAdapter rules,
                       UUID sessionId, Position position) {
        if (!guidance.canRecommend()) {
            JOptionPane.showMessageDialog(parent,
                    "Suggested moves need the trained classifier, and it is not installed yet.\n"
                            + "Once it is, every legal move is judged here.",
                    "Suggestions", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        List<Recommendation> suggestions;
        try {
            suggestions = guidance.requestRecommendation(sessionId, position);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(parent,
                    "The suggestions could not be produced: " + e.getMessage(),
                    "Suggestions", JOptionPane.ERROR_MESSAGE);
            return null;
        }
        if (suggestions.isEmpty()) {
            JOptionPane.showMessageDialog(parent,
                    "No move here leaves the side to move ahead or level, or the classifier could "
                            + "not judge the positions after them.",
                    "Suggestions", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }

        DefaultListModel<Recommendation> model = new DefaultListModel<>();
        suggestions.forEach(model::addElement);
        JList<Recommendation> list = new JList<>(model);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(0);
        list.setBackground(Theme.SURFACE_ALT);
        list.setForeground(Theme.TEXT);
        list.setFont(Theme.regular(13));
        list.setCellRenderer(new Renderer(rules, position));
        list.setFixedCellHeight(38);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.setPreferredSize(new Dimension(340, Math.min(260, 42 + suggestions.size() * 38)));

        JPanel message = new JPanel(new BorderLayout(0, 10));
        message.setOpaque(false);
        // The recommender offers level moves when nothing leaves the side to move ahead, so say which.
        boolean ahead = suggestions.stream().anyMatch(s -> s.favors(rules.sideToMove(position)));
        JLabel caption = new JLabel("<html><body style='width:320px'>" + (ahead
                ? "Moves that leave the side to move ahead, according to the classifier."
                : "No move leaves the side to move ahead, so these keep the position level, "
                        + "according to the classifier.") + "</body></html>");
        caption.setFont(Theme.regular(12));
        caption.setForeground(Theme.MUTED);
        message.add(caption, BorderLayout.NORTH);
        message.add(scroll, BorderLayout.CENTER);

        Object[] options = {"Use this move", "Cancel"};
        int choice = JOptionPane.showOptionDialog(parent, message, "Suggested moves",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
        if (choice != 0) {
            return null;
        }
        return list.getSelectedValue() == null ? null : list.getSelectedValue().move();
    }

    /** One row: the move on the left, the classifier's verdict on the right. */
    private static final class Renderer extends DefaultListCellRenderer {
        private final RulesAdapter rules;
        private final Position position;

        Renderer(RulesAdapter rules, Position position) {
            this.rules = rules;
            this.position = position;
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focused) {
            Recommendation recommendation = (Recommendation) value;
            String notation;
            try {
                notation = rules.san(position, recommendation.move());
            } catch (IllegalArgumentException e) {
                notation = recommendation.move().coordinates();
            }
            String verdict = recommendation.evaluation().hasLabel()
                    ? recommendation.evaluation().label().aheadText()
                    : "no prediction";
            Color ink = recommendation.evaluation().hasLabel()
                    ? Theme.forAdvantage(recommendation.evaluation().label())
                    : Theme.FAINT;

            JPanel row = new JPanel(new BorderLayout());
            row.setOpaque(true);
            row.setBackground(selected ? Theme.TRACK : Theme.SURFACE_ALT);
            row.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));

            JLabel move = new JLabel(notation);
            move.setFont(Theme.label(14));
            move.setForeground(Theme.TEXT);

            JLabel label = new JLabel(verdict);
            label.setFont(Theme.regular(12));
            label.setForeground(ink);

            row.add(move, BorderLayout.WEST);
            row.add(label, BorderLayout.EAST);
            return row;
        }
    }
}
