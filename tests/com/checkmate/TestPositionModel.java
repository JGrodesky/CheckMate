package com.checkmate;

import com.checkmate.application.Board;
import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;

/**
 * A very small stand-in for the trained classifier, only for tests.
 *
 * The real classifier is built separately, but several tests still need something that gives a
 * label for any position, for example to play whole games and look at the saved evaluations. This
 * one adds up material, a little centre control and a bonus for the side to move, and then uses a
 * 150 point band for NEUTRAL, the same band the training labels use. It is deterministic, so the
 * expected flags can be worked out by hand instead of guessed.
 *
 * It lives in the test folder so that nothing under src/main can depend on it.
 */
public final class TestPositionModel {

    public static final String MODEL_VERSION = "toy-model-v1";

    private static final int NEUTRAL_BAND = 150;
    private static final int TEMPO = 20;
    private static final int CENTRE = 10;
    private static final int[] CENTRE_SQUARES = {27, 28, 35, 36}; // d4, e4, d5, e5

    private TestPositionModel() {
    }

    /** Works as a {@code PredictionService.Classifier}. */
    public static EvaluationResult evaluate(String fen) {
        return evaluate(Board.parse(fen));
    }

    public static EvaluationResult evaluate(Board board) {
        int score = board.materialBalance() * 100;
        score += centreControl(board, true) * CENTRE;
        score -= centreControl(board, false) * CENTRE;
        score += board.whiteToMove() ? TEMPO : -TEMPO;

        Advantage label = score >= NEUTRAL_BAND ? Advantage.WHITE
                : score <= -NEUTRAL_BAND ? Advantage.BLACK
                : Advantage.NEUTRAL;
        return EvaluationResult.ok(label, MODEL_VERSION);
    }

    private static int centreControl(Board board, boolean white) {
        int count = 0;
        for (int square : CENTRE_SQUARES) {
            char occupant = board.pieceAt(square);
            if (occupant != ' ' && Character.isUpperCase(occupant) == white) {
                char kind = Character.toLowerCase(occupant);
                if (kind == 'p' || kind == 'n' || kind == 'b') {
                    count++;
                    continue;
                }
            }
            if (board.attacked(square, white)) {
                count++;
            }
        }
        return count;
    }
}
