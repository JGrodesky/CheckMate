package com.checkmate.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.checkmate.Fixtures;
import com.checkmate.model.Advantage;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests 2.2.3.1 and 2.2.3.2: starting a branch, going back to the original, playing alternatives.
 * Test 2.2.3.3: requests that must be refused without changing anything.
 */
class ReplayServiceTest {

    @Test
    @DisplayName("Test 2.2.3.1 - ReplayService::createBranch and returnToOriginal at plies 1 and 3")
    void branchStartsBeforeTheChosenMoveAndReturnRestoresTheOriginal() {
        // Each ply is its own run with a fresh repository, as the test case asks.
        for (int ply : new int[] {1, 3}) {
            Fixtures.RecordingRepository repository = new Fixtures.RecordingRepository();
            repository.games.put(Fixtures.G1, Fixtures.game1());
            CountingRules rules = new CountingRules();
            Fixtures.MapPredictor predictor = new Fixtures.MapPredictor();
            ReplayService replay = new ReplayService(Fixtures.service(predictor), rules, repository);

            GameSession g1 = repository.games.get(Fixtures.G1).copy();
            List<String> g1Before = Fixtures.describe(g1.moves());

            ReplayBranch branch = replay.createBranch(g1, ply);
            Position returned = replay.returnToOriginal(Fixtures.G1, ply);

            if (ply == 1) {
                assertEquals(Fixtures.P0_FEN, branch.base().fen());
                assertEquals(List.of(), branch.base().prefixFens());
                assertEquals(Fixtures.P0_FEN, branch.current().fen());
                assertEquals(List.of(), branch.current().prefixFens());
                assertEquals(Advantage.WHITE, branch.currentEval().label());
                assertEquals(Fixtures.P1_FEN, returned.fen());
                assertEquals(List.of(Fixtures.P0_FEN), returned.prefixFens());
            } else {
                assertEquals(Fixtures.P2_FEN, branch.base().fen());
                assertEquals(List.of(Fixtures.P0_FEN, Fixtures.P1_FEN), branch.base().prefixFens());
                assertEquals(Fixtures.P2_FEN, branch.current().fen());
                assertEquals(List.of(Fixtures.P0_FEN, Fixtures.P1_FEN), branch.current().prefixFens());
                assertEquals(Advantage.BLACK, branch.currentEval().label());
                assertEquals(Fixtures.P3_FEN, returned.fen());
                assertEquals(List.of(Fixtures.P0_FEN, Fixtures.P1_FEN, Fixtures.P2_FEN), returned.prefixFens());
            }
            assertEquals("toy-v1", branch.currentEval().modelVersion());

            assertEquals(0, rules.calls, "no rules call is needed to start or return");
            assertEquals(0, predictor.calls.size(), "no new prediction is made for an existing position");
            assertEquals(g1Before, Fixtures.describe(repository.games.get(Fixtures.G1).moves()));
            assertEquals(g1Before, Fixtures.describe(g1.moves()));
        }
    }

