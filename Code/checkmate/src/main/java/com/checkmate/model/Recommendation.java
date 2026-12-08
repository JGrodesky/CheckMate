package com.checkmate.model;

/** One suggested move, the position it leads to and the classifier's verdict on that position. */
public record Recommendation(Move move, Position resulting, EvaluationResult evaluation) {

    /** True when the classifier gave the resulting position exactly this label. */
    public boolean favors(Advantage side) {
        return side != null && evaluation != null && evaluation.hasLabel() && evaluation.label() == side;
    }
}
