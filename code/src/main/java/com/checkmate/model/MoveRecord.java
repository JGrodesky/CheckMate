package com.checkmate.model;

/**
 * An unchanged record of one move; only a direct WHITE/BLACK reversal sets gameChanging to true.
 *
 * A NEUTRAL or unavailable result on either side of the move never counts as a swing, which is why
 * the flag is worked out by comparing the two labels instead of just checking "not equal".
 */
public record MoveRecord(
        int ply,
        Move move,
        Position before,
        Position after,
        EvaluationResult beforeEval,
        EvaluationResult afterEval,
        boolean gameChanging) {

    public static MoveRecord create(int ply, Move move, Position before, Position after,
                                    EvaluationResult prior, EvaluationResult next) {
        if (ply < 1) {
            throw new IllegalArgumentException("ply must be at least 1 but was " + ply);
        }
        if (move == null || before == null || after == null) {
            throw new IllegalArgumentException("a move record needs a move and both positions");
        }
        if (prior == null || next == null) {
            throw new IllegalArgumentException("a move record needs both evaluations");
        }
        return new MoveRecord(ply, move, before, after, prior, next, isReversal(prior, next));
    }

    /**
     * True if White played this move.
     *
     * The side comes from the "before" position instead of the ply number, so a game that starts
     * with Black to move still credits the right player.
     */
    public boolean whiteMoved() {
        String[] fields = before.fen().split("\\s+");
        return fields.length < 2 || fields[1].equals("w");
    }

    /** WHITE or BLACK, whoever played this move. */
    public Advantage side() {
        return whiteMoved() ? Advantage.WHITE : Advantage.BLACK;
    }

    /** True only when both results are OK and they point at opposite sides. */
    public static boolean isReversal(EvaluationResult prior, EvaluationResult next) {
        if (prior == null || next == null || !prior.hasLabel() || !next.hasLabel()) {
            return false;
        }
        Advantage a = prior.label();
        Advantage b = next.label();
        return (a == Advantage.WHITE && b == Advantage.BLACK)
                || (a == Advantage.BLACK && b == Advantage.WHITE);
    }
}
