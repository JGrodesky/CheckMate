package com.checkmate.model;

import java.util.List;
import java.util.UUID;

/**
 * Everything a review screen needs to draw. branchId is null when the original game is shown.
 * For a branch, selectedPly holds the ply of the original move that the branch replaced.
 */
public record ReviewSnapshot(
        Position position,
        UUID originalGameId,
        int selectedPly,
        UUID branchId,
        List<MoveRecord> moves,
        EvaluationResult evaluation) {

    public ReviewSnapshot {
        moves = moves == null ? List.of() : List.copyOf(moves);
    }

    public boolean onBranch() {
        return branchId != null;
    }
}
