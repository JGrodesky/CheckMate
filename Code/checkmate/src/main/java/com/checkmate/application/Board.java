package com.checkmate.application;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A chess position that never changes once it is built, with legal move generation.
 *
 * Squares are numbered {@code rank * 8 + file}, so a1 is 0, h1 is 7, a8 is 56 and h8 is 63. Pieces
 * are stored as FEN characters: upper case for White, lower case for Black, a space for an empty
 * square.
 *
 * Inside this class a move is an {@code int[]{from, to, promotion}}, where promotion is 0 or one of
 * 'q', 'r', 'b', 'n'. {@link RulesAdapter} turns these into the public {@code Move} record.
 *
 * {@code play} returns a new board and leaves the old one alone, which is what keeps a review
 * branch from ever changing the original game.
 */
public final class Board {

    private static final int[][] KNIGHT_STEPS = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
    private static final int[][] KING_STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final int[][] ROOK_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[][] BISHOP_DIRS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private final char[] squares;
    private final boolean whiteToMove;
    private final boolean whiteCastleKingSide;
    private final boolean whiteCastleQueenSide;
    private final boolean blackCastleKingSide;
    private final boolean blackCastleQueenSide;
    private final int enPassantSquare;
    private final int halfmoveClock;
    private final int fullmoveNumber;

    private Board(char[] squares, boolean whiteToMove, boolean wK, boolean wQ, boolean bK, boolean bQ,
                  int enPassantSquare, int halfmoveClock, int fullmoveNumber) {
        this.squares = squares;
        this.whiteToMove = whiteToMove;
        this.whiteCastleKingSide = wK;
        this.whiteCastleQueenSide = wQ;
        this.blackCastleKingSide = bK;
        this.blackCastleQueenSide = bQ;
        this.enPassantSquare = enPassantSquare;
        this.halfmoveClock = halfmoveClock;
        this.fullmoveNumber = fullmoveNumber;
    }

    // ------------------------------------------------------------------- FEN

    /**
     * Parses a FEN with either four fields (no move counters) or six.
     *
     * @throws IllegalArgumentException naming the specific problem, e.g. "There is no White king"
     */
    public static Board parse(String fen) {
        if (fen == null || fen.isBlank()) {
            throw new IllegalArgumentException("Enter a FEN to evaluate.");
        }
        String[] fields = fen.trim().split("\\s+");
        if (fields.length != 4 && fields.length != 6) {
            throw new IllegalArgumentException(
                    "A FEN needs 4 or 6 fields, but this one has " + fields.length + ".");
        }

        char[] squares = new char[64];
        Arrays.fill(squares, ' ');
        String[] ranks = fields[0].split("/", -1);
        if (ranks.length != 8) {
            throw new IllegalArgumentException("The board must have 8 ranks, but it has " + ranks.length + ".");
        }
        int whiteKings = 0;
        int blackKings = 0;
        for (int row = 0; row < 8; row++) {
            int rank = 7 - row;          // FEN starts at rank 8
            int file = 0;
            for (char c : ranks[row].toCharArray()) {
                if (c >= '1' && c <= '8') {
                    file += c - '0';
                } else if ("PNBRQKpnbrqk".indexOf(c) >= 0) {
                    if (file > 7) {
                        throw new IllegalArgumentException("Rank " + (rank + 1) + " has more than 8 squares.");
                    }
                    if ((c == 'P' || c == 'p') && (rank == 0 || rank == 7)) {
                        throw new IllegalArgumentException("A pawn cannot stand on rank " + (rank + 1) + ".");
                    }
                    if (c == 'K') {
                        whiteKings++;
                    }
                    if (c == 'k') {
                        blackKings++;
                    }
                    squares[rank * 8 + file++] = c;
                } else {
                    throw new IllegalArgumentException("'" + c + "' is not a chess piece.");
                }
                if (file > 8) {
                    throw new IllegalArgumentException("Rank " + (rank + 1) + " has more than 8 squares.");
                }
            }
            if (file != 8) {
                throw new IllegalArgumentException("Rank " + (rank + 1) + " does not fill 8 squares.");
            }
        }
        if (whiteKings != 1) {
            throw new IllegalArgumentException(whiteKings == 0
                    ? "There is no White king." : "There is more than one White king.");
        }
        if (blackKings != 1) {
            throw new IllegalArgumentException(blackKings == 0
                    ? "There is no Black king." : "There is more than one Black king.");
        }

        boolean whiteToMove;
        if (fields[1].equals("w")) {
            whiteToMove = true;
        } else if (fields[1].equals("b")) {
            whiteToMove = false;
        } else {
            throw new IllegalArgumentException("Whose turn it is must be 'w' or 'b', not '" + fields[1] + "'.");
        }

        boolean wK = false;
        boolean wQ = false;
        boolean bK = false;
        boolean bQ = false;
        if (!fields[2].equals("-")) {
            for (char c : fields[2].toCharArray()) {
                switch (c) {
                    case 'K' -> wK = true;
                    case 'Q' -> wQ = true;
                    case 'k' -> bK = true;
                    case 'q' -> bQ = true;
                    default -> throw new IllegalArgumentException(
                            "Unknown castling letter '" + c + "'.");
                }
            }
        }

        int ep = -1;
        if (!fields[3].equals("-")) {
            if (!fields[3].matches("[a-h][36]")) {
                throw new IllegalArgumentException("The en-passant square must be on rank 3 or 6.");
            }
            ep = index(fields[3]);
        }

        int halfmove = 0;
        int fullmove = 1;
        if (fields.length == 6) {
            try {
                halfmove = Integer.parseInt(fields[4]);
                fullmove = Integer.parseInt(fields[5]);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("The move counters must be whole numbers.");
            }
            if (halfmove < 0 || fullmove < 1) {
                throw new IllegalArgumentException("The move counters are out of range.");
            }
        }
        return new Board(squares, whiteToMove, wK, wQ, bK, bQ, ep, halfmove, fullmove);
    }

