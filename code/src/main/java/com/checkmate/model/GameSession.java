package com.checkmate.model;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One game and the moves recorded so far.
 *
 * It also keeps the evaluation of the position on the board now. The next move is compared against
 * that value, so a game holds on to the predictions it was played with even if a newer model is
 * installed later.
 *
 * Besides the moves it tracks an optional title the player gave the game, and who resigned if the
 * game ended that way. Both are additions to the design document.
 */
public final class GameSession {

    private final UUID gameId;
    private final Instant startTime;
    private final Position startPosition;
    private final List<MoveRecord> moves = new ArrayList<>();
    private GameStatus status;
    private EvaluationResult currentEvaluation;
    private Instant endTime;
    private Advantage resignedBy;
    private String title;

    public GameSession(UUID gameId, Instant startTime, Position startPosition) {
        this.gameId = Objects.requireNonNull(gameId, "gameId");
        this.startTime = Objects.requireNonNull(startTime, "startTime");
        this.startPosition = Objects.requireNonNull(startPosition, "startPosition");
        this.status = GameStatus.ACTIVE;
    }

    /** A new game that begins from the given position. */
    public static GameSession start(Position startPosition) {
        return new GameSession(UUID.randomUUID(), Instant.now(), startPosition);
    }

    public UUID gameId() {
        return gameId;
    }

    public Instant startTime() {
        return startTime;
    }

    /** When the game ended, or null while it is still being played. */
    public Instant endTime() {
        return endTime;
    }

    /** The name the player gave this game, or null if it still has its automatic name. */
    public String title() {
        return title;
    }

    /** Renames the game. Blank text removes the custom name. */
    public void setTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        this.title = trimmed.isEmpty() ? null : trimmed;
    }

    /** Puts a resignation back when a game is read from a file. The end time is restored separately. */
    public void restoreResignation(Advantage side) {
        if (side == null || side == Advantage.NEUTRAL) {
            return;
        }
        resignedBy = side;
        status = GameStatus.RESIGNED;
    }

    /** WHITE or BLACK when that side resigned, otherwise null. */
    public Advantage resignedBy() {
        return resignedBy;
    }

    /**
     * Ends the game because one side resigned. Only the first result counts, so resigning twice, or
     * after a checkmate, cannot change how the game ended.
     *
     * @return false if the game was already over or the side is not White or Black
     */
    public boolean resign(Advantage side, Instant when) {
        if (status != GameStatus.ACTIVE || side == null || side == Advantage.NEUTRAL) {
            return false;
        }
        resignedBy = side;
        status = GameStatus.RESIGNED;
        finish(when);
        return true;
    }

    /** Sets the end time. Only the first call counts, so saving again later cannot stretch the duration. */
    public void finish(Instant when) {
        if (endTime == null) {
            endTime = Objects.requireNonNull(when, "when");
        }
    }

    /** How long the game has lasted: up to now while it runs, up to the end time once it is over. */
    public Duration elapsed(Instant now) {
        Instant until = endTime != null ? endTime : Objects.requireNonNull(now, "now");
        Duration span = Duration.between(startTime, until);
        return span.isNegative() ? Duration.ZERO : span;
    }

    public Position startPosition() {
        return startPosition;
    }

    /** The recorded moves, oldest first. The list cannot be changed. */
    public List<MoveRecord> moves() {
        return Collections.unmodifiableList(moves);
    }

    public int plyCount() {
        return moves.size();
    }

    /** Adds the next move. Its ply number has to follow the last one. */
    public void append(MoveRecord record) {
        Objects.requireNonNull(record, "record");
        if (record.ply() != moves.size() + 1) {
            throw new IllegalArgumentException(
                    "expected ply " + (moves.size() + 1) + " but the record says " + record.ply());
        }
        moves.add(record);
    }

    /** The position the board is currently showing. */
    public Position currentPosition() {
        return moves.isEmpty() ? startPosition : moves.get(moves.size() - 1).after();
    }

    /** The evaluation of the current position, or null before the first one is made. */
    public EvaluationResult currentEvaluation() {
        return currentEvaluation;
    }

    public void setCurrentEvaluation(EvaluationResult evaluation) {
        this.currentEvaluation = evaluation;
    }

    public GameStatus status() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    /**
     * The position that existed before the move at {@code ply}.
     *
     * @throws IllegalArgumentException when ply is outside 1..{@link #plyCount()}
     */
    public Position positionBefore(int ply) {
        if (ply < 1 || ply > moves.size()) {
            throw new IllegalArgumentException(
                    "ply " + ply + " is outside 1.." + moves.size() + " for game " + gameId);
        }
        return moves.get(ply - 1).before();
    }

    /** A copy of this game that can be changed without affecting the original. */
    public GameSession copy() {
        GameSession copy = new GameSession(gameId, startTime, startPosition);
        copy.status = status;
        copy.endTime = endTime;
        copy.currentEvaluation = currentEvaluation;
        copy.title = title;
        copy.resignedBy = resignedBy;
        for (MoveRecord record : moves) {
            copy.moves.add(record);
        }
        return copy;
    }

    public GameSummary summary() {
        return new GameSummary(gameId, startTime, endTime, moves.size(), status, title, resignedBy);
    }
}
