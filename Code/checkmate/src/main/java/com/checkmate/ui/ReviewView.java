package com.checkmate.ui;

import com.checkmate.model.ReplayBranch;
import com.checkmate.model.ReviewSnapshot;
import java.util.UUID;

/**
 * Displays a branch and Return to original; rendering an original snapshot clears
 * activeBranchId and identifies original mode.
 */
public class ReviewView extends ReviewPanel {

    private UUID activeBranchId; // optional (null in original mode)

    public void showBranch(ReplayBranch branch) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }

    @Override
    public void render(ReviewSnapshot snapshot) {
        throw new UnsupportedOperationException("TODO: not implemented yet");
    }
}
