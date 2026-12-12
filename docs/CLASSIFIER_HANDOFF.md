# The trained classifier

The classifier is one Random Forest, `com.checkmate.ml.RandomForest`. There is only one forest in the
app. `com.checkmate.ml.Trainer` trains it once and saves it to a model file, and the app reads that
file when it starts. **The trained model is committed to the repository** at
`Code/checkmate/src/main/resources/rf-v1.model`, so the app and the tests use it as soon as the
branch is checked out. Nobody needs the dataset or the Trainer unless the model is being replaced.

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
The forest reads the FEN's own labels, counts the pieces on the board and works out the material
balance, 85 features in all:

| Features | What | Values |
|---|---|---|
| 0 to 63 | the 64 squares, a8 first, then along the rank to h8, then rank 7 and so on to h1 | the piece letter from the FEN (`P N B R Q K p n b r q k`) or `-` for an empty square |
| 64 | side to move | `w` or `b` |
| 65 to 68 | castling rights: White king side, White queen side, Black king side, Black queen side | the letter (`K Q k q`) if the right is there, else `-` |
| 69 | en passant square | a square such as `e3`, or `-` |
| 70 | half-move clock | a whole number, as written in the FEN |
| 71 | full-move number | a whole number, as written in the FEN |
| 72 to 83 | piece counts: how many White pawns, knights, bishops, rooks, queens and kings are on the board, then the same for Black (order `P N B R Q K p n b r q k`) | a whole number counted from the placement part of the FEN (8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1 at the start) |
| 84 | material balance: White's piece points minus Black's (pawn 1, knight 3, bishop 3, rook 5, queen 9, kings 0) | a whole number, positive when White is ahead; 0 at the start, 5 when White has an extra rook |

