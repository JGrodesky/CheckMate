package com.checkmate.application;

import com.checkmate.model.Advantage;
import com.checkmate.model.Position;
import com.checkmate.model.Recommendation;
import java.util.List;

/**
 * Looks one move ahead: applies each legal move to a copy of the board, classifies the resulting
 * position and recommends moves predicted in favor of the side to move (Figures B5, S4, C4).
 */
public class RecommenderService {

    private RulesAdapter rules;
    private PredictionService predictor;

    public List<Recommendation> recommend(Position position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    private List<Recommendation> filterFavorable(List<Recommendation> candidates, Advantage sideToMove) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    private Advantage sideToMove(Position position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
