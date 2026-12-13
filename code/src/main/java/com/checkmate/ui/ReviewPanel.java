package com.checkmate.ui;

import com.checkmate.application.RulesAdapter;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.Position;
import com.checkmate.model.ReviewSnapshot;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * The shared part of the two review screens: a board on the left, a timeline, the move list, a card
 * for the flagged moves, a short summary of the selected position and the action buttons.
 *
 * Both screens keep the same selection (which ply is being looked at) and only differ in what they
 * add and how they draw a snapshot, so the selection code is here.
 */
public abstract class ReviewPanel extends JPanel {

    /** Width of everything to the right of the board. */
    protected static final int SIDE_WIDTH = 400;

    protected final RulesAdapter rules;
    protected final BoardPanel board = new BoardPanel();
    protected final MoveList moveList = new MoveList();
    protected final AnalysisBar timeline = new AnalysisBar();
    protected final CardPanel momentsCard = new CardPanel();

    private final JLabel titleLabel = new ClippedLabel();
    private final JLabel subtitleLabel = new ClippedLabel();
    private final JLabel detailLabel = new ClippedLabel();
    private final JLabel positionLabel = new JLabel();
    private final JLabel predictionLabel = new JLabel();
    private final JLabel noteLabel = new JLabel();
    protected final JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    /** The content area of the moments card. It is created once and refilled, never replaced. */
    private JPanel momentsBody;

    protected List<MoveRecord> moves = List.of();
    protected Map<Integer, String> sanByPly = new HashMap<>();
    protected ReviewSnapshot snapshot;
    protected int selectedPly;
    /** Ply whose move the branch buttons act on; differs from {@link #selectedPly} at a flagged move. */
    protected int alternativePly;

    private Position startPosition = RulesAdapter.startPosition();

    protected ReviewPanel(RulesAdapter rules) {
        this.rules = rules;
        setOpaque(false);
        setLayout(new BorderLayout(20, 0));
        add(buildBoardSide(), BorderLayout.CENTER);
        add(buildSide(), BorderLayout.EAST);

        moveList.setSelectionListener(this::selectPly);
        timeline.setSelectionListener(this::selectPly);
    }

