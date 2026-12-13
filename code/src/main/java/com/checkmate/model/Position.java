package com.checkmate.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A board position: the full FEN plus every FEN that came before it. The earlier positions are
 * needed for the repetition rule. prefixFens does not include the current position.
 */
public record Position(String fen, List<String> prefixFens) {

    public Position {
        if (fen == null || fen.isBlank()) {
            throw new IllegalArgumentException("a position needs a FEN");
        }
        prefixFens = prefixFens == null ? List.of() : List.copyOf(prefixFens);
    }

    /** A position with no history behind it. */
    public static Position of(String fen) {
        return new Position(fen, List.of());
    }

    /**
     * An id for this position. It is the whole FEN, so two positions that differ only in the move
     * counters still get different ids in the hint log.
     */
    public String positionId() {
        return fen;
    }

    /** Earlier FENs (oldest first) followed by this one. */
    public List<String> fenLine() {
        List<String> line = new ArrayList<>(prefixFens);
        line.add(fen);
        return line;
    }
}
