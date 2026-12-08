package com.checkmate.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.TestPositionModel;
import com.checkmate.application.PredictionService;
import com.checkmate.application.RecommenderService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.Position;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Test 4.3: ten evaluations and ten recommendations over the nine toy positions, each one under two
 * seconds. The slowest single request decides the result, not the average.
 *
 * The test uses the trained classifier when it is on the class path, because that is what the
 * requirement is about. Without one it falls back to the small test model, so the timing still
 * covers move generation, classification and filtering. It prints which of the two it used.
 */
class PerformanceAcceptanceTest {

    private static final double LIMIT_SECONDS = 2.000;

    @Test
    @DisplayName("Test 4.3 - 20 requests, every one under 2 seconds")
    void everyRequestIsUnderTwoSeconds() {
        RulesAdapter rules = new RulesAdapter();
        PredictionService predictor = PredictionService.withInstalledModel();
        String model;
        if (predictor.hasTrainedModel()) {
            model = "trained model " + predictor.modelVersion();
        } else {
            predictor.install(TestPositionModel::evaluate, TestPositionModel.MODEL_VERSION);
            model = "test stand-in " + TestPositionModel.MODEL_VERSION + " (no trained model installed)";
        }
        RecommenderService recommender = new RecommenderService(rules, predictor);

        Map<String, Position> positions = new LinkedHashMap<>();
        positions.put("P0", Fixtures.p0());
        positions.put("P1", Fixtures.p1());
        positions.put("P2", Fixtures.p2());
        positions.put("P3", Fixtures.p3());
        positions.put("A1", Fixtures.a1());
        positions.put("A2", Fixtures.a2());
        positions.put("A3", Fixtures.a3());
        positions.put("H", Fixtures.h());
        positions.put("Z", Fixtures.z());

        // Warm up on a position that is not one of the nine, so class loading is out of the way
        // but none of the measured positions is already in the cache.
        Position warmUp = new Position(
                "r1bqkb1r/pppp1ppp/2n2n2/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4", List.of());
        predictor.predict(warmUp.fen());
        recommender.recommend(warmUp);
        predictor.clearCache();

        List<String> report = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        double slowest = 0;

        // Nine positions, evaluation then recommendation, and then P0 once more for both.
        List<Map.Entry<String, Position>> order = new ArrayList<>(positions.entrySet());
        order.add(Map.entry("P0", positions.get("P0")));
        for (Map.Entry<String, Position> entry : order) {
            slowest = Math.max(slowest, time("evaluate", entry, report, failures,
                    () -> predictor.predict(entry.getValue().fen())));
            slowest = Math.max(slowest, time("recommend", entry, report, failures,
                    () -> recommender.recommend(entry.getValue())));
        }

        System.out.println("Performance test with " + model);
        report.forEach(System.out::println);
        System.out.printf("  %d requests, slowest %.4f s (limit %.3f s)%n", report.size(), slowest, LIMIT_SECONDS);

        assertTrue(failures.isEmpty(), "every request has to complete: " + failures);
        assertEquals(20, report.size(), "ten evaluations and ten recommendations");
        assertTrue(slowest < LIMIT_SECONDS, "slowest request took " + slowest + " s");
    }

    /** Times one request with the monotonic clock. A request that throws counts as a failure. */
    private static double time(String operation, Map.Entry<String, Position> position, List<String> report,
                               List<String> failures, java.util.function.Supplier<Object> request) {
        long start = System.nanoTime();
        Object result = null;
        try {
            result = request.get();
        } catch (RuntimeException e) {
            failures.add(operation + " at " + position.getKey() + " threw " + e);
        }
        double seconds = (System.nanoTime() - start) / 1e9;
        if (result == null) {
            failures.add(operation + " at " + position.getKey() + " returned nothing");
        } else if (result instanceof EvaluationResult evaluation && !evaluation.hasLabel()) {
            failures.add(operation + " at " + position.getKey() + " gave no label");
        }
        report.add(String.format("  %-9s %-3s %.4f s  %s", operation, position.getKey(), seconds,
                position.getValue().fen()));
        return seconds;
    }
}
