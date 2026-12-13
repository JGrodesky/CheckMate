package com.checkmate.ui;

import com.checkmate.application.GameService;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.MoveResult;
import java.util.Objects;
import java.util.UUID;

/**
 * Controller for the play screen (Figure S3a).
 *
 * The screen does not call GameService itself. Starting a game, playing a move and resigning all
 * go through here, which hands the move to {@code GameService.submitMove} and returns the outcome
 * for the screen to draw. It also remembers which game is on the board and resets the hint count
 * when a new game starts.
 */
public final class GameController {

    private final GameService games;
    private final GuidanceController guidance;
    private UUID activeGameId;

    public GameController(GameService games, GuidanceController guidance) {
        this.games = Objects.requireNonNull(games, "games");
        this.guidance = Objects.requireNonNull(guidance, "guidance");
    }

    /** Starts a new two-player game, gives both sides a full hint count and returns its id. */
    public UUID startNewGame() {
        activeGameId = games.startGame();
        guidance.resetHints(activeGameId);
        return activeGameId;
    }

    /** Puts a game that already exists on the board without creating a new one. */
    public void activate(UUID gameId) {
        games.session(gameId);
        activeGameId = gameId;
    }

    /** Id of the game on the board, or null before the first game starts. */
    public UUID activeGameId() {
        return activeGameId;
    }

    /**
     * Plays a move in the active game. An illegal move comes back as a rejected result and changes
     * nothing. A legal one is applied, evaluated, recorded and saved by the game service.
     */
    public MoveResult submitMove(Move move) {
        if (activeGameId == null) {
            throw new IllegalStateException("No game is on the board.");
        }
        return games.submitMove(activeGameId, move);
    }

    /** Ends the active game because the given side resigned. */
    public boolean resign(Advantage side) {
        return activeGameId != null && games.resign(activeGameId, side);
    }

    /** The running game, which the screen reads to draw the board and the move list. */
    public GameSession session() {
        if (activeGameId == null) {
            throw new IllegalStateException("No game is on the board.");
        }
        return games.session(activeGameId);
    }

    /** The stored evaluation of the position on the board. */
    public EvaluationResult currentEvaluation() {
        return games.currentEvaluation(activeGameId);
    }
}
