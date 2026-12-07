package com.checkmate.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkmate.Fixtures;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvalStatus;
import com.checkmate.model.EvaluationResult;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the one place where the classifier joins the app. These tests are what make it safe to add
 * the trained model later without changing any other class: a missing or broken model must leave
 * the app working, and a working one must be picked up without any code change here.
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

    // ------------------------------------------------------- picking up a model by itself

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel installs a listed provider")
    void listedProviderIsInstalled() throws IOException {
        ClassLoader loader = loaderListing(GoodProvider.class.getName());

        PredictionService service = PredictionService.withInstalledModel(loader);

        assertTrue(service.hasTrainedModel());
        assertEquals("good-v1", service.modelVersion());
        EvaluationResult result = service.predict(Fixtures.P0_FEN);
        assertEquals(Advantage.WHITE, result.label());
        assertEquals("good-v1", result.modelVersion());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel with nothing listed stays in no-model mode")
    void nothingListed() throws IOException {
        PredictionService service = PredictionService.withInstalledModel(loaderListing());

        assertFalse(service.hasTrainedModel());
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P0_FEN).status());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel skips a provider that fails to load")
    void failingProviderIsSkipped() throws IOException {
        PredictionService service = PredictionService.withInstalledModel(
                loaderListing(FailingProvider.class.getName()));

        assertFalse(service.hasTrainedModel());
        assertEquals(EvalStatus.UNAVAILABLE, service.predict(Fixtures.P0_FEN).status());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel skips a listed class that does not exist")
    void missingProviderClassIsSkipped() throws IOException {
        PredictionService service = PredictionService.withInstalledModel(
                loaderListing("com.example.NoSuchProvider"));

        assertFalse(service.hasTrainedModel());
    }

    @Test
    @DisplayName("Test 2.3.2 - PredictionService::withInstalledModel uses the next provider when the first fails")
    void nextProviderIsTried() throws IOException {
        PredictionService service = PredictionService.withInstalledModel(
                loaderListing(FailingProvider.class.getName(), GoodProvider.class.getName()));

        assertTrue(service.hasTrainedModel());
        assertEquals("good-v1", service.modelVersion());
    }

    // ----------------------------------------------------------------------------- helpers

    /** A provider that works. It has to be public with a public no-argument constructor. */
    public static class GoodProvider implements ClassifierProvider {
        @Override
        public String version() {
            return "good-v1";
        }

        @Override
        public PredictionService.Classifier load() {
            return PredictionService.Classifier.labels("good-v1", fen -> Advantage.WHITE);
        }
    }

    /** A provider whose model cannot be loaded, like a missing forest file. */
    public static class FailingProvider implements ClassifierProvider {
        @Override
        public String version() {
            return "failing-v1";
        }

        @Override
        public PredictionService.Classifier load() throws Exception {
            throw new IOException("forest file not found");
        }
    }

    /**
     * A class loader that sees exactly the providers written into a services file in the temp folder,
     * and none from the real class path. That keeps the tests the same whether or not a real model
     * has been added to the project by then.
     */
    private ClassLoader loaderListing(String... providerClassNames) throws IOException {
        Path services = folder.resolve("META-INF").resolve("services");
        Files.createDirectories(services);
        Files.writeString(services.resolve(ClassifierProvider.class.getName()),
                String.join("\n", providerClassNames) + "\n");
        URL[] urls = {folder.toUri().toURL()};
        return new URLClassLoader(urls, PredictionServiceTest.class.getClassLoader()) {
            @Override
            public Enumeration<URL> getResources(String name) throws IOException {
                return findResources(name);
            }
        };
    }
}