    @Test
    @DisplayName("Test 2.2.3.2 - ReplayService::playAlternative follows B1 to A1, A2 and A3")
    void alternativeLineIsBuiltAndSavedStepByStep() {
        Fixtures.RecordingRepository repository = new Fixtures.RecordingRepository();
        GameSession g1 = Fixtures.game1();
        repository.games.put(Fixtures.G1, g1.copy());
        List<String> g1Before = Fixtures.describe(g1.moves());

        Fixtures.MapPredictor predictor = new Fixtures.MapPredictor()
                .put(Fixtures.A1_FEN, Fixtures.unavailable())
                .put(Fixtures.A2_FEN, Fixtures.black())
                .put(Fixtures.A3_FEN, Fixtures.white());
        ReplayService replay = new ReplayService(Fixtures.service(predictor),
                new RulesFollowingBranch(), repository);

        ReplayBranch branch = replay.createBranch(g1, 1);
        replay.playAlternative(branch.branchId(), Fixtures.D2D4);
        replay.playAlternative(branch.branchId(), Fixtures.D7D5);
        replay.playAlternative(branch.branchId(), Fixtures.C1F4);

        // What each record should look like, written out from the document.
        String p0 = Fixtures.P0_FEN;
        String a1 = Fixtures.A1_FEN;
        String a2 = Fixtures.A2_FEN;
        String a3 = Fixtures.A3_FEN;
        List<String> expected = List.of(
                "1 d2d4 | " + p0 + " [] -> " + a1 + " [" + p0 + "] | OK/WHITE/toy-v1"
                        + " -> UNAVAILABLE/null/toy-v1 | flag=false",
                "2 d7d5 | " + a1 + " [" + p0 + "] -> " + a2 + " [" + p0 + ", " + a1 + "] | UNAVAILABLE/null/toy-v1"
                        + " -> OK/BLACK/toy-v1 | flag=false",
                "3 c1f4 | " + a2 + " [" + p0 + ", " + a1 + "] -> " + a3 + " [" + p0 + ", " + a1 + ", " + a2
                        + "] | OK/BLACK/toy-v1 -> OK/WHITE/toy-v1 | flag=true");
        assertEquals(expected, Fixtures.describe(branch.moves()));

        // The predictor was asked about the new positions only, in order.
        assertEquals(List.of(a1, a2, a3), predictor.calls);

        // Final state of the branch.
        assertEquals(a3, branch.current().fen());
        assertEquals(List.of(p0, a1, a2), branch.current().prefixFens());
        assertEquals(Advantage.WHITE, branch.currentEval().label());

        // Each move was saved: three snapshots holding 1, 2 and 3 records.
        assertEquals(3, repository.savedBranches.size());
        for (int i = 0; i < 3; i++) {
            assertEquals(expected.subList(0, i + 1),
                    Fixtures.describe(repository.savedBranches.get(i).moves()));
        }

        // The original game was not touched, in the repository or in memory.
        assertEquals(g1Before, Fixtures.describe(repository.games.get(Fixtures.G1).moves()));
        assertEquals(g1Before, Fixtures.describe(g1.moves()));
        assertEquals(Fixtures.P0_FEN, g1.moves().get(0).before().fen());
        assertEquals(List.of(), g1.moves().get(0).before().prefixFens());
    }

    @Test
    @DisplayName("Test 2.2.3.3 - ReplayService refuses bad requests and changes nothing")
    void badRequestsChangeNothing() {
        Fixtures.RecordingRepository repository = new Fixtures.RecordingRepository();
        GameSession g1 = Fixtures.game1();
        repository.games.put(Fixtures.G1, g1.copy());
        ReplayService replay = new ReplayService(Fixtures.service(new Fixtures.MapPredictor()),
                new RulesFollowingBranch(), repository);

        assertThrows(IllegalArgumentException.class, () -> replay.createBranch(g1, 0));
        assertThrows(IllegalArgumentException.class, () -> replay.createBranch(g1, 4));
        assertThrows(IllegalArgumentException.class, () -> replay.returnToOriginal(Fixtures.G1, 4));

        ReplayBranch branch = replay.createBranch(g1, 1);
        Move illegal = new Move("e2", "e5");
        assertThrows(IllegalArgumentException.class, () -> replay.playAlternative(branch.branchId(), illegal));
        assertEquals(0, branch.moves().size());
        assertEquals(0, repository.savedBranches.size(), "nothing is saved for an illegal move");
        assertSame(branch, replay.branch(branch.branchId()));
    }

    /** Fails the test if the rules are used at all, to show that starting a branch needs none. */
    private static final class CountingRules extends RulesAdapter {
        int calls;

        @Override
        public List<Move> legalMoves(Position position) {
            calls++;
            throw new AssertionError("the rules should not be used here");
        }

        @Override
        public Position apply(Position position, Move move) {
            calls++;
            throw new AssertionError("the rules should not be used here");
        }
    }

    /** Knows only B1's moves: d2d4 goes to A1, d7d5 to A2 and c1f4 to A3. */
    private static final class RulesFollowingBranch extends RulesAdapter {
        private final Map<String, Position> byMove = new HashMap<>();

        RulesFollowingBranch() {
            byMove.put("d2d4", Fixtures.a1());
            byMove.put("d7d5", Fixtures.a2());
            byMove.put("c1f4", Fixtures.a3());
        }

        @Override
        public Position apply(Position position, Move move) {
            Position target = byMove.get(move.coordinates());
            if (target == null) {
                throw new IllegalArgumentException("That move is not legal in this position.");
            }
            return target;
        }
    }
}
