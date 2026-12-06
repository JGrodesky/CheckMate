**Check-Mate** 

 **Chess Improvement App for Learning Better Moves**

# Table of contents

* [Introduction](#introduction)
  * [1.1 Purpose](#11-purpose)
  * [1.2 Scope](#12-scope)
  * [1.3 Document overview](#13-document-overview)
* [Glossary](#glossary)
* [Requirement document](#requirement-document)
  * [3. User Requirements](#3-user-requirements)
  * [4. System Requirements](#4-system-requirements)
    * [1.1 Train the position classifier:](#11-train-the-position-classifier)
    * [1.2 Test the classifier:](#12-test-the-classifier)
    * [2. Match history and game-changing moves:](#2-match-history-and-game-changing-moves)
    * [3. Move Recommender](#3-move-recommender)
* [Architectural design](#architectural-design)
* [Structural modeling](#structural-modeling)
  * [Figure C1 Random Forest Classifier Classes](#figure-c1-random-forest-classifier-classes)
  * [Figure C2 Aggregation and associations](#figure-c2-aggregation-and-associations)
  * [Figure C3 Generalization](#figure-c3-generalization)
  * [Figure C4: Recommendation Classes](#figure-c4-recommendation-classes)
  * [Class definitions](#class-definitions)
  * [Shared interfaces used by these features](#shared-interfaces-used-by-these-features)
  * [Values returned by the interfaces](#values-returned-by-the-interfaces)
* [Interaction modeling](#interaction-modeling)
  * [Data Driven Behavior Modeling](#data-driven-behavior-modeling)
    * [Figure B1 Random Forest Training](#figure-b1-random-forest-training)
    * [Figure B2 Board State Classification](#figure-b2-board-state-classification)
    * [Figure B3 Record history and explore an alternative](#figure-b3-record-history-and-explore-an-alternative)
    * [Figure B4 Show legal hints](#figure-b4-show-legal-hints)
    * [Figure B5: Move Recommend](#figure-b5-move-recommend)
  * [Interaction Modeling Using Sequence Diagrams](#interaction-modeling-using-sequence-diagrams)
    * [Figure S1 Train Classifier](#figure-s1-train-classifier)
    * [Figure S2 Evaluate a Position](#figure-s2-evaluate-a-position)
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
  * [2. Unit+component testing](#2-unitcomponent-testing)
    * [2.1 Random Forest Classes](#21-random-forest-classes)
    * [2.2 Match history replay and legal hints](#22-match-history-replay-and-legal-hints)
  * [3. System-wise testing](#3-system-wise-testing)
    * [3.1 Training](#31-training)
    * [3.2 Prediction](#32-prediction)
    * [3.3 Match history and game-changing moves:](#33-match-history-and-game-changing-moves)
    * [3.5 Legal hints](#35-legal-hints)
  * [4. Acceptance testing for non-functional requirements](#4-acceptance-testing-for-non-functional-requirements)
    * [4.1 Accuracy: Overall accuracy on held-out data](#41-accuracy-overall-accuracy-on-held-out-data)
    * [4.2 Usability](#42-usability)
    * [4.3 Performance](#43-performance)
* [Meeting Logs](#meeting-logs)

# Introduction

## 1.1 Purpose

You just lost another game of chess, and once again, you’re not sure how. The opening was rehearsed, things felt fine in the middle, and within your next blink, it fell apart. Most players will never find out what went wrong. They just try again and make the same mistakes. Chess Classifier is built to change that. Two players can enjoy a game of chess on the computer, and once it is done, the entire game remains at your fingertips. The player can jump back, get shown the moments with the largest impacts, and even change the outcome for further understanding. To become a trusted judge, Chess Classifier learns from thousands of positions that a world-class engine has already scored. So the next time you blink into a loss, open your eyes and find the moment. 

## 1.2 Scope

The system covers: building and training a predictor that judges who is winning a board state; a two-player, same-device chess game that enforces standard rules and records every move; and a post-game review feature that replays a finished game through the classifier and flags the biggest swing move(s).

The system does not include: an AI opponent that plays moves (no search-based engine is built), online/networked multiplayer, or mobile support.

## 1.3 Document overview

Section 2 defines terms used throughout this document. Section 3 lists the user requirements in layperson language, each marked as functional or non-functional with a rationale. Section 4 restates each user requirement as one or more structured system requirements, explicitly mapping functional requirements back to the user requirement that motivated them. The Meeting Logs section at the end of this document contains dated, AI-assisted meeting logs for the project.

# Glossary

| FEN (Forsyth–Edwards Notation) | A short text format that fully describes a single chess position: where every piece is, whose turn it is, and a few other game-state details. |
| :---- | :---- |
| **Ply** | One move by one player. A "move" in chess usually means a ply by White followed by a ply by Black. |
| **Centipawn (cp)** | The unit chess engines use to score a position. 100 centipawns is roughly equal to being up one pawn's worth of advantage. Positive values favor White; negative values favor Black.  |
| **Mate score** | A dataset value meaning "forced checkmate in N moves" rather than a centipawn score. It has no natural centipawn number of its own, so it is converted to a large, capped centipawn-equivalent value (e.g., ±10,000) before being used. |
| **Stockfish** | A free, very strong chess engine. It is used in this project only to generate the "ground truth" evaluation scores used to train the classifier — it is not used to play moves in the app itself. |
| **Random Forest** | A machine-learning algorithm that builds many decision trees from a dataset and combines their votes to make a single, more reliable prediction. Used in this project to predict which side is favored in a position. |
| **Classifier** | A trained model that assigns a category (here, an "evaluation bucket") to new, unseen input rather than predicting an exact number. |
| **Feature vector** | The list of numeric measurements taken from a chess position (material balance, mobility, king safety, etc.) that is fed into the classifier. |
| **Evaluation bucket** | One of a small number of categories ( "White advantage," "Balanced," "Black advantage") that a continuous centipawn score is sorted into so it can be predicted by a classifier. |
| **Swing move** | A move after which the predicted evaluation bucket changes sharply from the bucket before the move — i.e., a move that noticeably shifted who appears to be ahead. |
| **Legal move generation** | The process of determining, for a given position, every move that is allowed under the rules of chess.  |
| **Predicted Advantage**  | The side that the classifier predicts is currently favored in a chess position. |
| **Board Position** | The arrangement of the chess pieces on the board at a specific point in the game. |
| **Alternative Path** | A different sequence of moves explored from a previous position instead of continuing with the original game. |
| **Prediction Result** | The result produced by the classifier indicating which side is predicted to have the advantage. |
| **Usability** | The degree to which a system is easy to learn, understand, navigate, and use effectively by its intended users. |
| **Game-Changing Move** | A move that causes the predicted advantage to change from one side to the other. |

# Requirement document

## 3\. User Requirements

* **Functional**  
1. Judge chess positions automatically:

   The system shall be able to look at a chess position and estimate which side — White or Black — currently has the advantage, by learning from thousands of positions that a strong chess engine has already evaluated.

   Rationale: Before the system can review a game or point out important moments, it first needs some way to judge how good or bad a position is for each side. This requirement is the foundation the other two functional requirements are built on.

2. Match history and game-changing moves: 

   The system shall record the moves made during a chess game and identify moves that cause a significant change in the predicted advantage between White and Black. The system shall allow the user to select one of these game-changing moves, replay the game from that position, and try a different move to explore an alternative path.

   Rationale**:** This allows players to review important moments in their games and understand how different decisions could have changed the predicted outcome. It also provides a way to experiment with alternative moves instead of only reviewing the original game.

3. At any point — while a game is being actively played, or while looking back at a finished one — the system shall be able to suggest a move for the player to consider.

   Rationale: A recommendation allows users to explore paths they have not seen, and prevents them from getting stuck when they cannot determine alternate moves.

* **Non \- Functional**  
1. Accuracy

   The system's position-judging classifier shall agree with the Stockfish-based evaluation category at least 80% of the time on positions it was not trained on.

   Rationale: If the classifier's judgments are not meaningfully better than a simple guess, the review feature and move recommendation built on top of it would be misleading rather than useful.

2. Usability

   The system shall provide a simple and understandable interface that allows users to play chess, view prediction results, access match history, and replay game-changing moves without requiring technical knowledge.

   Rationale**:** A user-friendly interface allows players to easily use the main features of the application without confusion or unnecessary difficulty.

3. Performance   
   	The moves made on the chessboard should appear without noticeable delay. A finished game should be reviewed in a few seconds, and a move recommendation will appear shortly after requested. 

   Rationale: The system will respond quickly because our features are only important if players are willing to use them, rather than opting out because of longer wait times. 

## 4\. System Requirements

* **Functional**

### 1.1 Train the position classifier:

| Description | Train a Random Forest classifier on a labeled dataset of chess positions (FEN strings paired with Stockfish centipawn evaluations) so it can predict an evaluation category for positions it has not seen before. |
| :---- | :---- |
| **Inputs and source** | A CSV dataset of (FEN, cp, mate) rows from the Kaggle “Chess Evaluations” dataset (kaggle.com/datasets/ronakbadhe/chess-evaluations); configuration values: the White/Neutral/Black centipawn threshold ( ±150cp), the mate-score cap used to convert forced-mate rows to a centipawn-equivalent value ( ±10,000cp) |
| **Outputs** | A trained Random Forest model file saved to disk; a training report containing accuracy, a confusion matrix, per-feature importances, and a data-cleaning summary (how many rows were kept vs. dropped, and why). |
| **Precondition** | The dataset file exists |
| **Algorithm / Action** | 1\. Load each row of the dataset. 2\. Clean the row: if the FEN cannot be parsed into a valid board, drop the row and log it. If the row has a mate score instead of a usable cp value, convert it to the capped cp-equivalent value (a shorter mate scores closer to the ±10,000 cap than a longer one) and use that in place of cp. If the row has neither a usable cp value nor a mate score, drop the row and log it. 3\. Parse the cleaned row's FEN into a board representation and extract its feature vector (material balance, mobility, king safety, pawn structure, etc.); if any individual feature cannot be computed for a position (e.g., a divide-by-zero in a ratio feature), substitute a documented default value (0) for that feature only, rather than dropping the whole row. 4\. Label the row White / Neutral / Black by applying the configured centipawn threshold to its (possibly mate-derived) cp value. 5\. Split the cleaned, labeled rows into training and test sets (80% / 20%), stratified by class so the split doesn't skew class balance. 6\. Train the Random Forest implementation on the training set using the hyperparameters:  100 trees, no explicit max depth, minimum 5 instances per leaf, sqrt num features split candidates at each node. 7\. Evaluate on the held-out test set; record accuracy, confusion matrix, and feature importances; save the model to disk.classifier on the training set. 6\. Evaluate on the test set and record accuracy, confusion matrix, and feature importances. |
| **Postcondition** | A trained classifier exists that, given a new FEN, returns a predicted evaluation bucket and a probability for each bucket.  |

### 1.2 Test the classifier:

| Description | Given the model trained  and a single board position, return a predicted class (White / Neutral / Black).  |
| :---- | :---- |
| **Inputs and source** | The trained model file produced by (loaded once and cached in memory); a single FEN string for the position to classify |
| **Outputs** | A predicted class (White / Neutral / Black)  |
| **Precondition** | A trained model file exists and loads successfully; the supplied FEN parses into a valid board position. |
| **Algorithm / Action** | 1\. Load the trained model into memory if it isn't already loaded. 2\. Parse the supplied FEN; if it fails to parse, return an error rather than a classification 3\. Extract the position's feature vector, using the same default-value substitution rule as 1.1 step 3 for any feature that can't be computed. 4\. Pass the feature vector to the loaded model. 5\. Return the classification |
| **Postcondition** | The caller receives a class label  |

### 2\. Match history and game-changing moves:

| Description |  Record the moves made during a chess game, monitor the change in predicted advantage after each move, and identify moves that cause a significant change in the predicted evaluation. Allow the user to select a game-changing move, return to that position, and try an alternative move.  |
| :---- | :---- |
| **Inputs and source** |  Chess moves made by the user, the current board position represented as a FEN string, and the evaluation prediction returned by the trained position classifier.  |
| **Outputs** |  A match history containing the moves played and their predicted evaluations; a list of identified game-changing moves; and an interactive board position from which the user can explore an alternative move.  |
| **Precondition** |  A chess game has been started; the system can record moves and board positions, and the trained position classifier is available to evaluate each position.  |
| **Algorithm / Action** |  1\. Record each move made during the game. 2\. Send the resulting board position to the trained classifier. 3\. Store whether the classifier predicts an advantage for White or Black. 4\. Compare the prediction with the prediction from the previous position. 5\. If the predicted advantage changes from White to Black or Black to White, mark the move as a game-changing move. 6\. Display these moves in the match history. 7\. When the user selects a game-changing move, restore the board to that position. 8\. Allow the user to make a different move and generate a new prediction.  |
| **Postcondition** |  The system has recorded the game history and identified moves that changed which side was predicted to have the advantage. The user can replay from these positions and explore alternative moves without deleting the original game.  |

### 3\. Move Recommender

| Description | Given any legal board position — whether it is the current position in an active game or a position being viewed during match review — determine possible positive moves, and using the trained classifier, suggest one(s). |
| :---- | :---- |
| **Inputs and source** | The current board position (from an active game, or from a position selected during review); the trained classifier (produced by 1.1, accessed through 1.2). |
| **Outputs** | A list of candidate moves (or single pick), each with its predicted class. |
| **Precondition** | A legal board position is available; a trained classifier is available via 1.1. |
| **Algorithm / Action** | 1\. Generate every legal move from the position using the shared move-legality component. 2\. For each candidate move, compute the resulting FEN and obtain its predicted class by calling 1.2. 3\. Return positive move or moves. |
| **Postcondition** | A recommended move (or list of candidates) is available to present to the user. |

* **Non \- Functional**  

1. Accuracy: The classifier shall reach at least 80% accuracy on held-out data:

   V-fold cross-validation (v=5) on held-out data; compute accuracy and F1; pass if accuracy ≥ 80%.

2. Usability: The system shall allow users to independently navigate the application and use the main features, including playing a chess game, viewing prediction results, accessing match history, and replaying game-changing moves.

   Measurement: Conduct a usability test with users who have basic chess knowledge. Ask each user to complete the four specified tasks without assistance. The requirement passes if at least 80% of users successfully complete all four tasks without assistance.

3. Performance: A position evaluation or move recommendation shall be returned within 2 seconds of being requested.

   Time 20 representative evaluation/recommendation requests on the target hardware; pass if the slowest response is under 2 seconds.

# Architectural design

We utilize a **four-layer** architecture: User Interface, Application, Machine Learning,  and Data. User Interface calls Application; Application Calls Machine Learning and Data, Machine Learning calls Data.. 

Our system's dependencies run in one direction: the UI calls match review and recommendation, those call the classifier and move-legality code, and those call the data storage. Each layer can be built and tested on its own, allowing for clean test logic and easy distribution amongst developers (team members.) 

This also organizes our non-functional requirements. Accuracy is only a measure of the random forest performance, and is tested within the ML layer. Usability only involves interaction with the UI, and does not expect the user to directly touch the other layers. Lastly, speed in particular benefits as we can test the performance time of Application and Machine Learning elements independently of their corresponding UI, allowing differentiation between the sources of performance bottlenecks. In comparison, most of the other architectures can be utilized in parts of the code (certain layers), but are not a good choice for the whole project.

* **Repository:** It works best when many independent components share one large data store. Our shared data is just a model file and some saved games, and our components call each other directly and intermingle.  
* **Pipe and filter:** Our training will perform like this largely, as it is given a Data CSV and generates a full model. The other operations are less linear.  
* **MVC:** We could use this in our UI layer, however we currently only have one view planned. Nonetheless, this would be restricted to the UI, and functionality is spread in many application classes.

**Client-server** is the weakest option, as our project is offline and local.

![Layered architecture](images/fig_architecture_layers.png)

The shared model package holds the data records and enums (such as Position, MoveRecord, EvaluationResult and Advantage) that every layer uses.

# Structural modeling

## Figure C1 Random Forest Classifier Classes

![Figure C1 Random Forest Classifier Classes](images/fig_C1_random_forest_classes.png)

## Figure C2 Aggregation and associations

![Figure C2 Aggregation and associations](images/fig_C2_aggregation_associations.png)

## Figure C3 Generalization

![Figure C3 Generalization](images/fig_C3_generalization.png)

The hollow triangle points to ReviewPanel, the superclass. HistoryView and ReviewView inherit its selection state and implement its rendering operation. 

## Figure C4: Recommendation Classes

![Figure C4 Recommendation Classes](images/fig_C4_recommendation_classes.png)

RecommenderService uses RulesAdapter and PredictionService to build Recommendations, each made up of one Move, its resulting Position, and an EvaluationResult. Dashed arrows are dependencies, solid arrows are associations, and the open diamond means aggregation.

**Below are the class definitions for Figure S3**

## Class definitions

| MoveRecord |
| :---- |
| Attributesply: int; move: Move; before: Position; after: Position; beforeEval: EvaluationResult; afterEval: EvaluationResult; gameChanging: boolean |
| Operations**create(ply: int, move: Move, before: Position, after: Position, prior: EvaluationResult, next: EvaluationResult): MoveRecord** |

An unchanged record of one move; only a direct WHITE/BLACK reversal sets gameChanging to true. 

| HistoryService |
| :---- |
| Attributesrepository: MatchRepository; sessions: Map\<UUID, GameSession\> |
| Operations**recordAccepted(gameId: UUID, move: Move, before: Position, after: Position, prior: EvaluationResult, next: EvaluationResult): MoveRecordlistGames(): List\<GameSummary\>loadHistory(gameId: UUID): GameSessionfindGameChanging(gameId: UUID): List\<MoveRecord\>** |

Records accepted moves, saves the original game and finds flagged moves.

| ReplayBranch |
| :---- |
| AttributesbranchId: UUID; parentGameId: UUID; sourcePly: int; base: Position; current: Position; moves: List\<MoveRecord\>; currentEval: EvaluationResult |
| Operations**append(record: MoveRecord): voidsnapshot(): ReviewSnapshot** |

Stores an alternative continuation separately; currentEval retains the immediately preceding evaluation, including unavailable results.

| ReplayService |
| :---- |
| Attributesbranches: Map\<UUID, ReplayBranch\>; predictor: PredictionService; rules: RulesAdapter; repository: MatchRepository |
| Operations**createBranch(game: GameSession, sourcePly: int): ReplayBranchplayAlternative(branchId: UUID, move: Move): ReviewSnapshotreturnToOriginal(gameId: UUID, ply: int): Position** |

Restores the before-position and evaluates legal alternatives without changing the original.

| MatchRepository |
| :---- |
| AttributesstorageRoot: Path |
| Operations**save(game: GameSession): SaveResultload(gameId: UUID): GameSessionlist(): List\<GameSummary\>saveBranch(branch: ReplayBranch): SaveResult** |

Reads and writes local match files; saving a branch never replaces its original game.

| ReviewController |
| :---- |
| Attributeshistory: HistoryService; replay: ReplayService; historyView: HistoryView; reviewView: ReviewView |
| OperationsopenHistory(): List\<GameSummary\>selectGame(gameId: UUID): ReviewSnapshottryAlternative(gameId: UUID, ply: int): ReviewSnapshotsubmitAlternative(branchId: UUID, move: Move): ReviewSnapshotreturnToOriginal(gameId: UUID, ply: int): Position |

Handles history selection and replay actions through the application services.

| ReviewPanel abstract |
| :---- |
| AttributesselectedPly: int |
| Operations**selectPly(ply: int): void*render(snapshot: ReviewSnapshot): void*** |

Common selection state and abstract rendering interface for the two review screens.

| HistoryView extends ReviewPanel |
| :---- |
| AttributesflaggedOnly: boolean |
| Operations**showHistory(game: GameSession): voidrender(snapshot: ReviewSnapshot): void** |

Displays saved moves, evaluations and flagged moves.

| ReviewView extends ReviewPanel |
| :---- |
| AttributesactiveBranchId: UUID? |
| Operations**showBranch(branch: ReplayBranch): voidrender(snapshot: ReviewSnapshot): void** |

Displays a branch and Return to original; rendering an original snapshot clears activeBranchId and identifies original mode.

| HintService |
| :---- |
| Attributesrules: RulesAdapter; usage: HintUsageLog |
| Operations**legalHints(sessionId: UUID, position: Position, limit: int): List\<Move\>** |

Shows legal moves without ranking them as the best moves.

| HintUsageLog |
| :---- |
| Attributesevents: List\<HintEvent\> |
| Operations**record(sessionId: UUID, positionId: String, count: int): void** |

Records each hint request for usability analysis.

| GuidanceController |
| :---- |
| Attributeshints: HintService; recommender: RecommenderService; requestPositionId: String |
| OperationsrequestLegalHints(sessionId: UUID, position: Position): List\<Move\>requestRecommendation(sessionId: UUID, position: Position): List\<Recommendation\> |

Handles requests for legal hints and move recommendations.

## Shared interfaces used by these features

| Shared class | Interface or data used |
| :---- | :---- |
| GameService | submitMove(gameId: UUID, move: Move): MoveResult |
| GameSession | gameId: UUID; moves: List\<MoveRecord\>; positionBefore(ply: int): Position |
| Position | fen: String; prefixFens: List\<String\>; positionId(): String |
| Move | fromSquare: String; toSquare: String; promotion: PieceType? |
| PredictionService | predict(fen: String): EvaluationResult |
| RulesAdapter | legalMoves(position: Position): List\<Move\>apply(position: Position, move: Move): Position |
| EvaluationResult | status: EvalStatus; label: Advantage?; modelVersion: String |

We use PredictionService to evaluate recorded and alternative positions. We use RulesAdapter to validate alternatives and generate legal hints. GameController calls GameService before a legal move is passed to HistoryService.

## Values returned by the interfaces

List\<T\> means an ordered collection. A question mark means an optional value. These data records define the outputs used by the class methods.

| Value | Contents |
| :---- | :---- |
| ReviewSnapshot | position, originalGameId, selectedPly, optional branchId, moves and evaluation |
| MoveResult | accepted, resulting position, optional evaluation, saved and optional error |
| GameSummary | gameId, start time, number of plies and game status |
| SaveResult | saved and optional error |
| HintEvent | sessionId, positionId, hint count and request time |
| Advantage | WHITE, NEUTRAL or BLACK |
| EvalStatus | OK, UNAVAILABLE or INVALID\_POSITION |
| GameStatus | ACTIVE, CHECKMATE, STALEMATE or DRAW |
| PieceType | KING, QUEEN, ROOK, BISHOP, KNIGHT or PAWN |

# Interaction modeling

## Data Driven Behavior Modeling

Rectangles are Objects or Data and Ovals are Actions

### Figure B1 Random Forest Training

![Figure B1 Random Forest Training](images/fig_B1_rf_training_activity.png)

### Figure B2 Board State Classification

![Figure B2 Board State Classification](images/fig_B2_classification_activity.png)

### Figure B3 Record history and explore an alternative

#### B3a Record accepted moves

![B3a Record accepted moves](images/fig_B3a_record_moves_activity.png)

Evaluate the starting position first. Store each accepted move, independent before/after position snapshots and adjacent evaluations. Flag only successful WHITE→BLACK or BLACK→WHITE changes. NEUTRAL or unavailable endpoints do not set a flag. An illegal move is not recorded.

#### B3b Open saved match history

![B3b Open saved match history](images/fig_B3b_open_history_activity.png)

Use stored evaluations when reviewing a saved match. Opening history or selecting an existing position does not request a new prediction. No saved games shows an empty state; a failed load shows a readable error.

#### B3c Replay an alternative

![B3c Replay an alternative](images/fig_B3c_replay_alternative_activity.png)

For a game with n recorded plies, valid sourcePly values are 1..n. Restore the position before the selected original move so the user can replace it. Retain every FEN field and prefixFens, the earlier position history needed for repetition rules. Keep alternatives in a separate branch and apply each move to a copy of the current branch position.

Initialize ReplayBranch.currentEval from the selected record’s beforeEval. Each accepted alternative stores its prior/new evaluations and updates current/currentEval, including an unavailable result. Return to original restores the after-position of the chosen original ply. Invalid selections or illegal replacements raise IllegalArgumentException before changing state.

### Figure B4 Show legal hints

![Figure B4 Show legal hints](images/fig_B4_legal_hints_activity.png)

Return up to three legal moves without classifier ranking: three when available, two when only two exist, one when only one exists, and none when there are no legal moves. Display them as “Legal moves to try.” Requesting a hint leaves the board unchanged and records a hint-use event.

### Figure B5: Move Recommend

![Figure B5 Move Recommend](images/fig_B5_move_recommend_activity.png)

The recommender looks one move ahead by applying each legal move to a copy of the board and classifying the resulting position. Moves predicted in favor of the side to move are recommended, with NEUTRAL moves as a fallback, and a position with no legal moves returns an empty list.

## Interaction Modeling Using Sequence Diagrams

Headers identify objects; Player is the user. Dashed vertical lines are lifelines, narrow rectangles are activations, solid arrows are calls, and dashed arrows are returns. Conditions appear in square brackets. \[each move\] marks repeated processing. Error outcomes are described below each diagram. Labeled frames mark combined fragments: loop repeats its contents, and alt shows alternative paths separated by a dashed line. Numbers before each message give the order of execution.

### Figure S1 Train Classifier

![Figure S1 Train Classifier](images/fig_S1_train_classifier.png)

The Developer asks Dataset for the training positions (Dataset drops and logs unusable rows, labels the rest and splits them 80/20), then calls RandomForest.fit. For each of the nEstimators trees, RandomForest takes a bootstrap sample from Dataset and grows a DecisionTree by calling splitNode until every node is a leaf. The held-out 20% is then evaluated one position at a time to produce the accuracy report.

### Figure S2 Evaluate a Position

![Figure S2 Evaluate a Position](images/fig_S2_evaluate_position.png)

PredictionService wraps the FEN in a PositionFen and asks RandomForest to evaluate it. Each DecisionTree sends the position to its root TreeNode, which follows its children until it reaches a leaf. The forest returns the majority label of the leaves, and PredictionService returns it as an EvaluationResult with status OK. If the FEN cannot be read the status is INVALID_POSITION, and if no prediction can be made it is UNAVAILABLE.

### Figure S3a Record moves and identify swings

![Figure S3a Record moves and identify swings](images/fig_S3a_record_moves.png)

GameController enters through GameService.submitMove. GameService applies the legal move and passes consecutive prediction results to HistoryService. HistoryService calls MoveRecord.create, appends the record and saves the original game. Illegal moves stop before recording; unavailable predictions remain stored without a reversal flag. A failed save is reported as unsaved.

### Figure S3b Open saved match history

![Figure S3b Open saved match history](images/fig_S3b_open_history.png)

HistoryView displays stored moves, evaluations and flags. Its inherited selectPly operation changes the selected original position without modifying the game. Empty storage displays no saved games. A corrupt load raises IllegalStateException, which the controller presents as a readable error.

### Figure S3c Replay a game-changing move

![Figure S3c Replay a game-changing move](images/fig_S3c_replay_alternative.png)

ReviewController first loads the game through HistoryService. ReplayService restores the selected before-position, uses currentEval as the prior evaluation, creates and appends the alternative record, and updates current/currentEval before saving. ReviewView renders the branch snapshot. Invalid replacements change nothing. Return to original uses the original game, not the branch.

### Figure S3d Request legal hints

![Figure S3d Request legal hints](images/fig_S3d_legal_hints.png)

HintService selects a distinct subset before logging. Its limit parameter accepts 1..3; invalid limits raise IllegalArgumentException before rule or log calls. HintUsageLog records the session, position ID, returned count and request time. A logging error still permits the hints to be displayed.

### Figure S4: Recommend a Move

![Figure S4 Recommend a Move](images/fig_S4_recommend_move.png)

GuidanceController asks RecommenderService for suggestions, which gets the legal moves from RulesAdapter and has PredictionService classify the position after each one. \[No legal moves\] returns an empty list; \[Prediction unavailable\] skips that move.

# Programming environment

## External software packages/libraries and their roles in the development of the system

## The extent of AI-assisted coding

# Data description

**Dataset: [Chess Evaluations (Kaggle, ronakbadhe)](https://www.kaggle.com/datasets/ronakbadhe/chess-evaluations)**

**Format:** One table with one chess position per row. We use a single file for both training and testing and split it ourselves, 80% train and 20% test, stratified by label. Around 16 million chess positions with a Stockfish evaluation at depth 22\. 

**Raw Features:** FEN: Board position: (string) piece placement, side to move, castling rights, en passant square, move counters

**Raw Evaluation:** (string) Signed Stockfish score

**Label :** (integer) White/Neutral/Black: raw score parsed, sign checked based on side to move, thresholded at 150 score for Neutrality. Checkmates (\#) parsed into correct labels. 

# Test cases (design)

## 2\. Unit+component testing

### 2.1 Random Forest Classes

#### 2.1.1 `Dataset::bootstrap`

#### 2.1.2 `RandomForest::growTree`

**Test 2.1.2.1**  
 a. **Class::function for testing:** `RandomForest::growTree`  
 b. **Input:** A 100-row dataset where feature 0 cleanly separates two classes  
 c. **Scenario:** A normal call on separable data  
 d. **Expected outcome:** The forest’s tree count increases by exactly 1, and the new tree has a non-null root  
 e. **Assertion method:** `assertEquals(before + 1, forest.treeCount())`, `assertNotNull(tree.getRoot())`

**Test 2.1.2.2**  
 a. **Class::function for testing:** `RandomForest::growTree`  
 b. **Input:** A dataset where every row has label 0 (White)  
 c. **Scenario:** All rows belong to one class  
 d. **Expected outcome:** The tree’s root is a leaf whose class distribution is 100% class 0  
 e. **Assertion method:** `assertTrue(root.isLeaf())`, `assertArrayEquals(new double[]{1,0,0}, root.getDistribution(), 1e-9)`

**Test 2.1.2.3**  
 a. **Class::function for testing:** `RandomForest::growTree`  
 b. **Input:** An empty dataset  
 c. **Scenario:** There are no rows to train on  
 d. **Expected outcome:** An error is raised and the forest’s tree list is unchanged  
 e. **Assertion method:** `assertThrows(IllegalArgumentException)`, `assertEquals(0, forest.treeCount())`

#### 2.1.1 `Dataset::voting?`
#### 2.1.1 `Dataset::predict`
#### 2.1.3 `DecisionTree::branch`

**Test 2.1.3.1**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A root node holding 10 rows. Feature 0 runs 1 to 10, rows 1–5 are class 0 and rows 6–10 are class 2\.  
 c. **Scenario:** A perfectly separable node where both halves meet the minimum leaf size of 5  
 d. **Expected outcome:** The node splits on feature 0 at a threshold between 5 and 6\. The left child holds 5 class-0 rows, the right child holds 5 class-2 rows, and both are leaves.  
 e. **Assertion method:** `assertEquals(0, node.getFeatureIndex())`, `assertTrue(node.getThreshold() > 5 && node.getThreshold() < 6)`, `assertTrue(left.isLeaf() && right.isLeaf())`

**Test 2.1.3.2**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A node holding 20 rows that all have label 1 (Neutral)  
 c. **Scenario:** The node is already pure  
 d. **Expected outcome:** No split occurs, and the node becomes a leaf with distribution \[0, 1, 0\]  
 e. **Assertion method:** `assertTrue(node.isLeaf())`, `assertArrayEquals(new double[]{0,1,0}, node.getDistribution(), 1e-9)`

**Test 2.1.3.3**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A node holding 8 mixed-label rows  
 c. **Scenario:** Fewer than 2 × 5 rows, so no split can leave 5 rows on each side  
 d. **Expected outcome:** The node becomes a leaf with the class counts of all 8 rows  
 e. **Assertion method:** `assertTrue(node.isLeaf())`, `assertEquals(8, node.getSampleCount())`

**Test 2.1.3.4**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A node holding 12 rows. The best-scoring split would put only 3 rows on one side.  
 c. **Scenario:** The best split violates the minimum leaf size  
 d. **Expected outcome:** That split is rejected. Every child that exists has at least 5 rows, or the node becomes a leaf.  
 e. **Assertion method:** `assertTrue(node.isLeaf() || (left.getSampleCount() >= 5 && right.getSampleCount() >= 5))`

#### 2.1.4 `TreeNode::traverse`

All of these use a hand-built tree, so they don’t depend on training. The root splits on feature 0 at threshold 2.5. Its left child is leaf A. Its right child splits on feature 1 at threshold 0.5, with left leaf B and right leaf C.

**Test 2.1.4.1**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** A single leaf node, and the sample \[9.0, 9.0\]  
 c. **Scenario:** Traversal starts at a leaf  
 d. **Expected outcome:** The leaf returns itself  
 e. **Assertion method:** `assertSame(leaf, leaf.traverse(sample))`

**Test 2.1.4.2**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** The sample \[1.0, 0.0\], called on the root  
 c. **Scenario:** Feature 0 is below the threshold  
 d. **Expected outcome:** Returns leaf A  
 e. **Assertion method:** `assertSame(leafA, root.traverse(sample))`

**Test 2.1.4.3**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** The sample \[2.5, 0.0\], called on the root  
 c. **Scenario:** Feature 0 equals the threshold exactly  
 d. **Expected outcome:** Goes left under `<=` and returns leaf A  
 e. **Assertion method:** `assertSame(leafA, root.traverse(sample))`

**Test 2.1.4.4**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** The sample \[3.0, 0.9\], called on the root  
 c. **Scenario:** Goes right at the root, then right at the second split  
 d. **Expected outcome:** Returns leaf C  
 e. **Assertion method:** `assertSame(leafC, root.traverse(sample))`

**Test 2.1.4.5**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** A null sample, then a sample of length 1  
 c. **Scenario:** Invalid input: null, or fewer features than the tree expects  
 d. **Expected outcome:** An error is raised in both cases  
 e. **Assertion method:** `assertThrows(IllegalArgumentException)`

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

#### 2.2.4 `MatchRepository`

**Test 2.2.4.1**

 a. **Class::function for testing:** `MatchRepository::save`, `load` and `saveBranch`

 b. **Input:** Real MatchRepository, a temporary directory and fixtures G1/G2/B1. Keep independent expected records and original-file bytes.

 c. **Scenario:** Component test of serialization/file isolation. Save G1/G2 and B1; use a fresh repository to reload both originals. Decode B1’s separate file using the documented storage format.

 d. **Expected outcome:** Originals and B1 retain exact moves, flags, evaluations/statuses/model versions, full FENs and ordered prefixFens. B1 retains parentGameId=G1 and sourcePly=1. Original files are unchanged.

 e. **Assertion method:** `assertEquals` on normalized reloaded/decoded records and branch linkage; `assertArrayEquals` on original bytes before/after saving B1. Verify distinct original/branch file paths.

#### 2.2.5 `HintService`

**Test 2.2.5.1**

 a. **Class::function for testing:** `HintService::legalHints`

 b. **Input:** Real HintService/HintUsageLog and session G1. A rules double supplies L0 at Z and L2/L3/L4 at H. Run (L0,3), (L2,3), (L3,3), (L4,3), (L4,1), each with a fresh log.

 c. **Scenario:** Component test of actual-count logging, including zero hints, and promotion-aware selection around the limit.

 d. **Expected outcome:** Sizes are \[0,2,3,3,1\]. L0 returns \[\]; L2/L3 return their exact sets. L4 returns distinct members of the required count. Every request adds one usage event, including count=0 at Z; other counts are 2,3,3,1 at H. Positions remain unchanged.

 e. **Assertion method:** `assertEquals` for sizes, exact L2/L3 sets, one event per request, session/position IDs and counts; `assertTrue` for L4 membership and uniqueness of (fromSquare,toSquare,promotion). Compare positions before/after. Any correctly sized L4 subset/order is valid.

## 3\. System-wise testing

### 3.1 Training

**Start state:** The Chess Evaluations CSV is on the computer and no model has been trained yet (or an older model file exists). **Goal:** A saved model and a training report.

#### Step 1\. Access the dataset

* CSV is present → system confirms the file and shows its row count.

* Wrong path or an unreadable file → system shows “file not found” or “cannot read file”, writes nothing.

#### Step 2\. Start the run and clean the data

* System cleans every row and outputs a cleaning summary: rows kept, rows dropped for a bad FEN, rows dropped for a missing or unreadable evaluation, and forced-mate rows converted to the cap.

* If every row is dropped, system stops with “no usable rows”, writes no model, and leaves any older model untouched.

#### Step 3\. Features and labels

* System extracts features and labels each row, then shows the class counts (White / Neutral / Black).

* If the labels contain only one class, system cancels.

#### Step 4\. Train and Test

* System outputs the training and test set sizes (about 80% and 20%) and confirms the class mix is similar in both.

* System shows progress (tree 1 of 100 … 100 of 100).

* System outputs the training report: accuracy on the held-out 20%, a 3×3 confusion matrix whose counts sum to the test-set size, a score for each feature’s importance, and the cleaning summary.

* System flags the accuracy as meeting or missing the 80% target.

#### Step 5\. Save

* No model file exists yet → system saves it and shows the path.

* A model file already exists → Overwrite it.

**End state:** A model file and a report are on disk, and the person can now run a prediction.   **Pass criteria:** Every output above appears for the choice made; kept \+ dropped rows equals rows read; the saved model reloads and gives the same predictions on 100 test rows as the training session did; and running twice with the same seed gives the same accuracy.

### 3.2 Prediction

**Start state:** A trained model file exists.						 **Goal:** The person gets a White / Neutral / Black result for a position.

#### Step 1\. Load the model

* Model file is present and valid → system confirms it is loaded.

* File is missing → system shows “no trained model found, train one first” and no prediction is possible.

* File is corrupt or truncated → system shows a load error and no prediction is possible.

#### Step 2\. Enter the position

* Person enters a valid FEN → system accepts it.

* Person enters a FEN without move counters (4 fields) → system still accepts it.

* Person enters an empty entry, or a board that isn’t valid (no White king, a rank adding up to 9 squares) → system names the problem, produces no result, and asks again.

#### Step 3\. Classify

* System extracts the features and runs the position through the forest. The person sees only the result.

* If a feature can’t be computed, that feature is set to 0 and a class is still returned.

#### Step 4\. Result

* Example runs for a trained model that passed the accuracy test:

  * Starting position → **Neutral**

  * White’s full army against a lone Black king → **White**

  * The same position with colors swapped and the side to move flipped → **Black**

* A checkmate or stalemate position returns one valid class without crashing.

#### Step 5\. Exit

* Person exits → session ends and the model file is unchanged.

**End state:** A class label was shown for each valid position, nothing changed on disk.   **Pass criteria:** Each choice produces the output listed; the same FEN entered 10 times always gives the same class; and every result is exactly one of White, Neutral or Black.	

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

### 3.5 Legal hints

**Test 3.5.1**

 a. **Requirement:** Providing legal hints for the active position without changing the game.

 b. **Input:** Integrated hint workflow, real rules and usage log. First use P0; then create a branch and play d2d4, giving A1 with Black to move. These are manually specified test positions.

 c. **Scenario:** Request hints at P0 and then at A1. Capture board/history and predictor-call count immediately before and after each hint request.

 d. **Expected outcome:** Each result contains exactly three distinct legal moves for its active position. A1’s hints must be legal Black moves. Hint actions preserve the full position/history, add no prediction call, and log P0.positionId()/A1.positionId() respectively with returned count=3.

 e. **Verification method:** Compare full Move values with the complete legal set generated for each position. Check the selected side to move, logged position IDs/counts and before/after board/history equality. Predictor-call count must not increase during either hint action. This catches stale-position hints and logging the wrong review position.

## 4\. Acceptance testing for non-functional requirements

### 4.1 Accuracy: **Overall accuracy on held-out data**

**Preconditions:** The dataset is cleaned and split 80/20, stratified by class, with a fixed random seed. The model is trained by System Requirement 1 (SR1) with the documented hyperparameters. The 20% test set is never used for training or tuning.

**Requirement:** SR1

**Procedure:** Run SR1 end to end and read the accuracy from the training report. It is computed on the 20% test set.

**Verification criteria:** Pass if accuracy ≥ 80.0%, where accuracy \= correctly classified test rows ÷ all test rows (all three classes). Fail otherwise.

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

# Meeting Logs

**2026 \- 09 \- 28**  
**Jude**

* Random Forest classifier as the primary feature, extended to a 3-class model (white winning / black winning / neutral) to handle draws and early-game positions.  
* Accuracy requirement (non-functional) for the classifier.  
* Move recommender: score every legal move through the classifier and surface the favorable ones, prioritized in lookback, with an optional in-game button.  
* Java over C++ for better error handling and JUnit support.

**Gurkirat**

* Match history/lookback feature (review past games, spot game-changing moves, replay from those positions).  
* User experience and usability requirements (designing a user-friendly interface and defining how to evaluate whether users can effectively navigate and use the application’s main features).  
* Hint system: 2-3 hints showing legal moves (not best moves) for new users, with hint usage as a possible usability metric.

**2026 \- 10 \- 12:**

**Jude Grodesky:**

- Created Figure (B1) Random Forest Training and (B2) Position Evaluation  
- Created Inheritance and Aggregation structure for Random Forest, and Class information for the include classes (C1)  
- Created Sequence diagram for Random Forest Training (S1) and Position Evaluation (S2)  
- Created Architecture diagram  
- Discussed and detailed architecture design decisions

**Gurkirat Singh:**

- Created the history/replay behavior diagram (B3) and legal-hint behavior diagram (B4).  
- Created sequence diagrams for recording moves and detecting advantage changes (S3a), opening saved history (S3b), replaying alternatives (S3c) and requesting legal hints (S3d).  
- Created the aggregation diagram (C2) and inheritance diagram (C3).  
- Defined the history, replay, hint, and review-interface classes, including their attributes, method parameters, and return types.  
- Documented connections to the shared prediction, chess-rule, and storage services.  
- Standardized diagram formatting

**Jude Grodesky:** Completed Dataset summary (1), Unit testing for random forest classes: Dataset, Random Forest, DecisionTree, TreeNode (2.1), System wise testing for training the classifier and making a prediction (3.1, 3.2), and Acceptance testing for Accuracy of the random forest model (4.1). 

**Gurkirat Singh:** Completed unit and component test cases for match history, game-changing moves, replay, storage isolation and legal hints (2.2) using fixed toy positions and explicit expected results. Completed system wise testing for match history and game-changing moves (3.3) and legal hints (3.5), and acceptance test plans for usability (4.2) and response-time performance (4.3).
