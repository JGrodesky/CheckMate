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

    /**
     * The sentence the screens show for a prediction: "White is ahead", "Black is ahead" or, for
     * NEUTRAL, "Neither side is ahead". (NEUTRAL is not a side, so "Neutral is ahead" would be wrong.)
     */
    public String aheadText() {
        return switch (this) {
            case WHITE -> "White is ahead";
            case BLACK -> "Black is ahead";
            case NEUTRAL -> "Neither side is ahead";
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
