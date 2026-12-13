package com.checkmate.ui;

import com.checkmate.model.GameStatus;
import com.checkmate.model.GameSummary;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;

/**
 * Match history: the list of saved games on the left and the review screens on the right.
 *
 * The classifier's opinion is shown here and not on the play screen, because two people sharing one
 * screen cannot hide a prediction from each other during a game. What is shown comes from what was
 * stored with each move, apart from the suggestions a player asks for.
 */
public final class HistoryPanel extends JPanel implements ReviewController.Screens {

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("d MMM, HH:mm").withZone(ZoneId.systemDefault());

    private static final String CARD_ORIGINAL = "original";
    private static final String CARD_BRANCH = "branch";

    private final ReviewController controller;
    private final HistoryView historyView;
    private final ReviewView reviewView;

    private final CardLayout cards = new CardLayout();
    private final JPanel stage = new JPanel(cards);
    private final JPanel gameList = new GameList();
    private final JLabel countLabel = new JLabel(" ");
    private final JButton deleteAllButton = Theme.secondaryButton("Delete all games");
    private final Map<UUID, GameRow> rows = new LinkedHashMap<>();

    private UUID openGameId;

    public HistoryPanel(ReviewController controller, HistoryView historyView, ReviewView reviewView) {
        this.controller = controller;
        this.historyView = historyView;
        this.reviewView = reviewView;

        setOpaque(false);
        setLayout(new BorderLayout(20, 0));
        add(buildSidebar(), BorderLayout.WEST);

        stage.setOpaque(false);
        stage.add(historyView, CARD_ORIGINAL);
        stage.add(reviewView, CARD_BRANCH);
        add(stage, BorderLayout.CENTER);

        controller.setScreens(this);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(292, 600));

        JPanel header = new JPanel(new GridBagLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Match history");
        title.setFont(Theme.bold(22));
        title.setForeground(Theme.TEXT);

        countLabel.setFont(Theme.regular(12));
        countLabel.setForeground(Theme.MUTED);

        JButton refresh = Theme.secondaryButton("Refresh");
        refresh.setFont(Theme.label(11));
        refresh.addActionListener(e -> refresh());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title, BorderLayout.WEST);
        top.add(refresh, BorderLayout.EAST);

        deleteAllButton.setFont(Theme.label(11));
        deleteAllButton.addActionListener(e -> deleteAllGames());
        deleteAllButton.setToolTipText("Remove every saved game and its alternative lines");

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        header.add(top, c);

        c.gridy = 1;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(0, 0, 0, 0);
        header.add(countLabel, c);

        c.gridy = 2;
        c.insets = new Insets(6, 0, 0, 0);
        header.add(deleteAllButton, c);

        c.gridy = 3;
        c.weighty = 1;
        c.insets = new Insets(0, 0, 0, 0);
        header.add(Box.createVerticalStrut(10), c);

        sidebar.add(header, BorderLayout.NORTH);

        gameList.setOpaque(false);
        gameList.setLayout(new BoxLayout(gameList, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(gameList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        sidebar.add(scroll, BorderLayout.CENTER);
        return sidebar;
    }

    // ------------------------------------------------------------------- data

    /** Reloads the list of saved games. It can be called every time the screen is shown. */
    public void refresh() {
        List<GameSummary> games;
        try {
            games = controller.openHistory();
        } catch (RuntimeException e) {
            showError("The saved games could not be listed.", e);
            return;
        }
        rows.clear();
        gameList.removeAll();
        for (GameSummary game : games) {
            GameRow row = new GameRow(game);
            rows.put(game.gameId(), row);
            gameList.add(row);
            gameList.add(Box.createVerticalStrut(8));
        }
        if (games.isEmpty()) {
            JLabel empty = new JLabel("<html><body style='width:220px'>No saved games yet. "
                    + "Play a game and it will appear here.</body></html>");
            empty.setFont(Theme.regular(12));
            empty.setForeground(Theme.MUTED);
            empty.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 0));
            gameList.add(empty);
        }
        countLabel.setText(games.size() + (games.size() == 1 ? " game stored" : " games stored"));
        highlight();
        gameList.revalidate();
        gameList.repaint();

        if (openGameId != null && !rows.containsKey(openGameId)) {
            openGameId = null;
        }
        if (openGameId == null && !games.isEmpty()) {
            openGame(games.get(0).gameId());
        } else if (games.isEmpty()) {
            historyView.showEmpty();
        }
    }

