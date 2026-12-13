package com.checkmate.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test of Dataset::balancedBootstrap (design document, section 2.1.1). */
class DatasetTest {

    private static List<PositionFen> rows(int white, int neutral, int black) {
        List<PositionFen> rows = new ArrayList<>();
        int counter = 0;
        int[] howMany = {white, neutral, black};
        for (int label = 0; label < 3; label++) {
            for (int i = 0; i < howMany[label]; i++) {
                // the full-move number makes every row different
                rows.add(PositionFen.fromFen("k7/8/8/8/8/8/8/K7 w - - 0 " + (++counter), label));
            }
        }
        return rows;
    }

    private static int[] labelCounts(List<PositionFen> sample) {
        int[] counts = new int[3];
        for (PositionFen p : sample) {
            counts[p.getLabel()]++;
        }
        return counts;
    }

    @Test
    @DisplayName("Test 2.1.1.5 - Dataset::balancedBootstrap draws as many rows of each label as of every other")
    void balancedBootstrapDrawsEqualShares() {
        List<PositionFen> source = rows(10, 80, 10);
        Dataset.init(source, 7);
        Set<PositionFen> original = new HashSet<>(source);

        List<PositionFen> sample = Dataset.balancedBootstrap();
        // 100 rows, 3 labels: 33 of each. Every drawn row is one of the original rows.
        assertEquals(99, sample.size());
        assertEquals(33, labelCounts(sample)[0]);
        assertEquals(33, labelCounts(sample)[1]);
        assertEquals(33, labelCounts(sample)[2]);
        assertTrue(original.containsAll(sample));
        // The ten WHITE rows have to be drawn again: with replacement.
        assertTrue(new HashSet<>(sample).size() < sample.size());

        // With only two labels present, each gets half.
        Dataset.init(rows(0, 60, 40), 7);
        int[] two = labelCounts(Dataset.balancedBootstrap());
        assertEquals(0, two[0]);
        assertEquals(50, two[1]);
        assertEquals(50, two[2]);

        // An ordinary bootstrap of the same rows keeps the proportions instead.
        Dataset.init(rows(10, 80, 10), 7);
        assertEquals(100, Dataset.bootstrap().size());

        Dataset.init(List.of(), 7);
        assertThrows(IllegalArgumentException.class, Dataset::balancedBootstrap);
    }
}
