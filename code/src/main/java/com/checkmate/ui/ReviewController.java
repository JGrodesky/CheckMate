package com.checkmate.ui;

import com.checkmate.application.HistoryService;
import com.checkmate.application.ReplayService;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameSummary;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.ReviewSnapshot;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Controller of the history feature: which games exist, which one is open, and what happens when
 * the player tries an alternative move.
 *
 * It is the only class that switches between the two review screens, so the screens do not need to
 * know about each other.
 */
public final class ReviewController {

    /** Callback the panel provides to switch the visible screen. */
    public interface Screens {
        void showOriginal();

        void showBranch();
    }

    private final HistoryService history;
    private final ReplayService replay;
    private final HistoryView historyView;
    private final ReviewView reviewView;
    private Screens screens = new Screens() {
        @Override
        public void showOriginal() {
        }

        @Override
        public void showBranch() {
        }
    };

    public ReviewController(HistoryService history, ReplayService replay,
                            HistoryView historyView, ReviewView reviewView) {
        this.history = Objects.requireNonNull(history, "history");
        this.replay = Objects.requireNonNull(replay, "replay");
        this.historyView = Objects.requireNonNull(historyView, "historyView");
        this.reviewView = Objects.requireNonNull(reviewView, "reviewView");
        historyView.setController(this);
        reviewView.setController(this);
    }

    /** Tells the controller which panel is showing the views. */
    public void setScreens(Screens screens) {
        this.screens = screens == null ? this.screens : screens;
    }

    /** Every stored game, newest first. */
    public List<GameSummary> openHistory() {
        return history.listGames();
    }

    /** Opens one game and shows it at its final position. */
    public ReviewSnapshot selectGame(UUID gameId) {
        GameSession game = history.loadHistory(gameId);
        ReviewSnapshot snapshot = new ReviewSnapshot(game.currentPosition(), game.gameId(),
                game.plyCount(), null, game.moves(), game.currentEvaluation());
        historyView.showHistory(game);
        screens.showOriginal();
        return snapshot;
    }

    /** Starts a new line at the position before {@code ply} and shows it. */
    public ReviewSnapshot tryAlternative(UUID gameId, int ply) {
        GameSession game = history.loadHistory(gameId);
        ReplayBranch branch = replay.createBranch(game, ply);
        ReviewSnapshot snapshot = branch.snapshot();
        reviewView.showBranch(branch);
        screens.showBranch();
        return snapshot;
    }

    /** Plays one alternative move inside a branch. Illegal moves change nothing but the message. */
    public ReviewSnapshot submitAlternative(UUID branchId, Move move) {
        ReviewSnapshot snapshot = replay.playAlternative(branchId, move);
        reviewView.showBranch(replay.branch(branchId));
        screens.showBranch();
        return snapshot;
    }

    /** Returns to the saved game at the same ply; the branch stays on disk, unused. */
    public Position returnToOriginal(UUID gameId, int ply) {
        Position position = replay.returnToOriginal(gameId, ply);
        GameSession game = history.loadHistory(gameId);
        historyView.showHistory(game);
        historyView.selectPly(ply);
        reviewView.clearBranch();
        screens.showOriginal();
        return position;
    }

    /**
     * Deletes one saved game and its alternative lines.
     *
     * @return true when a file was actually removed
     */
    public boolean deleteGame(UUID gameId) {
        return history.deleteGame(gameId);
    }

    /** Renames a saved game; an empty name restores the automatic one. */
    public String renameGame(UUID gameId, String title) {
        String stored = history.rename(gameId, title);
        GameSession game = history.session(gameId);
        historyView.showHistory(game);
        return stored;
    }

    /** Deletes every saved game and branch. @return how many games were removed */
    public int deleteAllGames() {
        return history.deleteAllGames();
    }

    /** For the "Suggested moves" list: opens a branch and plays the chosen move in it. */
    public ReviewSnapshot trySuggested(UUID gameId, int ply, Move alternative) {
        tryAlternative(gameId, ply);
        UUID branchId = reviewView.activeBranchId();
        if (branchId == null) {
            throw new IllegalStateException("No alternative line is open.");
        }
        return submitAlternative(branchId, alternative);
    }
}
