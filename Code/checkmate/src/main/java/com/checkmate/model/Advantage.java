package com.checkmate.model;

/** Which side the classifier thinks is ahead (or NEUTRAL when neither is). */
public enum Advantage {
    WHITE,
    NEUTRAL,
    BLACK;

    /** The other side. NEUTRAL stays NEUTRAL. */
    public Advantage opposite() {
        return switch (this) {
            case WHITE -> BLACK;
            case BLACK -> WHITE;
            case NEUTRAL -> NEUTRAL;
        };
    }

    /** Text for the screen: "White", "Black" or "Neutral". */
    public String displayName() {
        return switch (this) {
            case WHITE -> "White";
            case BLACK -> "Black";
            case NEUTRAL -> "Neutral";
        };
    }
}
