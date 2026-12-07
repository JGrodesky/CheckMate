package com.checkmate.ui;

import com.checkmate.application.HintBudget;
import com.checkmate.application.HintService;
import com.checkmate.application.RecommenderService;
import com.checkmate.model.Move;
import com.checkmate.model.Position;
import com.checkmate.model.Recommendation;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Sits between the screens and the two kinds of help: legal hints and recommendations.
 *
 * The two are separate calls. A hint is a few random legal moves for a game that is being played,
 * it costs nothing to produce, each player gets three requests per game, and every request is
 * logged for the usability study. A recommendation asks the classifier to judge every legal reply,
 * and only the match history screens ask for it.
 */
public final class GuidanceController {

    /** A hint request returns at most three moves, which is the limit the service allows. */
    public static final int DEFAULT_HINT_LIMIT = HintService.MAX_LIMIT;

    private final HintService hints;
    private final RecommenderService recommender;
    private final HintBudget budget = new HintBudget();
    private String requestPositionId;

    public GuidanceController(HintService hints, RecommenderService recommender) {
        this.hints = Objects.requireNonNull(hints, "hints");
        this.recommender = Objects.requireNonNull(recommender, "recommender");
    }

    /**
     * Up to three unranked legal moves for the player to think about.
     *
     * Each side may ask three times per game. A request with none left changes nothing and throws
     * {@link IllegalStateException}, which the play screen shows as a short notice.
     *
     * @throws IllegalStateException if the side to move has used all of its requests
     */
    public List<Move> requestLegalHints(UUID sessionId, Position position) {
        boolean white = HintBudget.whiteToMove(position);
        if (budget.remaining(sessionId, white) == 0) {
            throw new IllegalStateException(
                    "No hints left for " + (white ? "White" : "Black") + " in this game.");
        }
        requestPositionId = position.positionId();
        List<Move> moves = hints.legalHints(sessionId, position, DEFAULT_HINT_LIMIT);
        // With no legal moves there is nothing to hint at, so the request is not counted.
        if (!moves.isEmpty()) {
            budget.trySpend(sessionId, white);
        }
        return moves;
    }

    /** Requests the side to move in {@code position} still has in this game. */
    public int hintsRemaining(UUID sessionId, Position position) {
        return budget.remaining(sessionId, HintBudget.whiteToMove(position));
    }

    /** Gives both sides a full count again. GameController calls it when a new game starts. */
    public void resetHints(UUID sessionId) {
        budget.reset(sessionId);
    }

    /** Legal moves that the classifier expects to leave the side to move ahead. */
    public List<Recommendation> requestRecommendation(UUID sessionId, Position position) {
        Objects.requireNonNull(sessionId, "sessionId");
        requestPositionId = position.positionId();
        return recommender.recommend(position);
    }

    /** False until a classifier is installed. The screens say so instead of showing an empty list. */
    public boolean canRecommend() {
        return recommender.hasModel();
    }

    /** Id of the position the last hint or recommendation was asked for, or null before the first one. */
    public String requestPositionId() {
        return requestPositionId;
    }
}
