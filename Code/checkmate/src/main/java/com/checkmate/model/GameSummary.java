package com.checkmate.model;

import java.time.Instant;
import java.util.UUID;

/** One line of the saved-game list. */
public record GameSummary(UUID gameId, Instant startTime, int plyCount, GameStatus status) {
}
