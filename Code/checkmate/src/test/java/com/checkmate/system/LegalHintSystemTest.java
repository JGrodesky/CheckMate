package com.checkmate.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.TestPositionModel;
import com.checkmate.application.Board;
import com.checkmate.application.HintService;
import com.checkmate.application.HistoryService;
import com.checkmate.application.PredictionService;
import com.checkmate.application.RecommenderService;
import com.checkmate.application.ReplayService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.data.HintUsageLog;
import com.checkmate.data.MatchRepository;
import com.checkmate.model.Advantage;
import com.checkmate.model.GameSession;
import com.checkmate.model.HintEvent;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.ui.GuidanceController;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test 3.5.1: ask for hints at P0 and then at A1 on a branch. The hints must be legal for the
 * position that is really on the board, must not change the game and must not call the classifier.
 *
 * Test 3.5.2: every player may ask three times per game, and the count starts over with a new game.
 */
class LegalHintSystemTest {

    @TempDir
    Path root;

    @Test
    @DisplayName("Test 3.5.1 - three legal hints at P0 and at A1, no change, no prediction")
    void hintsAreLegalForTheActivePosition() {
        RulesAdapter rules = new RulesAdapter();
        AtomicInteger predictions = new AtomicInteger();
        PredictionService predictor = Fixtures.service(fen -> {
            predictions.incrementAndGet();
            return TestPositionModel.evaluate(fen);
        });
        MatchRepository repository = new MatchRepository(root);
        HistoryService history = new HistoryService(repository);
        ReplayService replay = new ReplayService(predictor, rules, repository);
        HintUsageLog usage = new HintUsageLog();
        GuidanceController guidance = new GuidanceController(new HintService(rules, usage),
                new RecommenderService(rules, predictor));

        // A saved game to branch from: toy G1, as in the test case.
        repository.save(Fixtures.game1());
        GameSession g1 = history.loadHistory(Fixtures.G1);

        // ---- hints at P0
        Position p0 = Fixtures.p0();
        List<String> historyBefore = Fixtures.describe(g1.moves());
        int callsBefore = predictions.get();

        List<Move> atP0 = guidance.requestLegalHints(Fixtures.G1, p0);

        assertThreeDistinctLegalMoves(rules, p0, atP0);
        assertEquals(callsBefore, predictions.get(), "a hint must not ask the classifier anything");
        assertEquals(Fixtures.P0_FEN, p0.fen());
        assertEquals(List.of(), p0.prefixFens());
        assertEquals(historyBefore, Fixtures.describe(g1.moves()));

        // ---- a branch from ply 1, then d2d4, which leaves Black to move at A1
        ReplayBranch branch = replay.createBranch(g1, 1);
        replay.playAlternative(branch.branchId(), Fixtures.D2D4);
        Position a1 = branch.current();
        assertEquals(Fixtures.A1_FEN, a1.fen());
        assertEquals(Advantage.BLACK, rules.sideToMove(a1));

        List<String> branchBefore = Fixtures.describe(branch.moves());
        callsBefore = predictions.get();

        List<Move> atA1 = guidance.requestLegalHints(Fixtures.G1, a1);

        assertThreeDistinctLegalMoves(rules, a1, atA1);
        Board board = Board.parse(a1.fen());
        for (Move hint : atA1) {
            char piece = board.pieceAt(hint.fromSquare());
            assertTrue(Character.isLowerCase(piece), hint + " does not move a Black piece");
        }
        assertEquals(callsBefore, predictions.get(), "a hint must not ask the classifier anything");
        assertEquals(Fixtures.A1_FEN, branch.current().fen());
        assertEquals(List.of(Fixtures.P0_FEN), branch.current().prefixFens());
        assertEquals(branchBefore, Fixtures.describe(branch.moves()));
        assertEquals(historyBefore, Fixtures.describe(g1.moves()));

        // ---- one log event per request, with the right position and the returned count
        List<HintEvent> events = usage.events();
        assertEquals(2, events.size());
        assertEquals(Fixtures.G1, events.get(0).sessionId());
        assertEquals(Fixtures.P0_FEN, events.get(0).positionId());
        assertEquals(3, events.get(0).hintCount());
        assertEquals(Fixtures.A1_FEN, events.get(1).positionId());
        assertEquals(3, events.get(1).hintCount());
    }

    @Test
    @DisplayName("Test 3.5.2 - each player gets three hint requests per game")
    void threeRequestsPerPlayerAndGame() {
        RulesAdapter rules = new RulesAdapter();
        HintUsageLog usage = new HintUsageLog();
        GuidanceController guidance = new GuidanceController(new HintService(rules, usage),
                new RecommenderService(rules, new PredictionService()));
        Position p0 = Fixtures.p0();
        Position p1 = Fixtures.p1();

        // White asks three times; every answer is three legal moves and the count goes down by one.
        for (int used = 0; used < 3; used++) {
            assertEquals(3 - used, guidance.hintsRemaining(Fixtures.G1, p0));
            assertThreeDistinctLegalMoves(rules, p0, guidance.requestLegalHints(Fixtures.G1, p0));
        }
        assertEquals(0, guidance.hintsRemaining(Fixtures.G1, p0));

        // The fourth request is refused and leaves no trace in the log.
        assertThrows(IllegalStateException.class, () -> guidance.requestLegalHints(Fixtures.G1, p0));
        assertEquals(3, usage.events().size());

        // Black has a full count of its own, and a request at P1 does not take any from White.
        assertEquals(3, guidance.hintsRemaining(Fixtures.G1, p1));
        assertThreeDistinctLegalMoves(rules, p1, guidance.requestLegalHints(Fixtures.G1, p1));
        assertEquals(2, guidance.hintsRemaining(Fixtures.G1, p1));
        assertEquals(0, guidance.hintsRemaining(Fixtures.G1, p0));
        assertEquals(4, usage.events().size());

        // Another game is not affected.
        assertEquals(3, guidance.hintsRemaining(Fixtures.G2, p0));
        assertEquals(3, guidance.hintsRemaining(Fixtures.G2, p1));

        // Starting G1 again gives both sides a full count.
        guidance.resetHints(Fixtures.G1);
        assertEquals(3, guidance.hintsRemaining(Fixtures.G1, p0));
        assertEquals(3, guidance.hintsRemaining(Fixtures.G1, p1));
        assertThreeDistinctLegalMoves(rules, p0, guidance.requestLegalHints(Fixtures.G1, p0));
    }

    @Test
    @DisplayName("Test 3.5.2 - a request with no legal moves is logged but does not use up a request")
    void noLegalMovesCostsNothing() {
        RulesAdapter rules = new RulesAdapter();
        HintUsageLog usage = new HintUsageLog();
        GuidanceController guidance = new GuidanceController(new HintService(rules, usage),
                new RecommenderService(rules, new PredictionService()));

        assertEquals(List.of(), guidance.requestLegalHints(Fixtures.G2, Fixtures.z()));

        assertEquals(3, guidance.hintsRemaining(Fixtures.G2, Fixtures.z()));
        assertEquals(1, usage.events().size());
        assertEquals(0, usage.events().get(0).hintCount());
    }

    private static void assertThreeDistinctLegalMoves(RulesAdapter rules, Position position, List<Move> hints) {
        assertEquals(3, hints.size());
        assertEquals(3, new HashSet<>(hints).size(), "the hints must be different moves");
        List<Move> legal = new ArrayList<>(rules.legalMoves(position));
        for (Move hint : hints) {
            assertTrue(legal.contains(hint), hint + " is not legal at " + position.fen());
        }
    }
}