A split on a label feature asks "does it equal this label?" (for example "is there a White queen on
d1?"). A split on a number (the two counters, the twelve piece counts and the material balance)
compares with a threshold halfway between two values, for example "are there no White queens?" is
feature 76 at 0.5 and "is White at least a minor piece ahead?" is feature 84 at 2.5. The piece counts
are plain counts (a queen is a 1 in the queen count, the same as a pawn is a 1 in the pawn count).
**The material balance is the one place a piece gets a point value**, and it is the only one the forest
sees. When two features separate the rows equally well, the lower feature number wins.

**Why the counts are there.** With squares only, the forest can say "there is a queen on d1" but not
"White has no queen": the queen could be on any of 64 squares and each needs its own split. On the
real file (20,000 rows, neutral limit 100) that version scored 53%, only 7 points above always
answering NEUTRAL (47%). The counts give the forest the fact that decides most positions in one
split.

**Why the material balance is there.** The counts say how many queens each side has, but not who is
ahead, and working that out from twelve separate counts takes many splits. On 100,000 rows sampled
from the real file (194,318 rows given to us by Team 7, neutral limit 100, 9 features per node) the
forest with the counts but no balance called 44.7% of the held-out positions with a minor piece or more
of material difference NEUTRAL, and named the side that was ahead in only 39% of them, against 28.3% NEUTRAL
by Stockfish. With the balance, and with every tree grown on a class-balanced sample, the same
positions are called NEUTRAL 22.5% of the time and the side ahead is named 75.2% of the time:

| Version (100,000 rows, 100 trees, 9 features, limit 100) | Accuracy | Average share found | Minor piece or more ahead: names the side ahead | NEUTRAL |
|---|---|---|---|---|
| Squares, counters and piece counts | 60.7% | 55.1% | 39% | 44.7% |
| + material balance and class-balanced sampling (**shipped**) | 66.1% | 64.9% | 75.2% | 22.5% |

"Average share found" is how much of each label the forest finds, averaged (33% is what giving one
answer scores). Accuracy alone hides the change, because always answering NEUTRAL already scores 46.7%.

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
(default 100). A sixth sets the neutral limit in centipawns (default 100) and a seventh the class
sampling, `balanced` (default) or `plain`. `chessData.csv` has millions of rows and is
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
5. **Train** 100 trees, 9 features (the whole number part of the square root of 85) tried per split,
   seed 42. Each tree is grown on a class-balanced sample: the same number of WHITE, NEUTRAL and BLACK
   rows, drawn with replacement (`balanced`, the seventh argument; `plain` gives an ordinary bootstrap). If none of the 9 can split a node, more features are tried, in random order, until one
   can. Report the accuracy, what always answering the commonest label would score, and the
   confusion matrix with the share of each label found, on the held-out 20%.
6. **Save** the model file.

Things to know:

- **Accuracy.** The design document asks for at least 80% on held-out data. Compare the number the
  trainer prints with the "always answering ..." line above it: on the first 20,000-row run
  (squares and counters only, neutral limit 150) NEUTRAL was 58% of the rows and the forest scored
  61%, so it was mostly answering NEUTRAL; at limit 100 it scored 53% against 47%. The piece counts
  (60.7%) and then the material balance with class-balanced sampling (66.1%) were added after that,
  on 100,000 rows: see the table above. The 80% target is still not reached: the best we measured is
  66.1%, and Stockfish itself calls about 28% of the positions with a minor piece or more of
  difference NEUTRAL, which a forest that cannot see a recapture will not reproduce. Run the same
  command again and compare, and watch the gap above the "always answering" line and the "average
  share found", not the accuracy alone.
- **Point values.** The forest's material balance (feature 84) and the trainer's sign check (step 2) and
  report count material with the usual 1, 3, 3, 5, 9 values. The design document first said that no
  piece would be given a point value; this is the one exception, and it is why the balance is in one
  feature only, so a team that would rather not use it can set it aside (retrain after removing
  `MATERIAL` from `PositionFen`).
- **Checking the labels against chess sense.** For each limit the trainer prints how many rows have
  one side at least a minor piece (a knight or bishop, 3 points) ahead in material, and how many of
  those Stockfish calls NEUTRAL. After training it prints, for the held-out rows with a minor piece,
  a rook and a queen or more of difference, how many Stockfish calls NEUTRAL, how many the forest
  calls NEUTRAL, how many it gives to the side that is ahead and how many to the other side. A minor
  piece is worth about 300 cp, so at the default limit of 100 such positions are normally `WHITE` or
  `BLACK`; the exceptions are positions in the middle of an exchange, or with compensation for the
  piece. If Stockfish's share is low but the forest's is high, the labels are fine and the forest is
  not reading material well enough. The shipped settings give (held-out, 100,000 rows):

  | One side ahead by | Rows | Stockfish NEUTRAL | Forest NEUTRAL | Forest names the side ahead | Forest names the other side |
  |---|---|---|---|---|---|
  | a minor piece or more | 2,432 | 28.3% | 22.5% | 75.2% | 2.3% |
  | a rook or more | 717 | 28.9% | 16.6% | 80.8% | 2.6% |
  | a queen or more | 149 | 38.3% | 26.2% | 71.8% | 2.0% |

- **Trying other settings.** Training is quick enough to experiment. A list such as
  `9,24,85` as the fourth argument trains one forest for each number of features per node on the
  same split, prints a table of accuracies and saves the most accurate one:

  ```powershell
  java -cp target/classes com.checkmate.ml.Trainer "<chessData.csv>" 20000 none 9,24,85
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
  seconds and 7 MB, about 120 to 130 bytes for every row sampled. On real positions (85 features, class-balanced
  sampling) 100,000 rows took 60 seconds to train and 69 seconds in all and wrote a 19.6 MB file,
  about 196 bytes per row. Scale up in steps and check the size of the file before committing a model
  to the repository (GitHub refuses files over 100 MB). The Trainer needs a large Java heap for
  that many rows: start it with `java -Xmx4g` (or more).
- **Models saved before the piece counts or the material balance.** A model file made before the
  counts (72 features) or before the balance (84 features) still loads, because the file format did
  not change, but its trees never look at the newer features. Run the Trainer again to get the
  benefit. An older `rf-v1.model` that someone trained and left uncommitted in `src/main/resources` is replaced by the committed one when the branch is pulled; if git refuses because the untracked file would be overwritten, move that file away first.
- **Not in the report.** The design document also lists per-feature importances. The forest does
  not compute them yet.
- **Using the file.** Either copy it to `src/main/resources/rf-v1.model` and rebuild, or run the app
  with `-Dcheckmate.model=<file>`.
- **Replacing the committed model.** Train, copy the new file over
  `Code/checkmate/src/main/resources/rf-v1.model`, run `mvn clean package`, run
  `ModelCheck bundled` and `mvn test`, and commit the file. It is 19.6 MB (about 5 MB once git
  compresses it), so every replacement adds that much to the repository's history; replace it when
  the model really has changed, not on every experiment. GitHub warns about files over 50 MB and
  refuses files over 100 MB: a model trained on a few hundred thousand rows will reach 38 MB or
  more, so check the size before committing. `.gitattributes` marks `*.model` as binary; do not remove
  that line, or git on Windows may rewrite the file's line endings and break it. The bundled model
  was trained on the 194,318-row sample file Team 7 produced from the Kaggle data (100,000 of its rows,
  settings in the table above), with `balanced` class sampling and seed 42.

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
WHITE, NEUTRAL and BLACK on eleven built-in positions (the start, a quiet opening, a middlegame with
every piece and the same middlegame with a queen, a rook or a knight missing, an early game in which
White has lost the queen, two endgames and two bare kings), next to what a chess player would say:

```powershell
java -cp target/classes com.checkmate.ml.ModelCheck src\main\resources\rf-v1.model
java -cp target/classes com.checkmate.ml.ModelCheck bundled        # the model the app would load
java -cp target/classes com.checkmate.ml.ModelCheck <model> "<full six-field FEN>" "<another FEN>"
```

If a position with a missing queen gets mostly NEUTRAL votes here, the forest is the cause, and the
answer is in training (more rows, other settings, see above) or in what the forest cannot see (next
section). If it gets the right votes here but the
app still shows NEUTRAL, the app is running another model than the file you checked (an older
`target/classes/rf-v1.model`, a different `-Dcheckmate.model`) or has a bug. The path from a move to
the screen is `GameService` -> `PredictionService` -> the forest, and it passes the forest's answer
through unchanged: a test of it with a model that separates material (no other changes) showed
WHITE and BLACK as soon as a queen was lost.

On the screens a NEUTRAL answer reads "Neither side is ahead" (`Advantage.aheadText`). Earlier builds
read "Neutral is ahead", which was only wording: NEUTRAL means neither side.

### What the forest cannot see

The forest reads the board as a list of labels and numbers. It does not know whose pieces attack
whose, so it cannot tell a piece that has been won for good from one that is about to be taken
back. The Kaggle file is full of the second kind. In our 194,318-row sample, positions in which one
side has a minor piece or more less are labelled like this (Stockfish's label, neutral limit 100):

| Phase of the game | Side that is behind has the move | Stockfish says NEUTRAL | Says the side ahead |
|---|---|---|---|
| Moves 1 to 10 | yes (290 rows) | 76% | 11% |
| Moves 11 to 30 | yes (9,657 rows) | 47% | 35% |
| Moves 11 to 30 | no (1,716 rows) | 10% | 80% |
| After move 30 | yes (7,918 rows) | 17% | 71% |
| After move 30 | no (4,156 rows) | 8% | 88% |

A position in which the side that is behind is to move is usually the moment after a capture, with
the recapture still to come, so Stockfish calls it close to even. When a person builds such a
position by hand ("White has just lost its queen, White to move") the forest answers the way the data
does, with a hedge. There are also very few examples to learn from: only 22 of the 194,318 rows have
a queen-sized difference in the first ten moves. This is why a queen lost early in a game can still
read NEUTRAL, or even lean the wrong way on one position. Endgames, which have far more examples and
fewer pieces to hide a recapture, are answered with much more confidence (76 to 87 of 100 trees in
`ModelCheck`).

What would help, in the order we would try it:

1. **More rows.** Training on all 194,318 rows of the sample instead of 100,000 scored 66.2% instead
   of 66.1%, found the same shares in the held-out table and doubled the file to 38 MB, so more
   rows of this kind do not help by themselves. The full file has millions of rows, which we could
   not try.
2. **A feature that sees captures.** For example the value of the best capture open to the side to
   move and whether the captured piece is defended. The `model` package already has the move
   generator. We tried simple attack features (attacked and undefended pieces for each side) and they
   gained only 0.5 points of accuracy, so we did not ship them; a proper exchange evaluation was not
   tried.
3. **A minimum leaf size.** Requiring 20 rows in a leaf made the file 3.4 MB instead of 19.6 MB for
   64.3% accuracy; it is not in the Trainer.
