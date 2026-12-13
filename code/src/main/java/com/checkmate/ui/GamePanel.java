package com.checkmate.ui;

import com.checkmate.application.Board;
import com.checkmate.application.GameService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.model.Advantage;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameStatus;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.MoveResult;
import com.checkmate.model.Position;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.OverlayLayout;
import javax.swing.Timer;

/**
 * The play screen. Two people share one device, so it only shows what both players can see: the
 * board, whose turn it is, the moves so far and the pieces each side has taken.
 *
 * The classifier's opinion is not drawn on the board during a game. It is stored with every move
 * and shown in Match history, which is also where moves are suggested. A player can still ask for
 * help on their own turn: "Get moves" lists three legal moves, and each player may ask three times
 * per game. A move from the list is only previewed until the player confirms it.
 */
public final class GamePanel extends JPanel {

    private static final int SIDE_WIDTH = 400;
    private static final String DEFAULT_NOTE = "Three legal moves at random, never ranked.";

    private final GameController controller;
    private final RulesAdapter rules;
    private final GuidanceController guidance;

    private final BoardPanel board = new BoardPanel();
    private final MoveList moveList = new MoveList();
    private final PieceTray whiteTray = new PieceTray(true);
    private final PieceTray blackTray = new PieceTray(false);
    private final JLabel titleLabel = new JLabel("Play");
    private final JLabel subtitleLabel = new JLabel(" ");
    private final JLabel turnLabel = new JLabel("White to move");
    private final JLabel turnDetail = new JLabel(" ");
    private final JLabel checkBadge = new JLabel("CHECK");
    private final JLabel notice = new JLabel(" ");
    private final JPanel hintChips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
    private final JLabel hintNote = new JLabel(" ");
    private final JButton hintButton = Theme.secondaryButton("Get moves");
    private final JButton playHintButton = Theme.primaryButton("Play this move");
    private final JButton cancelHintButton = Theme.secondaryButton("Cancel");
    private final JButton newGameButton = Theme.primaryButton("New game");
    private final JButton resignButton = Theme.secondaryButton("Resign");

    private final JPanel overlay = new JPanel(new GridBagLayout());
    private final JLabel resultLabel = new JLabel();
    private final JLabel resultDetail = new JLabel();
    private final JButton reviewButton = Theme.primaryButton("Review this game");
    private final JButton overlayNewGame = Theme.secondaryButton("New game");

    private final Timer noticeTimer;

    private UUID gameId;
    private Move previewedHint;
    private Consumer<UUID> reviewHandler;

    /** For callers that only have the service; wraps it in a {@link GameController}. */
    public GamePanel(GameService games, RulesAdapter rules, GuidanceController guidance) {
        this(new GameController(games, guidance), rules, guidance);
    }

    public GamePanel(GameController controller, RulesAdapter rules, GuidanceController guidance) {
        this.controller = controller;
        this.rules = rules;
        this.guidance = guidance;

        setOpaque(false);
        setLayout(new BorderLayout(20, 0));
        add(buildBoardZone(), BorderLayout.CENTER);
        add(buildSide(), BorderLayout.EAST);

        board.setMoveListener(this::play);
        newGameButton.addActionListener(e -> startNewGame());
        resignButton.addActionListener(e -> askToResign());
        overlayNewGame.addActionListener(e -> startNewGame());
        reviewButton.addActionListener(e -> {
            if (reviewHandler != null && gameId != null) {
                reviewHandler.accept(gameId);
            }
        });
        hintButton.addActionListener(e -> showHints());

        noticeTimer = new Timer(4200, e -> notice.setText(" "));
        noticeTimer.setRepeats(false);
    }

    // ------------------------------------------------------------------- setup

