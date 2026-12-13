package com.checkmate.model;

import java.time.Instant;
import java.util.UUID;

/** One hint request, kept so the usability study can count hint use. */
public record HintEvent(UUID sessionId, String positionId, int hintCount, Instant requestTime) {
}
