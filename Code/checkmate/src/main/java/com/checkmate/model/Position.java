package com.checkmate.model;

import java.util.List;

/**
 * A board position: its full FEN plus the FENs that preceded it (needed for repetition rules).
 * {@code prefixFens} excludes the current position.
 */
public record Position(String fen, List<String> prefixFens) {

    public String positionId() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
