**Check-Mate**

**Chess Improvement App for Learning Better Moves**

# Table of contents

* [Introduction](#introduction)
  * [1.1 Purpose](#purpose)
  * [1.2 Scope](#scope)
  * [1.3 Document overview](#document-overview)
* [Glossary](#glossary)
* [Requirement document](#requirement-document)
  * [3. User Requirements](#user-requirements)
  * [4. System Requirements](#system-requirements)
    * [2. Match history and game-changing moves:](#match-history-and-game-changing-moves)
    * [3. Move Recommender](#move-recommender)
    * [4. Legal hints:](#legal-hints)
* [Architectural design](#architectural-design)
* [Structural modeling](#structural-modeling)
  * [Figure C2 Aggregation and associations](#figure-c2-aggregation-and-associations)
  * [Figure C3 Generalization](#figure-c3-generalization)
  * [Figure C4: Recommendation Classes](#figure-c4-recommendation-classes)
  * [Class definitions](#class-definitions)
  * [Shared interfaces used by these features](#shared-interfaces-used-by-these-features)
  * [Values returned by the interfaces](#values-returned-by-the-interfaces)
* [Interaction modeling](#interaction-modeling)
  * [Data Driven Behavior Modeling](#data-driven-behavior-modeling)
    * [Figure B3 Record history and explore an alternative](#figure-b3-record-history-and-explore-an-alternative)
    * [Figure B4 Show legal hints](#figure-b4-show-legal-hints)
    * [Figure B5: Move Recommend](#figure-b5-move-recommend)
  * [Interaction Modeling Using Sequence Diagrams](#interaction-modeling-using-sequence-diagrams)
    * [Figure S3a Record moves and identify swings](#figure-s3a-record-moves-and-identify-swings)
    * [Figure S3b Open saved match history](#figure-s3b-open-saved-match-history)
    * [Figure S3c Replay a game-changing move](#figure-s3c-replay-a-game-changing-move)
    * [Figure S3d Request legal hints](#figure-s3d-request-legal-hints)
    * [Figure S4: Recommend a Move](#figure-s4-recommend-a-move)
* [Programming environment](#programming-environment)
  * [External software packages/libraries and their roles in the development of the system](#external-software-packageslibraries-and-their-roles-in-the-development-of-the-system)
  * [The extent of AI-assisted coding](#the-extent-of-ai-assisted-coding)
* [Data description](#data-description)
* [Test cases (design)](#test-cases-design)
  * [2. Unit+component testing](#unitcomponent-testing)
    * [2.2 Match history replay and legal hints](#match-history-replay-and-legal-hints)
    * [2.3 Classifier plug-in](#classifier-plug-in)
  * [3. System-wise testing](#system-wise-testing)
    * [3.3 Match history and game-changing moves:](#match-history-and-game-changing-moves-1)
    * [3.4 Move recommender](#move-recommender-1)
    * [3.5 Legal hints](#legal-hints-1)
  * [4. Acceptance testing for non-functional requirements](#acceptance-testing-for-non-functional-requirements)
    * [4.2 Usability](#usability)
    * [4.3 Performance](#performance)
* [Testing results](#testing-results)
  * [Unit and component testing (Sections 2.2 and 2.3)](#unit-and-component-testing-sections-2.2-and-2.3)
  * [System testing (Sections 3.3, 3.4 and 3.5)](#system-testing-sections-3.3-3.4-and-3.5)
  * [Acceptance testing (Section 4)](#acceptance-testing-section-4)
  * [Requirements and the tests that check them](#requirements-and-the-tests-that-check-them)
  * [What is not covered by automated tests](#what-is-not-covered-by-automated-tests)
* [User’s Guide](#users-guide)
  * [Starting the program](#starting-the-program)
  * [Demonstrating execution of user requirements](#demonstrating-execution-of-user-requirements)
  * [Playing a game](#playing-a-game)
  * [Match history](#match-history)
  * [Suggested moves](#suggested-moves)
  * [When no classifier is installed](#when-no-classifier-is-installed)
* [Summary of completed and incomplete work](#summary-of-completed-and-incomplete-work)
  * [Completed](#completed)
  * [Incomplete, and why](#incomplete-and-why)
* [AI-assisted meeting logs](#ai-assisted-meeting-logs)
* [Location for GitHub repository](#location-for-github-repository)

# Introduction

## 1.1 Purpose

You just lost another game of chess, and once again, you’re not sure how. The opening was rehearsed, things felt fine in the middle, and within your next blink, it fell apart. Most players will never find out what went wrong. They just try again and make the same mistakes. Check-Mate is built to change that. Two players can enjoy a game of chess on the computer, and once it is done, the entire game remains at your fingertips. The player can jump back, get shown the moments with the largest impacts, and even change the outcome for further understanding. To become a trusted judge, the classifier behind Check-Mate learns from thousands of positions that a world-class engine has already scored. So the next time you blink into a loss, open your eyes and find the moment.

## 1.2 Scope

This report covers: a two-player, same-device chess game that enforces standard rules and records every move; the match history, where a saved game is opened again, its game-changing moves are shown and the player can replay from an earlier position in a separate alternative line; legal-move hints, three requests per side in each game; suggested moves while looking back at a game in the match history; and the plug-in point (PredictionService, Classifier and ClassifierProvider) through which Jude Grodesky’s classifier is connected without changing any of this code.

This report does not cover building and training the classifier, its dataset, or its tests; those are Jude Grodesky’s work. The system as a whole does not include an AI opponent that plays moves (no search-based engine is built), online/networked multiplayer, or mobile support.

## 1.3 Document overview

The sections follow the order given in the assignment: Glossary, Requirement document, Architectural design, Structural modeling, Interaction modeling, Programming environment, Data description, Test cases (design), Testing results, User’s Guide, Summary of completed and incomplete work, AI-assisted meeting logs and the location of the GitHub repository. The requirement, structural, interaction and test sections keep the numbers of the team design document, so requirement 1 and tests 2.1, 3.1, 3.2 and 4.1 (the classifier) are not repeated here. References to 1.1 and 1.2 inside system requirement 3 mean the classifier requirements of the team design document. User requirement 4 and system requirement 4 (legal hints) were written down in this report because the design document described the hint feature in its diagrams and tests but gave it no requirement of its own.

# Glossary

| FEN (Forsyth–Edwards Notation) | A short text format that fully describes a single chess position: where every piece is, whose turn it is, and a few other game-state details. |
| :---- | :---- |
| **Ply** | One move by one player. A "move" in chess usually means a ply by White followed by a ply by Black. |
| **Classifier** | A trained model that assigns a category (here, an "evaluation bucket") to new, unseen input rather than predicting an exact number. It is built separately and reached only through PredictionService. |
| **Evaluation bucket** | One of three categories ("White advantage," "Balanced," "Black advantage") that the classifier assigns to a position. |
| **Swing move** | A move after which the predicted evaluation bucket changes sharply from the bucket before the move — i.e., a move that noticeably shifted who appears to be ahead. |
| **Legal move generation** | The process of determining, for a given position, every move that is allowed under the rules of chess.  |
| **Predicted Advantage**  | The side that the classifier predicts is currently favored in a chess position. |
| **Board Position** | The arrangement of the chess pieces on the board at a specific point in the game. |
| **Alternative Path** | A different sequence of moves explored from a previous position instead of continuing with the original game. It is stored as a separate branch file and never changes the original game. |
| **Prediction Result** | The result produced by the classifier indicating which side is predicted to have the advantage. |
| **Game-Changing Move** | A move that causes the predicted advantage to change from one side to the other. |
| **Legal hint** | One of up to three legal moves shown to a player who is stuck. They are picked at random from the legal moves and are not ranked, so a hint does not say that a move is good. |
| **Hint request** | One press of "Get moves." Each side has three requests in a game. |
| **Usability** | The degree to which a system is easy to learn, understand, navigate, and use effectively by its intended users. |
| **Stand-in classifier** | A very small deterministic model (TestPositionModel, in the test folder) that adds up material and centre control. It is used by the tests and for the screenshots in this report, and is not the trained classifier. |

# Requirement document

## 3\. User Requirements

**Functional**

2. Match history and game-changing moves:

   The system shall record the moves made during a chess game and identify moves that cause a significant change in the predicted advantage between White and Black. The system shall allow the user to select one of these game-changing moves, replay the game from that position, and try a different move to explore an alternative path.

   Rationale**:** This allows players to review important moments in their games and understand how different decisions could have changed the predicted outcome. It also provides a way to experiment with alternative moves instead of only reviewing the original game.

3. While looking back at a finished game in the match history, the system shall be able to suggest a move for the player to consider.

   Rationale: A recommendation allows users to explore paths they have not seen, and prevents them from getting stuck when they cannot determine alternate moves.

4. While playing, the system shall be able to show a player who is stuck a few legal moves to think about, without saying which of them is best. Each player gets three such requests in a game.

   Rationale: New users can get unstuck without the system playing for them. How often hints are used also shows how easy the application is to use (see the usability requirement).

**Non \- Functional**

2. Usability

   The system shall provide a simple and understandable interface that allows users to play chess, view prediction results, access match history, and replay game-changing moves without requiring technical knowledge.

   Rationale**:** A user-friendly interface allows players to easily use the main features of the application without confusion or unnecessary difficulty.

3. Performance

   The moves made on the chessboard should appear without noticeable delay. A finished game should be reviewed in a few seconds, and a move recommendation will appear shortly after requested.

   Rationale: The system will respond quickly because our features are only important if players are willing to use them, rather than opting out because of longer wait times.

## 4\. System Requirements

* **Functional**

### 2\. Match history and game-changing moves:

| Description |  Record the moves made during a chess game, monitor the change in predicted advantage after each move, and identify moves that cause a significant change in the predicted evaluation. Allow the user to select a game-changing move, return to that position, and try an alternative move.  |
| :---- | :---- |
| **Inputs and source** |  Chess moves made by the user, the current board position represented as a FEN string, and the evaluation prediction returned by the trained position classifier.  |
| **Outputs** |  A match history containing the moves played and their predicted evaluations; a list of identified game-changing moves; and an interactive board position from which the user can explore an alternative move.  |
| **Precondition** |  A chess game has been started; the system can record moves and board positions, and the trained position classifier is available to evaluate each position.  |
| **Algorithm / Action** |  1\. Record each move made during the game. 2\. Send the resulting board position to the trained classifier. 3\. Store whether the classifier predicts an advantage for White or Black. 4\. Compare the prediction with the prediction from the previous position. 5\. If the predicted advantage changes from White to Black or Black to White, mark the move as a game-changing move. 6\. Display these moves in the match history. 7\. When the user selects a game-changing move, restore the board to that position. 8\. Allow the user to make a different move and generate a new prediction.  |
| **Postcondition** |  The system has recorded the game history and identified moves that changed which side was predicted to have the advantage. The user can replay from these positions and explore alternative moves without deleting the original game.  |

### 3\. Move Recommender

| Description | Given any legal board position being viewed in the match history (not during an active game), determine possible positive moves, and using the trained classifier, suggest one(s). |
| :---- | :---- |
| **Inputs and source** | The board position selected during review in the match history; the trained classifier (produced by 1.1, accessed through 1.2). |
| **Outputs** | A list of candidate moves (or single pick), each with its predicted class. |
| **Precondition** | A legal board position is available; a trained classifier is available via 1.1. |
| **Algorithm / Action** | 1\. Generate every legal move from the position using the shared move-legality component. 2\. For each candidate move, compute the resulting FEN and obtain its predicted class by calling 1.2. 3\. Return the moves predicted in favor of the side to move, or the balanced ones if there are none. |
| **Postcondition** | A recommended move (or list of candidates) is available to present to the user. |

### 4\. Legal hints:

| Description | Show up to three legal moves for the player to think about, without ranking them or saying which is best, and record each request for the usability study. Each player gets three requests per game. |
| :---- | :---- |
| **Inputs and source** | The position on the board and the game it belongs to; the legal moves from the shared move-legality component (RulesAdapter); the count of requests already used by each side in that game. |
| **Outputs** | A list of one to three distinct legal moves shown as “Legal moves to try”; one row in the hint log (request time, session, position ID and number of moves returned); the number of requests the side has left. |
| **Precondition** | The game is active and the side to move has at least one request left. |
| **Algorithm / Action** | 1\. Look up how many requests the side to move has left; if there are none, refuse and log nothing. 2\. Get every legal move for the position. 3\. Pick up to three of them at random, without asking the classifier. 4\. Write one row to the hint log; if the write fails, still show the hints. 5\. Count the request against that side unless no move was returned. |
| **Postcondition** | The player sees legal moves to try. The board, the game and the saved history are unchanged. |

* **Non \- Functional**

2. Usability: The system shall allow users to independently navigate the application and use the main features, including playing a chess game, viewing prediction results, accessing match history, and replaying game-changing moves.

   Measurement: Conduct a usability test with users who have basic chess knowledge. Ask each user to complete the four specified tasks without assistance. The requirement passes if at least 80% of users successfully complete all four tasks without assistance.

3. Performance: A position evaluation or move recommendation shall be returned within 2 seconds of being requested.

   Time 20 representative evaluation/recommendation requests on the target hardware; pass if the slowest response is under 2 seconds.

# Architectural design

We utilize a **four-layer** architecture: User Interface, Application, Machine Learning,  and Data. User Interface calls Application; Application Calls Machine Learning and Data, Machine Learning calls Data. The Machine Learning layer is Jude Grodesky’s; the description below is the architecture my parts sit in.

Our system's dependencies run in one direction: the UI calls match review and recommendation, those call the classifier and move-legality code, and those call the data storage. Each layer can be built and tested on its own, allowing for clean test logic and easy distribution amongst developers (team members.)

This also organizes the non-functional requirements I am responsible for. Usability only involves interaction with the UI, and does not expect the user to directly touch the other layers. Speed in particular benefits as we can test the performance time of Application and Machine Learning elements independently of their corresponding UI, allowing differentiation between the sources of performance bottlenecks. In comparison, most of the other architectures can be utilized in parts of the code (certain layers), but are not a good choice for the whole project.

* **Repository:** It works best when many independent components share one large data store. Our shared data is just a model file and some saved games, and our components call each other directly and intermingle.  
* **Pipe and filter:** Our training will perform like this largely, as it is given a Data CSV and generates a full model. The other operations are less linear.  
* **MVC:** We could use this in our UI layer, however we currently only have one view planned. Nonetheless, this would be restricted to the UI, and functionality is spread in many application classes.

**Client-server** is the weakest option, as our project is offline and local.

![Layered architecture](images/fig_architecture_layers.png)

The shared model package holds the data records and enums (such as Position, MoveRecord, EvaluationResult and Advantage) that every layer uses. The classifier reaches the application layer only through PredictionService, which is given a classifier by a ClassifierProvider, so the ml package can be added without changing the other layers. A test (2.3.3) checks that the application, data, model and ui packages never use the ml package.

# Structural modeling

## Figure C2 Aggregation and associations

![Figure C2 Aggregation and associations](images/fig_C2_aggregation_associations.png)

A game aggregates its original moves and a replay branch aggregates the moves of the alternative line; both point to the positions they start from and end in.

## Figure C3 Generalization

![Figure C3 Generalization](images/fig_C3_generalization.png)

The hollow triangle points to ReviewPanel, the superclass. HistoryView and ReviewView inherit its selection state and implement its rendering operation. 

## Figure C4: Recommendation Classes

![Figure C4 Recommendation Classes](images/fig_C4_recommendation_classes.png)

RecommenderService uses RulesAdapter and PredictionService to build Recommendations, each made up of one Move, its resulting Position, and an EvaluationResult. Dashed arrows are dependencies, solid arrows are associations, and the open diamond means aggregation. GuidanceController also holds a HintBudget, which counts the hint requests of each side.

## Class definitions

Below are the class definitions for my parts (Figures C2 to C4 and the diagrams in Interaction modeling). The classifier classes of Figure C1 are Jude Grodesky’s.

| MoveRecord |
| :---- |
| Attributesply: int; move: Move; before: Position; after: Position; beforeEval: EvaluationResult; afterEval: EvaluationResult; gameChanging: boolean |
| Operations**create(ply: int, move: Move, before: Position, after: Position, prior: EvaluationResult, next: EvaluationResult): MoveRecordisReversal(prior: EvaluationResult, next: EvaluationResult): booleanwhiteMoved(): booleanside(): Advantage** |

An unchanged record of one move; only a direct WHITE/BLACK reversal sets gameChanging to true. 

| HistoryService |
| :---- |
| Attributesrepository: MatchRepository; sessions: Map\<UUID, GameSession\>; lastSave: SaveResult |
| Operations**register(game: GameSession): voidsession(gameId: UUID): GameSessionrecordAccepted(gameId: UUID, move: Move, before: Position, after: Position, prior: EvaluationResult, next: EvaluationResult): MoveRecordsave(gameId: UUID): SaveResultlastSave(): SaveResultrename(gameId: UUID, title: String): StringlistGames(): List\<GameSummary\>deleteGame(gameId: UUID): booleandeleteAllGames(): intloadHistory(gameId: UUID): GameSessionfindGameChanging(gameId: UUID): List\<MoveRecord\>** |

Records accepted moves, saves the original game and finds flagged moves. A game that is still being played is returned as it is, not read again from disk.

| ReplayBranch |
| :---- |
| AttributesbranchId: UUID; parentGameId: UUID; sourcePly: int; base: Position; current: Position; moves: List\<MoveRecord\>; currentEval: EvaluationResult |
| Operations**append(record: MoveRecord): voidsnapshot(): ReviewSnapshot** |

Stores an alternative continuation separately; currentEval retains the immediately preceding evaluation, including unavailable results.

| ReplayService |
| :---- |
| Attributesbranches: Map\<UUID, ReplayBranch\>; predictor: PredictionService; rules: RulesAdapter; repository: MatchRepository |
| Operations**createBranch(game: GameSession, sourcePly: int): ReplayBranchplayAlternative(branchId: UUID, move: Move): ReviewSnapshotreturnToOriginal(gameId: UUID, ply: int): Positionbranch(branchId: UUID): ReplayBranchloadBranch(branchId: UUID): ReplayBranch** |

Restores the before-position and evaluates legal alternatives without changing the original.

| MatchRepository |
| :---- |
| AttributesstorageRoot: Path |
| Operations**storageRoot(): PathgamePath(gameId: UUID): PathbranchPath(branchId: UUID): Pathsave(game: GameSession): SaveResultload(gameId: UUID): GameSessiondelete(gameId: UUID): booleandeleteAll(): intlist(): List\<GameSummary\>saveBranch(branch: ReplayBranch): SaveResultloadBranch(branchId: UUID): ReplayBranch** |

Reads and writes local match files; saving a branch never replaces its original game. Flags are worked out again from the stored evaluations when a game is loaded, and a corrupt file raises IllegalStateException.

| ReviewController |
| :---- |
| Attributeshistory: HistoryService; replay: ReplayService; historyView: HistoryView; reviewView: ReviewView |
| OperationssetScreens(screens: Screens): voidopenHistory(): List\<GameSummary\>selectGame(gameId: UUID): ReviewSnapshottryAlternative(gameId: UUID, ply: int): ReviewSnapshotsubmitAlternative(branchId: UUID, move: Move): ReviewSnapshottrySuggested(gameId: UUID, ply: int, alternative: Move): ReviewSnapshotreturnToOriginal(gameId: UUID, ply: int): PositiondeleteGame(gameId: UUID): booleanrenameGame(gameId: UUID, title: String): StringdeleteAllGames(): int |

Handles history selection and replay actions through the application services; trySuggested opens an alternative at the given ply and plays the suggested move in it.

| ReviewPanel abstract |
| :---- |
| AttributesselectedPly: int |
| Operations**selectedPly(): intselectPly(ply: int): voidselectBeforeMove(ply: int): void*render(snapshot: ReviewSnapshot): void*** |

Common selection state and abstract rendering interface for the two review screens.

| HistoryView extends ReviewPanel |
| :---- |
| AttributesflaggedOnly: boolean; game: GameSession; guidance: GuidanceController |
| Operations**showHistory(game: GameSession): voidrender(snapshot: ReviewSnapshot): voidselectPly(ply: int): void** |

Displays saved moves, evaluations and flagged moves. Suggested moves asks GuidanceController about the position before the selected move.

| ReviewView extends ReviewPanel |
| :---- |
| AttributesactiveBranchId: UUID?; guidance: GuidanceController |
| Operations**activeBranchId(): UUID?clearBranch(): voidshowBranch(branch: ReplayBranch): voidrender(snapshot: ReviewSnapshot): void** |

Displays a branch and Return to original; rendering an original snapshot clears activeBranchId and identifies original mode. Suggested moves asks GuidanceController about the current position of the branch.

| HintService |
| :---- |
| AttributesMIN_LIMIT: int; MAX_LIMIT: int; rules: RulesAdapter; usage: HintUsageLog; random: Random |
| Operations**legalHints(sessionId: UUID, position: Position, limit: int): List\<Move\>** |

Shows legal moves without ranking them as the best moves. A limit outside MIN_LIMIT..MAX_LIMIT (1..3) is refused, and a failed log write does not stop the hints.

| HintUsageLog |
| :---- |
| Attributesevents: List\<HintEvent\>; csvPath: Path |
| Operations**record(sessionId: UUID, positionId: String, count: int): voidevents(): List\<HintEvent\>csvPath(): Path** |

Records each hint request for usability analysis.

| HintBudget |
| :---- |
| AttributesHINTS_PER_PLAYER: int; used: Map\<UUID, int\[\]\> |
| Operations**remaining(gameId: UUID, white: boolean): inttrySpend(gameId: UUID, white: boolean): booleanreset(gameId: UUID): voidwhiteToMove(position: Position): boolean** |

Counts the hint requests of White and Black separately in each game: HINTS_PER_PLAYER (3) each.

| GuidanceController |
| :---- |
| Attributeshints: HintService; recommender: RecommenderService; budget: HintBudget; requestPositionId: String |
| OperationsrequestLegalHints(sessionId: UUID, position: Position): List\<Move\>hintsRemaining(sessionId: UUID, position: Position): intresetHints(sessionId: UUID): voidrequestRecommendation(sessionId: UUID, position: Position): List\<Recommendation\>canRecommend(): booleanrequestPositionId(): String |

Handles requests for legal hints and move recommendations. A side that has used its three hint requests in a game is refused with IllegalStateException; a request that finds no legal moves is logged but does not use one up.

## Shared interfaces used by these features

| Shared class | Interface or data used |
| :---- | :---- |
| GameService | submitMove(gameId: UUID, move: Move): MoveResult; resign(gameId: UUID, side: Advantage): boolean |
| GameSession | gameId: UUID; moves: List\<MoveRecord\>; status: GameStatus; positionBefore(ply: int): Position |
| Position | fen: String; prefixFens: List\<String\>; positionId(): String |
| Move | fromSquare: String; toSquare: String; promotion: PieceType? |
| PredictionService | predict(fen: String): EvaluationResult; hasTrainedModel(): boolean; modelVersion(): String |
| RulesAdapter | legalMoves(position: Position): List\<Move\>apply(position: Position, move: Move): PositionsideToMove(position: Position): Advantagestatus(position: Position): GameStatus |
| EvaluationResult | status: EvalStatus; label: Advantage?; modelVersion: String |
| ClassifierProvider | version(): String; load(): PredictionService.Classifier |

We use PredictionService to evaluate recorded and alternative positions. We use RulesAdapter to validate alternatives and generate legal hints. GameController calls GameService before a legal move is passed to HistoryService. Without an installed classifier predict returns UNAVAILABLE.

## Values returned by the interfaces

List\<T\> means an ordered collection. A question mark means an optional value. These data records define the outputs used by the class methods.

| Value | Contents |
| :---- | :---- |
| ReviewSnapshot | position, originalGameId, selectedPly, optional branchId, moves and evaluation |
| MoveResult | accepted, resulting position, optional evaluation, saved and optional error |
| GameSummary | gameId, start time, optional end time, number of plies, game status, optional title and optional resigned side |
| SaveResult | saved and optional error |
| HintEvent | sessionId, positionId, hint count and request time |
| Recommendation | move, resulting position and evaluation |
| Advantage | WHITE, NEUTRAL or BLACK |
| EvalStatus | OK, UNAVAILABLE or INVALID\_POSITION |
| GameStatus | ACTIVE, CHECKMATE, STALEMATE, DRAW or RESIGNED |
| PieceType | KING, QUEEN, ROOK, BISHOP, KNIGHT or PAWN |

# Interaction modeling

## Data Driven Behavior Modeling

Rectangles are Objects or Data and Ovals are Actions

### Figure B3 Record history and explore an alternative

#### B3a Record accepted moves

![B3a Record accepted moves](images/fig_B3a_record_moves_activity.png)

Evaluate the starting position first. Store each accepted move, independent before/after position snapshots and adjacent evaluations. Flag only successful WHITE→BLACK or BLACK→WHITE changes. NEUTRAL or unavailable endpoints do not set a flag. An illegal move is not recorded. A move after the game has ended is rejected.

#### B3b Open saved match history

![B3b Open saved match history](images/fig_B3b_open_history_activity.png)

Use stored evaluations when reviewing a saved match. Opening history or selecting an existing position does not request a new prediction. No saved games shows an empty state; a failed load shows a readable error. A game that is still being played is shown as it is in memory.

#### B3c Replay an alternative

![B3c Replay an alternative](images/fig_B3c_replay_alternative_activity.png)

For a game with n recorded plies, valid sourcePly values are 1..n. Restore the position before the selected original move so the user can replace it. Retain every FEN field and prefixFens, the earlier position history needed for repetition rules. Keep alternatives in a separate branch and apply each move to a copy of the current branch position.

Initialize ReplayBranch.currentEval from the selected record’s beforeEval. Each accepted alternative stores its prior/new evaluations and updates current/currentEval, including an unavailable result. Return to original restores the after-position of the chosen original ply. Invalid selections or illegal replacements raise IllegalArgumentException before changing state.

### Figure B4 Show legal hints

![Figure B4 Show legal hints](images/fig_B4_legal_hints_activity.png)

Return up to three legal moves without classifier ranking: three when available, two when only two exist, one when only one exists, and none when there are no legal moves. Display them as “Legal moves to try.” Requesting a hint leaves the board unchanged and records a hint-use event. Each side gets three hint requests per game; a side that has used them is refused and nothing is logged. A request that finds no legal moves is logged but does not use one up.

### Figure B5: Move Recommend

![Figure B5 Move Recommend](images/fig_B5_move_recommend_activity.png)

The recommender looks one move ahead by applying each legal move to a copy of the board and classifying the resulting position. Moves predicted in favor of the side to move are recommended, with NEUTRAL moves as a fallback, and a position with no legal moves returns an empty list. It is offered in the match history only: from the position before the selected move, or from the current position of an alternative line.

## Interaction Modeling Using Sequence Diagrams

Headers identify objects; Player is the user. Dashed vertical lines are lifelines, narrow rectangles are activations, solid arrows are calls, and dashed arrows are returns. Conditions appear in square brackets. \[each move\] marks repeated processing. Error outcomes are described below each diagram. Labeled frames mark combined fragments: loop repeats its contents, and alt shows alternative paths separated by a dashed line. Numbers before each message give the order of execution.

### Figure S3a Record moves and identify swings

![Figure S3a Record moves and identify swings](images/fig_S3a_record_moves.png)

GameController enters through GameService.submitMove. GameService applies the legal move, predicts the new position, updates the game status from the rules and passes consecutive prediction results to HistoryService. HistoryService calls MoveRecord.create, appends the record and saves the original game. Illegal moves stop before recording; unavailable predictions remain stored without a reversal flag. GameService reads lastSave and returns it in the MoveResult, so a failed save is reported as unsaved.

### Figure S3b Open saved match history

![Figure S3b Open saved match history](images/fig_S3b_open_history.png)

HistoryView displays stored moves, evaluations and flags. Its inherited selectPly operation changes the selected original position without modifying the game. Empty storage displays no saved games. A corrupt load raises IllegalStateException, which the history screen presents as a readable error. A game that is already in memory is returned without reading its file (step 9 is skipped).

### Figure S3c Replay a game-changing move

![Figure S3c Replay a game-changing move](images/fig_S3c_replay_alternative.png)

ReviewController first loads the game through HistoryService. ReplayService restores the selected before-position, uses currentEval as the prior evaluation, creates and appends the alternative record, and updates current/currentEval before saving. ReviewView renders the branch snapshot. Invalid replacements change nothing. Return to original uses the original game, not the branch: ReplayService reads it from the repository, HistoryView shows it again at the chosen ply and ReviewView clears the branch.

### Figure S3d Request legal hints

![Figure S3d Request legal hints](images/fig_S3d_legal_hints.png)

GuidanceController first asks HintBudget how many requests the side to move has left and refuses with IllegalStateException when there are none; nothing is logged. HintService then selects a distinct subset before logging. Its limit parameter accepts 1..3; invalid limits raise IllegalArgumentException before rule or log calls. HintUsageLog records the session, position ID, returned count and request time. A logging error still permits the hints to be displayed. GuidanceController spends one request afterwards unless no hint was returned.

### Figure S4: Recommend a Move

![Figure S4 Recommend a Move](images/fig_S4_recommend_move.png)

GuidanceController asks RecommenderService for suggestions, which gets the legal moves from RulesAdapter and has PredictionService classify the position after each one. \[No legal moves\] returns an empty list; \[Prediction unavailable\] skips that move. The match history screens make the request; a picked suggestion is played through ReviewController.trySuggested like any other alternative (Figure S3c).

# Programming environment

## External software packages/libraries and their roles in the development of the system

* Java 17 and Swing (part of the JDK): the language and the user interface; no other runtime library is used. Saved games are read and written by a small JSON reader and writer inside the project (Json, in the data package), so no JSON library is needed.
* Maven: builds, tests and packages the project. Its plug-ins are maven-surefire-plugin 3.2.5 (runs the tests), maven-jar-plugin 3.4.1 (builds the runnable checkmate.jar) and exec-maven-plugin 3.2.0 (starts the program with `mvn compile exec:java`).
* JUnit 5 (junit-jupiter 5.10.2): the unit, component, system and acceptance tests. This is the only dependency, and it is used for tests only.

## The extent of AI-assisted coding

I, Gurkirat Singh, designed and implemented the core features for my portion of CheckMate, including match history, game-changing move review, alternative replay, and legal hints. I designed the test cases and ran the full test suite myself. All 41 tests passed with mvn test.

| **Area** | **How I used AI** |
| :------- | :--------------------------- |
| **Code organization** | I used Claude (Anthropic) to help simplify and organize my code, improve comments, and remove unused code. It also helped me organize the application so my features could run and be tested independently of Jude Grodesky’s classifier. This let me develop and verify my portion on its own. |
| **User interface** | I specified how the screens should work and used Claude to help put together the basic chess layout and improve the interface’s appearance and readability. I checked the changes by running the program. |
| **Tests and final review** | I designed the test cases and verified the results myself. Claude helped revise some of the JUnit test code and link tests to the case IDs in my report. I also used it to review my work against the design, flag anything I might have missed, and suggest improvements. I decided which changes to keep. |
| **Documentation** | I used Claude to help organize and edit the documentation. I reviewed the final wording and checked that it matched the project. The December 6, 2026 entry in the AI-assisted meeting logs records the assistance in more detail. |

# Data description

My part uses no training data. It stores and reads the following; the classifier’s dataset is described in Jude Grodesky’s report.

**Saved games:** One UTF-8 JSON file per game, `games/<game-id>.json` (format `checkmate-game/1`). It holds the game id, start and end time, status (ACTIVE, CHECKMATE, STALEMATE, DRAW or RESIGNED), an optional title and the side that resigned, the starting position and the ordered moves. Each move keeps its ply number, the move, the position before and after it (a full six-field FEN and `prefixFens`, the earlier positions needed for repetition rules), the evaluation before and after it (status, label WHITE, NEUTRAL or BLACK, and model version) and the game-changing flag. The flag is written on save and worked out again from the stored evaluations when a game is loaded.

**Alternative lines:** One JSON file per branch, `branches/<branch-id>.json` (format `checkmate-branch/1`), with the parent game id, the ply that was replaced, the base and current positions, the current evaluation and the moves played in the branch. A branch is never merged into the game file, and the game file is not written when a branch is saved. Files are written to a temporary file and moved into place, so a crash cannot leave half a game behind.

**Hint log:** `hint-usage.csv`, one row per hint request with the columns requestTime, sessionId, positionId and hintCount. It is kept for the usability study and is not removed when games are deleted.

**Storage folder:** `~/.checkmate` (the `.checkmate` folder in the user’s home folder), or the folder given as the first command-line argument.

**Toy data for tests and demonstration:** Game G1 (UUID ending 0001) has three moves, e2e4, e7e5 and g1f3, with evaluations WHITE→BLACK, BLACK→BLACK and BLACK→WHITE, so plies 1 and 3 are flagged. G2 (ending 0002) has one move, d2d4, and no flag. Branch B1 (ending 0003) plays d2d4, d7d5 and c1f4. The positions P0 to P3, A1 to A3, H and Z are listed in Test cases (design), Section 2.2. The file `Code/checkmate/samples/games/00000000-0000-0000-0000-000000000001.json` is G1 as a saved game titled “Sample game with flagged moves”, so the match history can be tried before a classifier is installed.

# Test cases (design)

The test cases of my part are below. Sections 2.1, 3.1, 3.2 and 4.1 of the team design document test the classifier and are Jude Grodesky’s.

## 2\. Unit+component testing

### 2.2 Match history replay and legal hints

We test computational history, replay, persistence and hint logic with fixed toy fixtures. Unit tests isolate one class; component tests name real collaborators or the real file boundary. Test doubles provide controlled responses. Interface use is assessed in Sections 3 and 4\.

#### Shared toy fixtures

G1 has UUID 00000000-0000-0000-0000-000000000001; G2 ends in 0002; branch B1 ends in 0003\. Each case starts fresh. All evaluations use modelVersion=toy-v1. WHITE, BLACK and NEUTRAL have status=OK; UNAVAILABLE has status=UNAVAILABLE and no advantage label.

| Ply | G1 move | Before → after | Prior → new | Flag |
| :---- | :---- | :---- | :---- | :---- |
| 1 | e2e4 | P0 → P1 | WHITE → BLACK | true |
| 2 | e7e5 | P1 → P2 | BLACK → BLACK | false |
| 3 | g1f3 | P2 → P3 | BLACK → WHITE | true |

G1 starts at P0/WHITE. G2 is a separate original game with one move d2d4 (P0/WHITE→A1/WHITE), so it has no flagged move. B1 starts at P0/WHITE and uses d2d4,d7d5,c1f4; its evaluations at A1/A2/A3 are UNAVAILABLE, BLACK, WHITE.

#### Position fixtures

| ID | Complete FEN |
| :---- | :---- |
| P0 | `rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1` |
| P1 | `rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1` |
| P2 | `rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2` |
| P3 | `rnbqkbnr/pppp1ppp/8/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2` |
| A1 | `rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq d3 0 1` |
| A2 | `rnbqkbnr/ppp1pppp/8/3p4/3P4/8/PPP1PPPP/RNBQKBNR w KQkq d6 0 2` |
| A3 | `rnbqkbnr/ppp1pppp/8/3p4/3P1B2/8/PPP1PPPP/RN1QKBNR b KQkq - 1 2` |
| H | `7k/P7/8/8/8/8/8/7K w - - 0 1` |
| Z | `k7/8/1QK5/8/8/8/8/8 b - - 0 1` |

FENs retain en-passant target fields. prefixFens lists preceding full FENs: P0/H/Z=\[\], P1=\[P0\], P2=\[P0,P1\], P3=\[P0,P1,P2\]; A1=\[P0\], A2=\[P0,A1\], A3=\[P0,A1,A2\]. It excludes the current position.

Hint fixtures: Z is stalemate with L0=\[\]. At H, Q=(a7,a8,QUEEN), R=(a7,a8,ROOK), B=(a7,a8,BISHOP), N=(a7,a8,KNIGHT); L2=\[Q,R\], L3=\[Q,R,B\], L4=\[Q,R,B,N\]. These controlled rule outputs isolate selection; real rules supply complete legal sets in Section 3\.

#### 2.2.1 `MoveRecord`

**Test 2.2.1.1**

 a. **Class::function for testing:** `MoveRecord::create`

 b. **Input:** Ply 1, move e2e4 and positions P0/P1. Run these prior/new evaluation pairs separately: WHITE/BLACK, BLACK/WHITE, WHITE/WHITE, WHITE/NEUTRAL, NEUTRAL/BLACK, WHITE/UNAVAILABLE and UNAVAILABLE/BLACK.

 c. **Scenario:** Unit test of direct reversals, unchanged advantage, neutral endpoints and unavailable endpoints.

 d. **Expected outcome:** The seven `gameChanging` values, in input order, are \[true,true,false,false,false,false,false\]. Only a direct reversal between successful WHITE and BLACK predictions is flagged.

 e. **Assertion method:** Use `assertTrue` for the first two results and `assertFalse` for the remaining five. Expected flags are fixed independently of the production method.

#### 2.2.2 `HistoryService`

**Test 2.2.2.1**

 a. **Class::function for testing:** `HistoryService::recordAccepted` and `findGameChanging`

 b. **Input:** Real HistoryService/MoveRecord; a repository double capturing deep copies of saves. Start G1 empty and preload G2. Supply G1’s fixture moves, positions and evaluations.

 c. **Scenario:** Component test. Record G1’s three moves; query flagged plies after each append, then query G2.

 d. **Expected outcome:** Flag queries for G1 return \[1\], \[1\], \[1,3\]. Its captured saves contain 1,2,3 records matching the G1 fixture. G2 returns \[\] and retains its single unflagged record.

 e. **Assertion method:** `assertEquals` on ordered ply lists and normalized saved records (ply, move, before/after FEN and evaluations). Compare G2 with its independent before-copy.

**Test 2.2.2.2**

 a. **Class::function for testing:** `HistoryService::loadHistory`

 b. **Input:** Real HistoryService and a repository double. G1 is registered and its first move is recorded.

 c. **Scenario:** Unit test. Open G1 through loadHistory while it is still being played, then record the second move.

 d. **Expected outcome:** loadHistory returns the running G1 itself, not a copy read from the repository. Ply 2 lands in it, so the game and the last save both hold two records.

 e. **Assertion method:** `assertSame` on the returned session; `assertEquals` on the ply counts of the running game, `session(G1)` and the last saved copy.

**Test 2.2.2.3**

 a. **Class::function for testing:** `HistoryService::recordAccepted`

 b. **Input:** Real HistoryService and a repository double whose save always fails with “disk full”. G1 is registered empty; record e2e4 (P0/P1, WHITE/BLACK).

 c. **Scenario:** Unit test of a failed save.

 d. **Expected outcome:** The move stays recorded, so G1 has one record. `lastSave` reports saved=false with the error “disk full”.

 e. **Assertion method:** `assertFalse` on `lastSave().saved()`; `assertEquals` on the error text and the ply count.

#### 2.2.3 `ReplayService`

**Test 2.2.3.1**

 a. **Class::function for testing:** `ReplayService::createBranch` and `returnToOriginal`

 b. **Input:** Completed G1. A repository double returns G1; rules and predictor doubles only count calls. Use source/return plies 1 and 3 in separate runs.

 c. **Scenario:** Unit test. Create branches at source plies 1/3, then restore original plies 1/3.

 d. **Expected outcome:** Source ply 1 gives base=current=P0, currentEval=WHITE and prefixFens=\[\]. Source ply 3 gives base=current=P2, currentEval=BLACK and prefixFens=\[P0,P1\]. Returning to original plies 1/3 gives P1/P3 respectively. All FEN fields are preserved; G1 is unchanged.

 e. **Assertion method:** `assertEquals` for all six FEN fields, ordered prefixFens and prior evaluations. Verify zero rule/predictor calls; compare G1 with its before-copy.

**Test 2.2.3.2**

 a. **Class::function for testing:** `ReplayService::playAlternative`

 b. **Input:** Real ReplayService/ReplayBranch/MoveRecord; create G1’s source-ply-1 branch. A mutating rules double follows B1’s moves to A1/A2/A3. Predictor results: UNAVAILABLE, BLACK, WHITE. A repository double captures deep-copied saves.

 c. **Scenario:** Component test. Apply the three B1 moves consecutively.

 d. **Expected outcome:** Prior/new evaluations are WHITE/UNAVAILABLE, UNAVAILABLE/BLACK, BLACK/WHITE; flags \[false,false,true\]. Recorded positions remain P0/A1, A1/A2, A2/A3. Final state is A3/WHITE with prefixFens=\[P0,A1,A2\]; G1 is unchanged.

 e. **Assertion method:** `assertEquals` on all record states, predictor FEN arguments \[A1.fen,A2.fen,A3.fen\] and saved branch snapshots with 1,2,3 records. Compare original positions/prefix lists with before-copies.

**Test 2.2.3.3**

 a. **Class::function for testing:** `ReplayService::createBranch`, `returnToOriginal` and `playAlternative`

 b. **Input:** Real ReplayService, G1 in a repository double, and a rules double that only knows B1’s moves. Call createBranch at plies 0 and 4 and returnToOriginal at ply 4; then create the source-ply-1 branch and play e2e5.

 c. **Scenario:** Unit test of invalid selections and an illegal replacement.

 d. **Expected outcome:** Every call throws IllegalArgumentException. The branch still has no moves, nothing is saved for it, and it is still found by its id.

 e. **Assertion method:** `assertThrows(IllegalArgumentException)`; `assertEquals` on the move count and the saved branch count; `assertSame` on the branch lookup.

#### 2.2.4 `MatchRepository`

**Test 2.2.4.1**

 a. **Class::function for testing:** `MatchRepository::save`, `load` and `saveBranch`

 b. **Input:** Real MatchRepository, a temporary directory and fixtures G1/G2/B1. Keep independent expected records and original-file bytes.

 c. **Scenario:** Component test of serialization/file isolation. Save G1/G2 and B1; use a fresh repository to reload both originals. Decode B1’s separate file using the documented storage format.

 d. **Expected outcome:** Originals and B1 retain exact moves, flags, evaluations/statuses/model versions, full FENs and ordered prefixFens. B1 retains parentGameId=G1 and sourcePly=1. Original files are unchanged.

 e. **Assertion method:** `assertEquals` on normalized reloaded/decoded records and branch linkage; `assertArrayEquals` on original bytes before/after saving B1. Verify distinct original/branch file paths.

**Test 2.2.4.2**

 a. **Class::function for testing:** `MatchRepository::load`

 b. **Input:** Real MatchRepository, a temporary directory and G1. Save G1, then edit its file so that the flag of ply 2 (BLACK to BLACK) is true.

 c. **Scenario:** Component test. Load G1 from the edited file.

 d. **Expected outcome:** The flags are [true,false,true]: they are worked out from the stored evaluations, not read from the file.

 e. **Assertion method:** `assertEquals` on the ordered flags.

**Test 2.2.4.3**

 a. **Class::function for testing:** `MatchRepository::list` and `load`

 b. **Input:** Real MatchRepository and a temporary directory. Save G1 and G2 and add a file containing invalid JSON; separately, load G1 with no file, and with a G1 file that holds only the format field.

 c. **Scenario:** Component test of unreadable and missing files.

 d. **Expected outcome:** `list` returns the two real games (1 and 3 plies) and skips the broken file. Loading a missing game throws IllegalArgumentException; loading the incomplete file throws IllegalStateException saying the game is corrupt.

 e. **Assertion method:** `assertEquals` on the ply counts of the summaries; `assertThrows` for both exceptions and `assertTrue` on the “corrupt” message.

#### 2.2.5 `HintService`

**Test 2.2.5.1**

 a. **Class::function for testing:** `HintService::legalHints`

 b. **Input:** Real HintService/HintUsageLog and session G1. A rules double supplies L0 at Z and L2/L3/L4 at H. Run (L0,3), (L2,3), (L3,3), (L4,3), (L4,1), each with a fresh log.

 c. **Scenario:** Component test of actual-count logging, including zero hints, and promotion-aware selection around the limit.

 d. **Expected outcome:** Sizes are \[0,2,3,3,1\]. L0 returns \[\]; L2/L3 return their exact sets. L4 returns distinct members of the required count. Every request adds one usage event, including count=0 at Z; other counts are 2,3,3,1 at H. Positions remain unchanged.

 e. **Assertion method:** `assertEquals` for sizes, exact L2/L3 sets, one event per request, session/position IDs and counts; `assertTrue` for L4 membership and uniqueness of (fromSquare,toSquare,promotion). Compare positions before/after. Any correctly sized L4 subset/order is valid.

**Test 2.2.5.2**

 a. **Class::function for testing:** `HintService::legalHints`

 b. **Input:** Real HintService with a seeded Random. (1) A rules double returning L3 at H, a fresh log, limits 0 and 4. (2) Limit 3 with a log whose `record` always throws.

 c. **Scenario:** Unit test of limit validation and of a logging failure.

 d. **Expected outcome:** (1) Both limits throw IllegalArgumentException; the log has no event and the rules double was never called. (2) Three hints are still returned.

 e. **Assertion method:** `assertThrows(IllegalArgumentException)`; `assertEquals` on the event count, the rules call count and the number of hints.

#### 2.2.6 `HintBudget`

**Test 2.2.6.1**

 a. **Class::function for testing:** `HintBudget::remaining`, `trySpend`, `reset` and `whiteToMove`

 b. **Input:** Real HintBudget and games G1/G2. In G1 White spends four times and Black once; after both sides have spent three, `reset(G1)`. `whiteToMove` is read at P0, P1, A1 and Z.

 c. **Scenario:** Unit test of the three-requests-per-player rule.

 d. **Expected outcome:** White’s four `trySpend` results are [true,true,true,false] and `remaining` goes 2,1,0,0. Black starts with three and has two after spending; G2 has three for both sides. After `reset(G1)` both sides have three again. `whiteToMove` is true at P0 and false at P1, A1 and Z.

 e. **Assertion method:** `assertTrue`/`assertFalse` on the spend results and sides; `assertEquals` on every remaining count.

### 2.3 Classifier plug-in

The trained classifier is written separately. These tests show that PredictionService works without it and takes it up later with no change to the other classes.

#### 2.3.1 `PredictionService::predict`

**Test 2.3.1**

 a. **Class::function for testing:** `PredictionService::predict`, `install`, `uninstall` and `clearCache`

 b. **Input:** Real PredictionService and test classifiers that count their calls. Cases: nothing installed; unreadable FENs (null, blank, text, a missing rank, a short rank, a missing king); a classifier that throws, then returns null, then answers BLACK; a classifier that answers WHITE.

 c. **Scenario:** Unit test. Predict P0 with nothing installed and each unreadable FEN; predict P1 three times with the failing classifier; predict P0 three times (the last padded with spaces), call `clearCache`, predict again, install another classifier, then uninstall it.

 d. **Expected outcome:** Nothing installed gives UNAVAILABLE with no label and version no-model. Each unreadable FEN gives INVALID_POSITION and the classifier is never called. The two failed answers are UNAVAILABLE and are not remembered, so the third is BLACK. The same position is classified once, again after `clearCache`, and a new classifier is not answered from the old cache; after `uninstall` the status is UNAVAILABLE.

 e. **Assertion method:** `assertEquals` on statuses, labels, versions and call counts; `assertNull` on the label; `assertFalse` on `hasTrainedModel`.

#### 2.3.2 `PredictionService::withInstalledModel`

**Test 2.3.2**

 a. **Class::function for testing:** `PredictionService::withInstalledModel`

 b. **Input:** Real PredictionService and a class loader whose services file lists (1) a working provider, (2) nothing, (3) a provider whose `load` throws, (4) a class that does not exist, (5) the failing provider followed by the working one.

 c. **Scenario:** Component test of how a classifier written later is picked up.

 d. **Expected outcome:** (1) installs it: version good-v1, and P0 is predicted WHITE with that version. (2), (3) and (4) leave the service without a model, so predictions are UNAVAILABLE. (5) skips the failing provider and installs the second.

 e. **Assertion method:** `assertTrue`/`assertFalse` on `hasTrainedModel`; `assertEquals` on versions, labels and statuses.

#### 2.3.3 Package dependencies

**Test 2.3.3**

 a. **Class::function for testing:** Imports in `application`, `data`, `model` and `ui` (`LayeringTest`)

 b. **Input:** The project’s source files.

 c. **Scenario:** Architecture test. Look for imports of the ml package outside it, and for imports that point up the layers (model to application, data or ui; data to application or ui; application to ui).

 d. **Expected outcome:** No file outside ml imports it and no import points upward, so a classifier added in ml needs no change in the other layers.

 e. **Assertion method:** `assertTrue` that both lists of offending files are empty.

## 3\. System-wise testing

### 3.3 Match history and game-changing moves:

**Test 3.3.1**

 a. **Requirement:** Recording and reviewing match history and identifying game-changing moves.

 b. **Input:** Integrated application, real rules/storage and a loaded predictor. Play only the tiny P0→P1→P2→P3 game. Capture its actual evaluations independently; no training or held-out CSV is loaded. Repeat with prediction made unavailable at P1 only.

 c. **Scenario:** Play e2e4,e7e5,g1f3, close the game and reopen it from history. For the second run, restore normal prediction after P1 and continue the same legal sequence.

 d. **Expected outcome:** Reopening preserves exactly three ordered records and all observed evaluations/full position histories. Each flag matches the direct WHITE/BLACK reversal rule. In the unavailable run, flags for plies 1 and 2 are false, and both moves remain recorded; ply 3 uses P2/P3’s actual results.

 e. **Verification method:** Compare saved/reopened records with the independent action/evaluation log and the fixture positions. Recompute expected flags from adjacent observed results using the stated rule. Verify that opening existing history makes no new prediction. Classifier accuracy is assessed in the model owner’s tests.

**Test 3.3.2**

 a. **Requirement:** Exploring an alternative while preserving the original match.

 b. **Input:** Integrated application with saved toy G1, its flagged ply 1, real rules/storage and a loaded predictor.

 c. **Scenario:** Select ply 1, choose Try alternative and play d2d4 followed by d7d5. Return to original ply 1, then reopen G1.

 d. **Expected outcome:** Replay begins at P0 and progresses through A1/A2 with two new evaluations in a separate branch. Return restores P1, including its saved metadata/history. G1 still contains only e2e4,e7e5,g1f3 with the original evaluations and flags.

 e. **Verification method:** Compare full FEN fields/prefixFens at every restored/alternative position. Check the branch’s parent ID and move sequence; compare original file bytes before/after and reload G1 through a fresh repository. This detects replay aliasing and writing an alternative into the original history.

### 3.4 Move recommender

**Test 3.4.1**

 a. **Requirement:** Suggesting a move while reviewing a game in the match history, without changing it.

 b. **Input:** Saved toy G1, real rules and storage, and a fixed classifier table: P1 and A1 are WHITE, A2 and P2 are BLACK, every other position is NEUTRAL. Also a classifier that is BLACK everywhere except NEUTRAL at A1, one that cannot judge any position, and no classifier at all.

 c. **Scenario:** Ask for suggestions before ply 1 (P0), before ply 2 (P1) and on a branch after d2d4 (A1). Then ask at P0 with the other two classifiers and with none, and at Z.

 d. **Expected outcome:** P0 gives e2e4 and d2d4 after exactly 20 predictions, one per legal reply; P1 gives e7e5 and A1 gives d7d5, each in favor of the side to move. The classifier that is NEUTRAL only at A1 gives d2d4 as the balanced fallback; the one that cannot judge gives an empty list. Z gives an empty list with no prediction. With no classifier `canRecommend` is false and the list is empty. G1’s file is unchanged.

 e. **Verification method:** Compare the suggested Move sets with the hand-written table, count classifier calls around each request and check every suggestion against the legal set. `assertArrayEquals` on G1’s bytes before and after.

### 3.5 Legal hints

**Test 3.5.1**

 a. **Requirement:** Providing legal hints for the active position without changing the game.

 b. **Input:** Integrated hint workflow, real rules and usage log. First use P0; then create a branch and play d2d4, giving A1 with Black to move. These are manually specified test positions.

 c. **Scenario:** Request hints at P0 and then at A1. Capture board/history and predictor-call count immediately before and after each hint request.

 d. **Expected outcome:** Each result contains exactly three distinct legal moves for its active position. A1’s hints must be legal Black moves. Hint actions preserve the full position/history, add no prediction call, and log P0.positionId()/A1.positionId() respectively with returned count=3.

 e. **Verification method:** Compare full Move values with the complete legal set generated for each position. Check the selected side to move, logged position IDs/counts and before/after board/history equality. Predictor-call count must not increase during either hint action. This catches stale-position hints and logging the wrong review position.

**Test 3.5.2**

 a. **Requirement:** Each player gets three hint requests per game.

 b. **Input:** Integrated hint workflow, real rules and usage log, games G1 and G2. P0 has White to move and P1 Black; Z has no legal moves.

 c. **Scenario:** Request hints at P0 four times in G1, then once at P1. Reset G1 and request at P0 again. In G2, request hints at Z.

 d. **Expected outcome:** White’s first three requests each return three distinct legal moves and the count goes 3,2,1,0. The fourth throws IllegalStateException and adds no log event. Black still has three, then two; G2 has three for both sides. After the reset both sides have three and a request works. The request at Z returns [] and logs one event with count=0, and G2 still has three requests.

 e. **Verification method:** Compare the hints with the complete legal set, check `hintsRemaining` after every request and the number of log events (3 after the refusal, 4 after Black’s request).

## 4\. Acceptance testing for non-functional requirements

### 4.2 Usability

**Preconditions:** Use the same build with 10 participants who have basic chess knowledge and did not implement the application. Give each a clean profile, an available prediction and a saved toy game with a flagged move. Explain task goals without demonstrating navigation.

**Requirement:** At least 80% of users independently complete all four tasks: play a game, read a prediction, access match history and replay a game-changing move.

**Procedure:** Ask each participant to (1) start a game and make one legal move, (2) find the prediction and identify the advantaged side or neutral result, (3) open the specified history and locate a flagged move, and (4) restore before that move, play a different legal move and return to the original. Record anonymous participant ID, each task’s success/failure, moderator assistance and built-in hint use.

**Verification criteria:** A participant passes only by correctly completing all four tasks without moderator help; a stopped or assisted task fails. The original game must remain intact. Pass rate \= participants passing all four tasks ÷ 10 × 100\. At least 8 of 10 must pass; 7 fails. Built-in hints are allowed and recorded as an optional usability metric, without an extra pass threshold. Do not average separate task pass rates.

### 4.3 Performance

**Preconditions:** Use the target computer with the trained model already loaded and the real rules, prediction and recommendation services available. Record the CPU, RAM, operating system, application build and model configuration. Use the fixed toy positions P0, P1, P2, P3, A1, A2, A3, H and Z from Section 2.2; do not load a training or held-out CSV during timing.

**Requirement:** A position evaluation or move recommendation must be returned in under 2 seconds, measured across 20 representative requests.

**Procedure:** Request one evaluation and one recommendation at each of the nine positions (18 requests), then repeat both requests at P0, giving 10 evaluation and 10 recommendation requests. Run sequentially on the same configuration. Use a monotonic timer from acceptance of each application request until its complete result is returned. For recommendations, include legal-move generation, all candidate-position predictions and filtering. Record the operation, FEN and elapsed seconds for every request.

**Verification criteria:** Pass only if all 20 requests complete successfully and the slowest elapsed time is less than 2.000 seconds; exactly 2.000 seconds or longer fails. A fast error or timeout does not pass. At Z, a successfully completed empty recommendation list is valid because no legal moves exist. Report all timings and their maximum; an average below 2 seconds is insufficient.

# Testing results

All tests are run from the terminal with `mvn test` in `Code/checkmate` (see docs/TESTING.md). A run of the final code gave **41 tests run, 41 passed, 0 failed**. Every test carries the ID of its test case in its name, so a line in the output can be matched to the test case above.

## Unit and component testing (Sections 2.2 and 2.3)

| Test case | What is tested | JUnit class | Tests | Result |
| :-------- | :--------------------------------------------- | :----------------------- | :------ | :----------- |
| 2.2.1.1 | `MoveRecord::create` flags only direct reversals | MoveRecordTest | 1 | Passed |
| 2.2.2.1 | `HistoryService::recordAccepted` and `findGameChanging`; recording G1 leaves G2 alone | HistoryServiceTest | 2 | Passed |
| 2.2.2.2 | `HistoryService::loadHistory` returns the game that is still being played | HistoryServiceTest | 1 | Passed |
| 2.2.2.3 | `HistoryService::recordAccepted` reports a failed save and keeps the move | HistoryServiceTest | 1 | Passed |
| 2.2.3.1 | `ReplayService::createBranch` and `returnToOriginal` at plies 1 and 3 | ReplayServiceTest | 1 | Passed |
| 2.2.3.2 | `ReplayService::playAlternative` follows B1 to A1, A2 and A3 | ReplayServiceTest | 1 | Passed |
| 2.2.3.3 | `ReplayService` refuses bad requests and changes nothing | ReplayServiceTest | 1 | Passed |
| 2.2.4.1 | `MatchRepository::save`, `load` and `saveBranch`; the branch file decodes with the documented format | MatchRepositoryTest | 2 | Passed |
| 2.2.4.2 | `MatchRepository::load` rebuilds the flags from the evaluations | MatchRepositoryTest | 1 | Passed |
| 2.2.4.3 | `MatchRepository::list` skips unreadable files; `load` tells a missing game from a corrupt one | MatchRepositoryTest | 2 | Passed |
| 2.2.5.1 | `HintService::legalHints` for the fixed lists and limits | HintServiceTest | 1 | Passed |
| 2.2.5.2 | `HintService::legalHints` refuses a limit outside 1 to 3; still answers when the log cannot be written | HintServiceTest | 2 | Passed |
| 2.2.6.1 | `HintBudget::trySpend`, `reset` and `whiteToMove` | HintBudgetTest | 3 | Passed |
| 2.3.1 | `PredictionService::predict`: no model, unreadable FEN, failing classifier, caching | PredictionServiceTest | 4 | Passed |
| 2.3.2 | `PredictionService::withInstalledModel`: listed provider, nothing listed, failing provider, missing class, next provider | PredictionServiceTest | 5 | Passed |
| 2.3.3 | Package dependencies: ui, application, data and model do not use ml, and layers only depend downwards | LayeringTest | 2 | Passed |
| | **Subtotal** | | **30** | **30 passed** |

## System testing (Sections 3.3, 3.4 and 3.5)

| Test case | What is tested | JUnit class | Tests | Result |
| :-------- | :--------------------------------------------- | :----------------------- | :------ | :----------- |
| 3.3.1 | Play P0 to P3, reopen the game and check records and flags; the same with the prediction unavailable at P1 only | MatchHistorySystemTest | 2 | Passed |
| 3.3.2 | Try d2d4 and d7d5 from ply 1, return to the original, reopen G1 unchanged | AlternativeLineSystemTest | 1 | Passed |
| 3.4.1 | Suggestions in a saved game and on a branch change nothing; balanced moves as fallback; no legal moves; no classifier installed | RecommendationSystemTest | 4 | Passed |
| 3.5.1 | Three legal hints at P0 and at A1; no change to the game and no prediction call | LegalHintSystemTest | 1 | Passed |
| 3.5.2 | Three hint requests per side per game; a request with no legal moves is logged but not counted | LegalHintSystemTest | 2 | Passed |
| | **Subtotal** | | **10** | **10 passed** |

## Acceptance testing (Section 4)

| Test case | Requirement | How it was run | Result |
| :------------- | :--------------------- | :--------------------------------------------- | :----------------- |
| 4.3 Performance | A position evaluation or move recommendation is returned in under 2 seconds | `PerformanceAcceptanceTest` (1 test) makes the 20 requests of the test case at the nine fixed positions, with the stand-in classifier and the real rules, prediction and recommendation services. In the final run every request took under 0.01 s (the slowest was a recommendation, 0.0036 s; evaluations took about 0.0001 s). The limit is 2.000 s. | Passed with the stand-in classifier. To be repeated with the trained classifier. |
| 4.2 Usability | At least 8 of 10 participants complete all four tasks without help | Not run yet. It needs ten participants who did not build the application and a build with the trained classifier installed. | Not run |

The 41 tests are 30 unit and component tests, 10 system tests and 1 acceptance test.

## Requirements and the tests that check them

| Requirement | Checked by | Status |
| :------------------------------------------------- | :--------------------------- | :--------------------- |
| User and system requirement 2: match history, game-changing moves, replay | 2.2.1 to 2.2.4, 3.3.1, 3.3.2 | Passed |
| User and system requirement 3: suggested moves in the match history | 3.4.1 | Passed |
| User and system requirement 4: legal hints, three requests per side | 2.2.5, 2.2.6, 3.5.1, 3.5.2 | Passed |
| Classifier plug-in point (no change to my code when the classifier is added) | 2.3.1 to 2.3.3 | Passed |
| Non-functional: performance | 4.3 | Passed with the stand-in classifier |
| Non-functional: usability | 4.2 | Not run yet |

## What is not covered by automated tests

The user interface has no automated tests; the test cases above concentrate on the logic behind the screens. I checked each screen by playing the program, and the User’s Guide below shows the screens as they appeared. The screenshots were taken with the stand-in classifier, so the labels on them come from a simple material count and not from the trained classifier.

# User’s Guide

## Starting the program

Install Java 17 and Maven (docs/SETUP.md has the steps for Linux, macOS and Windows), then run these commands in a terminal, in the folder `Code/checkmate` of the project:

```
mvn test
mvn clean package
java -jar target/checkmate.jar
```

`mvn test` runs the 41 tests; the last two commands build the program and open the window. Games are saved in `~/.checkmate`; a different folder can be given after the jar name, for example `java -jar target/checkmate.jar /tmp/chess-games`. The program has two screens, **Play** and **Match history**, which are chosen with the two buttons at the top of the window. To see the match history before any game has been played, copy the sample game `Code/checkmate/samples/games/00000000-0000-0000-0000-000000000001.json` into the `games` folder inside the storage folder (docs/SETUP.md shows the command for each system).

The screenshots below were taken from the running program with the stand-in classifier (see the Glossary), so the labels W, B and = and the suggestions come from a simple material count and not from the trained classifier.

## Demonstrating execution of user requirements

| Requirement | What to do | What you should see |
| :------------------- | :------------------------------------- | :----------------------------------------- |
| Usability (play a game) | On **Play**, click a piece and then one of the marked squares (or drag the piece). | The move is made, the turn changes, the move appears in “Moves played” (Figure UG1). |
| 4. Legal hints | Press **Get moves**, then press one of the three moves shown. | Three legal moves, an arrow for the one chosen and a question whether to play it; the note says how many requests are left (Figures UG2 and UG3). |
| Usability (finish a game) | Play to a checkmate, or press **Resign**. | A card with the result, **Review this game** and **New game** (Figure UG4). |
| 2. Match history | Open **Match history** and choose a game. | The list of saved games and, for the chosen one, its timeline, moves with their labels and the board (Figures UG5 and UG6). |
| 2. Game-changing moves | In the game with flags, look at “Game-changing moments”. | The flagged moves with the change, for example White → Black (Figure UG6). |
| 2. Replay an alternative | Choose a move, press **Try alternative** and play a different move; press **Return to original**. | An alternative line, with the original game unchanged (Figure UG7). |
| 3. Suggested moves | In a saved game choose a move and press **Suggested moves**. | A list of moves that leave the side to move ahead; **Use this move** plays the chosen one in an alternative line (Figures UG8 and UG9). |

## Playing a game

![Figure UG1 Play screen](images/ug_01_play.png)

Figure UG1: the Play screen during a game. The board is on the left. On the right are whose turn it is, the moves played, the pieces each side has captured and the hint area. **New game** starts again and **Resign** asks which side resigns. The game is saved after every move.

![Figure UG2 Legal moves to try](images/ug_02_hints.png)

Figure UG2: after **Get moves** three different legal moves are shown. They are not ranked and do not say which move is good. The note under them says how many of the three requests the side to move has left in this game (here 2). A side that has used all three sees “No hint requests left for this player in this game.” and **Get moves** is disabled; **New game** gives both sides three requests again.

![Figure UG3 Previewing a hint](images/ug_03_hint-preview.png)

Figure UG3: pressing a hint shows the move as an arrow on the board. Nothing is played until **Play this move** is pressed; **Cancel** removes the arrow.

![Figure UG4 Game over](images/ug_04_checkmate.png)

Figure UG4: when the game ends (checkmate, stalemate, draw or resignation) a card gives the result. **Review this game** opens the game in the match history.

## Match history

![Figure UG5 Match history](images/ug_05_history-list.png)

Figure UG5: the list on the left shows every saved game, newest first, with its name, start time, number of plies and result. The pencil renames a game, the cross deletes it (after a question), **Delete all games** removes every game and alternative line, and **Refresh** reads the list again. Choosing a game shows it on the right at its last move. The timeline and the move list show the classifier’s label after each move: W when White is ahead, B when Black is ahead and = when the position is balanced. A move can be chosen in the move list or on the timeline.

![Figure UG6 Game-changing moves](images/ug_06_history-flags.png)

Figure UG6: in the sample game the card “Game-changing moments” lists the two moves after which the advantage went from one side to the other, 1. e4 (White → Black) and 2. Nf3 (Black → White); they are also marked with a gold bar in the move list. Only a direct change from White to Black or the other way counts. **Flagged only** switches the card to **All moves**. Choosing a move shows its prediction and says whether it changed the advantage.

![Figure UG7 Alternative line](images/ug_07_alternative.png)

Figure UG7: **Try alternative** replays the game from the position before the chosen move. In the picture the sample game was replayed from the start and White played d2d4 instead of e2e4. The banner says that the original game is unchanged: the alternative line is stored in a file of its own. Moves are made on the board as in a game. **Return to original** goes back to the saved game at the same move.

## Suggested moves

![Figure UG8 Match history before asking for suggestions](images/ug_08_history-queen-game.png)

Figure UG8: here a game has been opened and move 3 (White’s Nxg5) is chosen. **Suggested moves** looks at the position before the chosen move, that is, with White to move.

![Figure UG9 Suggested moves](images/ug_09_suggestions.png)

Figure UG9: the list shows the legal moves after which the classifier expects the side to move to be ahead, with the classifier’s verdict on the right. The recommender looks one move ahead. If no move leaves the side to move ahead, balanced moves are listed instead, and if there are none the program says so. **Use this move** opens an alternative line from that position and plays the move there; **Cancel** closes the list. Suggested moves are offered only in the match history, on the saved-game screen and on the alternative-line screen, and never during a game.

## When no classifier is installed

Until the trained classifier is installed the program still plays, saves and replays games. Every position is stored as “prediction unavailable” with the model version `no-model`, so no move is flagged and the move list has no labels. **Suggested moves** then shows the message “Suggested moves need the trained classifier, and it is not installed yet.” Installing the classifier needs no change to this code: it is added as a ClassifierProvider (docs/CLASSIFIER_HANDOFF.md).

# Summary of completed and incomplete work

## Completed

| Item | Where in the code | Status |
| :----------------------------------------- | :----------------------------------- | :--------------------- |
| Two-player game on one board with the standard rules (check, checkmate, stalemate, draw, castling, en passant, promotion), move list, captured pieces, resign and new game, and a result card | ui: GamePanel, BoardPanel, MoveList, PieceTray; application: GameService, RulesAdapter, Board | Complete |
| User and system requirement 2: every move is recorded with its evaluations, direct White↔Black reversals are flagged, each game is saved as a JSON file, saved games can be opened, renamed and deleted | application: HistoryService; data: MatchRepository, Json; ui: HistoryPanel, HistoryView, ReviewController | Complete; tests 2.2.1 to 2.2.4 and 3.3.1 pass |
| User and system requirement 2: replay from an earlier position in a separate alternative line and return to the original | application: ReplayService; model: ReplayBranch; ui: ReviewView | Complete; tests 2.2.3 and 3.3.2 pass |
| User and system requirement 3: suggested moves in the match history, from the position before the chosen move and from an alternative line | application: RecommenderService; ui: SuggestionDialog, GuidanceController | Complete; test 3.4.1 passes |
| User and system requirement 4: legal hints, three requests per side per game, each logged | application: HintService, HintBudget; data: HintUsageLog; ui: GuidanceController, GamePanel | Complete; tests 2.2.5, 2.2.6, 3.5.1 and 3.5.2 pass |
| Plug-in point for the classifier: PredictionService, Classifier and ClassifierProvider (found with ServiceLoader); without a classifier the program still works | application: PredictionService, ClassifierProvider | Complete; tests 2.3.1 to 2.3.3 pass |
| Performance requirement, with the stand-in classifier | test 4.3 | Passed (every request under 0.01 s against a 2.000 s limit) |
| Documents: design document corrected to match the code, setup guide for Linux, macOS and Windows, testing guide, storage format, classifier hand-over guide, sample game | docs/ | Complete |
| Tests | Code/checkmate/src/test | 41 tests, all passed |

## Incomplete, and why

| Item | Reason |
| :--------------------------- | :----------------------------------------------------------------------- |
| The trained classifier is not installed in this build | The classifier is Jude Grodesky’s part and has not been connected yet. Everything in my part works without it, but evaluations are stored as unavailable, so no move is flagged as game-changing and **Suggested moves** only shows a notice, until it is installed. It is added through a ClassifierProvider and needs no change to my code (docs/CLASSIFIER_HANDOFF.md). |
| Usability test (4.2) has not been run | It needs ten participants who did not build the application and a build with the trained classifier, so it depends on the item above. The test case is written and the hint log records each hint request for it. |
| Performance test (4.3) with the trained classifier | The test passes with the stand-in classifier; the timings have to be taken again with the trained one, which will be slower than the stand-in. |
| No automated tests for the screens | The tests concentrate on the logic that is hard to check by hand. The screens were checked by playing the program (User’s Guide). |
| The recommender is simple | It looks one move ahead and keeps the moves after which the classifier says the side to move is ahead. It is not a chess engine and does not search deeper; building one was outside the scope. |

# AI-assisted meeting logs

**2026 \- 09 \- 28**  
**Gurkirat**

* Match history/lookback feature (review past games, spot game-changing moves, replay from those positions).  
* User experience and usability requirements (designing a user-friendly interface and defining how to evaluate whether users can effectively navigate and use the application’s main features).  
* Hint system: 2-3 hints showing legal moves (not best moves) for new users, with hint usage as a possible usability metric.

**2026 \- 10 \- 12:**

**Gurkirat Singh:**

- Created the history/replay behavior diagram (B3) and legal-hint behavior diagram (B4).  
- Created sequence diagrams for recording moves and detecting advantage changes (S3a), opening saved history (S3b), replaying alternatives (S3c) and requesting legal hints (S3d).  
- Created the aggregation diagram (C2) and inheritance diagram (C3).  
- Defined the history, replay, hint, and review-interface classes, including their attributes, method parameters, and return types.  
- Documented connections to the shared prediction, chess-rule, and storage services.  
- Standardized diagram formatting

**2026 \- 11 \- 14:**

**Gurkirat Singh:** Completed unit and component test cases for match history, game-changing moves, replay, storage isolation and legal hints (2.2) using fixed toy positions and explicit expected results. Completed system wise testing for match history and game-changing moves (3.3) and legal hints (3.5), and acceptance test plans for usability (4.2) and response-time performance (4.3).

**2026 \- 12 \- 06:**

**Gurkirat Singh:** Gurkirat designed and implemented his core features: match history, game-changing move review, alternative replay, and legal hints. He used Claude (Anthropic) during the final review to check his work against the team design, simplify the code, improve the interface, and update the documentation.

- **Classifier integration.** Gurkirat used Claude to help organize PredictionService so he could run and test his part independently of Jude Grodesky’s classifier. The service accepts a Classifier and uses ServiceLoader to discover an installed ClassifierProvider. It caches up to 512 successful results, returns UNAVAILABLE with version no-model when no classifier is installed, and returns INVALID_POSITION for an unreadable FEN. Failed results stay out of the cache. Jude’s classifier can plug in later without changes to Gurkirat’s feature code.

- **Code and design review.** Gurkirat reviewed changes made with Claude’s help so HistoryService retrieves an in-progress game from memory and RecommenderService returns an empty list when there are no legal moves. Gurkirat set the three-hint limit per side per game and the rule that suggested moves appear only in match history. Update the class tables, **B4, B5, S3d, S4**, and trySuggested. Redrew **Figure S3c** to match the implementation.

- **Testing.** Gurkirat designed the test cases and verified the results. Claude helped write the JUnit classes HintBudgetTest, PredictionServiceTest, and LayeringTest.

- **Interface and screenshots.** Gurkirat specified how the screens should work and used Claude’s help with the basic Swing layout and visual improvements. During the final review, Claude helped adjust the play-screen hint area and messages, add a background to the game-over card, and fix the wrapping and wording of the flagged-move note so it correctly describes the position shown.

# Location for GitHub repository