    /** The canonical six-field FEN of this position. */
    public String toFen() {
        StringBuilder out = new StringBuilder(90);
        for (int rank = 7; rank >= 0; rank--) {
            int empty = 0;
            for (int file = 0; file < 8; file++) {
                char piece = squares[rank * 8 + file];
                if (piece == ' ') {
                    empty++;
                } else {
                    if (empty > 0) {
                        out.append(empty);
                        empty = 0;
                    }
                    out.append(piece);
                }
            }
            if (empty > 0) {
                out.append(empty);
            }
            if (rank > 0) {
                out.append('/');
            }
        }
        out.append(whiteToMove ? " w " : " b ");
        String castling = (whiteCastleKingSide ? "K" : "") + (whiteCastleQueenSide ? "Q" : "")
                + (blackCastleKingSide ? "k" : "") + (blackCastleQueenSide ? "q" : "");
        out.append(castling.isEmpty() ? "-" : castling).append(' ');
        out.append(enPassantSquare < 0 ? "-" : name(enPassantSquare)).append(' ');
        out.append(halfmoveClock).append(' ').append(fullmoveNumber);
        return out.toString();
    }

    // --------------------------------------------------------------- squares

    public static int index(String square) {
        if (square == null || square.length() != 2
                || square.charAt(0) < 'a' || square.charAt(0) > 'h'
                || square.charAt(1) < '1' || square.charAt(1) > '8') {
            throw new IllegalArgumentException("'" + square + "' is not a square.");
        }
        return (square.charAt(1) - '1') * 8 + (square.charAt(0) - 'a');
    }

    public static String name(int square) {
        return "" + (char) ('a' + square % 8) + (char) ('1' + square / 8);
    }

    private static boolean onBoard(int rank, int file) {
        return rank >= 0 && rank < 8 && file >= 0 && file < 8;
    }

    private static boolean isWhite(char piece) {
        return Character.isUpperCase(piece);
    }

    /** The FEN character on a square, e.g. 'Q', 'p' or ' '. */
    public char pieceAt(int square) {
        return squares[square];
    }

    public char pieceAt(String square) {
        return squares[index(square)];
    }

    public boolean whiteToMove() {
        return whiteToMove;
    }

    public int enPassantSquare() {
        return enPassantSquare;
    }

    public int halfmoveClock() {
        return halfmoveClock;
    }

    public int fullmoveNumber() {
        return fullmoveNumber;
    }

    public boolean canCastle(boolean white, boolean kingSide) {
        if (white) {
            return kingSide ? whiteCastleKingSide : whiteCastleQueenSide;
        }
        return kingSide ? blackCastleKingSide : blackCastleQueenSide;
    }

    // --------------------------------------------------------------- attacks

    /** True when any piece of the given colour attacks {@code target}. */
    public boolean attacked(int target, boolean byWhite) {
        int targetRank = target / 8;
        int targetFile = target % 8;

        int pawnRank = byWhite ? targetRank - 1 : targetRank + 1;
        char pawn = byWhite ? 'P' : 'p';
        for (int df = -1; df <= 1; df += 2) {
            if (onBoard(pawnRank, targetFile + df) && squares[pawnRank * 8 + targetFile + df] == pawn) {
                return true;
            }
        }
        char knight = byWhite ? 'N' : 'n';
        for (int[] step : KNIGHT_STEPS) {
            if (onBoard(targetRank + step[1], targetFile + step[0])
                    && squares[(targetRank + step[1]) * 8 + targetFile + step[0]] == knight) {
                return true;
            }
        }
        char king = byWhite ? 'K' : 'k';
        for (int[] step : KING_STEPS) {
            if (onBoard(targetRank + step[1], targetFile + step[0])
                    && squares[(targetRank + step[1]) * 8 + targetFile + step[0]] == king) {
                return true;
            }
        }
        char rook = byWhite ? 'R' : 'r';
        char bishop = byWhite ? 'B' : 'b';
        char queen = byWhite ? 'Q' : 'q';
        for (int[] dir : ROOK_DIRS) {
            char piece = firstAlong(targetRank, targetFile, dir);
            if (piece == rook || piece == queen) {
                return true;
            }
        }
        for (int[] dir : BISHOP_DIRS) {
            char piece = firstAlong(targetRank, targetFile, dir);
            if (piece == bishop || piece == queen) {
                return true;
            }
        }
        return false;
    }

