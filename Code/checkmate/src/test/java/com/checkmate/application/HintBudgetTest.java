package com.checkmate.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Test 2.2.6.1: each player gets three hint requests per game, counted separately. */
class HintBudgetTest {

    @Test
    @DisplayName("Test 2.2.6.1 - HintBudget::trySpend stops White at three and leaves Black and G2 alone")
    void threeRequestsPerPlayerPerGame() {
        HintBudget budget = new HintBudget();

        assertEquals(3, budget.remaining(Fixtures.G1, true));
        assertEquals(3, budget.remaining(Fixtures.G1, false));

        // White spends four times: the first three count, the fourth is refused and counts for nothing.
        boolean[] spent = new boolean[4];
        int[] left = new int[4];
        for (int i = 0; i < 4; i++) {
            spent[i] = budget.trySpend(Fixtures.G1, true);
            left[i] = budget.remaining(Fixtures.G1, true);
        }
        assertTrue(spent[0] && spent[1] && spent[2]);
        assertFalse(spent[3]);
        assertEquals(2, left[0]);
        assertEquals(1, left[1]);
        assertEquals(0, left[2]);
        assertEquals(0, left[3]);

        // Black has its own three, and a different game has its own count.
        assertTrue(budget.trySpend(Fixtures.G1, false));
        assertEquals(2, budget.remaining(Fixtures.G1, false));
        assertEquals(3, budget.remaining(Fixtures.G2, true));
        assertEquals(3, budget.remaining(Fixtures.G2, false));
    }

    @Test
    @DisplayName("Test 2.2.6.1 - HintBudget::reset gives both sides a full count again")
    void resetStartsOver() {
        HintBudget budget = new HintBudget();
        for (int i = 0; i < 3; i++) {
            budget.trySpend(Fixtures.G1, true);
            budget.trySpend(Fixtures.G1, false);
        }
        assertEquals(0, budget.remaining(Fixtures.G1, true));
        assertEquals(0, budget.remaining(Fixtures.G1, false));

        budget.reset(Fixtures.G1);

        assertEquals(3, budget.remaining(Fixtures.G1, true));
        assertEquals(3, budget.remaining(Fixtures.G1, false));
    }

    @Test
    @DisplayName("Test 2.2.6.1 - HintBudget::whiteToMove reads the side from the FEN")
    void sideToMoveComesFromTheFen() {
        assertTrue(HintBudget.whiteToMove(Fixtures.p0()));
        assertFalse(HintBudget.whiteToMove(Fixtures.p1()));
        assertFalse(HintBudget.whiteToMove(Fixtures.a1()));
        assertFalse(HintBudget.whiteToMove(Fixtures.z()));
    }
}
