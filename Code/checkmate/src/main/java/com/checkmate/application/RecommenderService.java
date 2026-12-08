package com.checkmate.application;

import com.checkmate.model.Advantage;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.Recommendation;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Suggests moves by looking one move ahead (Figures B5, S4, C4).
 *
 * Each legal move is played on a copy of the position, the new position goes to the classifier, and
 * the moves that leave the side to move ahead are suggested. It works for any position, and the
 * screens ask for it from Match history. Positions the classifier cannot judge are skipped, and a
 * position with no legal moves gives an empty list.
 */
public class RecommenderService {

    private final RulesAdapter rules;
    private final PredictionService predictor;

    public RecommenderService(RulesAdapter rules, PredictionService predictor) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.predictor = Objects.requireNonNull(predictor, "predictor");
    }

    /** True when a classifier is installed. Without one there is nothing to suggest. */
    public boolean hasModel() {
        return predictor.hasTrainedModel();
    }

    public List<Recommendation> recommend(Position position) {
        Objects.requireNonNull(position, "position");
        List<Move> legal = rules.legalMoves(position);
        if (legal.isEmpty()) {
            return List.of();
        }
        Advantage side = sideToMove(position);
        List<Recommendation> candidates = new ArrayList<>();
        for (Move move : legal) {
            Position resulting = rules.apply(position, move);
            EvaluationResult evaluation = predictor.predict(resulting.fen());
            if (evaluation == null || !evaluation.hasLabel()) {
                continue; // nothing to go on, so no suggestion
            }
            candidates.add(new Recommendation(move, resulting, evaluation));
        }
        return filterFavorable(candidates, side);
    }

    /**
     * Keeps the moves that leave the side to move ahead. If there are none, moves that keep the
     * position balanced are offered instead, because "nothing is clearly good here" is still useful.
     */
    private List<Recommendation> filterFavorable(List<Recommendation> candidates, Advantage sideToMove) {
        List<Recommendation> favorable = new ArrayList<>();
        for (Recommendation candidate : candidates) {
            if (candidate.favors(sideToMove)) {
                favorable.add(candidate);
            }
        }
        if (!favorable.isEmpty()) {
            return favorable;
        }
        List<Recommendation> neutral = new ArrayList<>();
        for (Recommendation candidate : candidates) {
            if (candidate.favors(Advantage.NEUTRAL)) {
                neutral.add(candidate);
            }
        }
        return neutral;
    }

    private Advantage sideToMove(Position position) {
        return rules.sideToMove(position);
    }
}
