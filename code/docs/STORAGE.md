# Storage format

Every game and every alternative line is a separate UTF-8 JSON file. Nothing is stored in a
database, so a match can be copied, inspected or deleted with a text editor.

```
<storage-root>/
├── games/<game-id>.json
├── branches/<branch-id>.json
└── hint-usage.csv
```

`<storage-root>` is `~/.checkmate` unless a folder is passed as the first command-line argument.

Writes are atomic: the JSON is written to a temporary file in the same folder and then moved over
the target, so a crash mid-save cannot leave a half-written match behind.

## Game file: `checkmate-game/1`

```json
{
  "format": "checkmate-game/1",
  "gameId": "484ec671-9051-4c61-b1dd-c798df85e5a1",
  "startTime": "2026-12-06T17:17:56.239673370Z",
  "endTime": "2026-12-06T17:32:10.512007114Z",
  "status": "CHECKMATE",
  "title": "Friday night",
  "startPosition": {
    "fen": "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    "prefixFens": []
  },
  "moves": [
    {
      "ply": 1,
      "move": { "from": "e2", "to": "e4", "promotion": null },
      "before": {
        "fen": "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
        "prefixFens": []
      },
      "after": {
        "fen": "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
        "prefixFens": ["rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"]
      },
      "beforeEval": { "status": "OK", "label": "NEUTRAL", "modelVersion": "rf-v1" },
      "afterEval":  { "status": "OK", "label": "NEUTRAL", "modelVersion": "rf-v1" },
      "gameChanging": false
    }
  ]
}
```

| Field | Meaning |
| --- | --- |
| `format` | File kind and version. A different string is rejected as an unknown format. |
| `gameId` | Must match the file name; a mismatch is treated as corruption. |
| `startTime` | ISO-8601 instant, used to order the history list (newest first). |
| `title` | Optional player-given name. Absent or blank means the list shows "Game <first 8 of the id>". |
| `endTime` | ISO-8601 instant written once when the game reaches a final status, so the playing time of a finished game can be shown in the history list. Missing in games saved by older builds; those show no duration. |
| `status` | `ACTIVE`, `CHECKMATE`, `STALEMATE`, `DRAW` or `RESIGNED` at the time of the last save. An `ACTIVE` game has no `endTime`. |
| `resignedBy` | `WHITE` or `BLACK`, present only when the game ended by resignation. |
| `startPosition.fen` | Full six-field FEN of the position the game began from. |
| `startPosition.prefixFens` | Always empty for a game; kept so games and branches share one shape. |
| `moves` | Ordered records, `ply` 1, 2, 3 and so on, with no gaps or duplicates. |
| `move.promotion` | `QUEEN`, `ROOK`, `BISHOP`, `KNIGHT`, or `null`. |
| `before.prefixFens` | Every FEN that came before this one, oldest first. This is what makes an exact replay possible. |
| `beforeEval` / `afterEval` | `{status, label, modelVersion}`. `status` is `OK`, `UNAVAILABLE` or `INVALID_POSITION`; `label` is `WHITE`, `NEUTRAL` or `BLACK` and is present only when `status` is `OK`. A build with no classifier stores `UNAVAILABLE` with `modelVersion: "no-model"`, which the history screen shows verbatim. |
| `gameChanging` | True only when the two labels are a direct White↔Black reversal. Written on save and recomputed from the evaluations on load. |

A NEUTRAL or unavailable endpoint never produces a flag: `NEUTRAL → WHITE` is a move that clarified
an unclear position, not a swing, and `UNAVAILABLE → WHITE` is unknown territory rather than a
change.

## Branch file: `checkmate-branch/1`

```json
{
  "format": "checkmate-branch/1",
  "branchId": "9f0d6c2e-6a1f-4c02-9a3f-6f0f6f1a2b3c",
  "parentGameId": "484ec671-9051-4c61-b1dd-c798df85e5a1",
  "sourcePly": 1,
  "base": {
    "fen": "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    "prefixFens": []
  },
  "current": {
    "fen": "rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq - 0 1",
    "prefixFens": ["rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"]
  },
  "currentEval": { "status": "OK", "label": "NEUTRAL", "modelVersion": "rf-v1" },
  "moves": [
    {
      "ply": 1,
      "move": { "from": "d2", "to": "d4", "promotion": null },
      "before": { "fen": "…", "prefixFens": [] },
      "after": { "fen": "…", "prefixFens": ["…"] },
      "beforeEval": { "status": "OK", "label": "NEUTRAL", "modelVersion": "rf-v1" },
      "afterEval": { "status": "OK", "label": "NEUTRAL", "modelVersion": "rf-v1" },
      "gameChanging": false
    }
  ]
}
```

| Field | Meaning |
| --- | --- |
| `parentGameId` | The game this line departs from. The game file is read, never written. |
| `sourcePly` | The original move that was replaced; the branch starts at the position before it. |
| `base` | Position before `sourcePly`, with its prefix history. |
| `current` | Position after the latest alternative move, with its prefix history. Equal to `base` while the branch is empty. |
| `currentEval` | Evaluation of `current`; keeps unavailable results as they are. Each move record also carries its own `beforeEval` and `afterEval`, so the first alternative is compared against the judgement of `base` stored in its `beforeEval`. |
| `moves` | Records inside the branch, numbered from 1 (not from `sourcePly`). |

A branch file is never merged back into a game file. Deleting a branch loses only the experiment.

## Deleting

The history screen can remove games. Deleting one game removes `games/<game-id>.json` and every
branch whose `parentGameId` points at it, because an alternative line without its game cannot be
reopened. **Delete all games** empties both `games/` and `branches/`. The hint log is never touched,
since it belongs to the usability study rather than a single game.

## Hint log: `hint-usage.csv`

Plain CSV with a header row, one row per request:

```
requestTime,sessionId,positionId,hintCount
2026-12-06T17:18:02.441Z,484ec671-9051-4c61-b1dd-c798df85e5a1,"rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",3
2026-12-06T17:18:07.009Z,484ec671-9051-4c61-b1dd-c798df85e5a1,"7k/P7/8/8/8/8/8/7K w - - 0 1",0
```

`hintCount` is the number of moves actually returned, so a position with no legal moves records a
zero rather than nothing at all. The full FEN is used as the position id, so a row can be matched
back to a saved move without any extra lookup.

## What happens with bad files

- A missing file is reported as "no saved game with id …".
- A file that cannot be parsed, has the wrong `format`, or names a different id is reported as
  corrupt; the history list skips such files with a warning on stderr instead of failing to open.
- `list()` ignores anything in `games/` that is not a readable game, so a stray text file or a
  partially copied match never blocks the app.
- `title` and `resignedBy` are optional, so files written by earlier builds still open and
  show no custom name and no resignation. Any other key in a game file is ignored.
