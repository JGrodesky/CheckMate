# Check-Mate

A two-player chess game for one device, with match history, game-changing-move detection, legal
hints, move suggestions in the history, resignation and "Try alternative" replay. Written in Java 17 with Swing,
with no external runtime dependencies.

New here? [`docs/SETUP.md`](docs/SETUP.md) lists exactly what to install and the commands to run.

This repository is the build for **Gurkirat Singh's components**: everything except the dataset,
the Random Forest classes and their training, which are Jude Grodesky's. The move recommender is
part of this build because it only needs a classifier to ask. The trained model joins the same
build through one interface and one services file, with no change to the code here. A trained
model is bundled in the repository, so nobody has to train one before running the app (see
[Plugging in the trained model](#plugging-in-the-trained-model)).

## Requirements

| Tool | Version | Notes |
| --- | --- | --- |
| JDK | 17 or newer | The code uses records, switch expressions and pattern matching for `instanceof`. |
| Maven | 3.6+ | Builds the project, runs the tests and can start the app. |
| VS Code | optional | Only as an editor; its built-in terminal is a fine place to run the commands. |
| Font with chess glyphs | optional | DejaVu Sans, Segoe UI Symbol, Noto Sans Symbols 2 or Apple Symbols draw the pieces; without one the board falls back to letters. |

Check the JDK first:

```bash
java -version      # must print 17 or later
mvn -version       # prints the Java version Maven will use
```

## Building, testing and running

Installing the JDK and Maven on Linux, macOS and Windows is covered step by step in
[`docs/SETUP.md`](docs/SETUP.md). Once `java -version` and `mvn -version` both work, everything runs
from a terminal opened in `CheckMate-2/Code/checkmate`, the folder that contains `pom.xml` (in VS
Code: *File → Open Folder…* on that folder, then *Terminal → New Terminal*).

1. **Run the tests** (the same on every system).

   ```bash
   mvn test
   ```

   All 51 tests should pass in a few seconds. The output shows `Tests run: 48, Failures: 0, Errors: 0`
   and ends with `BUILD SUCCESS`.

2. **Test, build and start the app with one command.** `mvn package` runs the tests first, so a
   failing test stops the build and the app does not start. A window titled *Check-Mate* opens with
   a fresh game on the board.

   Linux and macOS:

   ```bash
   mvn clean package && java -jar target/checkmate.jar
   ```

   Windows Command Prompt:

   ```bat
   mvn clean package && java -jar target\checkmate.jar
   ```

   Windows PowerShell 5.1 does not understand `&&`, so run the two commands on separate lines.

### If something goes wrong

| Symptom | Fix |
| --- | --- |
| `mvn: command not found` | Install Maven 3.6+, open a new terminal and check it with `mvn -version`. |
| `invalid target release: 17` | Maven is using an older JDK. Run `mvn -version` and point `JAVA_HOME` at a JDK 17 or newer. |
| `HeadlessException` when running | The app is being launched in a terminal without a desktop session. Run it on a machine with a display, or forward one (`ssh -X`). |
| Board pieces look like letters | No installed font has the Unicode chess glyphs. Install DejaVu Sans (`fonts-dejavu` on Debian/Ubuntu) and restart. |
| The app cannot save games | The storage folder is not writable. Pass a different folder on the command line (see below). |

## Playing

Two players share the keyboard and mouse. The classifier's opinion of the position is not drawn on
the board during play, because the other player would see it. Help is there when a player asks for
it, and the opinion of every move is kept for Match history.

- Click a piece and then a destination square, or drag the piece. Legal destinations appear as dots
  (or rings, when the move is a capture).
- The last move is tinted, the side to move is named above the move list, and a red glow marks a
  king in check. When a pawn reaches the last rank a small dialog asks which piece you want.
- **Get moves** (under "Legal moves to try") shows up to three unranked legal moves, picked at
  random. Each player may ask three times per game; the card says how many requests are left, and
  the button is disabled for a player who has used them all. Clicking a move does not play it: the
  path is drawn on the board as a gold arrow, **Play this move** commits it and **Cancel** puts the
  board back.
- **Moves played** is a plain score sheet with no labels. Material captured by each side is shown
  below it.
- **Resign** ends the game at once and records which side resigned; the history screen shows the
  winner, and no further moves are accepted.
- At the end of the game an overlay names the result and offers **Review this game**, which jumps
  straight into history.

## Reading the history

*Match history* is where analysis lives.

- Saved games are listed newest first; the newest opens automatically.
- The **pencil** on a row renames a saved game; an empty name goes back to the automatic
  "Game 3a3a5e57" label. The **✕** deletes that game after a confirmation, and **Delete all games**
  clears the folder. Deleting a game also deletes any alternative lines that belonged to it.
- The board shows the game at the selected move. Click a move in the list, or a tick on the
  **Advantage timeline**, to step through the game.
- Each move carries the prediction that was stored when it was played, so opening history never
  asks the classifier for anything new. If the model file is missing or cannot be read, stored evaluations
  say "No classifier loaded" instead of inventing a number.
- The move sheet has **White** and **Black** columns, and every move is also tagged with the side that
  played it. The side is read from the position, not from the move number.
- **Game-changing moments** lists the moves whose advantage flipped directly from White to Black
  or the reverse. Clicking one jumps to the position *before* the mistake rather than after it, so the
  board shows the decision point and **Try alternative** replays that same move.
- **Try alternative** opens an alternative line starting from the position before the selected
  move. The board becomes interactive; the original game file is never written to, and a banner
  says so. **Return to original** goes back to the saved line.
- **Suggested moves** (on both history screens) asks the classifier to judge every legal move and
  lists the ones that leave the side to move ahead. It needs the trained classifier. Choosing one
  plays it inside an alternative line; it never touches the saved game.

## Sample game

`Code/checkmate/samples/games/` contains a hand-written game (G1) for the usability session. Copy it
into the games folder from the outer `CheckMate-2` folder. Linux and macOS:

```bash
mkdir -p ~/.checkmate/games
cp Code/checkmate/samples/games/00000000-0000-0000-0000-000000000001.json ~/.checkmate/games/
```

Windows (PowerShell):

```powershell
New-Item -ItemType Directory -Force "$HOME\.checkmate\games"
Copy-Item Code\checkmate\samples\games\00000000-0000-0000-0000-000000000001.json "$HOME\.checkmate\games\"
```

## Where games are stored

By default in `~/.checkmate`:

```
~/.checkmate/
├── games/<game-id>.json        one file per played game
├── branches/<branch-id>.json   alternative lines, never mixed into games
└── hint-usage.csv              one row per hint request
```

Pass another folder as the only argument to keep games somewhere else:

```bash
java -cp target/classes com.checkmate.CheckMateApp /tmp/checkmate-games
```

The file format is documented in [`docs/STORAGE.md`](docs/STORAGE.md).

## Plugging in the trained model

The trained model is one Random Forest, `com.checkmate.ml.RandomForest`. The training step saves it
to a single model file, and `PredictionService.withInstalledModel()` reads that file once when the
app starts and installs the forest. `CheckMateApp` already starts with that call. The file comes from

- the system property `checkmate.model`, for example
  `java -Dcheckmate.model=C:\models\rf-v1.model -jar target\checkmate.jar`, or
- if that is not set, the bundled resource `src/main/resources/rf-v1.model`.

`com.checkmate.ml.Trainer` makes the file from the Kaggle data (see below). **A trained model is
committed to the repository** as `src/main/resources/rf-v1.model` (19.6 MB, 100 trees, trained on
100,000 sampled rows of the Kaggle file; `.gitattributes` marks `*.model` as binary so git never changes
its line endings). `mvn package` puts it inside the jar, and the app uses it with no training and no
dataset on the machine. Train a new one only to replace it. If the file is missing, or it cannot be read, the app prints one line to the
error output and carries on: `PredictionService` answers `UNAVAILABLE` (model version `no-model`)
for every position. The game, the history screens and the storage format all handle that, so
nothing breaks while the model is still being trained. `docs/CLASSIFIER_HANDOFF.md` shows how to
download the data, run the trainer and check what a model file says with `ModelCheck`, and `PredictionServiceTest` covers a good file, a missing one
and a broken one.

Two tests protect this arrangement: `LayeringTest` fails if any package other than `application`
imports `ml`, or if `ml` imports anything except `model`, and `PerformanceAcceptanceTest` uses the
installed model automatically when there is one.

## Command line

```bash
cd CheckMate-2/Code/checkmate

mvn test                 # 51 tests
mvn package              # runs the tests, then builds target/checkmate.jar with a Main-Class manifest
mvn compile exec:java    # run from Maven without building the jar
java -jar target/checkmate.jar
```

On Windows use `cd CheckMate-2\Code\checkmate` and `java -jar target\checkmate.jar`.

## Project layout

```
src/main/java/com/checkmate/
├── CheckMateApp.java          window, navigation, object wiring
├── model/                     Move, Position, MoveRecord, GameSession, ReplayBranch, results
├── data/                      JSON reader/writer, MatchRepository, HintUsageLog
├── application/               rules engine, services (game, history, replay, hints, recommender),
│                              PredictionService (loads the one forest)
├── ml/                        the Random Forest: Dataset, PositionFen (a full FEN and a label),
│                              TreeNode, DecisionTree, RandomForest, Trainer (builds the model
│                              file from the CSV) and ModelCheck (shows what a model file says)
└── ui/                        theme, board, move list, timeline, play and review screens
```

The dependency direction is one way: `ui → application → data → model`, and `application → ml →
model`. Only `PredictionService` uses the `ml` package.

## Tests

`mvn test` runs 51 tests. There are no tests for the screens, only for the parts that are hard to
check by looking at the app.

- `MoveRecordTest` (2.2.1.1), `AdvantageTest` (2.2.1.2), `HistoryServiceTest` (2.2.2.1 to 2.2.2.3), `ReplayServiceTest`
  (2.2.3.1 to 2.2.3.3), `MatchRepositoryTest` (2.2.4.1 to 2.2.4.3), `HintServiceTest` (2.2.5.1 and
  2.2.5.2) and `HintBudgetTest` (2.2.6.1).
- `DatasetTest` (2.1.1.5), `DecisionTreeTest` (2.1.3.8 to 2.1.3.10), `RandomForestTest` (2.1.5.5) and
  `PositionFenTest` (2.1.7.5 to 2.1.7.7) cover how a class-balanced sample is drawn, how the forest
  splits a node, how its trees vote and how a position becomes 85 features, piece counts and the
  material balance included.
- `PredictionServiceTest` (2.3.1 and 2.3.2) and `LayeringTest` (2.3.3) cover the seam with the
  classifier.
- `MatchHistorySystemTest` (3.3.1), `AlternativeLineSystemTest` (3.3.2),
  `RecommendationSystemTest` (3.4.1), `LegalHintSystemTest` (3.5.1 and 3.5.2) and
  `PerformanceAcceptanceTest` (4.3).

Every one of these is described in the design document under the same number. `docs/TESTING.md`
maps each test case to the test that implements it. The usability study (4.2) is done by hand
with participants and has no automated test.

## Additions beyond the submitted document

These go beyond the first version of the design. All but the last are written into the matching
parts of the corrected project document. 

- Resignation, stored as the game status `RESIGNED` with the resigning side.
- Rename and delete for saved games, and a title and end time in the game file.
- `GameController`, the play screen's way into `GameService`.
- A hand-written sample game for the usability session.
- Loading the one trained forest from a model file (`RandomForest::loadModel`, called by
  `PredictionService::withInstalledModel`).
- A captured-pieces tray and a White/Black move sheet on the play screen (screen details only).

## Limits


- There is no undo and no engine opponent. The design is a shared-device two-player game.
- Alternative lines are saved, but the history screen only lists games. A branch is reopened from
  the game it belongs to.