    private char firstAlong(int rank, int file, int[] dir) {
        int r = rank + dir[1];
        int f = file + dir[0];
        while (onBoard(r, f)) {
            char piece = squares[r * 8 + f];
            if (piece != ' ') {
                return piece;
            }
            r += dir[1];
            f += dir[0];
        }
        return ' ';
    }

    /** True when the side that is to move is in check. */
    public boolean inCheck() {
        return kingAttacked(whiteToMove);
    }

    public boolean kingAttacked(boolean white) {
        char king = white ? 'K' : 'k';
        for (int square = 0; square < 64; square++) {
            if (squares[square] == king) {
                return attacked(square, !white);
            }
        }
        return false;
    }

    // ------------------------------------------------------------- generation

    /** Every legal move; promotions appear once per promotion piece. */
    public List<int[]> legalMoves() {
        List<int[]> legal = new ArrayList<>(40);
        for (int[] move : pseudoLegalMoves()) {
            // A move is legal when it leaves our own king safe. `play` flips the side to move.
            if (!play(move).kingAttacked(whiteToMove)) {
                legal.add(move);
            }
        }
        return legal;
    }

    private void addPawnMove(List<int[]> out, int from, int to, int promotionRank) {
        if (to / 8 == promotionRank) {
            for (char piece : new char[] {'q', 'r', 'b', 'n'}) {
                out.add(new int[] {from, to, piece});
            }
        } else {
            out.add(new int[] {from, to, 0});
        }
    }

    private List<int[]> pseudoLegalMoves() {
        List<int[]> out = new ArrayList<>(48);
        boolean white = whiteToMove;
        for (int from = 0; from < 64; from++) {
            char piece = squares[from];
            if (piece == ' ' || isWhite(piece) != white) {
                continue;
            }
            int rank = from / 8;
            int file = from % 8;
            switch (Character.toLowerCase(piece)) {
                case 'p' -> pawnMoves(out, from, rank, file, white);
                case 'n' -> stepMoves(out, from, KNIGHT_STEPS);
                case 'k' -> {
                    stepMoves(out, from, KING_STEPS);
                    castlingMoves(out, white);
                }
                case 'b' -> slideMoves(out, from, BISHOP_DIRS);
                case 'r' -> slideMoves(out, from, ROOK_DIRS);
                case 'q' -> {
                    slideMoves(out, from, BISHOP_DIRS);
                    slideMoves(out, from, ROOK_DIRS);
                }
                default -> { /* unreachable */ }
            }
        }
        return out;
    }

    private void pawnMoves(List<int[]> out, int from, int rank, int file, boolean white) {
        int direction = white ? 1 : -1;
        int startRank = white ? 1 : 6;
        int promotionRank = white ? 7 : 0;

        int oneStepRank = rank + direction;
        if (onBoard(oneStepRank, file) && squares[oneStepRank * 8 + file] == ' ') {
            addPawnMove(out, from, oneStepRank * 8 + file, promotionRank);
            if (rank == startRank) {
                int twoStep = (rank + 2 * direction) * 8 + file;
                if (squares[twoStep] == ' ') {
                    out.add(new int[] {from, twoStep, 0});
                }
            }
        }
        for (int df = -1; df <= 1; df += 2) {
            int targetFile = file + df;
            if (!onBoard(oneStepRank, targetFile)) {
                continue;
            }
            int target = oneStepRank * 8 + targetFile;
            char occupant = squares[target];
            if (occupant != ' ' && isWhite(occupant) != white) {
                addPawnMove(out, from, target, promotionRank);
            } else if (occupant == ' ' && target == enPassantSquare) {
                // En passant is only possible when an enemy pawn just crossed this square.
                char victim = white ? 'p' : 'P';
                if (squares[rank * 8 + targetFile] == victim) {
                    out.add(new int[] {from, target, 0});
                }
            }
        }
    }

    private void stepMoves(List<int[]> out, int from, int[][] steps) {
        boolean white = isWhite(squares[from]);
        for (int[] step : steps) {
            int rank = from / 8 + step[1];
            int file = from % 8 + step[0];
            if (!onBoard(rank, file)) {
                continue;
            }
            char target = squares[rank * 8 + file];
            if (target == ' ' || isWhite(target) != white) {
                out.add(new int[] {from, rank * 8 + file, 0});
            }
        }
    }

