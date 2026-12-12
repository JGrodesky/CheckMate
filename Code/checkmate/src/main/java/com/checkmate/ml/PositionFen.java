package com.checkmate.ml;

/**
 * A chess position stored as its full FEN (all six fields), with a class label for training.
 *
 * The forest reads the FEN's own labels, counts the pieces on the board and adds up the material
 * balance. A position offers 85 features, numbered like this:
 *
 * <pre>
 *   0 to 63   one per square, a8 first then along the rank to h8, then rank 7 and so on to h1.
 *             The value is the piece letter from the FEN ("P", "n", ...) or "-" for an empty square.
 *   64        side to move: "w" or "b"
 *   65 to 68  castling rights White king side, White queen side, Black king side, Black queen
 *             side. The value is the letter ("K", "Q", "k", "q") if the right is there, else "-"
 *   69        en passant square ("e3", ...) or "-" (see below)
 *   70        half-move clock, a whole number
 *   71        full-move number, a whole number
 *   72 to 83  how many pieces of each kind are on the board, in the order P N B R Q K p n b r q k
 *             (White pawns, knights, bishops, rooks, queens, king, then the same for Black), counted
 *             from the placement field of the FEN
 *   84        material balance: White's material minus Black's, counting a pawn 1, a knight or
 *             bishop 3, a rook 5 and a queen 9 (kings do not count); positive when White is ahead
 * </pre>
 *
 * Features 0 to 69 are labels and the trees only ask whether they equal one label. Features 70 to
 * 84 are numbers (two counters from the FEN, the twelve piece counts and the material balance), so
 * the trees compare them with a threshold. The counts let a tree say "White has no queen" whatever
 * square the queen stood on, which the squares alone cannot. The material balance is the one place
 * where pieces get a point value: it sums the counts into a single number, so one split can say
 * "White is a rook or more ahead" in any position, however many pieces are on the board. The
 * balance is worked out from the counts, so a count split and a balance split of the same rows tie
 * and the lower feature number wins.
 *
 * En passant: the en passant square only counts when the side to move has a pawn next to the pawn
 * that just moved two squares, so that a capture is possible. Otherwise the feature is "-". The
 * training data writes the field that way, while this app writes the square after every double pawn
 * push, so reading both the same way keeps training and play in agreement. The FEN itself is kept
 * exactly as it was given.
 */
public class PositionFen {

    public static final int SIDE = 64;
    public static final int CASTLE_WHITE_KING = 65;
    public static final int CASTLE_WHITE_QUEEN = 66;
    public static final int CASTLE_BLACK_KING = 67;
    public static final int CASTLE_BLACK_QUEEN = 68;
    public static final int EN_PASSANT = 69;
    public static final int HALF_MOVE = 70;
    public static final int FULL_MOVE = 71;
    /** Feature of the White pawn count; the other eleven piece counts follow in the order P N B R Q K p n b r q k. */
    public static final int PIECE_COUNT = 72;
    /** Feature of the material balance, White minus Black (pawn 1, knight and bishop 3, rook 5, queen 9). */
    public static final int MATERIAL = 84;
    public static final int FEATURES = 85;

    private static final String PIECES = "PNBRQKpnbrqk";
    /** What each letter of PIECES adds to its side's material; the kings are not counted. */
    private static final int[] VALUE = {1, 3, 3, 5, 9, 0, 1, 3, 3, 5, 9, 0};
    private static final String[] LETTER = new String[128]; // one shared String per character

    static {
        for (char c = 0; c < LETTER.length; c++) {
            LETTER[c] = String.valueOf(c);
        }
    }

    private final String fen;
    private final int label; // 0 = WHITE, 1 = NEUTRAL, 2 = BLACK, -1 = unknown
    private final String[] categories = new String[HALF_MOVE]; // read from the FEN once, below
    private final int[] numbers = new int[FEATURES - HALF_MOVE]; // features 70 to 84

    /** A position with its label; throws IllegalArgumentException unless the FEN is a full, well-formed one. */
    public PositionFen(String fen, int label) {
        if (fen == null) {
            throw new IllegalArgumentException("FEN is null");
        }
        String[] fields = fen.trim().split("\\s+");
        if (fields.length != 6) {
            throw new IllegalArgumentException("A full FEN has 6 fields, but this one has " + fields.length + ": " + fen);
        }
        this.fen = fen;
        this.label = label;
        readBoard(fields[0], fen);
        readSide(fields[1], fen);
        readCastling(fields[2], fen);
        readEnPassant(fields[3], fen);
        numbers[0] = readCounter(fields[4], fen); // feature 70
        numbers[1] = readCounter(fields[5], fen); // feature 71
        int balance = 0;
        for (int i = 0; i < PIECES.length(); i++) {
            balance += (i < 6 ? 1 : -1) * VALUE[i] * numbers[PIECE_COUNT + i - HALF_MOVE];
        }
        numbers[MATERIAL - HALF_MOVE] = balance; // feature 84
    }

