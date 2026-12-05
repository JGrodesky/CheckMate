package com.checkmate.model;

/**
 * An unchanged record of one move; only a direct WHITE/BLACK reversal sets gameChanging to true.
 */
public record MoveRecord(
        int ply,
        Move move,
        Position before,
        Position after,
        EvaluationResult beforeEval,
        EvaluationResult afterEval,
        boolean gameChanging) {

    public static MoveRecord create(int ply, Move move, Position before, Position after,
                                    EvaluationResult prior, EvaluationResult next) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
