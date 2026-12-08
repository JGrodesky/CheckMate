package com.checkmate.ui;

import com.checkmate.application.RulesAdapter;
import com.checkmate.model.Move;
import com.checkmate.model.ReplayBranch;
import com.checkmate.model.ReviewSnapshot;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * The screen for trying an alternative line in a saved game.
 *
 * The branch is its own object with its own file, so playing here never changes the original game.
 * The banner across the top says so, and "Return to original" goes back to the saved line.
 */
public final class ReviewView extends ReviewPanel {

    private final JButton backButton = Theme.primaryButton("Return to original");
    private final JButton suggestButton = Theme.secondaryButton("Suggested moves");
    private final GuidanceController guidance;
    private final Banner banner = new Banner();

    private ReviewController controller;
    private UUID activeBranchId;
    /** The original ply this branch replaced; "Return to original" goes back to it. */
    private int branchSourcePly;

    public ReviewView(RulesAdapter rules, GuidanceController guidance) {
        super(rules);
        this.guidance = guidance;
        setHeader("Alternative line", "");
        backButton.addActionListener(e -> returnToOriginal());
        suggestButton.addActionListener(e -> askForSuggestions());
        actions.add(backButton);
        actions.add(suggestButton);

        board.setMoveListener(this::playOnBoard);
        addBanner(banner);
    }

    void setController(ReviewController controller) {
        this.controller = controller;
    }

    /** Id of the branch being shown, or null when the original game is on screen. */
    public UUID activeBranchId() {
        return activeBranchId;
    }

    /**
     * Drops the branch and puts this screen back into original mode. The controller calls it when
     * going back to the saved game, so the next visit cannot carry on a line the player left.
     */
    public void clearBranch() {
        activeBranchId = null;
        branchSourcePly = 0;
        board.setInteractive(false);
        banner.setVisible(false);
        updateActionState();
        repaint();
    }

    /** Shows a branch and lets the player continue it on the board. */
    public void showBranch(ReplayBranch branch) {
        activeBranchId = branch.branchId();
        branchSourcePly = branch.sourcePly();
        board.setInteractive(true);
        render(branch.snapshot());
    }

    @Override
    public void render(ReviewSnapshot snapshot) {
        activeBranchId = snapshot.branchId();
        if (snapshot.onBranch()) {
            // A branch snapshot carries the ply it replaced, not the ply it has reached.
            branchSourcePly = snapshot.selectedPly();
        }
        load(snapshot);

        // A branch always shows its latest position; the snapshot's ply is only a starting hint.
        if (!moves.isEmpty()) {
            selectedPly = moves.size();
            applySelection();
        }

        board.setInteractive(activeBranchId != null);
        banner.setVisible(activeBranchId != null);
        // snapshot.selectedPly carries the move this branch replaced.
        banner.update("Alternative line from move " + snapshot.selectedPly()
                + " \u2014 the original game is unchanged");
        setHeader(activeBranchId == null ? "Original game" : "Alternative line",
                activeBranchId == null
                        ? "The saved game, unchanged."
                        : "Original game unchanged \u00b7 " + moves.size()
                                + (moves.size() == 1 ? " move" : " moves") + " in this line");
        updateActionState();
        revalidate();
        repaint();
    }

    private void updateActionState() {
        boolean onBranch = activeBranchId != null && controller != null;
        backButton.setEnabled(onBranch);
        suggestButton.setEnabled(onBranch);
    }

    private void playOnBoard(Move move) {
        if (controller != null && activeBranchId != null) {
            controller.submitAlternative(activeBranchId, move);
        }
    }

    /**
     * Goes back to the saved game at the move this branch replaced.
     *
     * The ply to go back to is the branch's source ply, not the length of the alternative line. After
     * three alternative moves the original game is no longer, and using ply 3 would land on a
     * different position from the one the player left.
     */
    void returnToOriginal() {
        if (controller != null && snapshot != null && branchSourcePly > 0) {
            controller.returnToOriginal(snapshot.originalGameId(), branchSourcePly);
        }
    }

    /** The original ply "Return to original" restores; package-private for the flow test. */
    int returnPly() {
        return branchSourcePly;
    }

    private void askForSuggestions() {
        if (controller == null || snapshot == null || activeBranchId == null) {
            return;
        }
        Move move = SuggestionDialog.choose(this, guidance, rules, snapshot.originalGameId(),
                positionAt(moves.size()));
        if (move != null) {
            controller.submitAlternative(activeBranchId, move);
        }
    }

    /** Gold strip across the top that shows you are off the saved line. */
    private static final class Banner extends JPanel {
        private final JLabel text = new JLabel();

        Banner() {
            setOpaque(false);
            setLayout(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
            text.setFont(Theme.regular(12));
            text.setForeground(new java.awt.Color(0xF0DFB8));
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            c.insets = new Insets(0, 0, 0, 0);
            add(text, c);
        }

        void update(String message) {
            text.setText(message);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 44);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
            Theme.fillCard(g, 0, 0, getWidth(), getHeight(), new java.awt.Color(0x2A2214));
            Theme.strokeCard(g, 0, 0, getWidth(), getHeight(), Theme.ACCENT_DIM);
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
