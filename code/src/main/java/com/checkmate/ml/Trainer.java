package com.checkmate.ml;

import com.checkmate.model.Advantage;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Trains the one Random Forest from the Kaggle "Chess Evaluations" file and saves it.
 *
 * Run it from the folder code after {@code mvn compile}:
 *
 * <pre>
 * java -cp target/classes com.checkmate.ml.Trainer CSV_FILE [ROWS] [MODEL_FILE] [FEATURES_PER_NODE] [TREES] [NEUTRAL_LIMIT] [CLASS_SAMPLING]
 * </pre>
 *
 * FEATURES_PER_NODE is how many features each tree node looks at (0 = the square root of 85, which is
 * 9). It may be a list such as {@code 9,24,85}: one forest is trained for each value on the same
 * split, a table compares them, and the most accurate one is saved. MODEL_FILE may be {@code none}
 * to train and report without saving. NEUTRAL_LIMIT is how many centipawns either side must be ahead
 * before a position is called WHITE or BLACK instead of NEUTRAL; it may also be a list such as
 * {@code 50,100,150}, in which case every limit is tried and nothing is saved (accuracies of
 * different limits are not comparable, so pick one and run again to save). CLASS_SAMPLING is
 * {@code balanced} (the default: every tree is grown on a sample with as many WHITE, NEUTRAL and
 * BLACK rows, so the forest does not just favour the commonest label) or {@code plain} (an ordinary
 * bootstrap sample). On real data, with the material balance feature, balanced found more of the
 * decisive positions at the same accuracy.
 *
 * The file has one row per position: {@code FEN,Evaluation[,Move]}. The evaluation is a Stockfish
 * score in centipawns ({@code +56}, {@code -10}) or a forced mate ({@code #+2}, {@code #-3}).
 *
 * Steps, as in the design document: sample ROWS rows from the whole file (the file is ordered game
 * by game, so the first rows would all be openings), drop rows that cannot be used, turn mates into
 * capped centipawn values, check which side the sign of the score belongs to, label each row WHITE,
 * NEUTRAL or BLACK with the neutral limit (100 cp unless told otherwise), split 80/20 stratified by
 * label, fit, report on the
 * held-out 20% and save the model.
 */
public final class Trainer {

    /** A score above this is WHITE, below minus this is BLACK, anything between is NEUTRAL. */
    static final int NEUTRAL_LIMIT = 100;

    /** The sign check only looks at scores further from zero than this, which are clear whatever the neutral limit. */
    static final int SIGN_CHECK_LIMIT = 150;

    /** A knight or bishop is worth this much in the material counts used for the sign check and the report. */
    static final int MINOR_PIECE = 3;
    static final int ROOK = 5;
    static final int QUEEN = 9;

    /** A forced mate counts as this many centipawns, minus the number of moves to the mate. */
    static final int MATE_CAP = 10_000;

    static final int DEFAULT_ROWS = 20_000;
    static final long SEED = 42;

    private Trainer() {}

    /** One usable CSV row: the position, the score as written in the file, and who is to move. */
    record Row(String fen, int score, boolean whiteToMove) {}

    /** Why rows were thrown away, and how many of each. */
    static final class Cleaning {
        int badFen;
        int badEvaluation;
        int mates;
        int enPassantWritten; // kept rows whose FEN names an en passant square
        int enPassantPossible; // ...and where the side to move really has a pawn that could capture
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 7) {
            System.err.println("usage: Trainer CSV_FILE [ROWS (default " + DEFAULT_ROWS + ")] [MODEL_FILE (default rf-v1.model, or none)]"
                    + " [FEATURES_PER_NODE, e.g. 9 or 9,24,85 (default 9)] [TREES (default 100)]"
                    + " [NEUTRAL_LIMIT in cp, e.g. 100 or 50,100,150 (default " + NEUTRAL_LIMIT + ")]"
                    + " [CLASS_SAMPLING: balanced (default) or plain]");
            System.exit(2);
        }
        Path csv = Path.of(args[0]);
        int wanted = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_ROWS;
        boolean save = args.length <= 2 || !args[2].equalsIgnoreCase("none");
        Path out = Path.of(args.length > 2 && save ? args[2] : RandomForest.VERSION + ".model");
        int[] featureCounts = parseCounts(args.length > 3 ? args[3] : "0");
        int trees = args.length > 4 ? Integer.parseInt(args[4]) : 100;
        int[] limits = parseLimits(args.length > 5 ? args[5] : String.valueOf(NEUTRAL_LIMIT));
        String sampling = args.length > 6 ? args[6].toLowerCase() : "balanced";
        if (!sampling.equals("balanced") && !sampling.equals("plain")) {
            System.err.println("CLASS_SAMPLING must be balanced or plain, not " + args[6]);
            System.exit(2);
        }
        boolean balanced = sampling.equals("balanced");
        if (!Files.isRegularFile(csv)) {
            System.err.println("Not a file: " + csv + "\nGive the path of the .csv file itself, for example .../chessData.csv");
            System.exit(1);
        }

        long start = System.nanoTime();
        System.out.println("Reading " + csv + " (a large file takes a minute) ...");
        List<String> lines = new ArrayList<>();
        long total = sampleLines(csv, wanted, SEED, lines);
        System.out.printf("  %,d rows in the file, %,d sampled at random%n", total, lines.size());

        Cleaning cleaning = new Cleaning();
        List<Row> rows = clean(lines, cleaning);
        System.out.printf("Cleaning: %,d kept, %,d dropped (%,d unreadable FEN, %,d no usable evaluation); %,d mate scores capped at +-%,d%n",
                rows.size(), lines.size() - rows.size(), cleaning.badFen, cleaning.badEvaluation, cleaning.mates, MATE_CAP);

        System.out.printf("En passant: %,d kept rows name an en passant square, %,d of them with a capture really possible%n",
                cleaning.enPassantWritten, cleaning.enPassantPossible);

        double[] agreement = fixSigns(rows);
        System.out.printf("Sign check (material agrees with the score): White to move %s, Black to move %s%n",
                percent(agreement[0]), percent(agreement[1]));
        if (Double.isNaN(agreement[0]) || Double.isNaN(agreement[1])) {
            System.out.println("  Too few clear rows to check one of the groups; scores were used as written.");
        } else if (agreement[0] < 0.5 || agreement[1] < 0.5) {
            System.out.println("  A group agreed less than half the time, so its scores were taken to be from the side to move"
                    + " and were flipped to White's point of view.");
        } else {
            System.out.println("  Scores are from White's point of view; nothing was flipped.");
        }

        List<Result> results = new ArrayList<>();
        RandomForest bestForest = null;
        double bestAccuracy = -1;
        for (int limit : limits) {
            if (limits.length > 1) {
                System.out.printf("%n=== Neutral limit +-%d cp ===%n", limit);
            }
            List<PositionFen> labelled = new ArrayList<>();
            int[] perClass = new int[3];
            for (Row r : rows) {
                int label = label(r.score(), limit);
                perClass[label]++;
                labelled.add(PositionFen.fromFen(r.fen(), label));
            }
            System.out.printf("Labels (WHITE above +%d cp, BLACK below -%d cp): WHITE %,d, NEUTRAL %,d, BLACK %,d%n",
                    limit, limit, perClass[0], perClass[1], perClass[2]);
            if (labelled.size() < 10) {
                System.err.println("Too few usable rows to train on.");
                System.exit(1);
            }

            List<PositionFen> train = new ArrayList<>();
            List<PositionFen> test = new ArrayList<>();
            split(labelled, new Random(SEED), train, test);
            System.out.printf("Split: %,d to train, %,d held out%n", train.size(), test.size());

            int lead = 0;
            int leadNeutral = 0;
            for (PositionFen p : labelled) {
                if (Math.abs(materialDifference(p.getFen())) >= MINOR_PIECE) {
                    lead++;
                    if (p.getLabel() == Advantage.NEUTRAL.ordinal()) {
                        leadNeutral++;
                    }
                }
            }
            System.out.printf("Rows where one side has at least a minor piece more in material: %,d; Stockfish calls %s of them NEUTRAL at this limit%n",
                    lead, lead == 0 ? "n/a" : percent(leadNeutral / (double) lead));

            int[] heldOut = new int[3];
            for (PositionFen p : test) {
                heldOut[p.getLabel()]++;
            }
            int majority = 0;
            for (int c = 1; c < 3; c++) {
                if (heldOut[c] > heldOut[majority]) {
                    majority = c;
                }
            }
            double baseline = heldOut[majority] / (double) test.size();
            System.out.printf("Always answering %s would score %s on the held-out rows.%n",
                    Advantage.values()[majority], percent(baseline));

            for (int count : featureCounts) {
                int perNode = count > 0 ? count : Math.max(1, (int) Math.sqrt(PositionFen.FEATURES));
                System.out.printf("%nTraining %d trees with %d features per node, %s class sampling (this is the slow step) ...%n",
                        trees, perNode, sampling);
                RandomForest forest = new RandomForest(trees, count, SEED, balanced);
                long t0 = System.nanoTime();
                forest.fit(train);
                double seconds = (System.nanoTime() - t0) / 1e9;
                System.out.printf("Trained %d trees in %.1f s%n", forest.treeCount(), seconds);

                int[][] confusion = new int[3][3];
                int correct = 0;
                int[] tierLead = {MINOR_PIECE, ROOK, QUEEN};
                int[][] tier = new int[3][5]; // rows, Stockfish NEUTRAL, forest NEUTRAL, names the side ahead, names the other side
                for (PositionFen p : test) {
                    int predicted = forest.evaluate(p).ordinal();
                    confusion[p.getLabel()][predicted]++;
                    int gap = materialDifference(p.getFen());
                    for (int t = 0; t < tierLead.length; t++) {
                        if (Math.abs(gap) >= tierLead[t]) {
                            tier[t][0]++;
                            if (p.getLabel() == Advantage.NEUTRAL.ordinal()) {
                                tier[t][1]++;
                            }
                            if (predicted == Advantage.NEUTRAL.ordinal()) {
                                tier[t][2]++;
                            }
                            int ahead = gap > 0 ? Advantage.WHITE.ordinal() : Advantage.BLACK.ordinal();
                            if (predicted == ahead) {
                                tier[t][3]++;
                            } else if (predicted != Advantage.NEUTRAL.ordinal()) {
                                tier[t][4]++;
                            }
                        }
                    }
                    if (predicted == p.getLabel()) {
                        correct++;
                    }
                }
                double accuracy = correct / (double) test.size();
                System.out.printf("Accuracy on the held-out %,d rows: %s%n", test.size(), percent(accuracy));
                System.out.println("Confusion matrix (rows = Stockfish label, columns = forest's answer):");
                System.out.println("                 WHITE  NEUTRAL   BLACK   found");
                double foundSum = 0;
                int foundCount = 0;
                for (Advantage a : Advantage.values()) {
                    int[] r = confusion[a.ordinal()];
                    int row = r[0] + r[1] + r[2];
                    double found = row == 0 ? Double.NaN : r[a.ordinal()] / (double) row;
                    if (row > 0) {
                        foundSum += found;
                        foundCount++;
                    }
                    System.out.printf("  %-8s %,9d %,8d %,7d   %s%n", a, r[0], r[1], r[2], row == 0 ? "n/a" : percent(found));
                }
                double averageFound = foundCount == 0 ? Double.NaN : foundSum / foundCount;
                System.out.printf("Average share of each label found: %s (always answering one label gives 33.3%%)%n", percent(averageFound));
                System.out.println("Held-out rows where one side is ahead in material (share of those rows):");
                System.out.println("                          rows   Stockfish NEUTRAL   forest NEUTRAL   forest names the side ahead   forest names the other side");
                String[] tierName = {"a minor piece or more", "a rook or more", "a queen or more"};
                for (int t = 0; t < tierLead.length; t++) {
                    int rowsInTier = tier[t][0];
                    System.out.printf("  %-21s %,6d   %17s   %14s   %27s   %27s%n", tierName[t], rowsInTier,
                            rowsInTier == 0 ? "n/a" : percent(tier[t][1] / (double) rowsInTier),
                            rowsInTier == 0 ? "n/a" : percent(tier[t][2] / (double) rowsInTier),
                            rowsInTier == 0 ? "n/a" : percent(tier[t][3] / (double) rowsInTier),
                            rowsInTier == 0 ? "n/a" : percent(tier[t][4] / (double) rowsInTier));
                }
                results.add(new Result(limit, perNode, accuracy, baseline, Advantage.values()[majority], averageFound, seconds));
                if (accuracy > bestAccuracy) {
                    bestAccuracy = accuracy;
                    bestForest = forest;
                }
            }
        }
        if (results.size() > 1) {
            System.out.println("\nComparison:");
            System.out.println("  limit   features   accuracy   always-commonest   average found   time");
            for (Result r : results) {
                System.out.printf("  +-%-4d  %8d   %8s   %8s %-8s  %13s   %5.1f s%n", r.limit(), r.perNode(), percent(r.accuracy()),
                        percent(r.baseline()), r.commonest(), percent(r.averageFound()), r.seconds());
            }
        }

        if (!save) {
            System.out.printf("%nNot saved (MODEL_FILE is none). Total %.0f s%n", (System.nanoTime() - start) / 1e9);
            return;
        }
        if (limits.length > 1) {
            System.out.printf("%nNothing saved: accuracies at different limits cannot be compared. Choose one limit and run again to save a model.%n");
            return;
        }
        if (featureCounts.length > 1) {
            System.out.println("\nSaving the most accurate forest.");
        }
        RandomForest forest = bestForest;
        if (out.toAbsolutePath().getParent() != null) {
            Files.createDirectories(out.toAbsolutePath().getParent());
        }
        forest.save(out);
        System.out.printf("%nSaved %s (%,d bytes) in %.0f s%n", out, Files.size(out), (System.nanoTime() - start) / 1e9);
        System.out.println("Run the app with -Dcheckmate.model=" + out + " or copy the file to src/main/resources/"
                + RandomForest.VERSION + ".model and rebuild.");
    }

    /** One trained forest's scores on the held-out rows. */
    record Result(int limit, int perNode, double accuracy, double baseline, Advantage commonest, double averageFound, double seconds) {}

    /** Reads "100" or "50,100,150" into centipawn limits. */
    static int[] parseLimits(String text) {
        String[] parts = text.split(",");
        int[] limits = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            limits[i] = Integer.parseInt(parts[i].trim());
            if (limits[i] < 0 || limits[i] >= MATE_CAP) {
                throw new IllegalArgumentException("the neutral limit must be 0 to " + (MATE_CAP - 1) + " centipawns: " + parts[i]);
            }
        }
        return limits;
    }

    /** Reads "9" or "9,24,85" into the numbers; 0 stands for the default (the square root of the feature count). */
    static int[] parseCounts(String text) {
        String[] parts = text.split(",");
        int[] counts = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            counts[i] = Integer.parseInt(parts[i].trim());
            if (counts[i] < 0 || counts[i] > PositionFen.FEATURES) {
                throw new IllegalArgumentException("features per node must be 0 to " + PositionFen.FEATURES + ": " + parts[i]);
            }
        }
        return counts;
    }

    /**
     * Reads the file once and keeps {@code n} data lines chosen at random (reservoir sampling), added
     * to {@code into}. The header line is skipped. Returns the number of data lines in the file.
     */
    static long sampleLines(Path csv, int n, long seed, List<String> into) throws IOException {
        Random rng = new Random(seed);
        long seen = 0;
        try (BufferedReader in = Files.newBufferedReader(csv, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank() || (seen == 0 && into.isEmpty() && line.regionMatches(true, 0, "FEN", 0, 3))) {
                    continue;
                }
                if (into.size() < n) {
                    into.add(line);
                } else {
                    long j = rng.nextLong(seen + 1);
                    if (j < n) {
                        into.set((int) j, line);
                    }
                }
                seen++;
            }
        }
        return seen;
    }

    /** Parses every line, dropping those that cannot be used and counting why. */
    static List<Row> clean(List<String> lines, Cleaning cleaning) {
        List<Row> rows = new ArrayList<>();
        for (String line : lines) {
            String[] parts = line.split(",");
            if (parts.length < 2) {
                cleaning.badEvaluation++;
                continue;
            }
            String fen = parts[0].trim();
            PositionFen position;
            try {
                position = PositionFen.fromFen(fen); // must be a full, well-formed FEN
            } catch (IllegalArgumentException e) {
                cleaning.badFen++;
                continue;
            }
            Integer score = score(parts[1].trim());
            if (score == null) {
                cleaning.badEvaluation++;
                continue;
            }
            if (parts[1].trim().startsWith("#")) {
                cleaning.mates++;
            }
            String[] fields = fen.split("\\s+");
            if (!fields[3].equals("-")) {
                cleaning.enPassantWritten++;
                if (!position.category(PositionFen.EN_PASSANT).equals("-")) {
                    cleaning.enPassantPossible++;
                }
            }
            rows.add(new Row(fen, score, fields[1].equals("w")));
        }
        return rows;
    }

    /**
     * The score as centipawns, or null if the text is neither. A mate {@code #+N} / {@code #-N}
     * becomes plus or minus (MATE_CAP - N), so a shorter mate is closer to the cap.
     */
    static Integer score(String text) {
        try {
            if (text.startsWith("#")) {
                if (text.length() < 3 || (text.charAt(1) != '+' && text.charAt(1) != '-')) {
                    return null;
                }
                int moves = Integer.parseInt(text.substring(2));
                int value = MATE_CAP - Math.max(0, moves);
                return text.charAt(1) == '+' ? value : -value;
            }
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** WHITE (0) above the limit, BLACK (2) below minus the limit, NEUTRAL (1) otherwise. */
    static int label(int centipawns) {
        return label(centipawns, NEUTRAL_LIMIT);
    }

    /** The same with the limit given: exactly +-limit is still NEUTRAL. */
    static int label(int centipawns, int limit) {
        if (centipawns > limit) {
            return Advantage.WHITE.ordinal();
        }
        if (centipawns < -limit) {
            return Advantage.BLACK.ordinal();
        }
        return Advantage.NEUTRAL.ordinal();
    }

    /**
     * Checks which side the sign of the score belongs to. A clear score should point the same way as
     * the material on the board (kings left out). Looking at rows with White to move and rows with
     * Black to move separately: if the scores are from White's point of view, both groups agree with
     * the material most of the time. If a group agrees less than half the time, its scores were
     * written from the side to move and have the wrong sign, so that group is flipped in place.
     *
     * @return the agreement for White-to-move rows and for Black-to-move rows (NaN if there were too
     *         few clear rows to tell)
     */
    static double[] fixSigns(List<Row> rows) {
        int[] agree = new int[2];
        int[] counted = new int[2];
        for (Row r : rows) {
            int material = material(r.fen());
            if (material == 0 || Math.abs(r.score()) <= SIGN_CHECK_LIMIT) {
                continue;
            }
            int side = r.whiteToMove() ? 0 : 1;
            counted[side]++;
            if ((material > 0) == (r.score() > 0)) {
                agree[side]++;
            }
        }
        double[] result = new double[2];
        for (int side = 0; side < 2; side++) {
            result[side] = counted[side] < 30 ? Double.NaN : agree[side] / (double) counted[side];
        }
        if (result[0] < 0.5) {
            flip(rows, true);
        }
        if (result[1] < 0.5) {
            flip(rows, false);
        }
        return result;
    }

    private static void flip(List<Row> rows, boolean whiteToMove) {
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (r.whiteToMove() == whiteToMove) {
                rows.set(i, new Row(r.fen(), -r.score(), r.whiteToMove()));
            }
        }
    }

    /**
     * Who has more material, as 1 (White), -1 (Black) or 0, counting P=1, N=3, B=3, R=5, Q=9 and
     * leaving the kings out. This is only used to work out which way round the scores in the file
     * are (see fixSigns), and to report how rows with a clear material lead were labelled and
     * answered. The report uses the same values as the forest's material balance feature (PositionFen).
     */
    private static int material(String fen) {
        return Integer.signum(materialDifference(fen));
    }

    /** White's material minus Black's, with the same values (a knight or bishop is 3). */
    static int materialDifference(String fen) {
        int sum = 0;
        for (char c : fen.substring(0, fen.indexOf(' ')).toCharArray()) {
            int value = switch (Character.toUpperCase(c)) {
                case 'P' -> 1;
                case 'N', 'B' -> 3;
                case 'R' -> 5;
                case 'Q' -> 9;
                default -> 0;
            };
            sum += Character.isUpperCase(c) ? value : -value;
        }
        return sum;
    }

    /** Shuffles each label separately and puts 80% of it in train and the rest in test. */
    static void split(List<PositionFen> rows, Random rng, List<PositionFen> train, List<PositionFen> test) {
        Map<Integer, List<PositionFen>> byLabel = new TreeMap<>();
        for (PositionFen p : rows) {
            byLabel.computeIfAbsent(p.getLabel(), k -> new ArrayList<>()).add(p);
        }
        for (List<PositionFen> group : byLabel.values()) {
            Collections.shuffle(group, rng);
            int cut = (int) Math.round(group.size() * 0.8);
            train.addAll(group.subList(0, cut));
            test.addAll(group.subList(cut, group.size()));
        }
        Collections.shuffle(train, rng);
    }

    private static String percent(double value) {
        return Double.isNaN(value) ? "n/a (too few clear rows)" : String.format("%.1f%%", value * 100);
    }
}
