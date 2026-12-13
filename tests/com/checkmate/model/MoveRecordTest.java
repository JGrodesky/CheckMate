package com.checkmate.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Test 2.2.1.1: only a direct White/Black reversal counts as game-changing. */
class MoveRecordTest {

    @Test
    @DisplayName("Test 2.2.1.1 - MoveRecord::create flags only direct reversals")
    void onlyDirectReversalsAreFlagged() {
        // The seven prior/new pairs from the test case, in the order they are listed there.
        List<EvaluationResult> priors = List.of(
                Fixtures.white(), Fixtures.black(), Fixtures.white(), Fixtures.white(),
                Fixtures.neutral(), Fixtures.white(), Fixtures.unavailable());
        List<EvaluationResult> nexts = List.of(
                Fixtures.black(), Fixtures.white(), Fixtures.white(), Fixtures.neutral(),
                Fixtures.black(), Fixtures.unavailable(), Fixtures.black());

        MoveRecord[] records = new MoveRecord[7];
        for (int i = 0; i < records.length; i++) {
            records[i] = MoveRecord.create(1, Fixtures.E2E4, Fixtures.p0(), Fixtures.p1(),
                    priors.get(i), nexts.get(i));
        }

        // Expected values are written out by hand: true, true, then five false.
        assertTrue(records[0].gameChanging(), "WHITE to BLACK");
        assertTrue(records[1].gameChanging(), "BLACK to WHITE");
        assertFalse(records[2].gameChanging(), "WHITE to WHITE");
        assertFalse(records[3].gameChanging(), "WHITE to NEUTRAL");
        assertFalse(records[4].gameChanging(), "NEUTRAL to BLACK");
        assertFalse(records[5].gameChanging(), "WHITE to UNAVAILABLE");
        assertFalse(records[6].gameChanging(), "UNAVAILABLE to BLACK");
    }
}
