package com.checkmate.ml;

import java.util.List;

/** One node of a decision tree; a leaf holds the class distribution of its rows. */
public class TreeNode {

    private int featureIndex;
    private double threshold;
    private double value;
    private double impurity;
    private List<PositionFen> dataSubset;
    private List<TreeNode> children;

    public boolean isLeaf() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    // TODO: Figure C1 shows the return type as "Class"; the unit tests (2.1.4) and Figure S2 expect
    // the leaf TreeNode, so that is used here.
    public TreeNode traverse(PositionFen position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