    private JPanel buildBoardZone() {
        board.setPreferredSize(new Dimension(600, 600));

        overlay.setOpaque(false);
        overlay.setVisible(false);

        // The card sits over the board squares, so it paints its own backing to keep the text readable.
        JPanel card = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(Theme.SURFACE.getRed(), Theme.SURFACE.getGreen(),
                        Theme.SURFACE.getBlue(), 238));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(22, 34, 22, 34));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        resultLabel.setFont(Theme.bold(26));
        resultLabel.setForeground(Theme.TEXT);
        resultLabel.setAlignmentX(CENTER_ALIGNMENT);
        resultDetail.setFont(Theme.regular(13));
        resultDetail.setForeground(Theme.MUTED);
        resultDetail.setAlignmentX(CENTER_ALIGNMENT);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.setOpaque(false);
        buttons.add(reviewButton);
        buttons.add(overlayNewGame);
        buttons.setAlignmentX(CENTER_ALIGNMENT);

        card.add(resultLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(resultDetail);
        card.add(Box.createVerticalStrut(18));
        card.add(buttons);

        overlay.add(card, new GridBagConstraints());

        JPanel zone = new JPanel();
        zone.setOpaque(false);
        zone.setLayout(new OverlayLayout(zone));
        zone.add(overlay);
        zone.add(board);
        return zone;
    }

    private JPanel buildSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(SIDE_WIDTH, 640));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 12, 0);

        c.gridy = 0;
        side.add(buildHeader(), c);

        c.gridy = 1;
        side.add(buildTurnCard(), c);

        c.gridy = 2;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        side.add(buildMovesCard(), c);

        c.gridy = 3;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        side.add(buildCapturedCard(), c);

        c.gridy = 4;
        side.add(buildHintsCard(), c);

        c.gridy = 5;
        c.insets = new Insets(4, 0, 0, 0);
        side.add(buildActions(), c);
        return side;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        titleLabel.setFont(Theme.bold(24));
        titleLabel.setForeground(Theme.TEXT);
        titleLabel.setAlignmentX(LEFT_ALIGNMENT);
        subtitleLabel.setFont(Theme.regular(12));
        subtitleLabel.setForeground(Theme.MUTED);
        subtitleLabel.setAlignmentX(LEFT_ALIGNMENT);
        header.add(titleLabel);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitleLabel);
        return header;
    }

    private CardPanel buildTurnCard() {
        CardPanel card = new CardPanel(Theme.SURFACE_ALT);
        card.setHeading("Turn");
        JPanel body = card.body();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        turnLabel.setFont(Theme.bold(20));
        turnLabel.setForeground(Theme.TEXT);
        turnLabel.setAlignmentX(LEFT_ALIGNMENT);

        turnDetail.setFont(Theme.regular(12));
        turnDetail.setForeground(Theme.MUTED);
        turnDetail.setAlignmentX(LEFT_ALIGNMENT);

        checkBadge.setFont(Theme.label(11));
        checkBadge.setForeground(Theme.DANGER);
        checkBadge.setAlignmentX(LEFT_ALIGNMENT);
        checkBadge.setVisible(false);

        notice.setFont(Theme.regular(12));
        notice.setForeground(Theme.DANGER);
        notice.setAlignmentX(LEFT_ALIGNMENT);

        body.add(turnLabel);
        body.add(Box.createVerticalStrut(3));
        body.add(turnDetail);
        body.add(Box.createVerticalStrut(4));
        body.add(checkBadge);
        body.add(Box.createVerticalStrut(4));
        body.add(notice);
        return card;
    }

    private CardPanel buildMovesCard() {
        CardPanel card = new CardPanel();
        card.setHeading("Moves played");

        JScrollPane scroll = new JScrollPane(moveList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(SIDE_WIDTH - 32, 120));

        JPanel body = card.body(new BorderLayout());
        body.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private CardPanel buildCapturedCard() {
        CardPanel card = new CardPanel();
        card.setHeading("Captured");
        JPanel body = card.body();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        body.add(trayRow("White", whiteTray));
        body.add(Box.createVerticalStrut(4));
        body.add(trayRow("Black", blackTray));
        return card;
    }

    private JPanel trayRow(String side, PieceTray tray) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        JLabel label = new JLabel(side);
        label.setFont(Theme.regular(11));
        label.setForeground(Theme.MUTED);
        label.setPreferredSize(new Dimension(46, 20));
        row.add(label, BorderLayout.WEST);
        row.add(tray, BorderLayout.CENTER);
        return row;
    }

    private CardPanel buildHintsCard() {
        CardPanel card = new CardPanel();
        card.setHeading("Legal moves to try");
        card.addHeadingControl(hintButton);

        JPanel body = card.body();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        hintChips.setOpaque(false);
        hintChips.setAlignmentX(LEFT_ALIGNMENT);
        hintNote.setFont(Theme.regular(11));
        hintNote.setForeground(Theme.FAINT);
        hintNote.setAlignmentX(LEFT_ALIGNMENT);
        hintNote.setText(DEFAULT_NOTE);

        playHintButton.setFont(Theme.label(12));
        playHintButton.setVisible(false);
        cancelHintButton.setFont(Theme.label(12));
        cancelHintButton.setVisible(false);
        playHintButton.addActionListener(e -> commitHintPreview());
        cancelHintButton.addActionListener(e -> clearHintPreview());

        JPanel confirmRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        confirmRow.setOpaque(false);
        confirmRow.setAlignmentX(LEFT_ALIGNMENT);
        confirmRow.add(playHintButton);
        confirmRow.add(cancelHintButton);

        body.add(hintChips);
        body.add(Box.createVerticalStrut(2));
        body.add(hintNote);
        body.add(Box.createVerticalStrut(6));
        body.add(confirmRow);
        // A little extra room so the note is not cut off by the edge of the card.
        body.add(Box.createVerticalStrut(10));
        return card;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(newGameButton);
        resignButton.setFont(Theme.label(12));
        actions.add(resignButton);
        return actions;
    }

    // ------------------------------------------------------------------- game

    /** Starts a fresh game on this device. */
    public void startNewGame() {
        gameId = controller.startNewGame();
        board.setInteractive(true);
        board.setWhiteAtBottom(true);
        clearHints();
        notice.setText(" ");
        refresh(null);
    }

    /** Puts an existing game on the board, e.g. after an accidental navigation away. */
    public void openGame(UUID gameId) {
        controller.activate(gameId);
        this.gameId = gameId;
        GameSession game = controller.session();
        board.setInteractive(!game.status().isFinished());
        clearHints();
        notice.setText(" ");
        refresh(game.moves().isEmpty() ? null : game.moves().get(game.moves().size() - 1).move());
    }

    /** Id of the game currently on the board, or null before the first game starts. */
    public UUID currentGameId() {
        return gameId;
    }

    /** Called with the game id when the player presses "Review this game". */
    public void setReviewHandler(Consumer<UUID> reviewHandler) {
        this.reviewHandler = reviewHandler;
    }

    private void play(Move move) {
        if (gameId == null) {
            return;
        }
        MoveResult result = controller.submitMove(move);
        if (!result.accepted()) {
            flash(result.error());
            refresh(null);
            return;
        }
        if (!result.saved()) {
            flash("Move played, but it was not saved: " + result.error());
        } else {
            notice.setText(" ");
        }
        clearHints();
        refresh(move);
    }

    private void flash(String message) {
        notice.setText("<html><body style='width:200px'>" + message + "</body></html>");
        noticeTimer.stop();
        noticeTimer.start();
    }

    private void refresh(Move lastMove) {
        if (gameId == null) {
            return;
        }
        GameSession game = controller.session();
        Position position = game.currentPosition();
        board.showPosition(position, lastMove);

        Map<Integer, String> san = new HashMap<>();
        for (MoveRecord record : game.moves()) {
            san.put(record.ply(), rules.san(record.before(), record.move()));
        }
        moveList.setMoves(game.moves(), san, false);
        moveList.setSelectedPly(game.plyCount());

        boolean white = rules.sideToMove(position) == Advantage.WHITE;
        GameStatus status = game.status();

        if (status == GameStatus.ACTIVE) {
            turnLabel.setText(white ? "White to move" : "Black to move");
            turnDetail.setText("Move " + (game.plyCount() / 2 + 1) + "  \u00b7  "
                    + game.plyCount() + (game.plyCount() == 1 ? " ply played" : " plies played"));
        } else {
            turnLabel.setText(resultHeadline(status, white));
            turnDetail.setText("Game over after " + game.plyCount() + " plies.");
        }
        checkBadge.setVisible(status == GameStatus.ACTIVE && rules.isInCheck(position));
        turnLabel.setForeground(status == GameStatus.ACTIVE
                ? Theme.TEXT : Theme.ACCENT);

        subtitleLabel.setText("Two players, one board. Analysis waits in Match history.");
        updateTrays(game);
        updateOverlay(status, white);
        board.setInteractive(!status.isFinished());
        resignButton.setEnabled(status == GameStatus.ACTIVE);
        updateHintAvailability(game.currentPosition(), status);
    }

    private void updateTrays(GameSession game) {
        Position start = game.startPosition();
        Position now = game.currentPosition();
        whiteTray.setPieces(capturedBy(true, start, now), Math.max(0, materialLead(now)));
        blackTray.setPieces(capturedBy(false, start, now), Math.max(0, -materialLead(now)));
    }

    private int materialLead(Position position) {
        return Board.parse(position.fen()).materialBalance();
    }

    /** Pieces of the other colour that have disappeared since the start of the game. */
    private List<Character> capturedBy(boolean white, Position start, Position now) {
        int[] before = count(start, !white);
        int[] after = count(now, !white);
        List<Character> lost = new ArrayList<>();
        char[] types = {'p', 'n', 'b', 'r', 'q'};
        for (int type = 0; type < types.length; type++) {
            int missing = Math.max(0, before[type] - after[type]);
            char glyph = white ? types[type] : Character.toUpperCase(types[type]);
            for (int i = 0; i < missing; i++) {
                lost.add(glyph);
            }
        }
        return lost;
    }

    private int[] count(Position position, boolean white) {
        int[] counts = new int[5];
        String order = "pnbrq";
        Board boardState = Board.parse(position.fen());
        for (int square = 0; square < 64; square++) {
            char piece = boardState.pieceAt(square);
            if (piece == ' ' || Character.isUpperCase(piece) != white) {
                continue;
            }
            int index = order.indexOf(Character.toLowerCase(piece));
            if (index >= 0) {
                counts[index]++;
            }
        }
        return counts;
    }

    private void updateOverlay(GameStatus status, boolean whiteToMove) {
        boolean finished = status.isFinished();
        overlay.setVisible(finished);
        if (!finished) {
            return;
        }
        resultLabel.setText(resultHeadline(status, whiteToMove));
        resultDetail.setText(switch (status) {
            case CHECKMATE -> "There are no legal moves left and the king is in check.";
            case STALEMATE -> "No legal move, but the king is not in check.";
            case DRAW -> "The game ended in a draw.";
            case RESIGNED -> resignedLine() + " The game ended without a checkmate.";
            default -> "";
        });
        reviewButton.setVisible(gameId != null);
        overlay.repaint();
    }

    private String resultHeadline(GameStatus status, boolean whiteToMove) {
        return switch (status) {
            case CHECKMATE -> whiteToMove ? "Black wins by checkmate" : "White wins by checkmate";
            case STALEMATE -> "Draw by stalemate";
            case DRAW -> "Draw";
            case RESIGNED -> resignedLine();
            case ACTIVE -> whiteToMove ? "White to move" : "Black to move";
        };
    }

    /** "White resigned, Black wins", using the side stored with the game. */
    private String resignedLine() {
        if (gameId == null) {
            return "Resignation";
        }
        Advantage loser = controller.session().resignedBy();
        if (loser == null) {
            return "Game over by resignation";
        }
        return (loser == Advantage.WHITE ? "White" : "Black") + " resigned, "
                + (loser == Advantage.WHITE ? "Black" : "White") + " wins";
    }

    /** Confirms a resignation and records it for the chosen side. */
    private void askToResign() {
        if (gameId == null || controller.session().status().isFinished()) {
            return;
        }
        GameSession game = controller.session();
        boolean whiteToMove = rules.sideToMove(game.currentPosition()) == Advantage.WHITE;
        String first = whiteToMove ? "White resigns" : "Black resigns";
        String second = whiteToMove ? "Black resigns" : "White resigns";
        Object[] options = {first, second, "Cancel"};
        int choice = JOptionPane.showOptionDialog(this,
                "Resigning ends the game immediately. Which side resigns?",
                "Resign", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                options, options[0]);
        if (choice != 0 && choice != 1) {
            return;
        }
        Advantage side = choice == 0
                ? (whiteToMove ? Advantage.WHITE : Advantage.BLACK)
                : (whiteToMove ? Advantage.BLACK : Advantage.WHITE);
        if (!controller.resign(side)) {
            return;
        }
        clearHints();
        refresh(null);
    }

    // ------------------------------------------------------------------ hints

    /** "Get moves": up to three legal moves, picked at random and never ranked. */
    private void showHints() {
        if (gameId == null) {
            return;
        }
        GameSession game = controller.session();
        if (game.status().isFinished()) {
            flash("The game is over, so there is nothing to suggest.");
            return;
        }
        Position position = game.currentPosition();
        List<Move> hints;
        try {
            hints = guidance.requestLegalHints(gameId, position);
        } catch (IllegalStateException e) {
            // This player has used all three requests.
            flash(e.getMessage());
            updateHintAvailability(position, game.status());
            return;
        } catch (RuntimeException e) {
            flash("Moves could not be listed: " + e.getMessage());
            return;
        }

        clearHintPreview();
        hintChips.removeAll();
        for (Move hint : hints) {
            hintChips.add(hintChip(hint, position));
        }
        hintNote.setText(hints.isEmpty() ? "No legal moves." : remainingText());
        hintChips.revalidate();
        hintChips.repaint();
        updateHintAvailability(position, game.status());
    }

    /** One legal move as a button. Clicking it previews the move; playing it needs a second click. */
    private JButton hintChip(Move move, Position position) {
        String text;
        try {
            text = rules.san(position, move);
        } catch (IllegalArgumentException e) {
            text = move.coordinates();
        }
        JButton chip = Theme.secondaryButton(text);
        chip.setFont(Theme.label(13));
        chip.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.setToolTipText("Preview " + move.coordinates());
        chip.setActionCommand(move.coordinates());
        chip.addActionListener(e -> previewHint(move));
        return chip;
    }

    /** Draws the move as an arrow on the board and waits for the player to confirm. */
    private void previewHint(Move move) {
        if (gameId == null) {
            return;
        }
        Position position = controller.session().currentPosition();
        boolean stillLegal = rules.legalMoves(position).stream()
                .anyMatch(candidate -> candidate.coordinates().equals(move.coordinates()));
        if (!stillLegal) {
            clearHints();
            return;
        }
        previewedHint = move;
        board.preview(move);
        playHintButton.setVisible(true);
        cancelHintButton.setVisible(true);
        for (Component component : hintChips.getComponents()) {
            if (component instanceof JButton chip) {
                boolean chosen = move.coordinates().equals(chip.getActionCommand());
                chip.setFont(chosen ? Theme.bold(13) : Theme.label(13));
            }
        }
        String san;
        try {
            san = rules.san(position, move);
        } catch (IllegalArgumentException e) {
            san = move.coordinates();
        }
        hintNote.setText("Previewing " + san + ". Nothing is played until you confirm.");
    }

    /** Plays the move that is being previewed. */
    private void commitHintPreview() {
        if (gameId == null || previewedHint == null) {
            return;
        }
        Move move = previewedHint;
        MoveResult result = controller.submitMove(move);
        if (!result.accepted()) {
            flash(result.error());
            clearHintPreview();
            refresh(null);
            return;
        }
        if (!result.saved()) {
            flash("Move played, but it was not saved: " + result.error());
        }
        clearHints();
        refresh(move);
    }

    /** Drops the preview and leaves the position as it was. */
    private void clearHintPreview() {
        previewedHint = null;
        board.clearPreview();
        playHintButton.setVisible(false);
        cancelHintButton.setVisible(false);
        for (Component component : hintChips.getComponents()) {
            if (component instanceof JButton chip) {
                chip.setFont(Theme.label(13));
            }
        }
    }

    /** Hints are only offered while the game is going and the side to move has requests left. */
    private void updateHintAvailability(Position position, GameStatus status) {
        boolean active = gameId != null && status == GameStatus.ACTIVE;
        boolean usable = active && guidance.hintsRemaining(gameId, position) > 0;
        hintButton.setEnabled(usable);
        if (active && !usable && previewedHint == null) {
            hintNote.setText("No hint requests left for this player in this game.");
        }
    }

    /** How many requests the player to move still has. */
    private String remainingText() {
        int left = guidance.hintsRemaining(gameId, controller.session().currentPosition());
        return left == 1
                ? "One hint request left for this player."
                : left + " hint requests left for this player.";
    }

    private void clearHints() {
        clearHintPreview();
        hintChips.removeAll();
        hintNote.setText(idleNote());
        hintChips.revalidate();
        hintChips.repaint();
    }

    /** The note shown when no hint is on screen. */
    private String idleNote() {
        if (gameId != null) {
            try {
                Position position = controller.session().currentPosition();
                if (guidance.hintsRemaining(gameId, position) == 0) {
                    return "No hint requests left for this player in this game.";
                }
            } catch (RuntimeException e) {
                // no readable game yet, so show the standard note
            }
        }
        return DEFAULT_NOTE;
    }
}
