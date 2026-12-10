package com.checkmate.ml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests of the piece counts in PositionFen::fromFen (design document, section 2.1.7). */
class PositionFenTest {

    private static final String START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    /** The twelve counts of a position in the order P N B R Q K p n b r q k. */
    private static int[] counts(String fen) {
        PositionFen position = PositionFen.fromFen(fen);
        int[] counts = new int[12];
        for (int i = 0; i < 12; i++) {
            counts[i] = position.number(PositionFen.PIECE_COUNT + i);
        }
        return counts;
    }

    @Test
    @DisplayName("Test 2.1.7.5 - PositionFen::fromFen counts each kind of piece on the starting position")
    void startingPositionCounts() {
        assertEquals(84, PositionFen.FEATURES);
        assertEquals(72, PositionFen.PIECE_COUNT);
        assertArrayEqualsCounts(new int[] {8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1}, counts(START));
        // the two move counters are still where they were
        PositionFen start = PositionFen.fromFen(START);
        assertEquals(0, start.number(PositionFen.HALF_MOVE));
        assertEquals(1, start.number(PositionFen.FULL_MOVE));
        for (int feature = 0; feature < PositionFen.HALF_MOVE; feature++) {
            assertFalse(PositionFen.isNumeric(feature), "feature " + feature);
        }
        for (int feature = PositionFen.HALF_MOVE; feature < PositionFen.FEATURES; feature++) {
            assertTrue(PositionFen.isNumeric(feature), "feature " + feature);
        }
    }

    @Test
    @DisplayName("Test 2.1.7.6 - PositionFen::fromFen counts follow the pieces on the board, wherever they stand")
    void countsFollowTheBoard() {
        // The starting position without the White queen: only the White queen count changes.
        String noQueen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNB1KBNR w KQkq - 0 1";
        assertArrayEqualsCounts(new int[] {8, 2, 2, 2, 0, 1, 8, 2, 2, 2, 1, 1}, counts(noQueen));
        // Two kings, a White pawn and a Black queen, all on other squares.
        assertArrayEqualsCounts(new int[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1},
                counts("7k/P7/8/8/3q4/8/8/7K w - - 0 1"));
        // The same pieces on other squares, with another side to move, give the same counts.
        assertArrayEqualsCounts(new int[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1},
                counts("k7/8/8/4q3/8/8/6P1/K7 b - - 12 40"));
        // Only the two kings.
        assertArrayEqualsCounts(new int[] {0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1}, counts("k7/8/8/8/8/8/8/K7 w - - 0 1"));
        // Each piece letter has its own count feature, in the order P N B R Q K p n b r q k.
        String letters = "PNBRQKpnbrqk";
        for (int i = 0; i < letters.length(); i++) {
            assertEquals(PositionFen.PIECE_COUNT + i, PositionFen.countFeature(letters.charAt(i)));
        }
        assertEquals(-1, PositionFen.countFeature('x'));
        assertEquals(-1, PositionFen.countFeature('-'));
    }

    private static void assertArrayEqualsCounts(int[] expected, int[] actual) {
        org.junit.jupiter.api.Assertions.assertArrayEquals(expected, actual);
    }
}
