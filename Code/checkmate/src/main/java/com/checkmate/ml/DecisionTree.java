package com.checkmate.ml;

import com.checkmate.model.Advantage;

/** A single decision tree grown on one bootstrap sample. */
public class DecisionTree {

    private TreeNode root;
    private String splitCriterion;
    // TODO: Figure C1 lists a second String attribute that is illegible at its current resolution.

    // TODO: Figure C1 shows the return type as "Class"; Advantage used for now.
    public Advantage evaluate(PositionFen position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    // Figure C1 draws this as private; it is package-private so the unit tests (2.1.3) can call it.
    void splitNode(TreeNode node) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
