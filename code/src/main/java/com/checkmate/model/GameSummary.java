package com.checkmate.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * One row in the saved games list.
 *
 * endTime is null for a game that was never finished, title is null until the player renames the
 * game, and resignedBy is only set when the game ended by resignation. The last three fields are
 * additions to the document; the four-field constructor is the one the document describes.
 */
public record GameSummary(UUID gameId, Instant startTime, Instant endTime, int plyCount,
                          GameStatus status, String title, Advantage resignedBy) {

    /** The summary as written in the design document: id, start time, number of plies, status. */
    public GameSummary(UUID gameId, Instant startTime, int plyCount, GameStatus status) {
        this(gameId, startTime, null, plyCount, status, null, null);
    }

    /** How long the game took, or null if it never finished. */
    public Duration duration() {
        return endTime == null ? null : Duration.between(startTime, endTime);
    }

    /** The player's name for the game, or "Game " plus the first 8 characters of the id. */
    public String displayName() {
        if (title != null && !title.isBlank()) {
            return title.trim();
        }
        return "Game " + gameId.toString().substring(0, 8);
    }
}