    private void slideMoves(List<int[]> out, int from, int[][] directions) {
        boolean white = isWhite(squares[from]);
        for (int[] dir : directions) {
            int rank = from / 8 + dir[1];
            int file = from % 8 + dir[0];
            while (onBoard(rank, file)) {
                char target = squares[rank * 8 + file];
                if (target == ' ') {
                    out.add(new int[] {from, rank * 8 + file, 0});
                } else {
                    if (isWhite(target) != white) {
                        out.add(new int[] {from, rank * 8 + file, 0});
                    }
                    break;
                }
                rank += dir[1];
                file += dir[0];
            }
        }
    }

    private void castlingMoves(List<int[]> out, boolean white) {
        int home = white ? 0 : 56;
        char king = white ? 'K' : 'k';
        char rook = white ? 'R' : 'r';
        if (squares[home + 4] != king || attacked(home + 4, !white)) {
            return;
        }
        boolean kingSide = white ? whiteCastleKingSide : blackCastleKingSide;
        if (kingSide && squares[home + 7] == rook
                && squares[home + 5] == ' ' && squares[home + 6] == ' '
                && !attacked(home + 5, !white) && !attacked(home + 6, !white)) {
            out.add(new int[] {home + 4, home + 6, 0});
        }
        boolean queenSide = white ? whiteCastleQueenSide : blackCastleQueenSide;
        if (queenSide && squares[home] == rook
                && squares[home + 1] == ' ' && squares[home + 2] == ' ' && squares[home + 3] == ' '
                && !attacked(home + 3, !white) && !attacked(home + 2, !white)) {
            out.add(new int[] {home + 4, home + 2, 0});
        }
    }

    // ------------------------------------------------------------------ play

    /**
     * Plays {@code move} and returns the resulting board. The move must be legal; this method does
     * not re-check it, which keeps generation cheap.
     */
    public Board play(int[] move) {
        int from = move[0];
        int to = move[1];
        char promotion = (char) move[2];

        char[] next = squares.clone();
        char piece = next[from];
        boolean white = isWhite(piece);
        char kind = Character.toLowerCase(piece);
        boolean capture = next[to] != ' ';
        boolean pawnDouble = kind == 'p' && Math.abs(to - from) == 16;

        next[to] = piece;
        next[from] = ' ';

        if (kind == 'p' && from % 8 != to % 8 && !capture) {
            // En passant: the captured pawn sits beside the destination, not on it.
            next[(from / 8) * 8 + to % 8] = ' ';
            capture = true;
        }
        if (promotion != 0) {
            next[to] = white ? Character.toUpperCase(promotion) : promotion;
        }
        if (kind == 'k' && Math.abs(to - from) == 2) {
            if (to > from) {
                next[to - 1] = next[to + 1];
                next[to + 1] = ' ';
            } else {
                next[to + 1] = next[to - 2];
                next[to - 2] = ' ';
            }
        }

        boolean wK = whiteCastleKingSide;
        boolean wQ = whiteCastleQueenSide;
        boolean bK = blackCastleKingSide;
        boolean bQ = blackCastleQueenSide;
        if (piece == 'K') {
            wK = false;
            wQ = false;
        }
        if (piece == 'k') {
            bK = false;
            bQ = false;
        }
        // A rook that moves, or any piece arriving on a corner, removes that castling right.
        if (from == 0 || to == 0) {
            wQ = false;
        }
        if (from == 7 || to == 7) {
            wK = false;
        }
        if (from == 56 || to == 56) {
            bQ = false;
        }
        if (from == 63 || to == 63) {
            bK = false;
        }

        // The project's FEN fixtures (P1, P2, A1, A2) record the target square after every double
        // pawn push, so that is what this app writes too.
        int ep = pawnDouble ? (from + to) / 2 : -1;
        int halfmove = (kind == 'p' || capture) ? 0 : halfmoveClock + 1;
        int fullmove = white ? fullmoveNumber : fullmoveNumber + 1;

        return new Board(next, !whiteToMove, wK, wQ, bK, bQ, ep, halfmove, fullmove);
    }

    // --------------------------------------------------------------- helpers

    /** Material balance in pawns: positive means White is ahead. */
    public int materialBalance() {
        int balance = 0;
        for (char piece : squares) {
            balance += switch (piece) {
                case 'P' -> 1;
                case 'N', 'B' -> 3;
                case 'R' -> 5;
                case 'Q' -> 9;
                case 'p' -> -1;
                case 'n', 'b' -> -3;
                case 'r' -> -5;
                case 'q' -> -9;
                default -> 0;
            };
        }
        return balance;
    }
}
