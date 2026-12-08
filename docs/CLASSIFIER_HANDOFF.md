# Adding the trained classifier

This page is for whoever finishes the dataset, the Random Forest classes and the training. You do
not need to change anything in `model`, `data`, `application` or `ui`, and you do not need to touch
`CheckMateApp`. The app asks one class, `PredictionService`, "who is ahead in this position?", and
that class gets its answer from whatever classifier is registered.

## What you add

Two things, both on your side of the project.

**1. A provider class** (anywhere in your package, for example `com.checkmate.ml.ForestProvider`):

```java
package com.checkmate.ml;

import com.checkmate.application.ClassifierProvider;
import com.checkmate.application.PredictionService;

public class ForestProvider implements ClassifierProvider {

    private static final String VERSION = "rf-v1";

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public PredictionService.Classifier load() throws Exception {
        IClassifier forest = loadTrainedForest();          // your code: read the saved model
        return PredictionService.Classifier.labels(VERSION,
                fen -> forest.evaluate(PositionFen.fromFen(fen)));   // your code: FEN to PositionFen
    }
}
```

The class has to be `public` and have a public constructor with no arguments. `version()` is stored
with every evaluation, so old games keep the name of the model that judged them. Change the string
when you retrain.

**2. A services file** at
`src/main/resources/META-INF/services/com.checkmate.application.ClassifierProvider` with one line,
the full class name:

```
com.checkmate.ml.ForestProvider
```

That is all. `CheckMateApp` starts with `PredictionService.withInstalledModel()`, which finds the
provider, calls `load()` once and installs the result.

## What the app gives you and expects back

- You receive a full six-field FEN string for a position that has already been checked as readable.
  Unreadable FENs never reach you; the service answers `INVALID_POSITION` itself.
- Return an `Advantage` (`WHITE`, `NEUTRAL` or `BLACK`) through `Classifier.labels(...)`. If you
  would rather report problems yourself, return an `EvaluationResult` from a plain
  `PredictionService.Classifier` instead.
- If `classify` throws or returns `null`, the position is shown as unavailable and the game goes on.
  Nothing is cached for that position, so the next request tries again.
- Results are cached by FEN (the most recent 512 positions), so you will not be asked about the same
  position repeatedly while the app is running.
- If `load()` throws (for example the model file is missing), the app prints one line to the error
  output and runs without a model. Nothing crashes.

## Things worth knowing about the skeleton classes

`PositionFen` in the skeleton only has a private `fen` field and an empty constructor, and
`IClassifier.evaluate` returns `Advantage`. Both are fine for the hand-off as they are. You will
need some way to build a `PositionFen` from a FEN string (the example above calls it `fromFen`);
that belongs to your side.

Positions are classified from the point of view of the position itself, and the label is expected to
be about who is ahead, not whose turn it is. The recommender relies on this: it plays each legal
move, classifies the resulting position and keeps the moves after which the side that moved is
ahead.

## Checking that it works

```bash
cd CheckMate-2/Code/checkmate        # on Windows: cd CheckMate-2\Code\checkmate
mvn test
```

- `PerformanceAcceptanceTest` (test 4.3) notices the installed model by itself and times it. Its
  output starts with `Performance test with trained model rf-v1`. Without a model it says it used
  the test stand-in. Every request has to finish in under 2 seconds, so keep an eye on the
  recommendation timings: one recommendation classifies every legal reply, usually 20 to 40
  positions.
- `LayeringTest` fails if code outside the `ml` package starts importing `ml`. If it fails after
  your change, move the dependency back behind `ClassifierProvider`.
- `PredictionServiceTest` already covers a missing, failing and working provider with small test
  providers, so it does not depend on yours.

To try it by hand, start the app, play a move and open **Match history**: the analysis bar and
the evaluation of each move should show your labels, and the model version should read `rf-v1`.
