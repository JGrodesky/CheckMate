package com.checkmate.model;

/**
 * One chess move. {@code promotion} is optional (null when the move is not a promotion).
 */
public record Move(String fromSquare, String toSquare, PieceType promotion) {
}
