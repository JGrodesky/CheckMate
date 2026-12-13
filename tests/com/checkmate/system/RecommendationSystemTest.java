package com.checkmate.system;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.application.HintService;
import com.checkmate.application.HistoryService;
import com.checkmate.application.PredictionService;
import com.checkmate.application.RecommenderService;
import com.checkmate.application.ReplayService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.data.HintUsageLog;
import com.checkmate.data.MatchRepository;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.Recommendation;
import com.checkmate.ui.GuidanceController;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test 3.4.1: move suggestions (requirement 3) in Match history, both in a saved game and in an
 * alternative line made from it.
 *
 * The classifier is a fixed table so the expected suggestions are written down by hand. From P0
 * only e2e4 (P1) and d2d4 (A1) leave White ahead. At A1 only d7d5 (A2) leaves Black ahead. At P1
 * only e7e5 (P2) leaves Black ahead. Every other position is NEUTRAL.
 */
class RecommendationSystemTest {

    @TempDir
    Path root;

    private final AtomicInteger predictions = new AtomicInteger();

    /** A new service each call, so its cache starts empty and every legal reply is really classified. */
    private PredictionService table() {
        return Fixtures.service(fen -> {
            predictions.incrementAndGet();
            if (fen.equals(Fixtures.P1_FEN) || fen.equals(Fixtures.A1_FEN)) {
                return EvaluationResult.ok(Advantage.WHITE, Fixtures.TOY);
            }
            if (fen.equals(Fixtures.A2_FEN) || fen.equals(Fixtures.P2_FEN)) {
                return EvaluationResult.ok(Advantage.BLACK, Fixtures.TOY);
            }
            return EvaluationResult.ok(Advantage.NEUTRAL, Fixtures.TOY);
        });
    }

    private static GuidanceController guidance(RulesAdapter rules, PredictionService predictor) {
        return new GuidanceController(new HintService(rules, new HintUsageLog()),
                new RecommenderService(rules, predictor));
    }

    @Test
    @DisplayName("Test 3.4.1 - suggestions in a saved game and on a branch change nothing")
    void suggestionsWhileReviewing() throws IOException {
        RulesAdapter rules = new RulesAdapter();
        MatchRepository repository = new MatchRepository(root);
        repository.save(Fixtures.game1());
        Path file = repository.gamePath(Fixtures.G1);
        byte[] bytes = Files.readAllBytes(file);

        HistoryService history = new HistoryService(repository);
        GameSession g1 = history.loadHistory(Fixtures.G1);

        // Before ply 1: every one of the 20 legal replies is classified once.
        PredictionService predictor = table();
        GuidanceController guidance = guidance(rules, predictor);
        int before = predictions.get();
        List<Recommendation> atStart = guidance.requestRecommendation(Fixtures.G1, g1.positionBefore(1));
        assertEquals(20, predictions.get() - before, "one prediction per legal reply and no more");
        assertEquals(Set.of(Fixtures.E2E4, Fixtures.D2D4), moves(atStart));
        for (Recommendation recommendation : atStart) {
            assertTrue(rules.legalMoves(g1.positionBefore(1)).contains(recommendation.move()));
            assertTrue(recommendation.favors(Advantage.WHITE));
        }

        // Before ply 2 it is Black's turn at P1, so Black's favourable replies are wanted.
        List<Recommendation> atP1 = guidance.requestRecommendation(Fixtures.G1, g1.positionBefore(2));
        assertEquals(Fixtures.P1_FEN, g1.positionBefore(2).fen());
        assertEquals(Set.of(Fixtures.E7E5), moves(atP1));
        assertTrue(atP1.get(0).favors(Advantage.BLACK));

        // On a branch: after d2d4 it is Black's turn at A1.
        ReplayService replay = new ReplayService(predictor, rules, repository);
        UUID branchId = replay.createBranch(g1, 1).branchId();
        replay.playAlternative(branchId, Fixtures.D2D4);
        Position a1 = replay.branch(branchId).current();
        assertEquals(Fixtures.A1_FEN, a1.fen());

        List<Recommendation> atA1 = guidance.requestRecommendation(Fixtures.G1, a1);
        assertEquals(Set.of(Fixtures.D7D5), moves(atA1));
        assertTrue(atA1.get(0).favors(Advantage.BLACK));

        assertArrayEquals(bytes, Files.readAllBytes(file), "suggestions never write to the saved game");
    }

    @Test
    @DisplayName("Test 3.4.1 - balanced moves are the fallback, and nothing at all when no move is judged")
    void fallbackToBalancedMoves() {
        RulesAdapter rules = new RulesAdapter();

        // Nothing leaves White ahead, but one move keeps the position balanced.
        PredictionService mostlyBlack = Fixtures.service(fen -> fen.equals(Fixtures.A1_FEN)
                ? EvaluationResult.ok(Advantage.NEUTRAL, Fixtures.TOY)
                : EvaluationResult.ok(Advantage.BLACK, Fixtures.TOY));
        List<Recommendation> fallback = new RecommenderService(rules, mostlyBlack).recommend(Fixtures.p0());
        assertEquals(Set.of(Fixtures.D2D4), moves(fallback));
        assertTrue(fallback.get(0).favors(Advantage.NEUTRAL));

        // If the classifier cannot judge any reply, there is nothing to suggest.
        PredictionService cannotJudge = Fixtures.service(fen -> EvaluationResult.unavailable(Fixtures.TOY));
        assertEquals(List.of(), new RecommenderService(rules, cannotJudge).recommend(Fixtures.p0()));
    }

    @Test
    @DisplayName("Test 3.4.1 - no legal moves gives an empty list and no classifier calls")
    void positionWithNoLegalMoves() {
        RulesAdapter rules = new RulesAdapter();
        PredictionService predictor = table();
        int before = predictions.get();

        assertEquals(List.of(), guidance(rules, predictor).requestRecommendation(UUID.randomUUID(), Fixtures.z()));
        assertEquals(before, predictions.get(), "there is nothing to classify at a stalemate");
    }

    @Test
    @DisplayName("Test 3.4.1 - without a classifier the app says so instead of guessing")
    void noClassifierInstalled() {
        RulesAdapter rules = new RulesAdapter();
        GuidanceController guidance = guidance(rules, new PredictionService());

        assertFalse(guidance.canRecommend());
        assertTrue(guidance.requestRecommendation(UUID.randomUUID(), Fixtures.p0()).isEmpty());
    }

    private static Set<Move> moves(List<Recommendation> recommendations) {
        return recommendations.stream().map(Recommendation::move).collect(Collectors.toCollection(HashSet::new));
    }
}
