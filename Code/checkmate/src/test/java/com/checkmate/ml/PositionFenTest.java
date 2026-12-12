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
        assertEquals(85, PositionFen.FEATURES);
        assertEquals(84, PositionFen.MATERIAL);
        assertEquals(72, PositionFen.PIECE_COUNT);
        assertArrayEqualsCounts(new int[] {8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1}, counts(START));
        // the two move counters are still where they were
        PositionFen start = PositionFen.fromFen(START);
        assertEquals(0, start.number(PositionFen.HALF_MOVE));
        assertEquals(1, start.number(PositionFen.FULL_MOVE));
        assertEquals(0, start.number(PositionFen.MATERIAL)); // equal material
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

    @Test
    @DisplayName("Test 2.1.7.7 - PositionFen::fromFen material balance is White minus Black, kings left out")
    void materialBalance() {
        // pawn 1, knight 3, bishop 3, rook 5, queen 9; positive when White is ahead
        assertEquals(0, PositionFen.fromFen(START).number(PositionFen.MATERIAL));
        // the starting position without the White queen: Black is a queen ahead
        assertEquals(-9, PositionFen.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNB1KBNR w KQkq - 0 1")
                .number(PositionFen.MATERIAL));
        // two bare kings; a White rook; then a White rook and pawn against a Black knight, bishop and pawn
        assertEquals(0, PositionFen.fromFen("k7/8/8/8/8/8/8/K7 w - - 0 1").number(PositionFen.MATERIAL));
        assertEquals(5, PositionFen.fromFen("k7/8/8/8/8/2R5/8/K7 w - - 0 1").number(PositionFen.MATERIAL));
        assertEquals(5 + 1 - 3 - 3 - 1,
                PositionFen.fromFen("kbn5/p7/8/8/8/2R5/P7/K7 b - - 3 20").number(PositionFen.MATERIAL));
        // the same material on other squares, or with the other side to move, gives the same number
        assertEquals(-1, PositionFen.fromFen("kbn5/p7/8/8/8/2R5/P7/K7 w - - 0 1").number(PositionFen.MATERIAL));
        assertEquals(-1, PositionFen.fromFen("k7/8/p1n5/8/6b1/8/P1R5/K7 b - - 0 1").number(PositionFen.MATERIAL));
    }

    private static void assertArrayEqualsCounts(int[] expected, int[] actual) {
        org.junit.jupiter.api.Assertions.assertArrayEquals(expected, actual);
    }
}
