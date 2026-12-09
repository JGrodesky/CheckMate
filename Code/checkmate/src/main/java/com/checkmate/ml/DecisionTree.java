package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/** A single decision tree grown on one bootstrap sample. */
public class DecisionTree {

    private TreeNode root;
    private String splitCriterion = "gini";
    // TODO: Figure C1 lists a second String attribute that is illegible at its current resolution.
    private final int maxFeatures; // features tried at each node
    private final Random rng;

    DecisionTree(int maxFeatures, Random rng) {
        this.maxFeatures = maxFeatures;
        this.rng = rng;
    }

    /** A hand-built tree. */
    DecisionTree(TreeNode root) {
        this(0, null);
        this.root = root;
    }

    /** Grows the whole tree on the given rows. */
    void grow(List<PositionFen> rows) {
        root = new TreeNode(rows);
        splitNode(root);
    }

    // TODO: Figure C1 shows the return type as "Class"; Advantage used for now.
    public Advantage evaluate(PositionFen position) {
        if (position == null) {
            throw new IllegalArgumentException("position is null");
        }
        if (root == null) {
            throw new IllegalStateException("tree has not been grown");
        }
        return Advantage.values()[(int) root.traverse(position).getValue()];
    }

    /**
     * Splits the node on the best Gini split among maxFeatures randomly chosen features, then
     * splits both children. If none of those features can split the rows (every row has the same
     * value for each of them), further features are tried in random order until one can, as
     * scikit-learn does. There is no depth or size limit: the node stays a leaf only if it is pure
     * or no feature at all has two different values to split between.
     *
     * A label feature (a square, the side to move, a castling right, the en passant square) is split
     * by asking "does it equal this label?", trying each label that occurs in the node. A number
     * feature (a move counter or a piece count) is split by a threshold halfway between two
     * neighbouring values. The first strictly
     * lowest weighted Gini wins; labels are tried in alphabetical order.
     * Figure C1 draws this as private; it is package-private so the unit tests (2.1.3) can call it.
     */
    void splitNode(TreeNode node) {
        List<PositionFen> rows = node.getRows();
        if (node.getImpurity() == 0) {
            return;
        }
        int[] total = new int[TreeNode.CLASSES];
        for (PositionFen p : rows) {
            total[p.getLabel()]++;
        }

        Best best = new Best();
        int[] order = new int[PositionFen.FEATURES];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        boolean sample = maxFeatures < order.length; // otherwise every feature is tried, in index order
        for (int i = 0; i < order.length; i++) {
            if (i >= maxFeatures && best.feature >= 0) {
                break; // maxFeatures features have been tried and one of them could split the rows
            }
            if (sample) { // draw the next feature at random: a partial Fisher-Yates shuffle
                int j = i + rng.nextInt(order.length - i);
                int tmp = order[i];
                order[i] = order[j];
                order[j] = tmp;
            }
            considerFeature(order[i], rows, total, best);
        }
        if (best.feature < 0) {
            return;
        }
        int bestFeature = best.feature;
        double bestThreshold = best.threshold;
        String bestCategory = best.category;

        List<PositionFen> leftRows = new ArrayList<>();
        List<PositionFen> rightRows = new ArrayList<>();
        for (PositionFen p : rows) {
            boolean goesLeft = bestCategory == null
                    ? p.number(bestFeature) <= bestThreshold
                    : p.category(bestFeature).equals(bestCategory);
            (goesLeft ? leftRows : rightRows).add(p);
        }
        TreeNode leftChild = new TreeNode(leftRows);
        TreeNode rightChild = new TreeNode(rightRows);
        node.setSplit(bestFeature, bestThreshold, bestCategory, leftChild, rightChild);
        splitNode(leftChild);
        splitNode(rightChild);
    }

    /** The best split found so far at a node. */
    private static final class Best {
        int feature = -1;
        double threshold;
        String category;
        double gini = Double.MAX_VALUE;
    }

    /** Tries every split of one feature and keeps it in {@code best} if it beats the one there. */
    private static void considerFeature(int f, List<PositionFen> rows, int[] total, Best best) {
        int n = rows.size();
        int[] left = new int[TreeNode.CLASSES];
        int[] right = new int[TreeNode.CLASSES];
        if (PositionFen.isNumeric(f)) {
            List<PositionFen> sorted = new ArrayList<>(rows);
            sorted.sort(Comparator.comparingInt(p -> p.number(f)));
            for (int i = 0; i < n - 1; i++) {
                left[sorted.get(i).getLabel()]++;
                int a = sorted.get(i).number(f);
                int b = sorted.get(i + 1).number(f);
                if (a == b) {
                    continue;
                }
                int nLeft = i + 1;
                int nRight = n - nLeft;
                for (int c = 0; c < TreeNode.CLASSES; c++) {
                    right[c] = total[c] - left[c];
                }
                double gini = (nLeft * gini(left, nLeft) + nRight * gini(right, nRight)) / n;
                if (gini < best.gini) {
                    best.gini = gini;
                    best.feature = f;
                    best.threshold = (a + b) / 2.0;
                    best.category = null;
                }
            }
        } else {
            Map<String, int[]> counts = new TreeMap<>();
            for (PositionFen p : rows) {
                counts.computeIfAbsent(p.category(f), k -> new int[TreeNode.CLASSES])[p.getLabel()]++;
            }
            if (counts.size() < 2) {
                return;
            }
            for (Map.Entry<String, int[]> entry : counts.entrySet()) {
                int[] with = entry.getValue();
                int nLeft = with[0] + with[1] + with[2];
                int nRight = n - nLeft;
                for (int c = 0; c < TreeNode.CLASSES; c++) {
                    right[c] = total[c] - with[c];
                }
                double gini = (nLeft * gini(with, nLeft) + nRight * gini(right, nRight)) / n;
                if (gini < best.gini) {
                    best.gini = gini;
                    best.feature = f;
                    best.category = entry.getKey();
                }
            }
        }
    }

    private static double gini(int[] counts, int n) {
        double g = 1;
        for (int c : counts) {
            double p = (double) c / n;
            g -= p * p;
        }
        return g;
    }

    public TreeNode getRoot() {
        return root;
    }

    public int nodeCount() {
        return count(root);
    }

    private static int count(TreeNode node) {
        return node == null ? 0 : node.isLeaf() ? 1 : 1 + count(node.getLeft()) + count(node.getRight());
    }
}
