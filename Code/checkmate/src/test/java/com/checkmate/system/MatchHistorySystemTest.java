package com.checkmate.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.application.GameService;
import com.checkmate.application.HistoryService;
import com.checkmate.application.PredictionService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.data.MatchRepository;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvalStatus;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.MoveResult;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test 3.3.1: play real games through the real services, close everything, open the game again from
 * history and check that what comes back is what was recorded.
 *
 * The expected evaluations are collected from what the player was actually shown while playing, and
 * the expected flags are worked out again here from neighbouring evaluations, so a mistake in the
 * production code cannot also hide in the expectation.
 */
class MatchHistorySystemTest {

    private static final List<Move> TOY_MOVES = List.of(Fixtures.E2E4, Fixtures.E7E5, Fixtures.G1F3);
    private static final List<String> TOY_POSITIONS = List.of(Fixtures.P0_FEN, Fixtures.P1_FEN,
            Fixtures.P2_FEN, Fixtures.P3_FEN);

    @TempDir
    Path root;

    /** The toy table: P0 WHITE, P1 BLACK, P2 BLACK, P3 WHITE. Anything else is unavailable. */
    private static Fixtures.MapPredictor toyTable() {
        return new Fixtures.MapPredictor()
                .put(Fixtures.P0_FEN, Fixtures.white())
                .put(Fixtures.P1_FEN, Fixtures.black())
                .put(Fixtures.P2_FEN, Fixtures.black())
                .put(Fixtures.P3_FEN, Fixtures.white());
    }

    @Test
    @DisplayName("Test 3.3.1 - play P0 to P3, reopen the game, check records and flags")
    void reopenedGameMatchesWhatWasPlayed() {
        Fixtures.MapPredictor table = toyTable();
        PredictionService predictor = Fixtures.service(table);
        GameService games = new GameService(new RulesAdapter(), predictor,
                new HistoryService(new MatchRepository(root)));

        UUID gameId = games.startGame();

        // The log of what happened: the evaluation the player saw at each position.
        List<EvaluationResult> observed = new ArrayList<>();
        observed.add(games.currentEvaluation(gameId));
        for (Move move : TOY_MOVES) {
            MoveResult result = games.submitMove(gameId, move);
            assertTrue(result.accepted(), move + " should be legal");
            assertTrue(result.saved());
            observed.add(result.evaluation());
        }

        // Close the app. Only the files on disk are left.
        int callsBeforeReopen = table.calls.size();
        GameSession reopened = new HistoryService(new MatchRepository(root)).loadHistory(gameId);
        assertEquals(callsBeforeReopen, table.calls.size(),
                "opening a saved game must not ask the classifier anything");

        assertEquals(3, reopened.moves().size());
        for (int i = 0; i < 3; i++) {
            MoveRecord record = reopened.moves().get(i);
            assertEquals(i + 1, record.ply());
            assertEquals(TOY_MOVES.get(i).coordinates(), record.move().coordinates());
            assertEquals(TOY_POSITIONS.get(i), record.before().fen());
            assertEquals(TOY_POSITIONS.get(i + 1), record.after().fen());
            assertEquals(observed.get(i), record.beforeEval());
            assertEquals(observed.get(i + 1), record.afterEval());
            assertEquals(directReversal(observed.get(i), observed.get(i + 1)), record.gameChanging(),
                    "flag of ply " + (i + 1));
        }
        assertEquals(List.of(true, false, true),
                reopened.moves().stream().map(MoveRecord::gameChanging).toList());

        // Every record carries the whole history in front of its positions.
        assertEquals(List.of(Fixtures.P0_FEN), reopened.moves().get(0).before().fenLine());
        assertEquals(List.of(Fixtures.P0_FEN, Fixtures.P1_FEN), reopened.moves().get(0).after().fenLine());
        assertEquals(List.of(Fixtures.P0_FEN, Fixtures.P1_FEN, Fixtures.P2_FEN, Fixtures.P3_FEN),
                reopened.moves().get(2).after().fenLine());
        assertEquals(Fixtures.P3_FEN, reopened.currentPosition().fen());
    }

    @Test
    @DisplayName("Test 3.3.1 - prediction unavailable at P1 only")
    void unavailablePredictionNeverCreatesAFlag() {
        Fixtures.MapPredictor table = toyTable().put(Fixtures.P1_FEN, Fixtures.unavailable());
        PredictionService predictor = Fixtures.service(table);
        GameService games = new GameService(new RulesAdapter(), predictor,
                new HistoryService(new MatchRepository(root)));

        UUID gameId = games.startGame();
        List<EvaluationResult> observed = new ArrayList<>();
        observed.add(games.currentEvaluation(gameId));

        observed.add(games.submitMove(gameId, Fixtures.E2E4).evaluation());
        assertFalse(observed.get(1).hasLabel(), "P1 was made unavailable for this run");

        // Normal prediction comes back after P1, and the same legal sequence carries on.
        table.put(Fixtures.P1_FEN, Fixtures.black());
        predictor.clearCache();
        observed.add(games.submitMove(gameId, Fixtures.E7E5).evaluation());
        observed.add(games.submitMove(gameId, Fixtures.G1F3).evaluation());

        GameSession reopened = new HistoryService(new MatchRepository(root)).loadHistory(gameId);
        assertEquals(3, reopened.moves().size(), "the moves on both sides of the gap are recorded");

        // The gap that was stored stays a gap, even though P1 can be judged again by now.
        assertEquals(EvalStatus.UNAVAILABLE, reopened.moves().get(0).afterEval().status());
        assertEquals(EvalStatus.UNAVAILABLE, reopened.moves().get(1).beforeEval().status());

        assertFalse(reopened.moves().get(0).gameChanging(), "ply 1 ends at an unavailable result");
        assertFalse(reopened.moves().get(1).gameChanging(), "ply 2 starts at an unavailable result");
        // Ply 3 uses the real results at P2 and P3 (BLACK to WHITE).
        assertEquals(Advantage.BLACK, reopened.moves().get(2).beforeEval().label());
        assertEquals(Advantage.WHITE, reopened.moves().get(2).afterEval().label());
        assertTrue(reopened.moves().get(2).gameChanging());

        for (int i = 0; i < 3; i++) {
            assertEquals(directReversal(observed.get(i), observed.get(i + 1)),
                    reopened.moves().get(i).gameChanging());
        }
    }

    /** The rule from the document: WHITE straight to BLACK or BLACK straight to WHITE, both results OK. */
    private static boolean directReversal(EvaluationResult before, EvaluationResult after) {
        if (before.status() != EvalStatus.OK || after.status() != EvalStatus.OK) {
            return false;
        }
        return (before.label() == Advantage.WHITE && after.label() == Advantage.BLACK)
                || (before.label() == Advantage.BLACK && after.label() == Advantage.WHITE);
    }
}
