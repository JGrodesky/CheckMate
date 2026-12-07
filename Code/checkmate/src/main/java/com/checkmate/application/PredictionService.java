package com.checkmate.application;

import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.function.Function;

/**
 * Asks the classifier who is ahead in a position.
 *
 * This class is the only place the rest of the app talks to the classifier, and it knows nothing
 * about how the classifier works. All it needs is something that turns a FEN into an
 * {@link EvaluationResult} (the {@link Classifier} interface below). The trained model is plugged in
 * through {@link ClassifierProvider} and {@link #withInstalledModel()}, so the classifier code can
 * be added later without touching anything that is here.
 *
 * Until a classifier is installed every answer is UNAVAILABLE with the version "no-model". The
 * board, the move list, the storage format and both review screens already handle that answer, so
 * the game is fully playable without a model.
 *
 * Answers are cached by FEN because the recommender and the review screen ask about the same few
 * positions over and over.
 */
public class PredictionService {

    /** Anything that can judge a position. Tests use this to put in a fixed table of answers. */
    @FunctionalInterface
    public interface Classifier {

        EvaluationResult classify(String fen);

        /**
         * Wraps a plain "FEN in, side out" function so it always reports an OK result with the
         * given version. This is the easy way to adapt a trained model that only returns an
         * {@link Advantage}.
         */
        static Classifier labels(String version, Function<String, Advantage> label) {
            Objects.requireNonNull(version, "version");
            Objects.requireNonNull(label, "label");
            return fen -> EvaluationResult.ok(label.apply(fen), version);
        }
    }

    /** Version stored with evaluations made while no model is installed. */
    public static final String NO_MODEL_VERSION = "no-model";

    private static final int CACHE_LIMIT = 512;

    private final Map<String, EvaluationResult> cache =
            new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, EvaluationResult> eldest) {
                    return size() > CACHE_LIMIT;
                }
            };

    private volatile Classifier classifier;
    private volatile String modelVersion = NO_MODEL_VERSION;

    /** A service with no model; every prediction is unavailable until one is installed. */
    public PredictionService() {
    }

    /** A service that starts out with the given classifier. */
    public PredictionService(Classifier classifier, String version) {
        install(classifier, version);
    }

    /**
     * Builds a service and installs the trained model if the classifier code is on the class path.
     *
     * It looks for a {@link ClassifierProvider} with {@link ServiceLoader}. The first provider that
     * loads without an error wins. A provider that is missing, broken or throws while loading is
     * reported on stderr and skipped, which leaves the service in its normal no-model state.
     */
    public static PredictionService withInstalledModel() {
        return withInstalledModel(PredictionService.class.getClassLoader());
    }

    /** Same as {@link #withInstalledModel()} but looks for providers through a given class loader. */
    public static PredictionService withInstalledModel(ClassLoader loader) {
        PredictionService service = new PredictionService();
        Iterator<ClassifierProvider> providers = ServiceLoader.load(ClassifierProvider.class, loader).iterator();
        while (true) {
            try {
                if (!providers.hasNext()) {
                    break;
                }
                ClassifierProvider provider = providers.next();
                service.install(provider.load(), provider.version());
                break;
            } catch (Exception | ServiceConfigurationError | LinkageError e) {
                System.err.println("Could not load the trained model: " + e);
            }
        }
        return service;
    }

    /** Puts a classifier in place and forgets every answer given by the old one. */
    public void install(Classifier newClassifier, String version) {
        Objects.requireNonNull(newClassifier, "classifier");
        Objects.requireNonNull(version, "version");
        synchronized (cache) {
            this.classifier = newClassifier;
            this.modelVersion = version;
            cache.clear();
        }
    }

    /** Removes the installed classifier, so predictions go back to unavailable. */
    public void uninstall() {
        synchronized (cache) {
            this.classifier = null;
            this.modelVersion = NO_MODEL_VERSION;
            cache.clear();
        }
    }

    /** Throws away cached answers without changing the classifier. */
    public void clearCache() {
        synchronized (cache) {
            cache.clear();
        }
    }

    /** True when a classifier is installed, so answers can carry a real label. */
    public boolean hasTrainedModel() {
        return classifier != null;
    }

    public String modelVersion() {
        return modelVersion;
    }

    /**
     * Judges one position.
     *
     * A FEN that cannot be read gives INVALID_POSITION instead of an exception, so a typo can be
     * shown to the player without a crash. If the classifier throws or returns nothing the answer is
     * UNAVAILABLE, and the game carries on.
     */
    public EvaluationResult predict(String fen) {
        String version = modelVersion;
        if (fen == null || fen.isBlank()) {
            return EvaluationResult.invalid(version);
        }
        String key = fen.trim();
        synchronized (cache) {
            EvaluationResult cached = cache.get(key);
            if (cached != null) {
                return cached;
            }
        }
        try {
            Board.parse(key);
        } catch (IllegalArgumentException e) {
            return EvaluationResult.invalid(version);
        }

        Classifier current = classifier;
        if (current == null) {
            return EvaluationResult.unavailable(version);
        }
        EvaluationResult result;
        try {
            result = current.classify(key);
        } catch (RuntimeException e) {
            // Failures are not cached, so one bad call does not stick to this position.
            System.err.println("Prediction failed for " + key + ": " + e.getMessage());
            return EvaluationResult.unavailable(version);
        }
        if (result == null) {
            return EvaluationResult.unavailable(version);
        }
        synchronized (cache) {
            // Only keep the answer if the model was not swapped while we were working.
            if (classifier == current) {
                cache.put(key, result);
            }
        }
        return result;
    }
}