    /** Opens a specific game, from the list or from the end-of-game overlay. */
    public void openGame(UUID gameId) {
        try {
            controller.selectGame(gameId);
            openGameId = gameId;
            highlight();
        } catch (IllegalStateException e) {
            showError("That game file is damaged and could not be opened.", e);
        } catch (IllegalArgumentException e) {
            showError("That game could not be found.", e);
        }
    }

    private void highlight() {
        for (Map.Entry<UUID, GameRow> entry : rows.entrySet()) {
            entry.getValue().setSelected(entry.getKey().equals(openGameId));
        }
    }

    private void showError(String message, RuntimeException e) {
        JOptionPane.showMessageDialog(this, message + "\n\n" + e.getMessage(),
                "Match history", JOptionPane.ERROR_MESSAGE);
    }

    // --------------------------------------------------------------- switching

    @Override
    public void showOriginal() {
        cards.show(stage, CARD_ORIGINAL);
    }

    @Override
    public void showBranch() {
        cards.show(stage, CARD_BRANCH);
    }

    /** Asks for a new name and stores it. */
    private void renameGame(GameSummary summary) {
        String current = summary.title() == null ? "" : summary.title();
        String typed = (String) JOptionPane.showInputDialog(this,
                "Name this saved game. Leave it empty to go back to the automatic name.",
                "Rename saved game", JOptionPane.PLAIN_MESSAGE, null, null, current);
        if (typed == null) {
            return;
        }
        try {
            controller.renameGame(summary.gameId(), typed);
        } catch (RuntimeException e) {
            showError("That game could not be renamed.", e);
            return;
        }
        refresh();
    }

