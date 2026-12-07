package com.checkmate;

import com.checkmate.application.GameService;
import com.checkmate.application.HintService;
import com.checkmate.application.HistoryService;
import com.checkmate.application.PredictionService;
import com.checkmate.application.RecommenderService;
import com.checkmate.application.ReplayService;
import com.checkmate.application.RulesAdapter;
import com.checkmate.data.HintUsageLog;
import com.checkmate.data.MatchRepository;
import com.checkmate.ui.GamePanel;
import com.checkmate.ui.GuidanceController;
import com.checkmate.ui.HistoryPanel;
import com.checkmate.ui.HistoryView;
import com.checkmate.ui.ReviewController;
import com.checkmate.ui.ReviewView;
import com.checkmate.ui.Theme;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.nio.file.Path;
import java.util.UUID;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JFrame;
import java.awt.Component;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point. It creates every object once, wires them together and shows the window.
 *
 * Everything below the UI is created here and handed down through constructors. That keeps the
 * layers pointing one way: screens use services, services use the model and the data layer, and
 * nothing points back up.
 *
 * Run it with an optional storage folder:
 * <pre>java -cp target/classes com.checkmate.CheckMateApp /path/to/storage</pre>
 * Without an argument it stores games in {@code ~/.checkmate}.
 */
public final class CheckMateApp {

    private static final String CARD_PLAY = "play";
    private static final String CARD_HISTORY = "history";

    private final JFrame frame = new JFrame("Check-Mate");
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);

    private final GamePanel gamePanel;
    private final HistoryPanel historyPanel;
    private final JToggleButton playNav;
    private final JToggleButton historyNav;

    private CheckMateApp(Path storageRoot) {
        Theme.install();

        // ---- data layer
        MatchRepository repository = new MatchRepository(storageRoot);
        HintUsageLog usage = new HintUsageLog(storageRoot.resolve("hint-usage.csv"));

        // ---- application layer
        RulesAdapter rules = new RulesAdapter();
        // Picks up the trained classifier if it is on the class path, otherwise predictions stay
        // unavailable and everything else still works. Nothing here changes when the model arrives.
        PredictionService predictor = PredictionService.withInstalledModel();
        HistoryService history = new HistoryService(repository);
        GameService games = new GameService(rules, predictor, history);
        RecommenderService recommender = new RecommenderService(rules, predictor);
        HintService hints = new HintService(rules, usage);
        ReplayService replay = new ReplayService(predictor, rules, repository);

        // ---- UI layer
        GuidanceController guidance = new GuidanceController(hints, recommender);
        HistoryView historyView = new HistoryView(rules, guidance);
        ReviewView reviewView = new ReviewView(rules, guidance);
        ReviewController reviewController =
                new ReviewController(history, replay, historyView, reviewView);
        historyPanel = new HistoryPanel(reviewController, historyView, reviewView);
        gamePanel = new GamePanel(games, rules, guidance);

        playNav = navButton("Play", e -> showPlay());
        historyNav = navButton("Match history", e -> showHistory());
        ButtonGroup group = new ButtonGroup();
        group.add(playNav);
        group.add(historyNav);

        gamePanel.setReviewHandler(this::reviewGame);

        buildWindow(storageRoot);
        showPlay();
        gamePanel.startNewGame();
    }

    private void buildWindow(Path storageRoot) {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1180, 820));
        frame.setSize(new Dimension(1360, 900));

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(buildHeader(storageRoot), BorderLayout.NORTH);

        screens.setOpaque(false);
        screens.setBorder(BorderFactory.createEmptyBorder(18, 24, 20, 24));
        screens.add(gamePanel, CARD_PLAY);
        screens.add(historyPanel, CARD_HISTORY);
        root.add(screens, BorderLayout.CENTER);

        frame.setContentPane(root);
        frame.setLocationRelativeTo(null);
    }

    private JPanel buildHeader(Path storageRoot) {
        JPanel header = new JPanel(new GridBagLayout());
        header.setBackground(Theme.SURFACE_ALT);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;

        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new javax.swing.BoxLayout(brand, javax.swing.BoxLayout.Y_AXIS));

        JLabel name = new JLabel("CHECK \u00b7 MATE");
        name.setFont(Theme.bold(19));
        name.setForeground(Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagline = new JLabel("Play on one device \u00b7 analysis in the archive \u00b7 "
                + storageRoot);
        tagline.setFont(Theme.regular(11));
        tagline.setForeground(Theme.MUTED);
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        brand.add(name);
        brand.add(tagline);
        header.add(brand, c);

        GridBagConstraints nav = new GridBagConstraints();
        nav.gridx = 1;
        nav.anchor = GridBagConstraints.EAST;
        nav.insets = new Insets(0, 8, 0, 0);
        header.add(playNav, nav);
        nav.gridx = 2;
        header.add(historyNav, nav);
        return header;
    }

    private JToggleButton navButton(String text, ActionListener action) {
        JToggleButton button = new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
                if (isSelected() || getModel().isRollover()) {
                    g.setColor(isSelected() ? Theme.TRACK : new java.awt.Color(0x1B283D));
                    g.fill(new java.awt.geom.RoundRectangle2D.Double(0, 0, getWidth(), getHeight(),
                            10, 10));
                }
                g.setFont(Theme.label(13));
                g.setColor(isSelected() ? Theme.TEXT : Theme.MUTED);
                java.awt.FontMetrics fm = g.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g.drawString(getText(), x, y);
                if (isSelected()) {
                    g.setColor(Theme.ACCENT);
                    g.fillRoundRect(x, getHeight() - 5, fm.stringWidth(getText()), 2, 2, 2);
                }
                g.dispose();
            }
        };
        button.setFont(Theme.label(13));
        button.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.addActionListener(action);
        return button;
    }

    // ----------------------------------------------------------------- screens

    private void showPlay() {
        cards.show(screens, CARD_PLAY);
        playNav.setSelected(true);
    }

    private void showHistory() {
        cards.show(screens, CARD_HISTORY);
        historyNav.setSelected(true);
        historyPanel.refresh();
    }

    /** Goes from the end-of-game panel straight to the review of that game. */
    private void reviewGame(UUID gameId) {
        cards.show(screens, CARD_HISTORY);
        historyNav.setSelected(true);
        historyPanel.refresh();
        historyPanel.openGame(gameId);
    }

    public static void main(String[] args) {
        Path storage = args.length > 0
                ? Path.of(args[0])
                : Path.of(System.getProperty("user.home"), ".checkmate");
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // Not important, the app paints most of its own components anyway.
        }
        SwingUtilities.invokeLater(() -> {
            try {
                new CheckMateApp(storage).frame.setVisible(true);
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "Check-Mate could not start.\n\n" + e.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
