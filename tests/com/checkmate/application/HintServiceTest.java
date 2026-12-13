package com.checkmate.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.data.HintUsageLog;
import com.checkmate.model.HintEvent;
import com.checkmate.model.Move;
import com.checkmate.model.PieceType;
import com.checkmate.model.Position;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test 2.2.5.1: the number of hints, no duplicates, and exactly one log event per request.
 * Test 2.2.5.2: a limit outside 1 to 3 and a log that cannot be written.
 */
class HintServiceTest {

    // The four promotions on the same squares, so only the promotion piece tells them apart.
    private static final Move Q = new Move("a7", "a8", PieceType.QUEEN);
    private static final Move R = new Move("a7", "a8", PieceType.ROOK);
    private static final Move B = new Move("a7", "a8", PieceType.BISHOP);
    private static final Move N = new Move("a7", "a8", PieceType.KNIGHT);

    private static final List<Move> L0 = List.of();
    private static final List<Move> L2 = List.of(Q, R);
    private static final List<Move> L3 = List.of(Q, R, B);
    private static final List<Move> L4 = List.of(Q, R, B, N);

    @Test
    @DisplayName("Test 2.2.5.1 - HintService::legalHints for (L0,3), (L2,3), (L3,3), (L4,3), (L4,1)")
    void hintCountsAndLogging() {
        Object[][] cases = {
                {L0, Fixtures.z(), 3, 0},
                {L2, Fixtures.h(), 3, 2},
                {L3, Fixtures.h(), 3, 3},
                {L4, Fixtures.h(), 3, 3},
                {L4, Fixtures.h(), 1, 1},
        };

        for (Object[] testCase : cases) {
            @SuppressWarnings("unchecked")
            List<Move> legal = (List<Move>) testCase[0];
            Position position = (Position) testCase[1];
            int limit = (Integer) testCase[2];
            int expectedSize = (Integer) testCase[3];

            // A fresh log and a fresh service for every case.
            HintUsageLog log = new HintUsageLog();
            HintService service = new HintService(new StubRules(legal), log, new Random(42));
            String positionBefore = position.fen();
            List<String> prefixBefore = List.copyOf(position.prefixFens());

            List<Move> hints = service.legalHints(Fixtures.G1, position, limit);

            assertEquals(expectedSize, hints.size());
            if (legal == L0) {
                assertEquals(List.of(), hints);
            } else if (legal == L2 || legal == L3) {
                // Fewer moves than the limit: all of them come back, nothing more.
                assertEquals(Set.copyOf(legal), Set.copyOf(hints));
            } else {
                // More moves than the limit: any subset of the right size will do, without repeats.
                Set<String> seen = new HashSet<>();
                for (Move hint : hints) {
                    assertTrue(legal.contains(hint), "hint " + hint + " is not one of the legal moves");
                    String key = hint.fromSquare() + hint.toSquare() + hint.promotion();
                    assertTrue(seen.add(key), "hint " + hint + " was returned twice");
                }
            }

            // Exactly one event for the request, even when there is nothing to show.
            List<HintEvent> events = log.events();
            assertEquals(1, events.size());
            assertEquals(Fixtures.G1, events.get(0).sessionId());
            assertEquals(position.positionId(), events.get(0).positionId());
            assertEquals(expectedSize, events.get(0).hintCount());

            // Asking for a hint does not change the position.
            assertEquals(positionBefore, position.fen());
            assertEquals(prefixBefore, position.prefixFens());
        }
    }

    @Test
    @DisplayName("Test 2.2.5.2 - HintService::legalHints refuses a limit outside 1 to 3 before using rules or log")
    void limitOutsideOneToThree() {
        StubRules rules = new StubRules(L3);
        HintUsageLog log = new HintUsageLog();
        HintService service = new HintService(rules, log, new Random(1));

        assertThrows(IllegalArgumentException.class, () -> service.legalHints(Fixtures.G1, Fixtures.h(), 0));
        assertThrows(IllegalArgumentException.class, () -> service.legalHints(Fixtures.G1, Fixtures.h(), 4));
        assertEquals(0, log.events().size());
        assertEquals(0, rules.calls);
    }

    @Test
    @DisplayName("Test 2.2.5.2 - HintService::legalHints still answers when the log cannot be written")
    void brokenLogDoesNotBlockHints() {
        HintUsageLog broken = new HintUsageLog() {
            @Override
            public void record(java.util.UUID sessionId, String positionId, int count) {
                throw new java.io.UncheckedIOException(new java.io.IOException("disk full"));
            }
        };
        HintService service = new HintService(new StubRules(L3), broken, new Random(3));

        assertEquals(3, service.legalHints(Fixtures.G1, Fixtures.h(), 3).size());
    }

    /** Hands back a fixed list of legal moves, whatever the position. */
    private static final class StubRules extends RulesAdapter {
        private final List<Move> legal;
        int calls;

        StubRules(List<Move> legal) {
            this.legal = legal;
        }

        @Override
        public List<Move> legalMoves(Position position) {
            calls++;
            return legal;
        }
    }
}
