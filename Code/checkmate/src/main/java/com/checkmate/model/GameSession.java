package com.checkmate.model;

import java.util.List;
import java.util.UUID;

/** One game and the moves recorded so far. */
public class GameSession {

    private UUID gameId;
    private List<MoveRecord> moves;

    public Position positionBefore(int ply) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
