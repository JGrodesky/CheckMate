package com.checkmate.application;

import com.checkmate.data.MatchRepository;
import com.checkmate.model.EvaluationResult;
import com.checkmate.model.GameSession;
import com.checkmate.model.Move;
import com.checkmate.model.MoveRecord;
import com.checkmate.model.Position;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.ReviewSnapshot;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Lets a player try a different move at any point of a finished game.
 *
 * A branch has its own id and its own file. The original game is only read here, never written, so
 * trying another move cannot overwrite the game being studied.
 */
public class ReplayService {

    private final Map<UUID, ReplayBranch> branches = new HashMap<>();
    private final PredictionService predictor;
    private final RulesAdapter rules;
    private final MatchRepository repository;

    public ReplayService(PredictionService predictor, RulesAdapter rules, MatchRepository repository) {
        this.predictor = Objects.requireNonNull(predictor, "predictor");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    /**
     * Starts an alternative line at the position before the move at sourcePly. The branch begins
     * with the evaluation that position already had, so the first alternative is compared with the
     * same judgement the original move was.
     *
     * @throws IllegalArgumentException if the game has no move with that ply
     */
    public ReplayBranch createBranch(GameSession game, int sourcePly) {
        Objects.requireNonNull(game, "game");
        if (sourcePly < 1 || sourcePly > game.plyCount()) {
            throw new IllegalArgumentException(
                    "There is no move " + sourcePly + " in this game (it has " + game.plyCount() + ").");
        }
        MoveRecord original = game.moves().get(sourcePly - 1);
        Position base = original.before();
        ReplayBranch branch = new ReplayBranch(game.gameId(), sourcePly, base, original.beforeEval());
        branches.put(branch.branchId(), branch);
        return branch;
    }

    /**
     * Plays an alternative move in a branch, saves the branch and returns what to draw next.
     *
     * @throws IllegalArgumentException if the branch is unknown or the move is not legal there
     */
    public ReviewSnapshot playAlternative(UUID branchId, Move move) {
        ReplayBranch branch = branch(branchId);
        Objects.requireNonNull(move, "move");
        Position before = branch.current();
        Position after = rules.apply(before, move); // an illegal move throws here, before anything changes
        EvaluationResult next = predictor.predict(after.fen());
        MoveRecord record = MoveRecord.create(branch.moves().size() + 1, move, before, after,
                branch.currentEval(), next);
        branch.append(record);
        repository.saveBranch(branch);
        return branch.snapshot();
    }

    /**
     * The position after the original move at ply, for "Return to original". The game is read from
     * disk, so this also proves the original is still as it was.
     *
     * @throws IllegalArgumentException if the game or the ply does not exist
     */
    public Position returnToOriginal(UUID gameId, int ply) {
        GameSession game = repository.load(gameId);
        if (ply < 1 || ply > game.plyCount()) {
            throw new IllegalArgumentException(
                    "There is no move " + ply + " in this game (it has " + game.plyCount() + ").");
        }
        return game.moves().get(ply - 1).after();
    }

    /** The branch with this id, if it was created or loaded in this run. */
    public ReplayBranch branch(UUID branchId) {
        ReplayBranch branch = branches.get(branchId);
        if (branch == null) {
            throw new IllegalArgumentException("Unknown alternative line " + branchId);
        }
        return branch;
    }

    /** Opens a saved branch, for example after restarting the app. */
    public ReplayBranch loadBranch(UUID branchId) {
        ReplayBranch branch = repository.loadBranch(branchId);
        branches.put(branchId, branch);
        return branch;
    }
}
