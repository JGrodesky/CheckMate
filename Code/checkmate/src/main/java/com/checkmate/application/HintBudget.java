package com.checkmate.application;

import com.checkmate.model.Position;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Counts how many hint requests each player has used in a game.
 *
 * A single request returns at most three moves ({@link HintService#MAX_LIMIT}). On top of that,
 * each player may make three requests per game. The limit is kept here and not in HintService, so
 * the service stays a plain "give me up to N legal moves" call and the count sits next to the game
 * and the side to move.
 *
 * The counts are only kept while the program runs. A saved game is opened for review, not for more
 * play, so there is nothing to carry over.
 */
public final class HintBudget {

    /** Requests each player may make in one game. */
    public static final int HINTS_PER_PLAYER = 3;

    /** Counts for the oldest games are dropped once this many games are remembered. */
    private static final int REMEMBERED_GAMES = 16;

    // index 0 holds White's count, index 1 holds Black's
    private final Map<UUID, int[]> used = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, int[]> eldest) {
            return size() > REMEMBERED_GAMES;
        }
    };

    /** How many requests the given side has left in this game. */
    public int remaining(UUID gameId, boolean white) {
        int[] spent = used.get(gameId);
        int count = spent == null ? 0 : spent[white ? 0 : 1];
        return Math.max(0, HINTS_PER_PLAYER - count);
    }

    /**
     * Uses up one request.
     *
     * @return false if the side has none left; nothing is counted in that case
     */
    public boolean trySpend(UUID gameId, boolean white) {
        if (remaining(gameId, white) == 0) {
            return false;
        }
        used.computeIfAbsent(gameId, id -> new int[2])[white ? 0 : 1]++;
        return true;
    }

    /** Forgets a game, so it starts again with a full count. */
    public void reset(UUID gameId) {
        used.remove(gameId);
    }

    /**
     * True when White is to move in {@code position}.
     *
     * The side to move is the second field of a FEN, so this does not need the move generator and
     * the controller does not have to depend on {@link RulesAdapter}.
     */
    public static boolean whiteToMove(Position position) {
        String[] fields = position.fen().split(" ");
        if (fields.length < 2) {
            throw new IllegalArgumentException("a FEN needs an active colour: " + position.fen());
        }
        return "w".equals(fields[1]);
    }
}
