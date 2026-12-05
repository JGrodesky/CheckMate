package com.checkmate.model;

import java.util.List;
import java.util.UUID;

/** What a review screen shows. {@code branchId} is optional (null when showing the original game). */
public record ReviewSnapshot(
        Position position,
        UUID originalGameId,
        int selectedPly,
        UUID branchId,
        List<MoveRecord> moves,
        EvaluationResult evaluation) {
}
