# Testing notes

`mvn test` runs every automated test in this build (51 at the time of writing). The tests are in the
top-level `tests/` folder; `code/pom.xml` points Maven at it with `testSourceDirectory`. The table maps the
test cases in the design document to the code that runs them, so a reviewer can go from the
document to a test and back.

## Which tests exist and why

There are no tests for the screens. Buttons, labels, layout and colours are obvious the moment the
app is opened, and the tests would only repeat what a person sees. The tests instead cover the
things that are easy to get wrong and hard to notice: how flags are decided, what is written to
disk, whether a saved game can be changed by accident, whether hints are legal for the position
that is really on the board, whether the three-request limit holds for each player, and whether the
classifier can be added later without changing anything else.

The chess rules were also checked by hand, outside the test suite, against the standard move-count
positions (the start position, "Kiwipete" and four others).

## Traceability

| Doc test | What it covers | Where it lives |
| --- | --- | --- |
| 2.1.1.5 | `Dataset::balancedBootstrap` draws as many rows of each label as of every other, with replacement; an empty dataset is refused | `ml/DatasetTest` |
| 2.1.3.8 | `DecisionTree::splitNode` tries more features when the sampled ones cannot split a node, and leaves identical rows as one mixed leaf | `ml/DecisionTreeTest` |
| 2.1.3.9 | `DecisionTree::splitNode` splits on the White queen count when the queen is on a different square in every row, and the tree then recognises a queen on a new square | `ml/DecisionTreeTest` |
| 2.1.3.10 | `DecisionTree::splitNode` splits on the material balance (feature 84) when no single count or square separates WHITE, NEUTRAL and BLACK | `ml/DecisionTreeTest` |
| 2.1.5.5 | `RandomForest::votes`: the three vote counts add up to the number of trees and `evaluate` follows the top vote | `ml/RandomForestTest` |
| 2.1.7.5 | `PositionFen::fromFen` has 85 features and counts 8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1 pieces at the start, with material balance 0; features 70 to 84 are numbers | `ml/PositionFenTest` |
| 2.1.7.6 | `PositionFen::fromFen` counts follow the pieces whatever their squares, side to move or clocks; `countFeature` maps each letter | `ml/PositionFenTest` |
| 2.1.7.7 | `PositionFen::fromFen` material balance is White's points minus Black's (pawn 1, knight 3, bishop 3, rook 5, queen 9, kings 0), whatever the squares, side to move or clocks | `ml/PositionFenTest` |
| 2.2.1.1 | `MoveRecord::create`: direct reversals, unchanged advantage, neutral and unavailable endpoints | `model/MoveRecordTest` |
| 2.2.1.2 | `Advantage::aheadText`: "White is ahead", "Black is ahead", "Neither side is ahead" (never "Neutral is ahead") | `model/AdvantageTest` |
| 2.2.2.1 | `HistoryService::recordAccepted` and `findGameChanging` on toy G1 and G2 | `application/HistoryServiceTest` |
| 2.2.2.2 | `HistoryService::loadHistory` returns the game that is still being played | `application/HistoryServiceTest` |
| 2.2.2.3 | A failed save is reported and the move stays in memory | `application/HistoryServiceTest` |
| 2.2.3.1 | `ReplayService::createBranch` and `returnToOriginal` at plies 1 and 3 | `application/ReplayServiceTest` |
| 2.2.3.2 | `ReplayService::playAlternative` applied three times to B1 | `application/ReplayServiceTest` |
| 2.2.3.3 | Bad plies and an illegal alternative are refused and change nothing | `application/ReplayServiceTest` |
| 2.2.4.1 | `MatchRepository::save`, `load` and `saveBranch`: bytes of the originals before and after a branch is saved, the branch file decoded with the format in `STORAGE.md` | `data/MatchRepositoryTest` |
| 2.2.4.2 | A hand-edited flag is calculated again from the evaluations | `data/MatchRepositoryTest` |
| 2.2.4.3 | Missing and corrupt games are told apart; unreadable files are left out of the list | `data/MatchRepositoryTest` |
| 2.2.5.1 | `HintService::legalHints`: sizes 0, 2, 3, 3, 1, distinct promotions, one log event per request | `application/HintServiceTest` |
| 2.2.5.2 | A limit outside 1 to 3 is refused before rules or log; a failing log does not stop the hints | `application/HintServiceTest` |
| 2.2.6.1 | `HintBudget`: three requests per player per game, separate counts, reset, side to move | `application/HintBudgetTest` |
| 2.3.1 | `PredictionService::predict`: no model, unreadable FENs, a failing classifier, the cache | `application/PredictionServiceTest` |
| 2.3.2 | `PredictionService::withInstalledModel`: a good model file is installed as `rf-v1`; a missing file, a file that is not a forest and a cut-off file each leave the app without a model; a forest trained on queen counts is installed and still tells a queen on a new square from none | `application/PredictionServiceTest` |
| 2.3.3 | Only `application` imports `ml`, `ml` imports only `model`, and the layers only point downwards | `architecture/LayeringTest` |
| 3.3.1 | Play P0 to P3, reopen from history, flags against the reversal rule, the unavailable-at-P1 run | `system/MatchHistorySystemTest` |
| 3.3.2 | Try `d2d4` and `d7d5` at ply 1 of saved G1, return, reopen; original file unchanged byte for byte | `system/AlternativeLineSystemTest` |
| 3.4.1 | Suggestions in a saved game and on a branch; balanced-move fallback; empty list at Z; no classifier | `system/RecommendationSystemTest` |
| 3.5.1 | Hints at P0 and at A1 on a branch: three distinct legal moves, Black moves at A1, no prediction calls, no change to the board or history, log rows | `system/LegalHintSystemTest` |
| 3.5.2 | Three hint requests per player per game, refused fourth request, reset, empty result costs nothing | `system/LegalHintSystemTest` |
| 4.3 | Twenty requests (ten evaluations, ten recommendations), slowest under 2.000 s | `system/PerformanceAcceptanceTest` |

