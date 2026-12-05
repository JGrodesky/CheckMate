package com.checkmate.ui;

import com.checkmate.application.HintService;
import com.checkmate.application.RecommenderService;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.Recommendation;
import java.util.List;
import java.util.UUID;

/** Handles requests for legal hints and move recommendations. */
public class GuidanceController {

    private HintService hints;
    private RecommenderService recommender;
    private String requestPositionId;

    public List<Move> requestLegalHints(UUID sessionId, Position position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public List<Recommendation> requestRecommendation(UUID sessionId, Position position) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
