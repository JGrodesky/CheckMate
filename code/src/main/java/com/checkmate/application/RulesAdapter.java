package com.checkmate.application;

import com.checkmate.model.Advantage;
import com.checkmate.model.GameStatus;
import com.checkmate.model.Move;
import com.checkmate.model.PieceType;
import com.checkmate.model.Position;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chess rules: legal moves, applying a move and the game status.
 *
 * Everything else in the program asks this class "is that allowed?". The screens, the hint service,
 * the recommender and the replay service all go through it, so a rule cannot be true in one place
 * and false in another.
 */
public class RulesAdapter {

    public static final String START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    /** The standard starting position with no earlier history. */
    public static Position startPosition() {
        return Position.of(START_FEN);
    }

    /** Every legal move in the position; promotions appear once per promotion piece. */
    public List<Move> legalMoves(Position position) {
        Objects.requireNonNull(position, "position");
        Board board = Board.parse(position.fen());
        List<Move> moves = new ArrayList<>();
        for (int[] move : board.legalMoves()) {
            moves.add(toMove(move));
        }
        return moves;
    }

    /**
     * Plays {@code move} on a copy and returns the new position. The new position's history is the
     * old history plus the old FEN.
     *
     * @throws IllegalArgumentException when the move is not legal in this position
     */
    public Position apply(Position position, Move move) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(move, "move");
        Board board = Board.parse(position.fen());
        int from;
        int to;
        try {
            from = Board.index(move.fromSquare());
            to = Board.index(move.toSquare());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("That is not a square on the board.");
        }
        char promotion = promotionChar(move.promotion());
        for (int[] candidate : board.legalMoves()) {
            if (candidate[0] == from && candidate[1] == to && candidate[2] == promotion) {
                List<String> history = new ArrayList<>(position.prefixFens());
                history.add(position.fen());
                return new Position(board.play(candidate).toFen(), history);
            }
        }
        throw new IllegalArgumentException("That move is not legal in this position.");
    }

    /** ACTIVE, CHECKMATE, STALEMATE or DRAW (50-move rule, repetition, insufficient material). */
    public GameStatus status(Position position) {
        Board board = Board.parse(position.fen());
        if (board.legalMoves().isEmpty()) {
            return board.inCheck() ? GameStatus.CHECKMATE : GameStatus.STALEMATE;
        }
        if (board.halfmoveClock() >= 100 || !hasMatingMaterial(board) || repetitions(position) >= 3) {
            return GameStatus.DRAW;
        }
        return GameStatus.ACTIVE;
    }

    public boolean isInCheck(Position position) {
        return Board.parse(position.fen()).inCheck();
    }

    /** WHITE or BLACK: whose turn it is. */
    public Advantage sideToMove(Position position) {
        return Board.parse(position.fen()).whiteToMove() ? Advantage.WHITE : Advantage.BLACK;
    }

    /** Throws IllegalArgumentException with a readable reason when the FEN is not a valid position. */
    public void validateFen(String fen) {
        Board.parse(fen);
    }

    /**
     * Standard algebraic notation for a move, e.g. {@code Nf3}, {@code exd5}, {@code O-O},
     * {@code e8=Q+}. Used by the move list so games read the way players expect.
     */
    public String san(Position position, Move move) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(move, "move");
        Board board = Board.parse(position.fen());
        int from;
        int to;
        try {
            from = Board.index(move.fromSquare());
            to = Board.index(move.toSquare());
        } catch (IllegalArgumentException e) {
            return move.coordinates();
        }
        char promotion = promotionChar(move.promotion());
        int[] played = null;
        for (int[] candidate : board.legalMoves()) {
            if (candidate[0] == from && candidate[1] == to && candidate[2] == promotion) {
                played = candidate;
                break;
            }
        }
        if (played == null) {
            return move.coordinates();
        }

        char piece = board.pieceAt(from);
        char kind = Character.toLowerCase(piece);
        boolean white = Character.isUpperCase(piece);
        boolean capture = board.pieceAt(to) != ' ' || (kind == 'p' && from % 8 != to % 8);

        String text;
        if (kind == 'k' && Math.abs(to - from) == 2) {
            text = to > from ? "O-O" : "O-O-O";
        } else {
            StringBuilder out = new StringBuilder(6);
            if (kind == 'p') {
                if (capture) {
                    out.append((char) ('a' + from % 8)).append('x');
                }
            } else {
                out.append(Character.toUpperCase(kind));
                out.append(disambiguation(board, from, to, kind, white));
                if (capture) {
                    out.append('x');
                }
            }
            out.append(Board.name(to));
            if (promotion != 0) {
                out.append('=').append(Character.toUpperCase(promotion));
            }
            text = out.toString();
        }

        Board after = board.play(played);
        if (after.inCheck()) {
            text += after.legalMoves().isEmpty() ? "#" : "+";
        }
        return text;
    }

    /**
     * Extra letter/rank needed when another identical piece could also reach {@code to}.
     * Left empty in the common case.
     */
    private String disambiguation(Board board, int from, int to, char kind, boolean white) {
        List<Integer> rivals = new ArrayList<>();
        for (int[] move : board.legalMoves()) {
            if (move[0] != from && move[1] == to
                    && Character.toLowerCase(board.pieceAt(move[0])) == kind
                    && Character.isUpperCase(board.pieceAt(move[0])) == white) {
                if (!rivals.contains(move[0])) {
                    rivals.add(move[0]);
                }
            }
        }
        if (rivals.isEmpty()) {
            return "";
        }
        boolean sameFile = false;
        boolean sameRank = false;
        for (int rival : rivals) {
            if (rival % 8 == from % 8) {
                sameFile = true;
            }
            if (rival / 8 == from / 8) {
                sameRank = true;
            }
        }
        if (!sameFile) {
            return String.valueOf((char) ('a' + from % 8));
        }
        if (!sameRank) {
            return String.valueOf((char) ('1' + from / 8));
        }
        return "" + (char) ('a' + from % 8) + (char) ('1' + from / 8);
    }

    // ---------------------------------------------------------------- helpers

    private static Move toMove(int[] move) {
        PieceType promotion = switch (move[2]) {
            case 'q' -> PieceType.QUEEN;
            case 'r' -> PieceType.ROOK;
            case 'b' -> PieceType.BISHOP;
            case 'n' -> PieceType.KNIGHT;
            default -> null;
        };
        return new Move(Board.name(move[0]), Board.name(move[1]), promotion);
    }

    private static char promotionChar(PieceType type) {
        if (type == null) {
            return 0;
        }
        return switch (type) {
            case QUEEN -> 'q';
            case ROOK -> 'r';
            case BISHOP -> 'b';
            case KNIGHT -> 'n';
            default -> '?'; // a king or pawn can never be a promotion target
        };
    }

    /**
     * False only for the positions where checkmate is impossible: king alone, king and one minor
     * piece, or king and bishop against king and bishop on the same colour squares.
     */
    private static boolean hasMatingMaterial(Board board) {
        int whiteMinors = 0;
        int blackMinors = 0;
        int whiteBishops = 0;
        int blackBishops = 0;
        int whiteBishopColour = -1;
        int blackBishopColour = -1;
        for (int square = 0; square < 64; square++) {
            char piece = board.pieceAt(square);
            char kind = Character.toLowerCase(piece);
            if (kind == 'p' || kind == 'r' || kind == 'q') {
                return true;
            }
            if (kind == 'n' || kind == 'b') {
                boolean white = Character.isUpperCase(piece);
                int colour = (square / 8 + square % 8) % 2;
                if (white) {
                    whiteMinors++;
                    if (kind == 'b') {
                        whiteBishops++;
                        whiteBishopColour = colour;
                    }
                } else {
                    blackMinors++;
                    if (kind == 'b') {
                        blackBishops++;
                        blackBishopColour = colour;
                    }
                }
            }
        }
        if (whiteMinors == 0 && blackMinors == 0) {
            return false;
        }
        if (whiteMinors == 1 && blackMinors == 0) {
            return false;
        }
        if (blackMinors == 1 && whiteMinors == 0) {
            return false;
        }
        // Bishop vs bishop on the same colour is also dead drawn.
        return !(whiteBishops == 1 && blackBishops == 1 && whiteMinors == 1 && blackMinors == 1
                && whiteBishopColour == blackBishopColour);
    }

    /** How many times this position (placement, side, castling) occurs, counting itself once. */
    private static int repetitions(Position position) {
        String key = repetitionKey(position.fen());
        int count = 1;
        for (String earlier : position.prefixFens()) {
            if (repetitionKey(earlier).equals(key)) {
                count++;
            }
        }
        return count;
    }

    private static String repetitionKey(String fen) {
        String[] fields = fen.trim().split("\\s+");
        if (fields.length < 3) {
            return fen.trim();
        }
        // The en-passant target is ignored: the project treats repetition as placement, side to
        // move and castling rights only.
        return fields[0] + ' ' + fields[1] + ' ' + fields[2];
    }
}
