package com.checkmate.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.checkmate.model.Advantage;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test of the tree votes behind RandomForest::evaluate (design document, section 2.1.5). */
class RandomForestTest {

    private static final String KINGS = "k7/8/8/8/8/8/8/K7 w - - 0 1";

    @Test
    @DisplayName("Test 2.1.5.5 - RandomForest::votes counts every tree once and evaluate follows the top vote")
    void votesAddUpAndMatchTheAnswer() {
        // Queen on a few squares is WHITE (class 0), no queen is NEUTRAL (class 1).
        List<PositionFen> rows = new ArrayList<>();
        for (String squares : new String[] {"1Q6/8", "2Q5/8", "8/3Q4", "8/4Q3"}) {
            for (int i = 0; i < 3; i++) {
                rows.add(PositionFen.fromFen("k7/8/8/8/8/" + squares + "/K7 w - - 0 1", 0));
            }
        }
        for (int i = 0; i < 12; i++) {
            rows.add(PositionFen.fromFen(KINGS, 1));
        }
        // Every feature is tried at every node, so every tree finds the one clean split: the queen count.
        RandomForest forest = new RandomForest(20, PositionFen.FEATURES, 7);
        forest.fit(rows);

        PositionFen queen = PositionFen.fromFen("k7/8/8/8/3Q4/8/8/K7 w - - 0 1");
        PositionFen kings = PositionFen.fromFen(KINGS);

        int[] queenVotes = forest.votes(queen);
        int[] kingVotes = forest.votes(kings);
        assertEquals(3, queenVotes.length);
        assertEquals(forest.treeCount(), queenVotes[0] + queenVotes[1] + queenVotes[2]);
        assertEquals(forest.treeCount(), kingVotes[0] + kingVotes[1] + kingVotes[2]);
        // Every tree splits on the queen count, so every vote goes the same way.
        assertEquals(forest.treeCount(), queenVotes[0]);
        assertEquals(forest.treeCount(), kingVotes[1]);
        assertEquals(Advantage.WHITE, forest.evaluate(queen));
        assertEquals(Advantage.NEUTRAL, forest.evaluate(kings));

        assertThrows(IllegalArgumentException.class, () -> forest.votes(null));
        assertThrows(IllegalStateException.class, () -> new RandomForest(20, 0, 7).votes(queen));
    }
}