Tests 2.1.3.8, 2.1.3.9, 2.1.5.5, 2.1.7.5, 2.1.7.6, 2.2.1.2, 2.2.2.2, 2.2.2.3, 2.2.3.3, 2.2.4.2, 2.2.4.3, 2.2.5.2, 2.2.6.1, 2.3.1 to 2.3.3, 3.4.1 and
3.5.2 were not in the first version of the design document. They were added to it,
in the section where each one belongs, because each guards behavior that is easy to break and hard
to see.

Not covered by a JUnit test: 31 of the 39 test cases of section 2.1 (designed in the report, not
automated), 3.1 (training run, done with the Trainer), 3.2 (prediction, run by passing FENs to
`PredictionService::predict`) and 4.1 (accuracy, read from the Trainer's report). Test 4.2 is the
usability study with participants and cannot be automated. Its toy game is
`code/samples/games/00000000-0000-0000-0000-000000000001.json` (SETUP.md says where to copy it).

Every test has a readable name that starts with its document number, for example
"Test 3.3.2 - try d2d4 and d7d5 at ply 1, return, reopen G1", so a failing test in the Maven report
points straight to the document.

## Fixtures

`tests/com/checkmate/Fixtures.java` holds the toy data from the document: the nine FENs
(P0 to P3, A1 to A3, H and Z), the game ids G1, G2 and B1, the moves, and the fixed evaluations
with model version `toy-v1`. It also has two repository doubles (one that records every save, one
whose saves always fail) and a predictor double that answers from a fixed table and remembers what
it was asked.

The expected results in the tests are written out by hand from the document instead of being
computed with the code under test. If the production code and the expectation shared a bug, the
test would not notice it.

## How the system tests work

Each system test builds the real objects (`RulesAdapter`, `PredictionService`, `HistoryService`,
`MatchRepository`, `GameService`, `ReplayService`, `HintService`) on a temporary folder and uses
them the way the screens do. They look at files and returned records only, so they run without a
display.

- `MatchHistorySystemTest` counts classifier calls to show that opening a saved game asks for no
  new prediction, and plays through the real game-end rules.
- `LegalHintSystemTest` counts classifier calls around hint requests as well.
- `AlternativeLineSystemTest` compares the raw bytes of the original file before and after
  branching, which is the strongest check that the original was not modified.

## Performance run (test 4.3)

The test installs the trained model if there is one (`PredictionService.withInstalledModel()` reads
`-Dcheckmate.model` or the bundled `rf-v1.model`, which is committed to the repository, so the test
normally runs with the real model; its slowest request was 0.008 s in the final run, and it differs a little from run to run) and otherwise falls back to the small model in
`tests/com/checkmate/TestPositionModel.java`. It prints which one it used, followed by all
twenty timings with the operation and the FEN. The first measured request at each position starts
from an empty cache, as the document asks, and the limit applies to the slowest request, not the
average.

With the test model the slowest request takes a few milliseconds, with the trained forest a few
milliseconds more; both are far below the 2 s limit. Repeat the run on the machine the program is
shown on, because the limit is about that machine.

## Running the tests

```bash
cd code
mvn test
```

The tests need JUnit 5, which Maven downloads on the first run. Run them from the `code` folder:
`LayeringTest` reads `src/main/java` relative to it and fails, instead of passing, when it is started
from another folder.