    /** Confirms and removes one game. */
    private void deleteGame(GameSummary summary) {
        String name = summary.displayName();
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete " + name + " and its alternative lines?\nThis cannot be undone.",
                "Delete saved game", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.deleteGame(summary.gameId());
        } catch (RuntimeException e) {
            showError("That game could not be deleted.", e);
            return;
        }
        if (summary.gameId().equals(openGameId)) {
            openGameId = null;
        }
        refresh();
    }

    /** Confirms and removes every saved game. */
    private void deleteAllGames() {
        if (rows.isEmpty()) {
            return;
        }
        int count = rows.size();
        int choice = JOptionPane.showConfirmDialog(this,
                "Delete all " + count + (count == 1 ? " saved game" : " saved games")
                        + " and their alternative lines?\nThis cannot be undone.",
                "Delete all games", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.deleteAllGames();
        } catch (RuntimeException e) {
            showError("The saved games could not be deleted.", e);
            return;
        }
        openGameId = null;
        refresh();
    }

    /**
     * The small pencil and cross on a saved game. They are drawn here and not typed as symbols,
     * because not every system has a font with those symbols and a missing one shows as an empty box.
     */
    private static final class RowIcon implements Icon {
        private static final int SIZE = 16;
        private final boolean cross;

        RowIcon(boolean cross) {
            this.cross = cross;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
            g.setColor(Theme.FAINT);
            if (cross) {
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, y + 4, x + 12, y + 12);
                g.drawLine(x + 12, y + 4, x + 4, y + 12);
            } else {
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 6, y + 10, x + 12, y + 4);
                g.setStroke(new BasicStroke(1.2f));
                g.fillPolygon(new int[] {x + 3, x + 4, x + 7}, new int[] {y + 13, y + 9, y + 12}, 3);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }

    /**
     * The column of saved games. It follows the width of the scroll pane, so a long title is cut
     * short in its row and the list never gets a sideways scroll bar.
     */
    private static final class GameList extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(visible.height - 32, 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** One clickable card in the saved-games list. */
    private final class GameRow extends JPanel {
        private final GameSummary summary;
        private boolean selected;

        GameRow(GameSummary summary) {
            this.summary = summary;
            setOpaque(false);
            setLayout(new GridBagLayout());
            setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            // The whole name, for when the row has to cut it short.
            setToolTipText(summary.displayName());

            // First line: the name, then the rename and delete buttons. Second line: when it was
            // played, and on the right how it ended. Both text labels may be squeezed.
            JLabel head = new ClippedLabel(summary.displayName());
            head.setFont(Theme.label(13));
            head.setForeground(Theme.TEXT);

            String length = summary.duration() == null ? ""
                    : "  \u00b7  " + formatDuration(summary.duration());
            JLabel meta = new ClippedLabel(STAMP.format(summary.startTime()) + "  \u00b7  "
                    + summary.plyCount() + (summary.plyCount() == 1 ? " ply" : " plies") + length);
            meta.setFont(Theme.regular(11));
            meta.setForeground(Theme.MUTED);

            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = 0;
            c.weightx = 1;
            c.anchor = GridBagConstraints.WEST;
            c.fill = GridBagConstraints.HORIZONTAL;
            add(head, c);

            JButton rename = new JButton(new RowIcon(false));
            rename.setContentAreaFilled(false);
            rename.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
            rename.setFocusPainted(false);
            rename.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            rename.setToolTipText("Rename this saved game");
            rename.addActionListener(e -> renameGame(summary));
            GridBagConstraints pencil = new GridBagConstraints();
            pencil.gridx = 1;
            pencil.gridy = 0;
            pencil.anchor = GridBagConstraints.NORTHEAST;
            add(rename, pencil);

            JButton delete = new JButton(new RowIcon(true));
            delete.setContentAreaFilled(false);
            delete.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
            delete.setFocusPainted(false);
            delete.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            delete.setToolTipText("Delete this saved game");
            delete.addActionListener(e -> deleteGame(summary));
            GridBagConstraints kill = new GridBagConstraints();
            kill.gridx = 2;
            kill.gridy = 0;
            kill.anchor = GridBagConstraints.NORTHEAST;
            kill.insets = new Insets(0, 6, 0, 0);
            add(delete, kill);

            c.gridy = 1;
            c.insets = new Insets(2, 0, 0, 0);
            add(meta, c);

            JLabel status = new JLabel(summary.status().displayName());
            status.setFont(Theme.label(10));
            status.setForeground(statusColour(summary.status()));
            GridBagConstraints badge = new GridBagConstraints();
            badge.gridx = 1;
            badge.gridy = 1;
            badge.gridwidth = 2;
            badge.anchor = GridBagConstraints.EAST;
            badge.insets = new Insets(2, 6, 0, 0);
            add(status, badge);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    openGame(GameRow.this.summary.gameId());
                }

                @Override
                public void mouseEntered(MouseEvent e) {
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    repaint();
                }
            });
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        private Color statusColour(GameStatus status) {
            return switch (status) {
                case ACTIVE -> Theme.GOOD;
                case RESIGNED -> Theme.ACCENT;
                default -> Theme.MUTED;
            };
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
            Theme.fillCard(g, 0, 0, getWidth(), getHeight(), selected ? Theme.TRACK : Theme.SURFACE);
            Theme.strokeCard(g, 0, 0, getWidth(), getHeight(),
                    selected ? Theme.ACCENT : Theme.BORDER);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Playing time of a finished game: mm:ss below an hour, h:mm:ss above it. */
    static String formatDuration(java.time.Duration span) {
        long total = Math.max(0, span.getSeconds());
        long hours = total / 3600;
        long minutes = (total % 3600) / 60;
        long seconds = total % 60;
        return hours > 0
                ? String.format("%d:%02d:%02d", hours, minutes, seconds)
                : String.format("%02d:%02d", minutes, seconds);
    }
}
