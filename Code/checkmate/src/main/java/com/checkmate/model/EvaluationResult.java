package com.checkmate.model;

/**
 * What the classifier said about one position.
 *
 * The label is only set when the status is OK. For UNAVAILABLE and INVALID_POSITION it is null,
 * so nothing downstream can mistake "no answer" for an answer.
 */
public record EvaluationResult(EvalStatus status, Advantage label, String modelVersion) {

    public EvaluationResult {
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        if (status == EvalStatus.OK && label == null) {
            throw new IllegalArgumentException("an OK evaluation needs an advantage label");
        }
        if (status != EvalStatus.OK && label != null) {
            throw new IllegalArgumentException("only an OK evaluation may carry a label");
        }
    }

    public static EvaluationResult ok(Advantage label, String modelVersion) {
        return new EvaluationResult(EvalStatus.OK, label, modelVersion);
    }

    public static EvaluationResult unavailable(String modelVersion) {
        return new EvaluationResult(EvalStatus.UNAVAILABLE, null, modelVersion);
    }

    public static EvaluationResult invalid(String modelVersion) {
        return new EvaluationResult(EvalStatus.INVALID_POSITION, null, modelVersion);
    }

    /** True when there is a real WHITE / NEUTRAL / BLACK answer. */
    public boolean hasLabel() {
        return status == EvalStatus.OK && label != null;
    }
}
