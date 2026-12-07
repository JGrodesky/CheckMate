package com.checkmate.application;

/**
 * The hook the trained model uses to join the app.
 *
 * The classifier part of the project (ml package, training) implements this interface and lists
 * the implementation in META-INF/services/com.checkmate.application.ClassifierProvider. After that
 * {@link PredictionService#withInstalledModel()} finds it when the app starts. Nothing in the
 * application, data or ui packages has to be edited or even recompiled differently, because they
 * only ever see {@link PredictionService.Classifier}.
 *
 * If no provider is listed, or loading one fails, the app keeps working with predictions marked
 * unavailable.
 */
public interface ClassifierProvider {

    /** Short model name stored with every evaluation, for example "rf-v1". */
    String version();

    /**
     * Builds the classifier. This is called once at startup. It may throw, for example when the saved
     * forest file is missing, and the app then carries on without a model.
     */
    PredictionService.Classifier load() throws Exception;
}
