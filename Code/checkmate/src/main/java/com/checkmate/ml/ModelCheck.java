package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Shows what a saved forest says about a few positions, without starting the app.
 *
 * <pre>
 *   java -cp target/classes com.checkmate.ml.ModelCheck [MODEL_FILE | bundled] [FEN ...]
 * </pre>
 *
 * MODEL_FILE is a file made by {@link Trainer}; {@code bundled} (or no argument) loads the model
 * the app itself would load: the file named by {@code -Dcheckmate.model}, or else the bundled
 * {@code rf-v1.model}. Any further arguments are full six-field FENs to judge instead of the built-in
 * ones.
 *
 * For each position it prints how many of the trees voted WHITE, NEUTRAL and BLACK, the forest's
 * answer, and what a chess player would say about the built-in positions (one side has lost a
 * queen, a rook or a knight; or nothing has happened). This separates two causes of "the app always
 * says neutral": if the votes here already lean NEUTRAL, the forest is the cause; if they lean the
 * right way here but the app still shows NEUTRAL, the app is.
 */
public final class ModelCheck {

    private record Sample(String name, String fen, Advantage chessSense) {
    }

    private static final Sample[] SAMPLES = {
        new Sample("Starting position",
                "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", Advantage.NEUTRAL),
        new Sample("1.e4 e5 2.Nf3 Nc6",
                "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3", Advantage.NEUTRAL),
        new Sample("White has lost the queen",
                "r1bq1bnr/pppp1kpp/2n5/4p3/4P3/8/PPPP1PPP/RNB1KBNR w KQ - 0 4", Advantage.BLACK),
        new Sample("Black has lost the queen",
                "rnb1kbnr/pppp1ppp/8/4p3/4P2N/8/PPPP1PPP/RNBQKB1R b KQkq - 0 3", Advantage.WHITE),
        new Sample("White has lost a rook",
                "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/1NBQKB1R w Kkq - 2 3", Advantage.BLACK),
        new Sample("Black has lost a rook",
                "1nbqkbnr/pppp1ppp/2n5/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQk - 2 3", Advantage.WHITE),
        new Sample("White has lost a knight",
                "r1bqkbnr/pppp1ppp/2n5/4p3/4P3/8/PPPP1PPP/RNBQKB1R w KQkq - 2 3", Advantage.BLACK),
        new Sample("Black has lost a knight",
                "r1bqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3", Advantage.WHITE),
        new Sample("Only the two kings",
                "4k3/8/8/8/8/8/8/4K3 w - - 0 1", Advantage.NEUTRAL),
    };

    private ModelCheck() {
    }

    public static void main(String[] args) throws IOException {
        RandomForest forest;
        String source;
        if (args.length > 0 && !args[0].equals("bundled")) {
            Path file = Path.of(args[0]);
            forest = RandomForest.load(file);
            source = file + " (" + String.format(Locale.ROOT, "%.1f MB", Files.size(file) / 1e6) + ")";
        } else {
            forest = RandomForest.loadModel();
            source = "the model the app would load";
        }
        System.out.println("Model: " + source + ", " + forest.treeCount() + " trees");
        System.out.println();

        boolean own = args.length > 1;
        int rows = own ? args.length - 1 : SAMPLES.length;
        System.out.printf("  %-26s %8s %8s %8s   %-8s%s%n", "Position", "WHITE", "NEUTRAL", "BLACK",
                "Forest", own ? "" : "  Chess sense");
        int agree = 0;
        for (int i = 0; i < rows; i++) {
            String name = own ? "FEN " + (i + 1) : SAMPLES[i].name();
            String fen = own ? args[i + 1] : SAMPLES[i].fen();
            int[] votes = forest.votes(PositionFen.fromFen(fen));
            Advantage answer = forest.evaluate(PositionFen.fromFen(fen));
            System.out.printf("  %-26s %8d %8d %8d   %-8s", name, votes[0], votes[1], votes[2], answer);
            if (!own) {
                Advantage sense = SAMPLES[i].chessSense();
                System.out.print("  " + sense + (answer == sense ? "" : "   <-- differs"));
                if (answer == sense) {
                    agree++;
                }
            }
            System.out.println();
        }
        if (!own) {
            System.out.println();
            System.out.println("The forest agrees with chess sense on " + agree + " of " + SAMPLES.length
                    + " positions.");
        }
    }
}
