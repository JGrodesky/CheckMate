package com.checkmate.model;

/**
 * One chess move. Squares are lower case names like "e2". The promotion piece is null unless the
 * move is a pawn promotion.
 */
public record Move(String fromSquare, String toSquare, PieceType promotion) {

    public Move {
        if (fromSquare == null || toSquare == null) {
            throw new IllegalArgumentException("a move needs a from-square and a to-square");
        }
    }

    public Move(String fromSquare, String toSquare) {
        this(fromSquare, toSquare, null);
    }

    /** Coordinate form such as e2e4, or e7e8Q for a promotion. */
    public String coordinates() {
        return fromSquare + toSquare + (promotion == null ? "" : promotion.letter());
    }

    @Override
    public String toString() {
        return coordinates();
    }
}
