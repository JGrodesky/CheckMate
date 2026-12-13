package com.checkmate.application;

import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.GameStatus;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.MoveResult;
import com.checkmate.model.Position;
import com.checkmate.model.SaveResult;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Plays moves in a game (Figure S3a).
 *
 * The order is: check the move with the rules, evaluate the new position, update the game status,
 * and only then record and save the move. An illegal move therefore changes nothing.
 */
public class GameService {

    private final RulesAdapter rules;
    private final PredictionService predictor;
    private final HistoryService history;
    private final Map<UUID, GameSession> games = new HashMap<>();

    public GameService(RulesAdapter rules, PredictionService predictor, HistoryService history) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.predictor = Objects.requireNonNull(predictor, "predictor");
        this.history = Objects.requireNonNull(history, "history");
    }

    /** Starts a new two-player game from the normal starting position. */
    public UUID startGame() {
        return startGame(RulesAdapter.startPosition());
    }

    /** Starts a game from any position. Tests use this to set up a situation quickly. */
    public UUID startGame(Position start) {
        GameSession game = GameSession.start(start);
        // Judge the starting position once so the first move has something to be compared with.
        game.setCurrentEvaluation(predictor.predict(start.fen()));
        applyStatus(game, start);
        games.put(game.gameId(), game);
        history.register(game);
        history.save(game.gameId());
        return game.gameId();
    }

    /** @throws IllegalArgumentException if this id is not a game started in this run */
    public GameSession session(UUID gameId) {
        GameSession game = games.get(gameId);
        if (game == null) {
            throw new IllegalArgumentException("Unknown game " + gameId);
        }
        return game;
    }

    /**
     * Ends the game because one side gave up.
     *
     * @return false if the game was already over
     */
    public boolean resign(UUID gameId, Advantage side) {
        GameSession game = session(gameId);
        if (!game.resign(side, Instant.now())) {
            return false;
        }
        // The resignation is the result, so the status must not be worked out from the board again.
        history.save(gameId);
        return true;
    }

    public Position currentPosition(UUID gameId) {
        return session(gameId).currentPosition();
    }

    public EvaluationResult currentEvaluation(UUID gameId) {
        return session(gameId).currentEvaluation();
    }

    public GameStatus status(UUID gameId) {
        return session(gameId).status();
    }

    /**
     * Plays one move if it is legal.
     *
     * The result tells "not allowed" (accepted false, with a reason) apart from "played but could
     * not be saved" (accepted true, saved false).
     */
    public MoveResult submitMove(UUID gameId, Move move) {
        GameSession game = session(gameId);
        Objects.requireNonNull(move, "move");

        Position before = game.currentPosition();
        if (game.status() != GameStatus.ACTIVE) {
            return MoveResult.rejected(before, "This game is over. Start a new game to keep playing.");
        }

        Position after;
        try {
            after = rules.apply(before, move);
        } catch (IllegalArgumentException e) {
            return MoveResult.rejected(before, e.getMessage());
        }

        EvaluationResult prior = game.currentEvaluation();
        if (prior == null) {
            prior = predictor.predict(before.fen());
        }
        EvaluationResult next = predictor.predict(after.fen());

        // Update the status before recording, so the one save also stores the final result.
        applyStatus(game, after);
        MoveRecord record = history.recordAccepted(gameId, move, before, after, prior, next);
        SaveResult save = history.lastSave();

        return new MoveResult(true, record.after(), next, save.saved(), save.error());
    }

    /**
     * Sets the status from the board and stamps the end time the first time a game ends, so mate,
     * stalemate and the draw rules are all handled the same way.
     */
    private void applyStatus(GameSession game, Position position) {
        game.setStatus(rules.status(position));
        if (game.status().isFinished()) {
            game.finish(Instant.now());
        }
    }
}
