package com.checkmate.model;

/**
 * The classifier's result for one position. {@code label} is optional: it is null unless
 * {@code status} is {@link EvalStatus#OK}.
 */
public record EvaluationResult(EvalStatus status, Advantage label, String modelVersion) {
}
