package com.checkmate.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.UIManager;

/**
 * The look of the app in one place: colours, fonts and a few painting helpers.
 *
 * There are few colours: a dark navy background, slightly lighter cards, one gold accent for what
 * the player should notice and muted blue-grey for secondary text. Keeping them all here keeps the
 * screens looking the same.
 */
public final class Theme {

    // Backgrounds and lines
    public static final Color BG = new Color(0x0F1626);
    public static final Color SURFACE = new Color(0x182338);
    public static final Color SURFACE_ALT = new Color(0x121C2E);
    public static final Color BORDER = new Color(0x28374F);
    public static final Color TRACK = new Color(0x223047);

    // Text
    public static final Color TEXT = new Color(0xE8EDF5);
    public static final Color MUTED = new Color(0x8FA0B8);
    public static final Color FAINT = new Color(0x64748B);

    // Accents
    public static final Color ACCENT = new Color(0xC8A45C);
    public static final Color ACCENT_DIM = new Color(0x6B5A34);
    public static final Color WHITE_SIDE = new Color(0xE8EDF5);
    public static final Color BLACK_SIDE = new Color(0x9FB3CE);
    public static final Color DANGER = new Color(0xD97757);
    public static final Color GOOD = new Color(0x6FB58A);

    // Board
    public static final Color LIGHT_SQUARE = new Color(0xEADFC8);
    public static final Color DARK_SQUARE = new Color(0x9C7B57);
    public static final Color BOARD_EDGE = new Color(0x33261C);
    public static final Color WHITE_PIECE = new Color(0xFFFCF2);
    public static final Color WHITE_PIECE_EDGE = new Color(0x2A221A);
    public static final Color BLACK_PIECE = new Color(0x26221E);
    public static final Color BLACK_PIECE_EDGE = new Color(0xE4D8C2);

    private static final String[] PREFERRED_FAMILIES = {
        "Inter", "Segoe UI", "Helvetica Neue", "SF Pro Text", "Noto Sans", "DejaVu Sans", "SansSerif"
    };

    private static final String[] SYMBOL_FAMILIES = {
        "Segoe UI Symbol", "Noto Sans Symbols 2", "Apple Symbols", "DejaVu Sans", "SansSerif"
    };

    private static String uiFamily;
    private static String symbolFamily;

    private Theme() {
    }

    /** Sets the colours, fonts and tooltip style used by the standard Swing components. */
    public static void install() {
        UIManager.put("Panel.background", BG);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ToolTip.background", SURFACE);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("ScrollPane.background", BG);
        UIManager.put("Viewport.background", BG);
        UIManager.put("ScrollBar.thumb", TRACK);
        UIManager.put("ScrollBar.track", BG);
        UIManager.put("ScrollBar.width", 10);
    }

    // ------------------------------------------------------------------ fonts

    public static Font regular(int size) {
        return new Font(uiFamily(), Font.PLAIN, size);
    }

    public static Font medium(int size) {
        return new Font(uiFamily(), Font.PLAIN, size);
    }

    public static Font bold(int size) {
        return new Font(uiFamily(), Font.BOLD, size);
    }

    /** Letter-spaced small caps used for section headings. */
    public static Font label(int size) {
        return new Font(uiFamily(), Font.BOLD, size);
    }

    /** Font that can draw chess glyphs; falls back to whatever the system provides. */
    public static Font symbols(float size) {
        return new Font(symbolFamily(), Font.PLAIN, Math.max(1, Math.round(size)));
    }

    private static String uiFamily() {
        if (uiFamily == null) {
            uiFamily = firstAvailable(PREFERRED_FAMILIES);
        }
        return uiFamily;
    }

    private static String symbolFamily() {
        if (symbolFamily == null) {
            symbolFamily = firstAvailable(SYMBOL_FAMILIES);
        }
        return symbolFamily;
    }

    private static String firstAvailable(String[] candidates) {
        Set<String> installed = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String candidate : candidates) {
            if (installed.contains(candidate)) {
                return candidate;
            }
        }
        return Font.SANS_SERIF;
    }

    // --------------------------------------------------------------- painting

    /** Turns on the smoothing every custom-painted component wants. */
    public static Graphics2D prepare(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    /** Fills a rounded rectangle card. */
    public static void fillCard(Graphics2D g, double x, double y, double w, double h, Color fill) {
        Shape shape = new RoundRectangle2D.Double(x, y, w, h, 18, 18);
        g.setColor(fill);
        g.fill(shape);
    }

    /** Draws the thin outline used around cards and pills. */
    public static void strokeCard(Graphics2D g, double x, double y, double w, double h, Color line) {
        g.setColor(line);
        g.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, w - 1, h - 1, 18, 18));
    }

    /** A chip: small rounded rectangle with text, used for labels and statuses. */
    public static void chip(Graphics2D g, String text, int x, int y, Color fill, Color ink) {
        Font font = bold(11);
        g.setFont(font);
        int width = g.getFontMetrics().stringWidth(text) + 18;
        int height = 20;
        g.setColor(fill);
        g.fill(new RoundRectangle2D.Double(x, y, width, height, height, height));
        g.setColor(ink);
        g.drawString(text, x + 9, y + 14);
    }

    /** Colour that represents a side of the board in tables and charts. */
    public static Color forSide(boolean white) {
        return white ? WHITE_SIDE : BLACK_SIDE;
    }

    /** Colour for an advantage label. */
    public static Color forAdvantage(com.checkmate.model.Advantage label) {
        return switch (label) {
            case WHITE -> WHITE_SIDE;
            case BLACK -> BLACK_SIDE;
            case NEUTRAL -> MUTED;
        };
    }

    // ---------------------------------------------------------------- buttons

    public static JButton primaryButton(String text) {
        JButton button = baseButton(text);
        button.setBackground(ACCENT);
        button.setForeground(new Color(0x1A1409));
        button.putClientProperty("style", "primary");
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = baseButton(text);
        button.setBackground(SURFACE);
        button.setForeground(TEXT);
        return button;
    }

    private static JButton baseButton(String text) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = prepare((java.awt.Graphics2D) g.create());
                boolean primary = "primary".equals(getClientProperty("style"));
                Color fill = getModel().isRollover()
                        ? (primary ? ACCENT.brighter() : TRACK)
                        : getBackground();
                g2.setColor(fill);
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
                if (!primary) {
                    g2.setColor(BORDER);
                    g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 12, 12));
                }
                g2.setFont(bold(13));
                g2.setColor(getForeground());
                java.awt.FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), x, y);
                g2.dispose();
            }
        };
        button.setFont(bold(13));
        button.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(false);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }
}