    private JPanel buildBoardSide() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(board, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(SIDE_WIDTH, 640));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);
        side.add(buildHeader(), c);

        c.gridy++;
        c.insets = new Insets(0, 0, 12, 0);
        side.add(buildTimelineCard(), c);

        c.gridy++;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        side.add(buildMovesCard(), c);

        c.gridy++;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(12, 0, 0, 0);
        side.add(buildMomentsCard(), c);

        c.gridy++;
        side.add(buildDetailsCard(), c);

        c.gridy++;
        side.add(actions, c);
        return side;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        titleLabel.setFont(Theme.bold(22));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);

        subtitleLabel.setFont(Theme.regular(12));
        subtitleLabel.setForeground(Theme.TEXT);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);

        detailLabel.setFont(Theme.regular(12));
        detailLabel.setForeground(Theme.MUTED);
        detailLabel.setAlignmentX(LEFT_ALIGNMENT);

        header.add(titleLabel);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitleLabel);
        header.add(detailLabel);
        return header;
    }

    private CardPanel buildTimelineCard() {
        CardPanel card = new CardPanel();
        // The bar has a fixed height, so the card is pinned to it; a squashed timeline is no use.
        card.setPreferredSize(new Dimension(SIDE_WIDTH, 122));
        card.setMinimumSize(new Dimension(240, 122));
        card.setHeading("Advantage timeline");
        JPanel body = card.body(new BorderLayout());
        body.add(timeline, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildMovesCard() {
        CardPanel card = new CardPanel();
        card.setHeading("Moves and predictions");

        JScrollPane scroll = new JScrollPane(moveList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(SIDE_WIDTH - 32, 220));

        JPanel body = card.body(new BorderLayout());
        body.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildMomentsCard() {
        momentsCard.setHeading("Game-changing moments");
        momentsBody = momentsCard.body();
        momentsBody.setLayout(new BoxLayout(momentsBody, BoxLayout.Y_AXIS));
        momentsCard.setVisible(false);
        return momentsCard;
    }

    private CardPanel buildDetailsCard() {
        CardPanel card = new CardPanel(Theme.SURFACE_ALT);
        card.setHeading("Selected position");
        JPanel body = card.body();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        positionLabel.setFont(Theme.bold(15));
        positionLabel.setForeground(Theme.TEXT);
        positionLabel.setAlignmentX(LEFT_ALIGNMENT);

        predictionLabel.setFont(Theme.regular(12));
        predictionLabel.setForeground(Theme.TEXT);
        predictionLabel.setAlignmentX(LEFT_ALIGNMENT);

        noteLabel.setFont(Theme.regular(12));
        noteLabel.setForeground(Theme.MUTED);
        noteLabel.setAlignmentX(LEFT_ALIGNMENT);

        body.add(positionLabel);
        body.add(Box.createVerticalStrut(4));
        body.add(predictionLabel);
        body.add(Box.createVerticalStrut(2));
        body.add(noteLabel);
        return card;
    }

    // ------------------------------------------------------------------- API

    /** Current selection, 0 meaning the position before the first move. */
    public int selectedPly() {
        return selectedPly;
    }

    /** Selects a move (1..ply count) or 0 for the start; 0 is shown when out of range. */
    public void selectPly(int ply) {
        int max = moves.size();
        int clamped = Math.max(0, Math.min(ply, max));
        if (clamped == selectedPly) {
            return;
        }
        selectedPly = clamped;
        alternativePly = clamped;
        applySelection();
    }

    /**
     * Shows the position before a flagged move and points the branch buttons at that move.
     *
     * The move itself is the mistake, so the position to look at is the one it was played from.
     * Selecting the move normally would show the board after it and invite the player to carry on
     * from there.
     */
    public void selectBeforeMove(int ply) {
        int target = Math.max(1, Math.min(ply, moves.size()));
        selectedPly = target - 1;
        alternativePly = target;
        applySelection();
    }

    /** Renders a snapshot; each screen decides what extra furniture it needs. */
    public abstract void render(ReviewSnapshot snapshot);

    // --------------------------------------------------------------- rendering

    /** Applies a snapshot to the shared widgets. Subclasses call this from {@link #render}. */
    protected void load(ReviewSnapshot snapshot) {
        this.snapshot = snapshot;
        this.moves = snapshot.moves();
        this.sanByPly = buildSan(moves);
        if (!moves.isEmpty()) {
            startPosition = moves.get(0).before();
        } else {
            startPosition = snapshot.position();
        }
        this.selectedPly = Math.max(0, Math.min(snapshot.selectedPly(), moves.size()));
        this.alternativePly = selectedPly;

        moveList.setMoves(moves, sanByPly, true);
        timeline.setMoves(moves);
        moveList.setSelectedPly(selectedPly);
        timeline.setSelectedPly(selectedPly);
        applySelection();
    }

    /** Everything that depends on the selected ply. */
    protected void applySelection() {
        Position position = positionAt(selectedPly);
        MoveRecord record = selectedPly > 0 ? moves.get(selectedPly - 1) : null;
        board.showPosition(position, record == null ? null : record.move());

        moveList.setSelectedPly(selectedPly);
        timeline.setSelectedPly(selectedPly);

        positionLabel.setText(headlineFor(selectedPly, record));
        EvaluationResult evaluation = evaluationFor(selectedPly);
        predictionLabel.setText(predictionLine(evaluation));
        noteLabel.setText(noteFor(record, evaluation));
    }

    /** The position the board shows for a given ply. */
    protected Position positionAt(int ply) {
        if (ply <= 0 || moves.isEmpty()) {
            return startPosition;
        }
        return moves.get(Math.min(ply, moves.size()) - 1).after();
    }

    protected EvaluationResult evaluationFor(int ply) {
        if (moves.isEmpty()) {
            return snapshot == null ? null : snapshot.evaluation();
        }
        if (ply <= 0) {
            return moves.get(0).beforeEval();
        }
        if (ply >= moves.size() && snapshot != null) {
            return snapshot.evaluation();
        }
        return moves.get(ply - 1).afterEval();
    }

    protected String headlineFor(int ply, MoveRecord record) {
        if (ply <= 0) {
            return "Starting position";
        }
        String number = (ply + 1) / 2 + (ply % 2 == 1 ? "." : "...");
        String side = record.whiteMoved() ? "White" : "Black";
        return "Move " + number + " " + sanByPly.getOrDefault(ply, record.move().coordinates())
                + "  \u00b7  " + side;
    }

    protected String predictionLine(EvaluationResult evaluation) {
        if (evaluation == null) {
            return coloured("No stored prediction", Theme.FAINT);
        }
        if (evaluation.hasLabel()) {
            return coloured("Prediction: " + evaluation.label().aheadText(),
                    Theme.forAdvantage(evaluation.label()));
        }
        if (com.checkmate.application.PredictionService.NO_MODEL_VERSION
                .equals(evaluation.modelVersion())) {
            return coloured("No classifier loaded: advantage analysis is unavailable", Theme.FAINT);
        }
        return coloured("Prediction unavailable for this position", Theme.FAINT);
    }

    protected String noteFor(MoveRecord record, EvaluationResult evaluation) {
        if (record != null && record.gameChanging()) {
            return coloured("Game-changing: advantage flipped from "
                    + record.beforeEval().label().displayName() + " to "
                    + record.afterEval().label().displayName()
                    + ". Try alternative replays the game from the position before this move.",
                    Theme.ACCENT);
        }
        if (record == null) {
            return "Use the move list or the timeline to look through the game.";
        }
        return "No advantage change on this move.";
    }

    /** A fixed width makes long notes wrap inside the card instead of being cut off at its edge. */
    private String coloured(String text, Color colour) {
        return "<html><body style='width:265px'><span style='color:#" + hex(colour) + "'>" + text
                + "</span></body></html>";
    }

    protected static String hex(Color color) {
        return String.format("%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue());
    }

    private Map<Integer, String> buildSan(List<MoveRecord> records) {
        Map<Integer, String> map = new HashMap<>(records.size() * 2);
        for (MoveRecord record : records) {
            try {
                map.put(record.ply(), rules.san(record.before(), record.move()));
            } catch (IllegalArgumentException e) {
                map.put(record.ply(), record.move().coordinates());
            }
        }
        return map;
    }

    /** Refreshes the "game-changing" card from a list of records. */
    protected void showMoments(List<MoveRecord> flagged) {
        // CardPanel.body() adds a new panel to the card every time it is called, and the old one
        // would stay on screen under the new rows. So the same panel is emptied and filled again.
        momentsBody.removeAll();
        boolean any = !flagged.isEmpty();
        momentsCard.setVisible(any);
        if (any) {
            for (MoveRecord record : flagged) {
                momentsBody.add(momentRow(record));
            }
        }
        momentsBody.revalidate();
        revalidate();
        repaint();
    }

    private JPanel momentRow(MoveRecord record) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(3, 0, 3, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        String number = (record.ply() + 1) / 2 + (record.ply() % 2 == 1 ? "." : "...");
        String side = record.whiteMoved() ? "White" : "Black";
        JLabel move = new ClippedLabel(number + " " + sanByPly.getOrDefault(record.ply(),
                record.move().coordinates()) + "  \u00b7  " + side);
        move.setFont(Theme.label(12));
        move.setForeground(Theme.TEXT);

        JLabel swing = new JLabel(record.beforeEval().label().displayName() + " \u2192 "
                + record.afterEval().label().displayName());
        swing.setFont(Theme.regular(11));
        swing.setForeground(Theme.MUTED);

        row.add(move, BorderLayout.CENTER);
        row.add(swing, BorderLayout.EAST);
        row.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        row.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                // Jump to the decision point, not to the position the mistake created.
                selectBeforeMove(record.ply());
            }
        });
        return row;
    }

    /** Sets the heading of the side panel with one line under it. */
    protected void setHeader(String title, String subtitle) {
        setHeader(title, subtitle, "");
    }

    /** Sets the heading with two lines under it: what the game is called, then its details. */
    protected void setHeader(String title, String subtitle, String details) {
        titleLabel.setText(title);
        subtitleLabel.setText(subtitle);
        subtitleLabel.setToolTipText(subtitle == null || subtitle.isBlank() ? null : subtitle);
        detailLabel.setText(details);
        detailLabel.setVisible(details != null && !details.isBlank());
    }

    /** Adds a banner strip at the top of the whole panel. */
    protected void addBanner(JPanel banner) {
        add(banner, BorderLayout.NORTH);
        revalidate();
    }

    protected List<MoveRecord> flaggedMoves() {
        List<MoveRecord> flagged = new ArrayList<>();
        for (MoveRecord record : moves) {
            if (record.gameChanging()) {
                flagged.add(record);
            }
        }
        return flagged;
    }

    /** Small helper so subclasses can build chips with the same font. */
    protected JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.regular(12));
        label.setForeground(Theme.MUTED);
        return label;
    }
}
