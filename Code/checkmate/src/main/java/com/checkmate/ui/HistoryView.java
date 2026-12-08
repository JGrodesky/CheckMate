package com.checkmate.ui;

import com.checkmate.application.RulesAdapter;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.ReviewSnapshot;
import java.awt.Dimension;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;

/**
 * The review screen for a saved game: board, timeline, move list, the moves that changed the game,
 * and two actions, try another move or ask for suggestions.
 *
 * Nothing here asks the classifier for a new prediction about the original game. Every label shown
 * was saved with its move.
 */
public final class HistoryView extends ReviewPanel {

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm").withZone(ZoneId.systemDefault());

    private final JButton tryButton = Theme.primaryButton("Try alternative");
    private final JButton suggestButton = Theme.secondaryButton("Suggested moves");
    private final JButton filterButton = Theme.secondaryButton("Flagged only");
    private final GuidanceController guidance;

    private ReviewController controller;
    private boolean flaggedOnly = true;
    private GameSession game;

    public HistoryView(RulesAdapter rules, GuidanceController guidance) {
        super(rules);
        this.guidance = guidance;
        setHeader("Game history", "Choose a saved game on the left.");

        tryButton.addActionListener(e -> startAlternative());
        suggestButton.addActionListener(e -> askForSuggestions());
        filterButton.setPreferredSize(new Dimension(120, 26));
        filterButton.setFont(Theme.label(11));
        filterButton.addActionListener(e -> {
            flaggedOnly = !flaggedOnly;
            filterButton.setText(flaggedOnly ? "Flagged only" : "All moves");
            refreshMoments();
        });
        momentsCard.addHeadingControl(filterButton);

        actions.add(tryButton);
        actions.add(suggestButton);
        updateActionState();
    }

    void setController(ReviewController controller) {
        this.controller = controller;
    }

    /** Shows a game at its final position, with the move list ready to browse. */
    public void showHistory(GameSession game) {
        this.game = game;
        render(new ReviewSnapshot(game.currentPosition(), game.gameId(), game.plyCount(),
                null, game.moves(), game.currentEvaluation()));
    }

    @Override
    public void render(ReviewSnapshot snapshot) {
        load(snapshot);
        String stamp = game != null ? STAMP.format(game.startTime()) : "Saved game";
        int plies = snapshot.moves().size();
        String length = game == null || game.endTime() == null ? ""
                : "  \u00b7  " + HistoryPanel.formatDuration(game.elapsed(game.endTime()));
        String name = game == null ? "" : game.title() != null ? game.title()
                : "Game " + game.gameId().toString().substring(0, 8);
        setHeader("Game history", (name.isEmpty() ? "" : name + "  \u00b7  ")
                + stamp + "  \u00b7  " + plies + (plies == 1 ? " ply" : " plies")
                + " stored" + length + "  \u00b7  " + (snapshot.originalGameId() == null ? ""
                : snapshot.originalGameId().toString().substring(0, 8)));
        refreshMoments();
        updateActionState();
    }

    /** Clears the screen when the last saved game has been deleted. */
    void showEmpty() {
        this.game = null;
        render(new ReviewSnapshot(RulesAdapter.startPosition(), null, 0, null, List.of(), null));
        setHeader("Game history", "No saved games yet. Play one and it will appear on the left.");
    }

    private void refreshMoments() {
        if (flaggedOnly) {
            showMoments(flaggedMoves());
        } else {
            List<MoveRecord> labelled = new ArrayList<>();
            for (MoveRecord record : moves) {
                if (record.afterEval() != null && record.afterEval().hasLabel()) {
                    labelled.add(record);
                }
            }
            showMoments(labelled);
        }
    }

    @Override
    public void selectPly(int ply) {
        super.selectPly(ply);
        updateActionState();
    }

    /** The move the branch buttons work on: the selected ply, or the flagged move being reviewed. */
    private int branchPly() {
        return alternativePly > 0 ? alternativePly : selectedPly;
    }

    private void updateActionState() {
        boolean canBranch = controller != null && snapshot != null && branchPly() > 0;
        tryButton.setEnabled(canBranch);
        suggestButton.setEnabled(canBranch);
        tryButton.setToolTipText(canBranch ? "Replay this game from an earlier position"
                : "Select a move first");
    }

    private void startAlternative() {
        if (controller != null && snapshot != null && branchPly() > 0) {
            controller.tryAlternative(snapshot.originalGameId(), branchPly());
        }
    }

    private void askForSuggestions() {
        if (controller == null || snapshot == null || branchPly() <= 0) {
            return;
        }
        // Suggestions are judged from the branch's base position, which is the position on screen.
        Move move = SuggestionDialog.choose(this, guidance, rules, snapshot.originalGameId(),
                positionAt(branchPly() - 1));
        if (move != null) {
            controller.trySuggested(snapshot.originalGameId(), branchPly(), move);
        }
    }
}
