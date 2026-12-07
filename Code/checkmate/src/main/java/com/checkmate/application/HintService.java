package com.checkmate.application;

import com.checkmate.data.HintUsageLog;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.UUID;

/**
 * Gives a stuck player a few legal moves to think about, without ranking them.
 *
 * The moves are picked from the legal ones without asking the classifier, so a hint says nothing
 * about which move is strong. Asking for one does not touch the board, and every request is logged
 * once for the usability study.
 */
public class HintService {

    public static final int MIN_LIMIT = 1;
    public static final int MAX_LIMIT = 3;

    private final RulesAdapter rules;
    private final HintUsageLog usage;
    private final Random random;

    public HintService(RulesAdapter rules, HintUsageLog usage) {
        this(rules, usage, new Random());
    }

    /** Takes the random source as a parameter so tests can make the picks repeatable. */
    public HintService(RulesAdapter rules, HintUsageLog usage, Random random) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.usage = Objects.requireNonNull(usage, "usage");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Returns up to limit different legal moves, fewer if the position has fewer.
     *
     * @param limit 1 to 3; any other value is rejected before the rules or the log are touched
     * @throws IllegalArgumentException if the limit is outside 1..3
     */
    public List<Move> legalHints(UUID sessionId, Position position, int limit) {
        if (limit < MIN_LIMIT || limit > MAX_LIMIT) {
            throw new IllegalArgumentException(
                    "A hint limit must be between " + MIN_LIMIT + " and " + MAX_LIMIT + ", not " + limit + ".");
        }
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(position, "position");

        List<Move> legal = new ArrayList<>(rules.legalMoves(position));
        Collections.shuffle(legal, random);

        int count = Math.min(limit, legal.size());
        List<Move> picked = new ArrayList<>(legal.subList(0, count));
        picked.sort(Comparator.comparing(Move::coordinates));

        // The log is only for the study, so a failure to write it must not stop the hint.
        try {
            usage.record(sessionId, position.positionId(), picked.size());
        } catch (RuntimeException e) {
            System.err.println("Could not log the hint request: " + e.getMessage());
        }
        return picked;
    }
}
