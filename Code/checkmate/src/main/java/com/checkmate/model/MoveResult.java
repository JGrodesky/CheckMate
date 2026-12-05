package com.checkmate.model;

/** Outcome of submitting a move. {@code evaluation} and {@code error} are optional (may be null). */
public record MoveResult(
        boolean accepted,
        Position resultingPosition,
        EvaluationResult evaluation,
        boolean saved,
        String error) {
}
