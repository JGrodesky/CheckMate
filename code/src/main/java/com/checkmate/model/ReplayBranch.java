package com.checkmate.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * An alternative line stored on its own; currentEval keeps the evaluation just before the next
 * move, even when that evaluation was unavailable.
 *
 * A branch never touches the game it came from. It starts at the position before the chosen move
 * and grows as the player tries other moves.
 */
public final class ReplayBranch {

    private final UUID branchId;
    private final UUID parentGameId;
    private final int sourcePly;
    private final Position base;
    private Position current;
    private final List<MoveRecord> moves = new ArrayList<>();
    private EvaluationResult currentEval;

    public ReplayBranch(UUID parentGameId, int sourcePly, Position base, EvaluationResult priorEvaluation) {
        this(UUID.randomUUID(), parentGameId, sourcePly, base, base, priorEvaluation);
    }

    /** Full constructor, which is also what loading a saved branch uses. */
    public ReplayBranch(UUID branchId, UUID parentGameId, int sourcePly, Position base,
                        Position current, EvaluationResult priorEvaluation) {
        this.branchId = Objects.requireNonNull(branchId, "branchId");
        this.parentGameId = Objects.requireNonNull(parentGameId, "parentGameId");
        if (sourcePly < 1) {
            throw new IllegalArgumentException("sourcePly must be at least 1");
        }
        this.sourcePly = sourcePly;
        this.base = Objects.requireNonNull(base, "base");
        this.current = Objects.requireNonNull(current, "current");
        this.currentEval = Objects.requireNonNull(priorEvaluation, "priorEvaluation");
    }

    public UUID branchId() {
        return branchId;
    }

    public UUID parentGameId() {
        return parentGameId;
    }

    public int sourcePly() {
        return sourcePly;
    }

    /** The position the branch started from, which is the position before the original move. */
    public Position base() {
        return base;
    }

    public Position current() {
        return current;
    }

    public List<MoveRecord> moves() {
        return Collections.unmodifiableList(moves);
    }

    public EvaluationResult currentEval() {
        return currentEval;
    }

    /** Adds one alternative move and moves the branch forward. */
    public void append(MoveRecord record) {
        Objects.requireNonNull(record, "record");
        if (record.ply() != moves.size() + 1) {
            throw new IllegalArgumentException(
                    "expected ply " + (moves.size() + 1) + " but the record says " + record.ply());
        }
        moves.add(record);
        current = record.after();
        currentEval = record.afterEval();
    }

    /** What the review screen needs to draw this branch. */
    public ReviewSnapshot snapshot() {
        return new ReviewSnapshot(current, parentGameId, sourcePly, branchId, moves, currentEval);
    }
}
