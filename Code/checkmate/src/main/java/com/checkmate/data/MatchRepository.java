package com.checkmate.data;

import com.checkmate.model.GameSession;
import com.checkmate.model.GameSummary;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.SaveResult;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/** Reads and writes local match files; saving a branch never replaces its original game. */
public class MatchRepository {

    private Path storageRoot;

    public SaveResult save(GameSession game) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public GameSession load(UUID gameId) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public List<GameSummary> list() {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    public SaveResult saveBranch(ReplayBranch branch) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
