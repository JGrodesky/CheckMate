package com.checkmate.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.ml.PositionFen;
import com.checkmate.ml.RandomForest;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvalStatus;
import com.checkmate.model.EvaluationResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the one place where the classifier joins the app. A missing or broken model file must
 * leave the app working without a model, and a working one must be picked up and used.
 */
public class PredictionServiceTest {

    @TempDir
    Path folder;

    // ---------------------------------------------------------------- the service itself

    @Test
    @DisplayName("Test 2.3.1 - PredictionService::predict without a model is UNAVAILABLE with the no-model version")
    void withoutAModel() {
        PredictionService service = new PredictionService();

        EvaluationResult result = service.predict(Fixtures.P0_FEN);
        assertEquals(EvalStatus.UNAVAILABLE, result.status());
        assertNull(result.label());
        assertEquals(PredictionService.NO_MODEL_VERSION, result.modelVersion());
        assertFalse(service.hasTrainedModel());
    }

    @Test
    @DisplayName("Test 2.3.1 - PredictionService::predict gives INVALID_POSITION for an unreadable FEN and does not call the classifier")
    void invalidFenNeverReachesTheClassifier() {
        AtomicInteger calls = new AtomicInteger();
        PredictionService service = Fixtures.service(fen -> {
            calls.incrementAndGet();
            return Fixtures.white();
        });

        for (String bad : new String[] {null, "", "   ", "not a fen", "8/8/8/8/8/8/8 w - - 0 1",
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBN w KQkq - 0 1",
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQ1BNR w KQkq - 0 1"}) {
            assertEquals(EvalStatus.INVALID_POSITION, service.predict(bad).status(), "input: " + bad);
        }
        assertEquals(0, calls.get());
    }

    @Test
    @DisplayName("Test 2.3.1 - PredictionService::predict turns a failing classifier into UNAVAILABLE and does not remember it")
    void brokenClassifierDoesNotStickToAPosition() {
        AtomicInteger calls = new AtomicInteger();
        PredictionService service = Fixtures.service(fen -> {
            int call = calls.incrementAndGet();
            if (call == 1) {
                throw new IllegalStateException("model file went away");
            }
            if (call == 2) {
                return null;
            }
            return Fixtures.black();
        });

        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P1_FEN).status());
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P1_FEN).status());
        // The third try works, which would not happen if the first failure had been cached.
        EvaluationResult third = service.predict(Fixtures.P1_FEN);
        assertEquals(Advantage.BLACK, third.label());
        assertEquals(3, calls.get());
    }

    @Test
    @DisplayName("Test 2.3.1 - PredictionService::predict caches answers until clearCache or a new classifier")
    void cacheBehaviour() {
        AtomicInteger calls = new AtomicInteger();
        PredictionService service = Fixtures.service(fen -> {
            calls.incrementAndGet();
            return Fixtures.white();
        });

        service.predict(Fixtures.P0_FEN);
        service.predict(Fixtures.P0_FEN);
        service.predict("  " + Fixtures.P0_FEN + "  ");
        assertEquals(1, calls.get(), "the same position is only classified once");

        service.clearCache();
        service.predict(Fixtures.P0_FEN);
        assertEquals(2, calls.get());

        // A different classifier must not be answered from the old one's cache.
        service.install(fen -> Fixtures.black(), "other-v1");
        assertEquals(Advantage.BLACK, service.predict(Fixtures.P0_FEN).label());
        assertEquals("other-v1", service.modelVersion());

        service.uninstall();
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P0_FEN).status());
        assertFalse(service.hasTrainedModel());
    }

    // ------------------------------------------------------- loading the one trained forest

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel installs the forest read from the model file")
    void modelFileIsInstalled() throws IOException {
        Path file = folder.resolve("rf-v1.model");
        tinyForest().save(file);

        PredictionService service = installedFrom(file);

        assertTrue(service.hasTrainedModel());
        assertEquals("rf-v1", service.modelVersion());
        EvaluationResult start = service.predict(Fixtures.P0_FEN);
        assertEquals(Advantage.WHITE, start.label());
        assertEquals("rf-v1", start.modelVersion());
        assertEquals(Advantage.BLACK, service.predict(Fixtures.H_FEN).label());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel installs a forest that learned from piece counts")
    void modelFileKeepsPieceCountSplits() throws IOException {
        // Queens on six different squares are WHITE; two bare kings are NEUTRAL. Only the number of
        // White queens (feature 76) tells them apart, so the saved trees contain count splits.
        List<PositionFen> rows = new ArrayList<>();
        for (String squares : new String[] {"1Q6/8", "2Q5/8", "8/3Q4", "8/4Q3", "8/5Q2", "8/6Q1"}) {
            for (int i = 0; i < 3; i++) {
                rows.add(PositionFen.fromFen("k7/8/8/8/8/" + squares + "/K7 w - - 0 1", 0));
            }
        }
        for (int i = 0; i < 18; i++) {
            rows.add(PositionFen.fromFen("k7/8/8/8/8/8/8/K7 w - - 0 1", 1));
        }
        RandomForest forest = new RandomForest();
        forest.fit(rows);
        Path file = folder.resolve("counts.model");
        forest.save(file);

        PredictionService service = installedFrom(file);

        assertTrue(service.hasTrainedModel());
        // A queen on a square that was never in the training rows, and a board with no queen.
        assertEquals(Advantage.WHITE, service.predict("k7/8/8/8/3Q4/8/8/K7 w - - 0 1").label());
        assertEquals(Advantage.NEUTRAL, service.predict("k7/8/8/8/8/8/8/K7 w - - 0 1").label());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel with no model file stays in no-model mode")
    void missingModelFile() {
        PredictionService service = installedFrom(folder.resolve("missing.model"));

        assertFalse(service.hasTrainedModel());
        assertEquals(PredictionService.NO_MODEL_VERSION, service.modelVersion());
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P0_FEN).status());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel with a file that is not a forest stays in no-model mode")
    void fileThatIsNotAForest() throws IOException {
        Path file = folder.resolve("junk.model");
        Files.writeString(file, "this is not a forest");

        PredictionService service = installedFrom(file);

        assertFalse(service.hasTrainedModel());
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P0_FEN).status());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel with a cut-off model file stays in no-model mode")
    void cutOffModelFile() throws IOException {
        Path whole = folder.resolve("whole.model");
        tinyForest().save(whole);
        byte[] bytes = Files.readAllBytes(whole);
        Path cut = folder.resolve("cut.model");
        Files.write(cut, java.util.Arrays.copyOf(bytes, bytes.length / 2));

        PredictionService service = installedFrom(cut);

        assertFalse(service.hasTrainedModel());
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P0_FEN).status());
    }

    // ----------------------------------------------------------------------------- helpers

    /** A small forest that calls the start position WHITE and the pawn-up position BLACK. */
    private static RandomForest tinyForest() {
        List<PositionFen> rows = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            rows.add(PositionFen.fromFen(Fixtures.P0_FEN, 0));
            rows.add(PositionFen.fromFen(Fixtures.H_FEN, 2));
        }
        RandomForest forest = new RandomForest();
        forest.fit(rows);
        return forest;
    }

    /** Runs withInstalledModel() with the model file pointed at the given path. */
    private static PredictionService installedFrom(Path file) {
        String before = System.getProperty("checkmate.model");
        System.setProperty("checkmate.model", file.toString());
        try {
            return PredictionService.withInstalledModel();
        } finally {
            if (before == null) {
                System.clearProperty("checkmate.model");
            } else {
                System.setProperty("checkmate.model", before);
            }
        }
    }
}
