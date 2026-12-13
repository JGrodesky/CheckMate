package com.checkmate.ml;

import java.util.ArrayList;
import java.util.List;

/** One node of a decision tree; a leaf holds the class distribution of its rows. */
public class TreeNode {

    static final int CLASSES = 3;

    private int featureIndex;
    private double threshold; // for the number features (70 to 84): values <= threshold go left
    private String category; // for the other features: a position whose label equals this goes left
    private double value; // majority class index (lowest index on a tie)
    private double impurity; // Gini
    private double[] distribution; // fraction of rows in each class
    private int sampleCount;
    private List<PositionFen> dataSubset; // rows reaching this node; dropped once it splits
    private List<TreeNode> children = new ArrayList<>(); // [left, right], empty for a leaf

    /** A node holding the given rows. It is a leaf until DecisionTree.splitNode splits it. */
    TreeNode(List<PositionFen> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("A node needs at least one row");
        }
        dataSubset = rows;
        sampleCount = rows.size();
        double[] d = new double[CLASSES];
        for (PositionFen p : rows) {
            d[p.getLabel()]++;
        }
        impurity = 1;
        for (int c = 0; c < CLASSES; c++) {
            d[c] /= sampleCount;
            impurity -= d[c] * d[c];
        }
        setDistribution(d);
    }

    private TreeNode() {
    }

    /** A hand-built leaf with a fixed class distribution. */
    static TreeNode leaf(double... distribution) {
        TreeNode node = new TreeNode();
        node.setDistribution(distribution);
        return node;
    }

    /** A hand-built internal node on a number feature (70 to 84): values <= threshold go left. */
    static TreeNode split(int featureIndex, double threshold, TreeNode left, TreeNode right) {
        if (!PositionFen.isNumeric(featureIndex) || featureIndex >= PositionFen.FEATURES) {
            throw new IllegalArgumentException("feature " + featureIndex + " is not a number feature");
        }
        TreeNode node = new TreeNode();
        node.setSplit(featureIndex, threshold, null, left, right);
        return node;
    }

    /** A hand-built internal node on a label feature (0 to 69): a position with this label goes left. */
    static TreeNode split(int featureIndex, String category, TreeNode left, TreeNode right) {
        if (featureIndex < 0 || PositionFen.isNumeric(featureIndex) || category == null) {
            throw new IllegalArgumentException("feature " + featureIndex + " is not a label feature");
        }
        TreeNode node = new TreeNode();
        node.setSplit(featureIndex, 0, category, left, right);
        return node;
    }

    void setSplit(int featureIndex, double threshold, String category, TreeNode left, TreeNode right) {
        this.featureIndex = featureIndex;
        this.threshold = threshold;
        this.category = category;
        this.children = List.of(left, right);
        this.dataSubset = null;
    }

    private void setDistribution(double[] d) {
        distribution = d;
        int best = 0;
        for (int c = 1; c < d.length; c++) {
            if (d[c] > d[best]) {
                best = c;
            }
        }
        value = best;
    }

    public boolean isLeaf() {
        return children.isEmpty();
    }

    /** Follows the split rules down to the leaf this position falls in. */
    public TreeNode traverse(PositionFen position) {
        if (position == null) {
            throw new IllegalArgumentException("position is null");
        }
        TreeNode node = this;
        while (!node.isLeaf()) {
            boolean goesLeft = node.isNumeric()
                    ? position.number(node.featureIndex) <= node.threshold
                    : position.category(node.featureIndex).equals(node.category);
            node = node.children.get(goesLeft ? 0 : 1);
        }
        return node;
    }

    /** True if this node splits on a number (compares with a threshold), false if on a label. */
    public boolean isNumeric() {
        return PositionFen.isNumeric(featureIndex);
    }

    public int getFeatureIndex() {
        return featureIndex;
    }

    public double getThreshold() {
        return threshold;
    }

    /** The label a position must have to go left; null for a number split. */
    public String getCategory() {
        return category;
    }

    public double getValue() {
        return value;
    }

    public double getImpurity() {
        return impurity;
    }

    public double[] getDistribution() {
        return distribution;
    }

    public int getSampleCount() {
        return sampleCount;
    }

    public List<PositionFen> getRows() {
        return dataSubset;
    }

    public TreeNode getLeft() {
        return children.get(0);
    }

    public TreeNode getRight() {
        return children.get(1);
    }
}
