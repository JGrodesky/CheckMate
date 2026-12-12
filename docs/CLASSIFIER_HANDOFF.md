# The trained classifier

The classifier is one Random Forest, `com.checkmate.ml.RandomForest`. There is only one forest in the
app. `com.checkmate.ml.Trainer` trains it once and saves it to a model file, and the app reads that
file when it starts.

The app asks a single class, `PredictionService`, "who is ahead in this position?". The service
holds the forest and does not let any other class see it.

## How the forest gets into the app

`CheckMateApp` starts with `PredictionService.withInstalledModel()`. That method

1. reads the model file with `RandomForest.loadModel()`,
2. wraps the forest so it answers FEN strings, and
3. installs it under the version name `rf-v1` (`RandomForest.VERSION`).

The file is found in this order:

- the system property `checkmate.model`, for example
  `java -Dcheckmate.model=C:\models\rf-v1.model -jar target\checkmate.jar`;
- otherwise the bundled resource `src/main/resources/rf-v1.model`. The name is `RandomForest.VERSION`
  plus `.model`, so change both together when you retrain under a new name.

If there is no file, or it is damaged, the app prints one line to the error output and runs without a
model (every position is `UNAVAILABLE`). Nothing crashes.

## What the forest reads

`PositionFen` stores one thing: a **full FEN** (all six fields) and, for training rows, the label.
The forest reads the FEN's own labels and also counts the pieces on the board, 84 features in all:

| Features | What | Values |
|---|---|---|
| 0 to 63 | the 64 squares, a8 first, then along the rank to h8, then rank 7 and so on to h1 | the piece letter from the FEN (`P N B R Q K p n b r q k`) or `-` for an empty square |
| 64 | side to move | `w` or `b` |
| 65 to 68 | castling rights: White king side, White queen side, Black king side, Black queen side | the letter (`K Q k q`) if the right is there, else `-` |
| 69 | en passant square | a square such as `e3`, or `-` |
| 70 | half-move clock | a whole number, as written in the FEN |
| 71 | full-move number | a whole number, as written in the FEN |
| 72 to 83 | piece counts: how many White pawns, knights, bishops, rooks, queens and kings are on the board, then the same for Black (order `P N B R Q K p n b r q k`) | a whole number counted from the placement part of the FEN (8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1 at the start) |

