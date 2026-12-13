package com.checkmate.ml;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.model.Advantage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests of DecisionTree::splitNode (design document, section 2.1.3). */
class DecisionTreeTest {

    private static String board(String side) {
        return "k7/8/8/8/8/8/8/K7 " + side + " - - 0 1";
    }

    @Test
    @DisplayName("Test 2.1.3.8 - DecisionTree::splitNode tries more features when the sampled ones cannot split the node")
    void moreFeaturesAreTriedWhenTheSampleCannotSplit() {
        // Ten rows that differ only in the side to move (feature 64). With one feature looked at per
        // node, 83 of 84 draws land on a feature that has the same value in every row.
        List<PositionFen> rows = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            rows.add(PositionFen.fromFen(board("w"), 0));
            rows.add(PositionFen.fromFen(board("b"), 2));
        }
        for (long seed = 0; seed < 50; seed++) {
            DecisionTree tree = new DecisionTree(1, new Random(seed));
            tree.grow(rows);
            TreeNode root = tree.getRoot();
            assertFalse(root.isLeaf(), "seed " + seed);
            assertEquals(64, root.getFeatureIndex(), "seed " + seed);
            assertTrue(root.getLeft().isLeaf() && root.getRight().isLeaf(), "seed " + seed);
            assertEquals(3, tree.nodeCount(), "seed " + seed);
        }
    }

    @Test
    @DisplayName("Test 2.1.3.9 - DecisionTree::splitNode splits on a piece count when no single square separates the classes")
    void pieceCountSeparatesWhatNoSquareCan() {
        // White has a queen in six rows (class 0) and none in six others (class 1, kings only). The queen stands
        // on a different square every time, so no square label splits the classes cleanly, but the
        // number of White queens (feature 76) does.
        String[] queenSquares = {"1Q6/8", "2Q5/8", "8/3Q4", "8/4Q3", "8/5Q2", "8/6Q1"};
        List<PositionFen> rows = new ArrayList<>();
        for (String squares : queenSquares) {
            rows.add(PositionFen.fromFen("k7/8/8/8/8/" + squares + "/K7 w - - 0 1", 0));
        }
        for (int i = 0; i < 6; i++) {
            rows.add(PositionFen.fromFen(board("w"), 1)); // the same two kings and nothing else
        }
        DecisionTree tree = new DecisionTree(PositionFen.FEATURES, new Random(1));
        tree.grow(rows);
        TreeNode root = tree.getRoot();

        assertEquals(PositionFen.countFeature('Q'), root.getFeatureIndex());
        assertTrue(root.isNumeric());
        assertTrue(root.getThreshold() > 0 && root.getThreshold() < 1);
        assertTrue(root.getLeft().isLeaf() && root.getRight().isLeaf());
        assertEquals(3, tree.nodeCount());

        // A queen on a square the tree has never seen is still a position with one White queen.
        assertEquals(Advantage.WHITE, tree.evaluate(PositionFen.fromFen("k7/8/8/8/3Q4/8/8/K7 w - - 0 1")));
        assertEquals(Advantage.NEUTRAL, tree.evaluate(PositionFen.fromFen("k7/8/8/8/3P4/8/8/K7 w - - 0 1")));
    }

    @Test
    @DisplayName("Test 2.1.3.10 - DecisionTree::splitNode splits on the material balance when no single count or square separates the classes")
    void materialBalanceSeparatesWhatNoCountCan() {
        // WHITE: an extra White knight, bishop, rook or queen, each on two squares. BLACK: the same for
        // Black. NEUTRAL: only the two kings. No single piece count or square covers every WHITE row,
        // but the material balance is at least +3 for all of them and at most -3 for all BLACK rows.
        List<PositionFen> rows = new ArrayList<>();
        String[] extra = {"N", "B", "R", "Q"};
        String[] squares = {"1%s6", "2%s5"};
        for (String piece : extra) {
            for (String square : squares) {
                rows.add(PositionFen.fromFen(
                        "k7/8/8/8/8/" + String.format(square, piece) + "/8/K7 w - - 0 1", 0));
                rows.add(PositionFen.fromFen(
                        "k7/8/8/8/8/" + String.format(square, piece.toLowerCase()) + "/8/K7 w - - 0 1", 2));
            }
        }
        for (int i = 0; i < 8; i++) {
            rows.add(PositionFen.fromFen(board("w"), 1));
        }
        DecisionTree tree = new DecisionTree(PositionFen.FEATURES, new Random(1));
        tree.grow(rows);
        TreeNode root = tree.getRoot();

        assertEquals(PositionFen.MATERIAL, root.getFeatureIndex());
        assertTrue(root.isNumeric());
        assertEquals(5, tree.nodeCount()); // two splits for three classes, all on the balance

        // Pieces on squares the tree has never seen, and a balance of 0 made of other pieces.
        assertEquals(Advantage.WHITE, tree.evaluate(PositionFen.fromFen("k7/8/8/8/8/8/3R4/K7 w - - 0 1")));
        assertEquals(Advantage.BLACK, tree.evaluate(PositionFen.fromFen("k7/8/8/8/8/8/3q4/K7 w - - 0 1")));
        assertEquals(Advantage.NEUTRAL, tree.evaluate(PositionFen.fromFen("k7/3r4/8/8/8/8/3R4/K7 w - - 0 1")));
    }

    @Test
    @DisplayName("Test 2.1.3.8 - DecisionTree::splitNode leaves identical rows as one mixed leaf however few features are sampled")
    void identicalRowsStayOneLeaf() {
        List<PositionFen> rows = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            rows.add(PositionFen.fromFen(board("w"), 0));
            rows.add(PositionFen.fromFen(board("w"), 1));
        }
        DecisionTree tree = new DecisionTree(1, new Random(1));
        tree.grow(rows);
        TreeNode root = tree.getRoot();
        assertTrue(root.isLeaf());
        assertEquals(8, root.getSampleCount());
        assertArrayEquals(new double[] {0.5, 0.5, 0}, root.getDistribution(), 1e-9);
    }
}
