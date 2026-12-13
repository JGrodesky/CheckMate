package com.checkmate.model;

/** The kinds of chess piece. */
public enum PieceType {
    KING,
    QUEEN,
    ROOK,
    BISHOP,
    KNIGHT,
    PAWN;

    /** Letter used in move notation. Pawns have none. */
    public String letter() {
        return switch (this) {
            case KING -> "K";
            case QUEEN -> "Q";
            case ROOK -> "R";
            case BISHOP -> "B";
            case KNIGHT -> "N";
            case PAWN -> "";
        };
    }

    /** Upper case FEN character (that is the White piece; Black uses lower case). */
    public char fenChar() {
        return switch (this) {
            case KING -> 'K';
            case QUEEN -> 'Q';
            case ROOK -> 'R';
            case BISHOP -> 'B';
            case KNIGHT -> 'N';
            case PAWN -> 'P';
        };
    }

    /** Material value in pawns, used for the captured pieces tray. */
    public int value() {
        return switch (this) {
            case QUEEN -> 9;
            case ROOK -> 5;
            case BISHOP, KNIGHT -> 3;
            case PAWN -> 1;
            case KING -> 0;
        };
    }
}
