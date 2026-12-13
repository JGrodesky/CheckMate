package com.checkmate.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit test of the sentence the screens show for a prediction (design document, section 2.2.1). */
class AdvantageTest {

    @Test
    @DisplayName("Test 2.2.1.2 - Advantage::aheadText says who is ahead, and that neither side is when NEUTRAL")
    void aheadTextForEachLabel() {
        assertEquals("White is ahead", Advantage.WHITE.aheadText());
        assertEquals("Black is ahead", Advantage.BLACK.aheadText());
        assertEquals("Neither side is ahead", Advantage.NEUTRAL.aheadText());
        // NEUTRAL is not a side: the text must never say that "Neutral" is ahead.
        for (Advantage label : Advantage.values()) {
            assertFalse(label.aheadText().contains("Neutral"), label.toString());
        }
        // The short names used elsewhere (game-changing note, timeline) are unchanged.
        assertEquals("White", Advantage.WHITE.displayName());
        assertEquals("Neutral", Advantage.NEUTRAL.displayName());
        assertEquals("Black", Advantage.BLACK.displayName());
    }
}
