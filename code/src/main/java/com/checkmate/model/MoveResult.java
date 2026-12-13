package com.checkmate.model;

/**
 * What happened when a move was submitted. The evaluation and the error are optional (null when
 * not relevant). accepted=true with saved=false means the move was played but could not be written
 * to disk.
 */
public record MoveResult(
        boolean accepted,
        Position resultingPosition,
        EvaluationResult evaluation,
        boolean saved,
        String error) {

    public static MoveResult rejected(Position position, String error) {
        return new MoveResult(false, position, null, false, error);
    }
}
