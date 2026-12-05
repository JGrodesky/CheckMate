package com.checkmate.model;

/** One recommended move, the position it leads to and that position's evaluation (Figure C4). */
public record Recommendation(Move move, Position resulting, EvaluationResult evaluation) {

    public boolean favors(Advantage side) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
