package com.checkmate.ui;

import com.checkmate.application.Board;
import com.checkmate.application.RulesAdapter;
import com.checkmate.model.Move;
import com.checkmate.model.PieceType;
import com.checkmate.model.Position;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/**
 * Draws a chess position and, when it is interactive, turns clicks and drags into moves.
 *
 * The board does not decide by itself whether a move is legal. It only offers the squares that
 * {@link RulesAdapter} says are legal and then hands a {@link Move} to whoever is listening. That
 * keeps the rules in one place, and lets the review screens reuse the panel read-only.
 */
public final class BoardPanel extends JPanel {

    /** Called when the player finishes a move on the board. */
    public interface MoveListener {
        void moveChosen(Move move);
    }

    private static final int MARGIN = 26;

    private String fen = RulesAdapter.START_FEN;
    private boolean whiteAtBottom = true;
    private boolean interactive;
    private MoveListener listener;

    private int selected = -1;
    private List<int[]> targets = List.of();
    private int lastFrom = -1;
    private int lastTo = -1;
    private boolean inCheck;
    private int checkedKing = -1;

    private int pressSquare = -1;
    private Point dragPoint;
    private int hoverSquare = -1;
    private Move previewMove;

    public BoardPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(560, 560));
        setMinimumSize(new Dimension(320, 320));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onPress(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (pressSquare >= 0 && isOwnPiece(pressSquare)) {
                    dragPoint = e.getPoint();
                    hoverSquare = squareAt(e.getPoint());
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                onRelease(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                if (interactive) {
                    hoverSquare = squareAt(e.getPoint());
                    setCursor(hoverSquare >= 0 && isOwnPiece(hoverSquare)
                            ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                            : Cursor.getDefaultCursor());
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverSquare = -1;
                repaint();
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    // ------------------------------------------------------------------- API

    /** Shows a position with no last-move marker. */
    public void showPosition(Position position) {
        showPosition(position.fen(), null);
    }

    /** Shows a position, optionally highlighting the move that produced it. */
    public void showPosition(Position position, Move lastMove) {
        showPosition(position.fen(), lastMove);
    }

    public void showPosition(String fen, Move lastMove) {
        this.fen = fen;
        this.previewMove = null;
        this.lastFrom = -1;
        this.lastTo = -1;
        if (lastMove != null) {
            this.lastFrom = Board.index(lastMove.fromSquare());
            this.lastTo = Board.index(lastMove.toSquare());
        }
        clearSelection();
        refreshCheck();
        repaint();
    }

    /** Enables or disables clicking. Review screens show the board read-only by default. */
    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        if (!interactive) {
            clearSelection();
        }
        setCursor(interactive ? Cursor.getDefaultCursor() : Cursor.getDefaultCursor());
        repaint();
    }

    public void setMoveListener(MoveListener listener) {
        this.listener = listener;
    }

    /** Flips the board so Black is at the bottom. */
    public void setWhiteAtBottom(boolean whiteAtBottom) {
        this.whiteAtBottom = whiteAtBottom;
        repaint();
    }

    /**
     * Shows a move without playing it: both squares are tinted and an arrow joins them. The board
     * does not check legality here, because callers (hints, suggestions) already got the move from
     * the rules. It only paints and changes no state.
     */
    public void preview(Move move) {
        this.previewMove = move;
        clearSelection();
        repaint();
    }

    /** Removes the preview arrow, if any. */
    public void clearPreview() {
        if (previewMove != null) {
            previewMove = null;
            repaint();
        }
    }

    public void clearSelection() {
        selected = -1;
        targets = List.of();
        dragPoint = null;
        pressSquare = -1;
        repaint();
    }

    // ------------------------------------------------------------- interaction

    private void onPress(MouseEvent e) {
        if (!interactive) {
            return;
        }
        int square = squareAt(e.getPoint());
        if (square < 0) {
            return;
        }
        // Second click of a click-click move, or a drop after a drag.
        if (selected >= 0 && isTarget(square)) {
            completeMove(selected, square);
            return;
        }
        if (isOwnPiece(square)) {
            pressSquare = square;
            dragPoint = null;
            selectSquare(square);
        } else {
            pressSquare = -1;
            clearSelection();
        }
    }

    private void onRelease(MouseEvent e) {
        if (!interactive) {
            return;
        }
        int square = squareAt(e.getPoint());
        boolean wasDragging = dragPoint != null;
        dragPoint = null;
        if (!wasDragging || square < 0 || pressSquare < 0) {
            pressSquare = -1;
            repaint();
            return;
        }
        if (square != pressSquare && isTarget(square)) {
            completeMove(pressSquare, square);
        } else {
            pressSquare = -1;
            repaint();
        }
    }

    private void selectSquare(int square) {
        selected = square;
        List<int[]> moves = Board.parse(fen).legalMoves();
        List<int[]> fromThisSquare = new ArrayList<>();
        for (int[] move : moves) {
            if (move[0] == square) {
                fromThisSquare.add(move);
            }
        }
        targets = fromThisSquare;
        repaint();
    }

    private void completeMove(int from, int to) {
        int[] promotion = null;
        for (int[] move : targets) {
            if (move[0] == from && move[1] == to && move[2] != 0) {
                promotion = move;
                break;
            }
        }
        if (promotion != null) {
            PieceType piece = askPromotion();
            if (piece == null) {
                clearSelection();
                return;
            }
            deliver(new Move(Board.name(from), Board.name(to), piece));
            return;
        }
        deliver(new Move(Board.name(from), Board.name(to)));
    }

    private void deliver(Move move) {
        clearSelection();
        if (listener != null) {
            listener.moveChosen(move);
        }
    }

    /** Small dialog so a promotion asks which piece the player wants. */
    private PieceType askPromotion() {
        Object[] options = {"Queen", "Rook", "Bishop", "Knight"};
        int choice = JOptionPane.showOptionDialog(this,
                "Choose a piece for the promotion.",
                "Promotion",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);
        return switch (choice) {
            case 0 -> PieceType.QUEEN;
            case 1 -> PieceType.ROOK;
            case 2 -> PieceType.BISHOP;
            case 3 -> PieceType.KNIGHT;
            default -> null;
        };
    }

    private boolean isTarget(int square) {
        for (int[] move : targets) {
            if (move[1] == square) {
                return true;
            }
        }
        return false;
    }

    private boolean isOwnPiece(int square) {
        try {
            Board board = Board.parse(fen);
            char piece = board.pieceAt(square);
            return piece != ' ' && Character.isUpperCase(piece) == board.whiteToMove();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void refreshCheck() {
        inCheck = false;
        checkedKing = -1;
        try {
            Board board = Board.parse(fen);
            if (board.inCheck()) {
                inCheck = true;
                boolean white = board.whiteToMove();
                for (int square = 0; square < 64; square++) {
                    char piece = board.pieceAt(square);
                    if (piece == (white ? 'K' : 'k')) {
                        checkedKing = square;
                        break;
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            inCheck = false;
        }
    }

    // --------------------------------------------------------------- geometry

    private int squareSize() {
        int usable = Math.min(getWidth(), getHeight()) - 2 * MARGIN;
        return Math.max(16, usable / 8);
    }

    private int originX() {
        return (getWidth() - squareSize() * 8) / 2;
    }

    private int originY() {
        return (getHeight() - squareSize() * 8) / 2;
    }

    private Rectangle boundsOf(int square) {
        int size = squareSize();
        int col = square % 8;
        int row = square / 8;
        int x = originX() + (whiteAtBottom ? col : 7 - col) * size;
        int y = originY() + (whiteAtBottom ? 7 - row : row) * size;
        return new Rectangle(x, y, size, size);
    }

    private int squareAt(Point point) {
        int size = squareSize();
        int col = (point.x - originX()) / size;
        int row = (point.y - originY()) / size;
        if (col < 0 || col > 7 || row < 0 || row > 7) {
            return -1;
        }
        int file = whiteAtBottom ? col : 7 - col;
        int rank = whiteAtBottom ? 7 - row : row;
        return rank * 8 + file;
    }

    // --------------------------------------------------------------- painting

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = Theme.prepare((Graphics2D) graphics.create());
        int size = squareSize();
        int ox = originX();
        int oy = originY();
        int boardSize = size * 8;

        // A soft shadow so the board sits on the card.
        g.setColor(new Color(0, 0, 0, 70));
        g.fillRoundRect(ox - 4, oy + 6, boardSize + 8, boardSize + 6, 16, 16);

        g.setColor(Theme.BOARD_EDGE);
        g.fillRoundRect(ox - 10, oy - 10, boardSize + 20, boardSize + 20, 14, 14);

        drawSquares(g, ox, oy, size);
        drawCoordinates(g, ox, oy, size);
        drawHighlights(g, ox, oy, size);
        drawPieces(g, size);
        drawPreviewArrow(g, size);
        g.dispose();
    }

    private void drawSquares(Graphics2D g, int ox, int oy, int size) {
        for (int square = 0; square < 64; square++) {
            Rectangle r = boundsOf(square);
            boolean light = (square / 8 + square % 8) % 2 == 0;
            g.setColor(light ? Theme.LIGHT_SQUARE : Theme.DARK_SQUARE);
            g.fillRect(r.x, r.y, r.width, r.height);
        }
    }

    private void drawCoordinates(Graphics2D g, int ox, int oy, int size) {
        g.setFont(Theme.label(11));
        g.setColor(Theme.MUTED);
        for (int i = 0; i < 8; i++) {
            String file = String.valueOf((char) ('a' + (whiteAtBottom ? i : 7 - i)));
            int x = ox + i * size + size / 2 - g.getFontMetrics().stringWidth(file) / 2;
            g.drawString(file, x, oy + size * 8 + 18);

            String rank = String.valueOf(whiteAtBottom ? 8 - i : i + 1);
            int y = oy + i * size + size / 2 + 4;
            g.drawString(rank, ox - 18, y);
        }
    }

    private void drawHighlights(Graphics2D g, int ox, int oy, int size) {
        // Last move: a warm wash that stays under the pieces.
        for (int square : new int[] {lastFrom, lastTo}) {
            if (square >= 0) {
                Rectangle r = boundsOf(square);
                g.setColor(new Color(200, 164, 92, 70));
                g.fillRect(r.x, r.y, r.width, r.height);
            }
        }
        if (selected >= 0) {
            Rectangle r = boundsOf(selected);
            g.setColor(new Color(111, 181, 138, 90));
            g.fillRect(r.x, r.y, r.width, r.height);
            g.setColor(Theme.GOOD);
            g.setStroke(new BasicStroke(2f));
            g.drawRect(r.x + 1, r.y + 1, r.width - 2, r.height - 2);
        }
        if (inCheck && checkedKing >= 0) {
            Rectangle r = boundsOf(checkedKing);
            g.setColor(new Color(217, 119, 87, 90));
            g.fill(new Ellipse2D.Double(r.x + 2, r.y + 2, r.width - 4, r.height - 4));
        }
        if (hoverSquare >= 0 && interactive) {
            Rectangle r = boundsOf(hoverSquare);
            g.setColor(new Color(255, 255, 255, 18));
            g.fillRect(r.x, r.y, r.width, r.height);
        }
        // Legal-move hints: a dot for an empty square, a ring around a piece to be captured.
        for (int[] move : targets) {
            Rectangle r = boundsOf(move[1]);
            boolean occupied = false;
            try {
                occupied = Board.parse(fen).pieceAt(move[1]) != ' ';
            } catch (IllegalArgumentException ignored) {
                // If the FEN cannot be read there are no dots to draw.
            }
            g.setColor(new Color(24, 35, 56, 110));
            if (occupied) {
                g.setStroke(new BasicStroke(Math.max(2f, size / 22f)));
                g.draw(new Ellipse2D.Double(r.x + 4, r.y + 4, r.width - 8, r.height - 8));
            } else {
                double d = size * 0.28;
                g.fill(new Ellipse2D.Double(r.x + (size - d) / 2, r.y + (size - d) / 2, d, d));
            }
        }
    }

    /** The preview: an accent wash on both squares plus an arrow above the pieces. */
    private void drawPreviewArrow(Graphics2D g, int size) {
        if (previewMove == null) {
            return;
        }
        int from;
        int to;
        try {
            from = Board.index(previewMove.fromSquare());
            to = Board.index(previewMove.toSquare());
        } catch (IllegalArgumentException e) {
            return;
        }
        Rectangle a = boundsOf(from);
        Rectangle b = boundsOf(to);
        g.setColor(new Color(200, 164, 92, 60));
        g.fillRect(a.x, a.y, a.width, a.height);
        g.fillRect(b.x, b.y, b.width, b.height);

        double x1 = a.getCenterX();
        double y1 = a.getCenterY();
        double x2 = b.getCenterX();
        double y2 = b.getCenterY();
        double angle = Math.atan2(y2 - y1, x2 - x1);
        double head = Math.max(10, size * 0.22);
        // Stop short of the destination centre so the arrowhead sits inside the square.
        double endX = x2 - Math.cos(angle) * size * 0.22;
        double endY = y2 - Math.sin(angle) * size * 0.22;

        g.setColor(new Color(200, 164, 92, 220));
        g.setStroke(new BasicStroke(Math.max(4f, size / 14f), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, endX, endY));

        Path2D headShape = new Path2D.Double();
        headShape.moveTo(endX + Math.cos(angle) * head * 0.6, endY + Math.sin(angle) * head * 0.6);
        headShape.lineTo(endX + Math.cos(angle + 2.5) * head, endY + Math.sin(angle + 2.5) * head);
        headShape.lineTo(endX + Math.cos(angle - 2.5) * head, endY + Math.sin(angle - 2.5) * head);
        headShape.closePath();
        g.fill(headShape);
    }

    private void drawPieces(Graphics2D g, int size) {
        Board board;
        try {
            board = Board.parse(fen);
        } catch (IllegalArgumentException e) {
            return;
        }
        for (int square = 0; square < 64; square++) {
            char piece = board.pieceAt(square);
            if (piece == ' ') {
                continue;
            }
            if (dragPoint != null && square == pressSquare) {
                continue; // drawn under the cursor instead
            }
            Rectangle r = boundsOf(square);
            paintPiece(g, piece, r.getCenterX(), r.getCenterY(), size);
        }
        if (dragPoint != null && pressSquare >= 0) {
            char piece = board.pieceAt(pressSquare);
            if (piece != ' ') {
                paintPiece(g, piece, dragPoint.x, dragPoint.y, size);
            }
        }
    }

    /** Delegates to the shared piece painter so the board and the trays match exactly. */
    private void paintPiece(Graphics2D g, char piece, double cx, double cy, int size) {
        Pieces.paint(g, piece, cx, cy, size);
    }
}
