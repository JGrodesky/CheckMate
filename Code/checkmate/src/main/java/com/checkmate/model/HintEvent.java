package com.checkmate.model;

import java.time.Instant;
import java.util.UUID;

/** One hint request, logged for usability analysis. */
public record HintEvent(UUID sessionId, String positionId, int hintCount, Instant requestTime) {
}