    /** A position to classify: its label is unknown. */
    public static PositionFen fromFen(String fen) {
        return new PositionFen(fen, -1);
    }

    public static PositionFen fromFen(String fen, int label) {
        return new PositionFen(fen, label);
    }

    public String getFen() {
        return fen;
    }

    public int getLabel() {
        return label;
    }

    /** True for the two move counters, the twelve piece counts and the material balance, which are compared with a threshold; the rest are labels. */
    public static boolean isNumeric(int feature) {
        return feature >= HALF_MOVE;
    }

    /** The label of a feature from 0 to 69. */
    public String category(int feature) {
        return categories[feature];
    }

    /** The value of a number feature: the half-move clock (70), the full-move number (71), a piece count (72 to 83) or the material balance (84). */
    public int number(int feature) {
        return numbers[feature - HALF_MOVE];
    }

    /** The feature that counts the given piece letter ("P", "n", ...); -1 if it is not a piece letter. */
    public static int countFeature(char piece) {
        int index = PIECES.indexOf(piece);
        return index < 0 ? -1 : PIECE_COUNT + index;
    }

    // ---- reading the six fields -------------------------------------------------------------------

    private void readBoard(String placement, String fen) {
        String[] ranks = placement.split("/", -1);
        if (ranks.length != 8) {
            throw invalid(fen);
        }
        int square = 0;
        for (String rank : ranks) {
            int file = 0;
            for (char c : rank.toCharArray()) {
                if (c >= '1' && c <= '8') {
                    for (int i = c - '0'; i > 0; i--) {
                        put(square++, "-", file++, fen);
                    }
                } else if (PIECES.indexOf(c) >= 0) {
                    put(square++, LETTER[c], file++, fen);
                    numbers[countFeature(c) - HALF_MOVE]++;
                } else {
                    throw invalid(fen);
                }
            }
            if (file != 8) {
                throw invalid(fen);
            }
        }
    }

    private void put(int square, String label, int file, String fen) {
        if (file >= 8) {
            throw invalid(fen);
        }
        categories[square] = label;
    }

    private void readSide(String side, String fen) {
        if (!side.equals("w") && !side.equals("b")) {
            throw invalid(fen);
        }
        categories[SIDE] = side;
    }

    private void readCastling(String castling, String fen) {
        if (!castling.equals("-") && !castling.matches("[KQkq]{1,4}")) {
            throw invalid(fen);
        }
        categories[CASTLE_WHITE_KING] = castling.contains("K") ? "K" : "-";
        categories[CASTLE_WHITE_QUEEN] = castling.contains("Q") ? "Q" : "-";
        categories[CASTLE_BLACK_KING] = castling.contains("k") ? "k" : "-";
        categories[CASTLE_BLACK_QUEEN] = castling.contains("q") ? "q" : "-";
    }

    private void readEnPassant(String square, String fen) {
        if (!square.equals("-") && !square.matches("[a-h][36]")) {
            throw invalid(fen);
        }
        categories[EN_PASSANT] = captureIsPossible(square) ? square : "-";
    }

    /** True if the side to move has a pawn beside the pawn that just passed over the given square. */
    private boolean captureIsPossible(String square) {
        if (square.equals("-")) {
            return false;
        }
        boolean whiteToMove = categories[SIDE].equals("w");
        if (square.charAt(1) != (whiteToMove ? '6' : '3')) {
            return false; // a White capture lands on rank 6, a Black capture on rank 3
        }
        int file = square.charAt(0) - 'a';
        int row = whiteToMove ? 3 : 4; // the capturing pawn stands on rank 5 (White) or rank 4 (Black)
        String pawn = whiteToMove ? "P" : "p";
        return (file > 0 && categories[row * 8 + file - 1].equals(pawn))
                || (file < 7 && categories[row * 8 + file + 1].equals(pawn));
    }

    private static int readCounter(String text, String fen) {
        int value = Integer.parseInt(text); // a NumberFormatException is an IllegalArgumentException
        if (value < 0) {
            throw invalid(fen);
        }
        return value;
    }

    private static IllegalArgumentException invalid(String fen) {
        return new IllegalArgumentException("Invalid FEN: " + fen);
    }
}
