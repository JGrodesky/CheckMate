package com.checkmate.model;

/** Where a game stands. RESIGNED is an addition to the design document (see the additions section). */
public enum GameStatus {
    ACTIVE,
    CHECKMATE,
    STALEMATE,
    DRAW,
    RESIGNED;

    public boolean isFinished() {
        return this != ACTIVE;
    }

    /** Short text for the saved-games list. */
    public String displayName() {
        return switch (this) {
            case ACTIVE -> "In progress";
            case CHECKMATE -> "Checkmate";
            case STALEMATE -> "Stalemate";
            case DRAW -> "Draw";
            case RESIGNED -> "Resignation";
        };
    }
}
