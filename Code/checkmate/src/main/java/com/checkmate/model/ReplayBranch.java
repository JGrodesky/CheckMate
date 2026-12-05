package com.checkmate.model;

import java.util.List;
import java.util.UUID;

/**
 * Stores an alternative continuation separately; currentEval retains the immediately preceding
 * evaluation, including unavailable results.
 */
public class ReplayBranch {

    private UUID branchId;
    private UUID parentGameId;
    private int sourcePly;
    private Position base;
    private Position current;
    private List<MoveRecord> moves;
    private EvaluationResult currentEval;

    public void append(MoveRecord record) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public ReviewSnapshot snapshot() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