A split on a label feature asks "does it equal this label?" (for example "is there a White queen on
d1?"). A split on a number (the two counters and the twelve piece counts) compares with a threshold
halfway between two values, for example "are there no White queens?" is feature 76 at 0.5. Nothing is
given a point value: a queen is a 1 in the queen count, the same as a pawn is a 1 in the pawn count.

**Why the counts are there.** With squares only, the forest can say "there is a queen on d1" but not
"White has no queen": the queen could be on any of 64 squares and each needs its own split. On the
real file (20,000 rows, neutral limit 100) that version scored 53%, only 7 points above always
answering NEUTRAL (47%). The counts give the forest the fact that decides most positions in one
split. On made-up positions whose labels come from the material difference plus noise, they took
the forest from about 65% to about 87%. Real scores also depend on tactics and position, so expect
less; the way to find out is to run the Trainer on the real file again with the same settings.

Two details about the FEN that matter:

- **It has to be a full FEN.** `PositionFen` throws `IllegalArgumentException` unless there are
  exactly six well-formed fields. The app never hands it anything else: `PredictionService` first
  rewrites the position with `Board.toFen()`, so a four-field FEN typed by a user reaches the forest
  with the counters `0 1`. In training, rows whose FEN is not a full one are dropped as unreadable.
- **En passant.** This app writes the en passant square after every double pawn push
  (`...4P3/... b KQkq e3 0 1`). The rows we checked in the Kaggle file write `-` there
  (`... b KQkq - 0 1` after 1.e4), and the trainer prints how many rows in your sample name a square
  and how many of those really allow a capture. If the forest read the field literally, it would be
  shown squares in play that it hardly ever saw in training: in 65,012 positions of random games the
  app wrote a square in 2,242 and a capture was possible in only 84. So feature 69 is `e3` only when
  the side to move has a pawn beside the pawn that just moved two squares, and `-` otherwise. The
  stored FEN is never changed. On those same positions the rule agreed every time with python-chess's
  default way of writing the field (square only when a capture is legal).

## Making the model file

`com.checkmate.ml.Trainer` reads the Kaggle "Chess Evaluations" file, trains the forest and saves it.

```powershell
pip install kagglehub
python Code\checkmate\tools\download_dataset.py       # downloads the data and prints its folder

cd Code\checkmate
mvn compile
java -cp target/classes com.checkmate.ml.Trainer "C:\Users\Jude\.cache\kagglehub\datasets\ronakbadhe\chess-evaluations\versions\5\chessData.csv" 20000 src\main\resources\rf-v1.model
```

The arguments are the CSV file, the number of rows to sample (default 20,000) and the model file to
write (default `rf-v1.model` in the current folder; `none` trains and reports without saving). Two
more are optional: how many features each tree node looks at (default 9) and the number of trees
(default 100). A sixth sets the neutral limit in centipawns (default 100). `chessData.csv` has millions of rows and is
ordered game by game, so the trainer samples rows at random from the whole file rather than reading
the first ones. The same seed always gives the same sample.

What it does, in order, and prints as it goes:

1. **Clean.** A row is dropped if its FEN cannot be read or its evaluation is neither a number nor a
   mate. A mate `#+N` or `#-N` becomes plus or minus (10,000 - N) centipawns, so a shorter mate is
   closer to the cap. The report says how many rows were dropped and why, and how many rows name an
   en passant square (see above).
2. **Check the sign.** A clear score should point the same way as the material on the board. The
   trainer measures this separately for White-to-move and Black-to-move rows. If one group agrees
   less than half the time, its scores were written from the side to move, and that group is
   flipped to White's point of view. The report prints both percentages (about 75 to 85 for each
   group means the scores were already from White's point of view).
3. **Label.** Above +100 cp is `WHITE` (0), below -100 cp is `BLACK` (2), anything else, including
   exactly +-100, is `NEUTRAL` (1). The 100 is the *neutral limit*, the sixth argument of the
   trainer. (The first run used 150, which called 58% of the rows NEUTRAL, and the forest then
   answered NEUTRAL for almost everything.) The sign check in step 2 always looks at scores beyond
   +-150 cp, so changing the limit does not change it. The numbers 0, 1 and 2 are the position of
   each label in the `Advantage` enum, which is what the forest and the app both use.
4. **Split** 80% train and 20% held out, stratified by label.
5. **Train** 100 trees, 9 features (the whole number part of the square root of 84) tried per split,
   seed 42. If none of the 9 can split a node, more features are tried, in random order, until one
   can. Report the accuracy, what always answering the commonest label would score, and the
   confusion matrix with the share of each label found, on the held-out 20%.
6. **Save** the model file.

Things to know:

- **Accuracy.** The design document asks for at least 80% on held-out data. Compare the number the
  trainer prints with the "always answering ..." line above it: on the first 20,000-row run
  (squares and counters only, neutral limit 150) NEUTRAL was 58% of the rows and the forest scored
  61%, so it was mostly answering NEUTRAL; at limit 100 it scored 53% against 47%. The piece counts
  were added after that. Run the same command again and compare, and watch the gap above the
  "always answering" line, not the accuracy alone.
- **Point values in the trainer.** The sign check (step 2) counts material with the usual 1, 3, 3, 5,
  9 values, but only to tell which way round the scores in the file are. The forest never sees them.
- **Checking the labels against chess sense.** For each limit the trainer prints how many rows have
  one side at least a minor piece (a knight or bishop, 3 points) ahead in material, and how many of
  those Stockfish calls NEUTRAL. After training it prints the same for the held-out rows and says how
  many the forest calls NEUTRAL. A minor piece is worth about 300 cp, so at the default limit of 100
  such positions are normally `WHITE` or `BLACK`; the exceptions are positions in the middle of an
  exchange, or with compensation for the piece. If Stockfish's share is low but the forest's is high,
  the labels are fine and the forest is not reading material well enough.
- **Trying other settings.** Training is quick enough to experiment. A list such as
  `9,24,84` as the fourth argument trains one forest for each number of features per node on the
  same split, prints a table of accuracies and saves the most accurate one:

  ```powershell
  java -cp target/classes com.checkmate.ml.Trainer "<chessData.csv>" 20000 none 9,24,84
  ```

  The same works for the neutral limit: `... none 9 100 50,100,150` trains at each limit and prints
  a table. Nothing is saved when several limits are compared, because the labels differ and so
  accuracies cannot be compared: always-the-commonest-label scores differently at each limit. Read
  the "average found" column (how much of each label the forest finds, on average; 33% is what
  always giving one answer scores) next to accuracy. The number of rows works the same way. The file
  is read again on every run, which takes a minute.
- **Time and size.** Trees are grown until every leaf is pure, so training time and file size grow
  with the number of rows and with the features per node. The first run on the real file (16,000
  training rows, 8 features per node, squares and counters only) took 12 seconds. A test with the
  piece counts on 20,000 made-up positions took 11 seconds and wrote a 2.6 MB file; 60,000 took 38
  seconds and 7 MB, about 120 to 130 bytes for every row sampled. Real positions may differ, so scale up
  in steps (100,000 rows should take a couple of minutes and stay under 15 MB). Check the size of the file before committing a model to
  the repository (GitHub refuses files over 100 MB).
- **Models saved before the piece counts.** A model file made before the counts were added still
  loads, because the file format did not change, but its trees only use features 0 to 71 and never
  look at a count. Run the Trainer again to get the benefit.
- **Not in the report.** The design document also lists per-feature importances. The forest does
  not compute them yet.
- **Using the file.** Either copy it to `src/main/resources/rf-v1.model` and rebuild, or run the app
  with `-Dcheckmate.model=<file>`.

## What the app gives the forest and expects back

- It receives a position only after the FEN was checked as readable. Unreadable FENs never reach the
  forest; the service answers `INVALID_POSITION` itself. What the forest is given is the canonical
  six-field FEN from `Board.toFen()`, so it always has the side to move, castling rights, en passant
  square and both counters.
- The forest returns a majority-vote `Advantage`. Ties go to the lower class index.
- If classification throws, the position is shown as unavailable and the game goes on. Nothing is
  cached for it, so the next request tries again.
- Answers are cached by FEN (the most recent 512 positions).
- The label is about who is ahead, not whose turn it is, although the side to move is one of the
  things the forest reads. The recommender plays each legal move, classifies the resulting position
  (whose FEN now has the other side to move and the updated counters) and keeps the moves after which
  the side that moved is ahead.

## Checking that it works

```bash
cd CheckMate-2/Code/checkmate        # on Windows: cd CheckMate-2\Code\checkmate
mvn test
```

- `PredictionServiceTest` (test 2.3.2) builds a tiny forest, saves it, and checks that the app
  installs it, and that a missing, wrong or cut-off file leaves the app running without a model.
  It does not depend on the real model file.
- `LayeringTest` (test 2.3.3) fails if any package other than `application` imports `ml`, or if `ml`
  imports anything but `model`.
- `PerformanceAcceptanceTest` (test 4.3) notices the installed model by itself and times it. Its
  output starts with `Performance test with trained model rf-v1`. Without a model it says it used
  the test stand-in. Every request has to finish in under 2 seconds. One recommendation classifies
  every legal reply, usually 20 to 40 positions.

To try it by hand, start the app with `-Dcheckmate.model=<file>`, play a move and open **Match
history**: the analysis bar and the evaluation of each move should show your labels, and the model
version should read `rf-v1`.

### What does the model say, without the app?

If the app seems to show the same label for everything, first find out whether the forest or the
app is responsible. `ModelCheck` loads a model file and prints how many of the 100 trees vote
WHITE, NEUTRAL and BLACK on nine built-in positions (the start, a quiet opening, and positions where
White or Black has lost a queen, a rook or a knight, and two bare kings), next to what a chess player
would say:

```powershell
java -cp target/classes com.checkmate.ml.ModelCheck src\main\resources\rf-v1.model
java -cp target/classes com.checkmate.ml.ModelCheck bundled        # the model the app would load
java -cp target/classes com.checkmate.ml.ModelCheck <model> "<full six-field FEN>" "<another FEN>"
```

If a position with a missing queen gets mostly NEUTRAL votes here, the forest is the cause, and the
answer is in training (more rows, other settings, see above). If it gets the right votes here but the
app still shows NEUTRAL, the app is running another model than the file you checked (an older
`target/classes/rf-v1.model`, a different `-Dcheckmate.model`) or has a bug. The path from a move to
the screen is `GameService` -> `PredictionService` -> the forest, and it passes the forest's answer
through unchanged: a test of it with a model that separates material (no other changes) showed
WHITE and BLACK as soon as a queen was lost.

On the screens a NEUTRAL answer reads "Neither side is ahead" (`Advantage.aheadText`). Earlier builds
read "Neutral is ahead", which was only wording: NEUTRAL means neither side.
