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
    * [2.3 Classifier plug-in](#23-classifier-plug-in)
  * [3. System-wise testing](#3-system-wise-testing)
    * [3.1 Training](#31-training)
    * [3.2 Prediction](#32-prediction)
    * [3.3 Match history and game-changing moves:](#33-match-history-and-game-changing-moves)
    * [3.4 Move recommender](#34-move-recommender)
    * [3.5 Legal hints](#35-legal-hints)
  * [4. Acceptance testing for non-functional requirements](#4-acceptance-testing-for-non-functional-requirements)
    * [4.1 Accuracy: Overall accuracy on held-out data](#41-accuracy-overall-accuracy-on-held-out-data)
    * [4.2 Usability](#42-usability)
    * [4.3 Performance](#43-performance)
* [Testing results](#testing-results)
  * [Unit and component testing](#unit-and-component-testing)
  * [System testing](#system-testing)
  * [Acceptance testing](#acceptance-testing)
  * [Requirements and the tests that check them](#requirements-and-the-tests-that-check-them)
* [User’s Guide](#users-guide)
  * [Starting the program](#starting-the-program)
  * [Demonstrating execution of user requirements](#demonstrating-execution-of-user-requirements)
  * [Playing a game](#playing-a-game)
  * [Match history](#match-history)
  * [Suggested moves](#suggested-moves)
  * [When the classifier cannot be loaded](#when-the-classifier-cannot-be-loaded)
* [Summary of completed and incomplete work](#summary-of-completed-and-incomplete-work)
  * [Completed](#completed)
  * [Incomplete, and why](#incomplete-and-why)
* [AI-assisted meeting logs](#ai-assisted-meeting-logs)
* [Location for GitHub repository](#location-for-github-repository)

# Introduction

## 1.1 Purpose

You just lost another game of chess, and once again, you’re not sure how. The opening was rehearsed, things felt fine in the middle, and within your next blink, it fell apart. Most players will never find out what went wrong. They just try again and make the same mistakes. Check-Mate is built to change that. Two players can enjoy a game of chess on the computer, and once it is done, the entire game remains at your fingertips. The player can jump back, get shown the moments with the largest impacts, and even change the outcome for further understanding. To become a trusted judge, Check-Mate learns from thousands of positions that a world-class engine has already scored. So the next time you blink into a loss, open your eyes and find the moment. 

## 1.2 Scope

The system covers: building and training a predictor that judges who is winning a board state; a two-player, same-device chess game that enforces standard rules and records every move; and a match-history feature that keeps the classifier’s prediction for every move, flags each move after which the predicted advantage passes from one side to the other, and lets the player replay an alternative from an earlier position. While looking back at a saved game the player can ask for suggested moves, and during a game each player can ask for up to three legal hints.

The system does not include: an AI opponent that plays moves (no search-based engine is built), online/networked multiplayer, or mobile support.

## 1.3 Document overview

Section 2 defines terms used throughout this document. Section 3 lists the user requirements in layperson language, each marked as functional or non-functional with a rationale. Section 4 restates each user requirement as one or more structured system requirements, explicitly mapping functional requirements back to the user requirement that motivated them. The sections after the requirements give the architecture, the structural and interaction models, the programming environment, the data description and the test cases. They are followed by the testing results, the user’s guide, a summary of completed and incomplete work, the AI-assisted meeting logs and the location of the repository.

# Glossary

| FEN (Forsyth–Edwards Notation) | A short text format that fully describes a single chess position: where every piece is, whose turn it is, and a few other game-state details. |
| :---- | :---- |
| **Ply** | One move by one player. A "move" in chess usually means a ply by White followed by a ply by Black. |
| **Centipawn (cp)** | The unit chess engines use to score a position. 100 centipawns is roughly equal to being up one pawn's worth of advantage. Positive values favor White; negative values favor Black.  |
| **Mate score** | A dataset value meaning "forced checkmate in N moves" rather than a centipawn score. It has no natural centipawn number of its own, so it is converted to a large, capped centipawn-equivalent value (e.g., ±10,000) before being used. |
| **Stockfish** | A free, very strong chess engine. It is used in this project only to generate the "ground truth" evaluation scores used to train the classifier — it is not used to play moves in the app itself. |
| **Random Forest** | A machine-learning algorithm that builds many decision trees from a dataset and combines their votes to make a single, more reliable prediction. Used in this project to predict which side is favored in a position. |
| **Classifier** | A trained model that assigns a category (here, an "evaluation bucket") to new, unseen input rather than predicting an exact number. |
| **Features** | What the classifier reads from a position's FEN: the 64 squares as piece letters, the side to move, the four castling rights, the en passant square and the half-move and full-move counters, how many pieces of each kind are on the board, and the material balance, which is White's piece points minus Black's (85 in all). The classifier splits on the squares and the other labels directly and on the counters, piece counts and material balance with a threshold. The material balance is the one place a piece gets a point value (pawn 1, knight 3, bishop 3, rook 5, queen 9, king 0). |
| **Evaluation bucket** | One of a small number of categories ( "White advantage," "Balanced," "Black advantage") that a continuous centipawn score is sorted into so it can be predicted by a classifier. |
| **Swing move** | A move after which the predicted evaluation bucket changes sharply from the bucket before the move — i.e., a move that noticeably shifted who appears to be ahead. |
| **Legal move generation** | The process of determining, for a given position, every move that is allowed under the rules of chess.  |
| **Predicted Advantage**  | The side that the classifier predicts is currently favored in a chess position. |
| **Board Position** | The arrangement of the chess pieces on the board at a specific point in the game. |
| **Alternative Path** | A different sequence of moves explored from a previous position instead of continuing with the original game. It is stored as a separate branch file and never changes the original game. |
| **Prediction Result** | The result produced by the classifier indicating which side is predicted to have the advantage. |
| **Usability** | The degree to which a system is easy to learn, understand, navigate, and use effectively by its intended users. |
| **Game-Changing Move** | A move that causes the predicted advantage to change from one side to the other. |
| **Legal hint** | One of up to three legal moves shown to a player who is stuck. They are picked at random from the legal moves and are not ranked, so a hint does not say that a move is good. |
| **Hint request** | One press of "Get moves." Each side has three requests in a game. |

# Requirement document

## 3\. User Requirements

* **Functional**  
1. Judge chess positions automatically:

   The system shall be able to look at a chess position and estimate which side — White or Black — currently has the advantage, by learning from thousands of positions that a strong chess engine has already evaluated.

   Rationale: Before the system can review a game or point out important moments, it first needs some way to judge how good or bad a position is for each side. This requirement is the foundation the other two functional requirements are built on.

2. Match history and game-changing moves: 

   The system shall record the moves made during a chess game and identify moves that cause a significant change in the predicted advantage between White and Black. The system shall allow the user to select one of these game-changing moves, replay the game from that position, and try a different move to explore an alternative path.

   Rationale**:** This allows players to review important moments in their games and understand how different decisions could have changed the predicted outcome. It also provides a way to experiment with alternative moves instead of only reviewing the original game.

3. While looking back at a finished game in the match history, the system shall be able to suggest a move for the player to consider.

   Rationale: A recommendation allows users to explore paths they have not seen, and prevents them from getting stuck when they cannot determine alternate moves.

4. While playing, the system shall be able to show a player who is stuck a few legal moves to think about, without saying which of them is best. Each player gets three such requests in a game.

   Rationale: New users can get unstuck without the system playing for them. How often hints are used also shows how easy the application is to use (see the usability requirement).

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
| **Inputs and source** | A CSV dataset of (FEN, cp, mate) rows from the Kaggle “Chess Evaluations” dataset (kaggle.com/datasets/ronakbadhe/chess-evaluations); configuration values: the White/Neutral/Black centipawn threshold ( ±100cp), the mate-score cap used to convert forced-mate rows to a centipawn-equivalent value ( ±10,000cp); the number of rows to sample from the file (default 20,000) |
| **Outputs** | A trained Random Forest model file saved to disk; a training report containing accuracy on the held-out rows, what always answering the commonest class would score, a confusion matrix, and a data-cleaning summary (how many rows were kept vs. dropped, and why). |
| **Precondition** | The dataset file exists |
| **Algorithm / Action** | 1\. Load the dataset: the file holds millions of rows and is ordered game by game, so a random sample of rows from the whole file is read (20,000 by default). 2\. Clean the row: if the FEN is not a full, well-formed six-field FEN, drop the row and log it. If the row has a mate score instead of a usable cp value, convert it to the capped cp-equivalent value (a shorter mate scores closer to the ±10,000 cap than a longer one) and use that in place of cp. If the row has neither a usable cp value nor a mate score, drop the row and log it. 3\. Read the cleaned row's FEN as the classifier's features: the 64 squares as piece letters, the side to move, the four castling rights, the en passant square (kept only if the side to move has a pawn that could capture there) and the half-move and full-move counters, plus how many of each of the twelve piece letters (P N B R Q K p n b r q k) are on the board and the material balance (White's piece points minus Black's, with pawn 1, knight 3, bishop 3, rook 5, queen 9 and the kings 0), 85 features in all. The classifier splits on the FEN's own labels, and on the two counters, the twelve piece counts and the material balance, which are numbers. The material balance is the only place a piece is given a point value. 4\. Check which side the sign of the score belongs to: a clear score should agree with the material on the board, which is measured separately for White-to-move and Black-to-move rows. A group that agrees less than half the time is taken to be written from the side to move and is flipped to White's point of view. Then label the row White / Neutral / Black by applying the configured centipawn threshold to its (possibly mate-derived) cp value. 5\. Split the cleaned, labeled rows into training and test sets (80% / 20%), stratified by class so the split doesn't skew class balance. 6\. Train the Random Forest implementation on the training set using the hyperparameters:  100 trees, each grown on a class-balanced bootstrap sample (as many White, Neutral and Black rows as each other, drawn with replacement, so the forest does not just favour the commonest label), sqrt num features split candidates at each node (if none of them can split a node, further features are tried in random order until one can). 7\. Evaluate on the held-out test set; record accuracy, confusion matrix, and feature importances; save the model to disk. |
| **Postcondition** | A trained classifier exists that, given a new FEN, returns a predicted evaluation bucket and a probability for each bucket.  |

### 1.2 Test the classifier:

| Description | Given the model trained  and a single board position, return a predicted class (White / Neutral / Black).  |
| :---- | :---- |
| **Inputs and source** | The trained model file produced by (loaded once and cached in memory); a single FEN string for the position to classify |
| **Outputs** | A predicted class (White / Neutral / Black)  |
| **Precondition** | A trained model file exists and loads successfully; the supplied FEN parses into a valid board position. |
| **Algorithm / Action** | 1\. Load the trained model into memory if it isn't already loaded. 2\. Parse the supplied FEN; if it fails to parse, return an error rather than a classification 3\. Read the position's full FEN: a four-field FEN (no move counters) is first completed with the counters 0 and 1, so the classifier always receives all six fields. 4\. Pass the position to the loaded model. 5\. Return the classification |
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

1. Accuracy: The classifier shall reach at least 80% accuracy on held-out data:

   Train on 80% of the cleaned rows and measure accuracy on the 20% that were held out (the split is stratified by class and uses a fixed seed); pass if accuracy ≥ 80%.

2. Usability: The system shall allow users to independently navigate the application and use the main features, including playing a chess game, viewing prediction results, accessing match history, and replaying game-changing moves.

   Measurement: Conduct a usability test with users who have basic chess knowledge. Ask each user to complete the four specified tasks without assistance. The requirement passes if at least 80% of users successfully complete all four tasks without assistance.

3. Performance: A position evaluation or move recommendation shall be returned within 2 seconds of being requested.

   Time 20 representative evaluation/recommendation requests on the target hardware; pass if the slowest response is under 2 seconds.

# Architectural design

We utilize a **four-layer** architecture: User Interface, Application, Machine Learning,  and Data. User Interface calls Application; Application calls Machine Learning and Data. 

Our system's dependencies run in one direction: the UI calls match review and recommendation, those call the classifier and move-legality code, and those call the data storage. Each layer can be built and tested on its own, allowing for clean test logic and easy distribution amongst developers (team members.) 

This also organizes our non-functional requirements. Accuracy is only a measure of the random forest performance, and is tested within the ML layer. Usability only involves interaction with the UI, and does not expect the user to directly touch the other layers. Lastly, speed in particular benefits as we can test the performance time of Application and Machine Learning elements independently of their corresponding UI, allowing differentiation between the sources of performance bottlenecks. In comparison, most of the other architectures can be utilized in parts of the code (certain layers), but are not a good choice for the whole project.

* **Repository:** It works best when many independent components share one large data store. Our shared data is just a model file and some saved games, and our components call each other directly and intermingle.  
* **Pipe and filter:** Our training will perform like this largely, as it is given a Data CSV and generates a full model. The other operations are less linear.  
* **MVC:** We could use this in our UI layer, however we currently only have one view planned. Nonetheless, this would be restricted to the UI, and functionality is spread in many application classes.

**Client-server** is the weakest option, as our project is offline and local.

![Layered architecture](images/fig_architecture_layers.png)

The shared model package holds the data records and enums (such as Position, MoveRecord, EvaluationResult and Advantage) that every layer uses. The forest reaches the rest of the program only through PredictionService, which loads the one trained forest from its model file, so no other layer depends on how the forest works. A test (2.3.3) checks that only the application package uses the ml package, that ml uses nothing but the shared model package, and that the layers only depend downwards. The forest is not asked about a position with no legal move: PredictionService decides it from the rules (the side that gave checkmate is ahead, a stalemate is NEUTRAL), because the forest does not label such positions reliably.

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

We use PredictionService to evaluate recorded and alternative positions. We use RulesAdapter to validate alternatives and generate legal hints. GameController calls GameService before a legal move is passed to HistoryService. Without an installed forest predict returns UNAVAILABLE. With a forest, a position in which the side to move has no legal move is labelled from the rules and the forest is not asked.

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

### Figure B1 Random Forest Training

![Figure B1 Random Forest Training](images/fig_B1_rf_training_activity.png)

### Figure B2 Board State Classification

![Figure B2 Board State Classification](images/fig_B2_classification_activity.png)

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

### Figure S1 Train Classifier

![Figure S1 Train Classifier](images/fig_S1_train_classifier.png)

The Developer asks Dataset for the training positions (Dataset drops and logs unusable rows, labels the rest and splits them 80/20), then calls RandomForest.fit. For each of the nEstimators trees, RandomForest takes a bootstrap sample from Dataset and grows a DecisionTree by calling splitNode until every node is a leaf. The held-out 20% is then evaluated one position at a time to produce the accuracy report.

### Figure S2 Evaluate a Position

![Figure S2 Evaluate a Position](images/fig_S2_evaluate_position.png)

PredictionService rewrites the FEN in its full six-field form, wraps it in a PositionFen and asks RandomForest to evaluate it. Each DecisionTree sends the position to its root TreeNode, which follows its children until it reaches a leaf. The forest returns the majority label of the leaves, and PredictionService returns it as an EvaluationResult with status OK. If the FEN cannot be read the status is INVALID_POSITION, and if no prediction can be made it is UNAVAILABLE. A position with no legal move never reaches the forest: PredictionService labels it from the rules first.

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
* Kaggle “Chess Evaluations” dataset: the positions and Stockfish scores the forest is trained on. `code/tools/download_dataset.py` downloads it with the kagglehub package (Python 3, `pip install kagglehub`). Python and kagglehub are needed only for that download, not for building or running the program.
* Stockfish: its evaluations are the labels in the dataset. The program itself does not use it.

## The extent of AI-assisted coding

I, Gurkirat Singh, designed and implemented the core features for my portion of CheckMate, including match history, game-changing move review, alternative replay, and legal hints. I designed the test cases and ran the full test suite myself. All 51 tests of the project passed with mvn test.

| **Area** | **How I used AI** |
| :------- | :--------------------------- |
| **Code organization** | I used Claude (Anthropic) to help simplify and organize my code, improve comments, and remove unused code. It also helped me organize the application so my features could run and be tested independently of Jude Grodesky’s classifier. This let me develop and verify my portion on its own. |
| **User interface** | I specified how the screens should work and used Claude to help put together the basic chess layout and improve the interface’s appearance and readability. I checked the changes by running the program. |
| **Tests and final review** | I designed the test cases and verified the results myself. Claude helped revise some of the JUnit test code and link tests to the case IDs in this report. I also used it to review my work against the design, flag anything I might have missed, and suggest improvements. I decided which changes to keep. |
| **Documentation** | I used Claude to help organize and edit the documentation. I reviewed the final wording and checked that it matched the project. |

# Data description

**Dataset: [Chess Evaluations (Kaggle, ronakbadhe)](https://www.kaggle.com/datasets/ronakbadhe/chess-evaluations)**

**Format:** One table with one chess position per row. We use a single file for both training and testing and split it ourselves, 80% train and 20% test, stratified by label. Around 16 million chess positions with a Stockfish evaluation at depth 22\. 

**Raw Features:** FEN: Board position: (string) piece placement, side to move, castling rights, en passant square, move counters

**Features used:** All six FEN fields, read as labels: the 64 squares as piece letters, the side to move, the four castling rights, the en passant square, and the half-move and full-move counters (72 features), plus a count of each kind of piece on the board: White and Black pawns, knights, bishops, rooks, queens and kings (12 more), and the material balance (1 more, 85 in all). The counts are plain counts. The material balance is White's piece points minus Black's (pawn 1, knight 3, bishop 3, rook 5, queen 9, kings 0); it is the only place a piece is given a point value, and it is there because a forest that can only count pieces needs many splits to work out who is ahead. The en passant square counts only if the side to move has a pawn that could capture there. The rows we checked write it that way, while the app writes it after every double pawn push, so reading both the same way keeps training and play in agreement.

**Rows used:** A random sample of the file (20,000 rows by default), not all of it. The shipped model, rf-v1, was trained on 100,000 sampled rows (see code/docs/CLASSIFIER_HANDOFF.md).

**Raw Evaluation:** (string) Signed Stockfish score

**Label :** (integer) White/Neutral/Black: raw score parsed, sign checked based on side to move, thresholded at 100 score for Neutrality (the limit can be changed when training). Checkmates (\#) parsed into correct labels. 

# Test cases (design)

## 2\. Unit+component testing

### 2.1 Random Forest Classes

**How the forest reads a position**

A `PositionFen` stores one full FEN (all six fields) and, for training rows, a label. The forest reads the FEN's own labels and also counts how many pieces of each kind are on the board. It also works out the material balance, which is the one place a piece gets a point value. A position offers 85 features:

| Features | What | Values |
|---|---|---|
| 0 to 63 | The 64 squares, a8 first, then along the rank to h8, then rank 7 and so on to h1 | The piece letter from the FEN (`P N B R Q K p n b r q k`), or `-` for an empty square |
| 64 | Side to move | `w` or `b` |
| 65 to 68 | Castling rights: White king side, White queen side, Black king side, Black queen side | The letter (`K Q k q`) if the right is there, otherwise `-` |
| 69 | En passant square | A square such as `e3`, or `-`. A square counts only if the side to move has a pawn that could capture there. |
| 70 | Half-move clock | A whole number, as written in the FEN |
| 71 | Full-move number | A whole number, as written in the FEN |
| 72 to 83 | Piece counts: how many White pawns, knights, bishops, rooks, queens and kings are on the board, then how many Black ones (order `P N B R Q K p n b r q k`) | A whole number, counted from the piece placement of the FEN. The starting position gives 8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1. |
| 84 | Material balance: White's piece points minus Black's, with pawn 1, knight 3, bishop 3, rook 5, queen 9 and the kings 0 | A whole number, positive when White has more material, negative when Black has. The starting position gives 0, and a position in which White has an extra rook gives 5. |

A split on a label feature (0 to 69) asks whether the value equals one label, for example "is there a White pawn on e4?". Each label found in the node is tried, in alphabetical order, and rows that match go left. A split on a number (70 to 84: the two move counters, the twelve piece counts and the material balance) uses a threshold halfway between two neighbouring values, and values `<=` the threshold go left, for example "are there no White queens?" is a split on feature 76 at 0.5. In every case the first strictly lowest weighted Gini wins. A node looks at 9 randomly chosen features (the whole number part of the square root of 85); if none of the 9 can split its rows, more features are tried, in random order, until one can. A node becomes a leaf only if it is pure or no feature at all can split it.

Why count the pieces: a split on one square can only say "there is a queen on d1", so a forest that sees nothing else needs one split for every square a queen could stand on. A piece count says "White has no queen" in one split, wherever the queen was, and that is the kind of fact that decides most positions. The counts come straight from the FEN.

Why add the material balance: a count says how many queens there are, but not who is ahead. Telling that from the counts alone takes several splits (one per kind of piece) and the forest often stops before it gets there. The balance, White's piece points minus Black's, gives the answer in one split. It does give pieces a point value, which the earlier version of this design avoided. We added it because a Random Forest trained on the counts alone called most positions with a clear material lead NEUTRAL; with the balance, and with each tree grown on a sample that has as many White, Neutral and Black rows as each other, it named the side that was ahead in about three of every four such positions in held-out rows, instead of two of every five.

**Toy dataset (used by the Random Forest tests below)**

Every toy position is a full FEN on an almost empty board: `k7/8/8/8/E/8/8/K7 w - - H N`. E is the fourth rank (`8` when e4 is empty, `4P3` for a White pawn on e4, `4p3` for a Black pawn on e4), H is the half-move clock and N is the full-move number. Only three things change from row to row: the e4 square (feature 36), the half-move clock (feature 70) and the full-move number (feature 71). The piece counts follow from the e4 square: a White pawn on e4 makes the White pawn count (feature 72) 1, a Black pawn on e4 makes the Black pawn count (feature 78) 1, and every other count is the same in every row. The other squares, the side to move (`w`), castling (`-`) and en passant (`-`) are also the same in every row, so no other feature can split a node. The material balance follows the e4 square too: a White pawn on e4 gives +1 and a Black pawn on e4 gives -1. A split on feature 72, 78 or 84 gives the same two groups as a split on feature 36 and the same Gini, and the lowest feature number wins a tie, so the tests below always expect feature 36. For example, R0 is `k7/8/8/8/8/8/8/K7 w - - 70 66`. The target is the class index (0 = WHITE, 1 = NEUTRAL, 2 = BLACK), and the toy set only uses 0 and 1.

| Row | e4 | Half-move | Full-move | Target |
|---|---|---|---|---|
| R0 | `-` | 70 | 66 | 0 |
| R1 | `P` | 110 | 73 | 0 |
| R2 | `p` | 65 | 72 | 0 |
| R3 | `-` | 80 | 70 | 0 |
| R4 | `P` | 85 | 74 | 0 |
| R5 | `p` | 55 | 68 | 0 |
| R6 | `-` | 50 | 65 | 1 |
| R7 | `P` | 20 | 64 | 1 |
| R8 | `p` | 25 | 63 | 1 |
| R9 | `-` | 40 | 67 | 1 |
| R10 | `P` | 65 | 68 | 1 |
| R11 | `p` | 30 | 66 | 1 |

#### 2.1.1 `Dataset::bootstrap`

Dataset is static, so each test starts by calling `Dataset.init(rows, seed)`.

**Test 2.1.1.1**  
 a. **Class::function for testing:** `Dataset::bootstrap`  
 b. **Input:** `Dataset.init` with R0–R11, then one `bootstrap()` call  
 c. **Scenario:** A normal call  
 d. **Expected outcome:** The sample has exactly 12 rows, and every row equals one of R0–R11, including its target. No row is invented or altered.  
 e. **Assertion method:** `assertEquals(12, sample.size())`, `assertTrue(originalRows.containsAll(sample))`

**Test 2.1.1.2**  
 a. **Class::function for testing:** `Dataset::bootstrap`  
 b. **Input:** `Dataset.init` with R0–R11, then 1,000 `bootstrap()` calls  
 c. **Scenario:** Sampling is with replacement, not a shuffle  
 d. **Expected outcome:** Some samples repeat a row and some leave rows out. The mean number of distinct rows per sample is about 7.78, which is 12 × (1 − (11/12)^12), within ±0.25.  
 e. **Assertion method:** `assertTrue(anySampleHasDuplicate)`, `assertTrue(anySampleOmitsARow)`, `assertEquals(7.78, meanDistinctRows, 0.25)`

**Test 2.1.1.3**  
 a. **Class::function for testing:** `Dataset::bootstrap`  
 b. **Input:** `Dataset.init` with R0–R11 and seed 5, then `bootstrap()` twice (sampleA, then sampleB). Then `Dataset.init` again with seed 5 and one `bootstrap()` call (sampleC), and with seed 6 and one call (sampleD).  
 c. **Scenario:** Reproducibility. Re-initialising with the same seed restarts the same sequence. Also, consecutive calls after one `init` must differ, so each tree sees different data.  
 d. **Expected outcome:** sampleC is identical to sampleA, in the same order. sampleD differs from sampleA, and sampleB differs from sampleA.  
 e. **Assertion method:** `assertEquals(sampleA, sampleC)`, `assertNotEquals(sampleA, sampleD)`, `assertNotEquals(sampleA, sampleB)`

**Test 2.1.1.4**  
 a. **Class::function for testing:** `Dataset::bootstrap`  
 b. **Input:** `Dataset.init` with an empty list, then `Dataset.init` with only R7  
 c. **Scenario:** Edge cases: no rows, and a single row  
 d. **Expected outcome:** With the empty list `bootstrap()` raises an error. With only R7 it returns a sample of exactly \[R7\].  
 e. **Assertion method:** `assertThrows(IllegalArgumentException)`, `assertEquals(List.of(R7), sample)`

**Test 2.1.1.5**  
 a. **Class::function for testing:** `Dataset::balancedBootstrap`  
 b. **Input:** `Dataset.init` with 100 rows (10 with class 0, 80 with class 1, 10 with class 2) and one `balancedBootstrap()` call. Then `Dataset.init` with 60 rows of class 1 and 40 of class 2, and one call. Then `Dataset.init` with an empty list.  
 c. **Scenario:** Every tree is grown on a sample with as many rows of each class as of the others, so a rare class is not drowned out. Sampling is with replacement.  
 d. **Expected outcome:** The first sample has 99 rows (100 divided by 3 classes, 33 of each), and every row equals one of the 100 original rows. The ten class-0 rows are drawn more than once, so the sample has duplicates. With two classes present, the second sample has 50 rows of class 1 and 50 of class 2 and none of class 0. The empty list raises an error.  
 e. **Assertion method:** `assertEquals(99, sample.size())`, `assertEquals(33, count(sample, 0))` and the same for classes 1 and 2, `assertTrue(originalRows.containsAll(sample))`, `assertTrue(new HashSet<>(sample).size() < sample.size())`, `assertEquals(50, two[1])`, `assertEquals(50, two[2])`, `assertThrows(IllegalArgumentException)`

#### 2.1.2 `RandomForest::growTree`

**Test 2.1.2.1**  
 a. **Class::function for testing:** `RandomForest::growTree`  
 b. **Input:** A 100-row dataset where only the side to move differs: 50 rows with White to move (class 0) and 50 with Black to move (class 2)  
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

#### 2.1.3 `DecisionTree::splitNode`

In these tests the tree is grown with all 85 features offered at every node, unless a test says otherwise.

**Test 2.1.3.1**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A root node holding 10 rows that differ only in the side to move: 5 with White to move (class 0) and 5 with Black to move (class 2)  
 c. **Scenario:** A perfectly separable node  
 d. **Expected outcome:** The node splits on feature 64 (side to move) with the label `b`. Both labels separate the classes perfectly (Gini 0), and labels are tried in alphabetical order, so `b` is used. The left child holds the 5 Black-to-move rows (class 2) and the right child holds the 5 White-to-move rows (class 0). Both are leaves.  
 e. **Assertion method:** `assertEquals(64, node.getFeatureIndex())`, `assertEquals("b", node.getCategory())`, `assertTrue(left.isLeaf() && right.isLeaf())`, `assertEquals(5, left.getSampleCount())`, `assertArrayEquals(new double[]{0,0,1}, left.getDistribution(), 1e-9)`, `assertArrayEquals(new double[]{1,0,0}, right.getDistribution(), 1e-9)`

**Test 2.1.3.2**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A node holding 20 rows that all have label 1 (Neutral)  
 c. **Scenario:** The node is already pure  
 d. **Expected outcome:** No split occurs, and the node becomes a leaf with distribution \[0, 1, 0\]  
 e. **Assertion method:** `assertTrue(node.isLeaf())`, `assertArrayEquals(new double[]{0,1,0}, node.getDistribution(), 1e-9)`

**Test 2.1.3.3**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A node holding 8 rows that are all the same position (the starting position's full FEN), 4 with label 0 and 4 with label 1  
 c. **Scenario:** No feature has two different values, so no split is possible  
 d. **Expected outcome:** The node stays a leaf holding all 8 rows, with distribution \[0.5, 0.5, 0\]  
 e. **Assertion method:** `assertTrue(node.isLeaf())`, `assertEquals(8, node.getSampleCount())`, `assertArrayEquals(new double[]{0.5,0.5,0}, node.getDistribution(), 1e-9)`

**Test 2.1.3.4**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A node holding 12 rows that differ only in the full-move number, which runs 1 to 12. Rows 1–3 are class 0 and rows 4–12 are class 1.  
 c. **Scenario:** A counter split, where the best split puts only 3 rows on one side  
 d. **Expected outcome:** The node splits on feature 71 (full-move number) at a threshold between 3 and 4. The left child is a leaf with 3 class-0 rows and the right child is a leaf with 9 class-1 rows.  
 e. **Assertion method:** `assertEquals(71, node.getFeatureIndex())`, `assertTrue(node.getThreshold() > 3 && node.getThreshold() < 4)`, `assertTrue(left.isLeaf() && right.isLeaf())`, `assertEquals(3, left.getSampleCount())`, `assertEquals(9, right.getSampleCount())`

**Test 2.1.3.5**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A root node holding R0–R11, all features offered  
 c. **Scenario:** Normal growth, where the half-move clock is the best split (weighted Gini 0.143, against 0.250 for the next best, a full-move split) and the 7-row right side must keep splitting, this time on a label  
 d. **Expected outcome:** The root splits on feature 70 (half-move clock) at a threshold between 50 and 55. The left child is a leaf holding R6, R7, R8, R9 and R11, with distribution \[0, 1, 0\]. The right child holds R0–R5 and R10 (7 rows, distribution \[6/7, 1/7, 0\]) and is not a leaf. It splits on feature 36 (the e4 square) with the label `P`. The rows with a White pawn on e4 (R1, R4 and R10) go left and are split once more by half-move clock, which separates R10 from R1 and R4. R0, R2, R3 and R5 go right as a pure leaf. Every leaf is pure, and the leaf row counts add up to 12.  
 e. **Assertion method:** `assertEquals(70, root.getFeatureIndex())`, `assertTrue(root.getThreshold() > 50 && root.getThreshold() < 55)`, `assertTrue(left.isLeaf())`, `assertEquals(Set.of(R6,R7,R8,R9,R11), Set.copyOf(left.getRows()))`, `assertArrayEquals(new double[]{0,1,0}, left.getDistribution(), 1e-9)`, `assertFalse(right.isLeaf())`, `assertEquals(7, right.getSampleCount())`, `assertArrayEquals(new double[]{6.0/7, 1.0/7, 0}, right.getDistribution(), 1e-9)`, `assertEquals(36, right.getFeatureIndex())`, `assertEquals("P", right.getCategory())`, `assertEquals(Set.of(R0,R2,R3,R5), Set.copyOf(right.getRight().getRows()))`, `assertTrue(allLeavesPure(tree))`, `assertEquals(12, sumOfLeafSampleCounts(tree))`

**Test 2.1.3.6**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A root node holding R0–R11, with the e4 square and the half-move clock made the same in every row so that only the full-move number differs  
 c. **Scenario:** Several thresholds exist, and the best must win. Splitting at ≤ 69 (8 and 4 rows, Gini 0.250) beats ≤ 67.5 (6 and 6 rows, Gini 0.278). Rows with the same full-move number but different targets (R0 and R11 at 66, R5 and R10 at 68) cannot be told apart.  
 d. **Expected outcome:** The root splits at a threshold between 68 and 70. The right child is a leaf holding R1–R4, with distribution \[1, 0, 0\]. The left child holds the other 8 rows, with distribution \[0.25, 0.75, 0\]. Growth continues until only two impure leaves remain, one holding R0 and R11 and one holding R5 and R10, each with distribution \[0.5, 0.5, 0\]. Every other leaf is pure.  
 e. **Assertion method:** `assertTrue(root.getThreshold() > 68 && root.getThreshold() < 70)`, `assertTrue(right.isLeaf())`, `assertEquals(Set.of(R1,R2,R3,R4), Set.copyOf(right.getRows()))`, `assertEquals(8, left.getSampleCount())`, `assertArrayEquals(new double[]{0.25, 0.75, 0}, left.getDistribution(), 1e-9)`, `assertEquals(Set.of(Set.of(R0,R11), Set.of(R5,R10)), impureLeafRowSets(tree))`

**Test 2.1.3.7**  
 a. **Class::function for testing:** `DecisionTree::evaluate` (on the tree grown in Test 2.1.3.5)  
 b. **Input:** Each of R0–R11 passed in as a sample  
 c. **Scenario:** End-to-end check that the grown tree classifies its own training rows  
 d. **Expected outcome:** All 12 rows are correct, including R10 (White pawn on e4, half-move 65, full-move 68, target 1), because the tree keeps splitting until every leaf is pure  
 e. **Assertion method:** `assertEquals(12, correctCount)`, `assertTrue(misclassifiedRowIndices.isEmpty())`

**Test 2.1.3.8**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** (1) A root node holding 10 rows that differ only in the side to move: 5 with White to move (class 0) and 5 with Black to move (class 2). The tree looks at 1 feature per node, and the test is repeated with 50 different random seeds. (2) A root node holding 8 rows that are all the same position, 4 with label 0 and 4 with label 1, with 1 feature per node.  
 c. **Scenario:** The features drawn at random cannot split the node. In (1), 84 of the 85 possible draws are a feature with the same value in every row, and only feature 64 (side to move) can split the rows. In (2) no feature can split them.  
 d. **Expected outcome:** (1) For every seed, the root splits on feature 64 and both children are pure leaves, so the tree has 3 nodes. More features were tried because the one drawn could not split the rows. (2) The node stays a leaf holding all 8 rows, with distribution \[0.5, 0.5, 0\].  
 e. **Assertion method:** (1) `assertFalse(root.isLeaf())`, `assertEquals(64, root.getFeatureIndex())`, `assertTrue(left.isLeaf() && right.isLeaf())`, `assertEquals(3, tree.nodeCount())` for each seed. (2) `assertTrue(root.isLeaf())`, `assertEquals(8, root.getSampleCount())`, `assertArrayEquals(new double[]{0.5,0.5,0}, root.getDistribution(), 1e-9)`

**Test 2.1.3.9**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A root node holding 12 rows: 6 with a White queen on six different squares (class 0) and 6 identical rows with only the two kings (class 1). Feature 76 (the number of White queens) is offered with all the others.  
 c. **Scenario:** The classes differ only in a piece count. The queen is never on the same square twice, so no single square separates them, but the count does.  
 d. **Expected outcome:** The root splits on feature 76 at a threshold between 0 and 1. Both children are pure leaves, so the tree has 3 nodes. A position with a White queen on a square that was not in the rows is evaluated as class 0 (WHITE), and the kings-only position as class 1 (NEUTRAL).  
 e. **Assertion method:** `assertEquals(76, root.getFeatureIndex())`, `assertTrue(root.isNumeric())`, `assertTrue(root.getThreshold() > 0 && root.getThreshold() < 1)`, `assertTrue(left.isLeaf() && right.isLeaf())`, `assertEquals(3, tree.nodeCount())`, `assertEquals(Advantage.WHITE, tree.evaluate(queenOnD4))`, `assertEquals(Advantage.NEUTRAL, tree.evaluate(kingsOnly))`

**Test 2.1.3.10**  
 a. **Class::function for testing:** `DecisionTree::splitNode`  
 b. **Input:** A root node holding 24 rows on an almost empty board. 8 rows (class 0) have one extra White knight, bishop, rook or queen, each on two squares. 8 rows (class 2) have the same extra piece for Black. 8 identical rows (class 1) have only the two kings. All 85 features are offered.  
 c. **Scenario:** No single piece count or square separates the classes, because the extra piece is of four different kinds, but the material balance is +3 or more in every class-0 row and -3 or less in every class-2 row.  
 d. **Expected outcome:** The root splits on feature 84 (the material balance), and one child splits on the same feature again, so the tree has 5 nodes: 2 splits and 3 pure leaves. A White rook on d2 (a square and a piece not in the rows) is evaluated as class 0 (WHITE), a Black queen on d2 as class 2 (BLACK), and a White rook against a Black rook as class 1 (NEUTRAL).  
 e. **Assertion method:** `assertEquals(84, root.getFeatureIndex())`, `assertTrue(root.isNumeric())`, `assertEquals(5, tree.nodeCount())`, `assertEquals(Advantage.WHITE, tree.evaluate(whiteRook))`, `assertEquals(Advantage.BLACK, tree.evaluate(blackQueen))`, `assertEquals(Advantage.NEUTRAL, tree.evaluate(rookEach))`

#### 2.1.4 `TreeNode::traverse`

All of these use a hand-built tree, so they don’t depend on training. The root splits on feature 64 (side to move): a position with Black to move (`b`) goes left to leaf A. Any other position goes right, to a split on feature 71 (full-move number) at threshold 10, with left leaf B and right leaf C.

**Test 2.1.4.1**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** A single leaf node, and the position `k7/8/8/8/8/8/8/K7 w - - 0 1`  
 c. **Scenario:** Traversal starts at a leaf  
 d. **Expected outcome:** The leaf returns itself  
 e. **Assertion method:** `assertSame(leaf, leaf.traverse(position))`

**Test 2.1.4.2**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** The position `k7/8/8/8/8/8/8/K7 b - - 0 50`, called on the root  
 c. **Scenario:** Black is to move, so the label matches and the position goes left whatever the full-move number is  
 d. **Expected outcome:** Returns leaf A  
 e. **Assertion method:** `assertSame(leafA, root.traverse(position))`

**Test 2.1.4.3**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** The position `k7/8/8/8/8/8/8/K7 w - - 0 10`, called on the root  
 c. **Scenario:** White is to move, so it goes right at the root, and the full-move number equals the threshold exactly  
 d. **Expected outcome:** Goes left under `<=` and returns leaf B  
 e. **Assertion method:** `assertSame(leafB, root.traverse(position))`

**Test 2.1.4.4**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** The position `k7/8/8/8/8/8/8/K7 w - - 0 11`, called on the root  
 c. **Scenario:** Goes right at the root, then right at the second split  
 d. **Expected outcome:** Returns leaf C  
 e. **Assertion method:** `assertSame(leafC, root.traverse(position))`

**Test 2.1.4.5**  
 a. **Class::function for testing:** `TreeNode::traverse`  
 b. **Input:** A null position, then an attempt to build a split on feature 85  
 c. **Scenario:** Invalid input: no position, or a split on a feature that does not exist (a position has features 0 to 84)  
 d. **Expected outcome:** An error is raised in both cases  
 e. **Assertion method:** `assertThrows(IllegalArgumentException)`

#### 2.1.5 `RandomForest::evaluate` (voting)

These tests use hand-built trees, so they do not depend on training.

- **T1:** half-move clock ≤ 52 gives class 1, otherwise class 0
- **T2:** full-move number ≤ 67 gives class 1, otherwise class 0
- **T3:** full-move number ≤ 66 gives class 1, otherwise class 0
- **F3:** the forest \[T1, T2, T3\]

**Test 2.1.5.1**  
 a. **Class::function for testing:** `RandomForest::evaluate`  
 b. **Input:** F3 and the sample R7 (half-move 20, full-move 64)  
 c. **Scenario:** All trees agree  
 d. **Expected outcome:** Votes are 1, 1, 1, so the result is NEUTRAL  
 e. **Assertion method:** `assertEquals(Advantage.NEUTRAL, f3.evaluate(r7))`

**Test 2.1.5.2**  
 a. **Class::function for testing:** `RandomForest::evaluate`  
 b. **Input:** F3 and the sample R0 (half-move 70, full-move 66), whose target is 0  
 c. **Scenario:** A 2–1 split where the majority outvotes the one tree that is correct  
 d. **Expected outcome:** T1 votes 0 and T2 and T3 vote 1, so the forest returns NEUTRAL. It follows the vote, not any single tree and not the target.  
 e. **Assertion method:** `assertEquals(Advantage.WHITE, t1.evaluate(r0))`, `assertEquals(Advantage.NEUTRAL, f3.evaluate(r0))`

**Test 2.1.5.3**  
 a. **Class::function for testing:** `RandomForest::evaluate`  
 b. **Input:** A two-tree forest \[T1, T2\] and the sample R0, evaluated 100 times  
 c. **Scenario:** An even number of trees gives a 1–1 tie (T1 votes 0, T2 votes 1)  
 d. **Expected outcome:** The tie goes to the lowest class index, so the result is WHITE every time, with no random tie-break  
 e. **Assertion method:** `assertEquals(Advantage.WHITE, forest.evaluate(r0))` repeated 100 times

**Test 2.1.5.4**  
 a. **Class::function for testing:** `RandomForest::evaluate`  
 b. **Input:** Seven fixed single-leaf trees that return WHITE, WHITE, NEUTRAL, NEUTRAL, BLACK, BLACK, BLACK, and any sample  
 c. **Scenario:** Three classes, where the winner has a plurality but not a majority. The toy data has no third class, so stub trees are used.  
 d. **Expected outcome:** BLACK wins with 3 of 7 votes  
 e. **Assertion method:** `assertEquals(Advantage.BLACK, forest.evaluate(anySample))`

**Test 2.1.5.5**  
 a. **Class::function for testing:** `RandomForest::votes` (and `RandomForest::evaluate`)  
 b. **Input:** A forest of 20 trees with every feature offered at every node, trained on 12 rows with a White queen on four different squares (class 0, WHITE) and 12 identical rows with only the two kings (class 1, NEUTRAL). Then the position with a White queen on d4 (a square not in the rows), the kings-only position, a null position, and a forest that has not been trained.  
 c. **Scenario:** The three vote counts that the forest's answer is taken from  
 d. **Expected outcome:** The votes for each position are three numbers that add up to 20. Every tree splits on the White queen count, so the queen-on-d4 position gets (20, 0, 0) and `evaluate` answers WHITE, and the kings-only position gets (0, 20, 0) and `evaluate` answers NEUTRAL. A null position throws `IllegalArgumentException`, and an untrained forest throws `IllegalStateException`.  
 e. **Assertion method:** `assertEquals(20, v[0] + v[1] + v[2])`, `assertEquals(20, queenVotes[0])`, `assertEquals(20, kingVotes[1])`, `assertEquals(Advantage.WHITE, forest.evaluate(queen))`, `assertEquals(Advantage.NEUTRAL, forest.evaluate(kings))`, `assertThrows(IllegalArgumentException.class, ...)`, `assertThrows(IllegalStateException.class, ...)`

#### 2.1.6 `DecisionTree::evaluate`

These tests use a hand-built tree, so they do not depend on training. Tree P is hand-built: the root splits on the half-move clock at 52, the left leaf has distribution \[0, 1, 0\] and the right leaf has distribution \[6/7, 1/7, 0\]. The right leaf is mixed, which happens in a grown tree when rows with identical features have different targets.

**Test 2.1.6.1**  
 a. **Class::function for testing:** `DecisionTree::evaluate`  
 b. **Input:** Tree P and the sample R7 (half-move 20)  
 c. **Scenario:** The sample's half-move clock is below the threshold, so it goes to the left leaf  
 d. **Expected outcome:** Returns NEUTRAL, the left leaf's only class  
 e. **Assertion method:** `assertEquals(Advantage.NEUTRAL, treeP.evaluate(r7))`

**Test 2.1.6.2**  
 a. **Class::function for testing:** `DecisionTree::evaluate`  
 b. **Input:** Tree P and the samples R1 (half-move 110) and R10 (half-move 65), whose target is 1  
 c. **Scenario:** The sample reaches the mixed right leaf, which holds six class-0 rows and one class-1 row  
 d. **Expected outcome:** Both return WHITE, the leaf's majority class. R10 is wrong against its own target, which is expected, because the tree uses the leaf's majority and not the sample's target.  
 e. **Assertion method:** `assertEquals(Advantage.WHITE, treeP.evaluate(r1))`, `assertEquals(Advantage.WHITE, treeP.evaluate(r10))`

**Test 2.1.6.3**  
 a. **Class::function for testing:** `DecisionTree::evaluate`  
 b. **Input:** Tree P and two positions that differ only in the half-move clock: 52, then 53  
 c. **Scenario:** The half-move clock equals the threshold exactly, then sits just above it  
 d. **Expected outcome:** 52 goes left under `<=` and returns NEUTRAL. 53 goes right and returns WHITE.  
 e. **Assertion method:** `assertEquals(Advantage.NEUTRAL, treeP.evaluate(onThreshold))`, `assertEquals(Advantage.WHITE, treeP.evaluate(aboveThreshold))`

**Test 2.1.6.4**  
 a. **Class::function for testing:** `DecisionTree::evaluate`  
 b. **Input:** A tree that has not been grown (no root) with any sample, then Tree P with a null sample  
 c. **Scenario:** Invalid use: an untrained tree, or a missing sample  
 d. **Expected outcome:** An error is raised in both cases  
 e. **Assertion method:** `assertThrows(IllegalStateException)`, `assertThrows(IllegalArgumentException)`

#### 2.1.7 `PositionFen::fromFen`

**Test 2.1.7.1**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** The starting position `rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1` with label 1  
 c. **Scenario:** A normal full FEN, read field by field  
 d. **Expected outcome:** The FEN is kept exactly as given and the label is 1. The squares are piece letters: feature 0 (a8) is `r`, feature 4 (e8) is `k`, feature 36 (e4) is `-`, feature 56 (a1) is `R` and feature 60 (e1) is `K`. The side to move (64) is `w`, the four castling features (65 to 68) are `K`, `Q`, `k`, `q`, and the en passant feature (69) is `-`. The half-move clock (70) is 0 and the full-move number (71) is 1.  
 e. **Assertion method:** `assertEquals(fen, position.getFen())`, `assertEquals(1, position.getLabel())`, `assertEquals("r", position.category(0))`, `assertEquals("k", position.category(4))`, `assertEquals("-", position.category(36))`, `assertEquals("R", position.category(56))`, `assertEquals("K", position.category(60))`, `assertEquals("w", position.category(64))`, `assertEquals("K", position.category(65))`, `assertEquals("Q", position.category(66))`, `assertEquals("k", position.category(67))`, `assertEquals("q", position.category(68))`, `assertEquals("-", position.category(69))`, `assertEquals(0, position.number(70))`, `assertEquals(1, position.number(71))`

**Test 2.1.7.2**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** The starting position with only 4 fields (`... w KQkq -`), with 5 fields (`... w KQkq - 0`), with 7 fields (`... w KQkq - 0 1 x`), and a null FEN  
 c. **Scenario:** The FEN is not a full six-field FEN. The app completes a four-field FEN before it reaches the forest, so the forest never has to guess missing fields.  
 d. **Expected outcome:** An error is raised in all four cases  
 e. **Assertion method:** `assertThrows(IllegalArgumentException)` for each

**Test 2.1.7.3**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** The starting position with one field broken at a time: side to move `x`; castling `KX`; en passant `e4`; only 7 ranks; a rank of 9 squares (`9`); half-move clock `-1`; full-move number `x`  
 c. **Scenario:** Six fields are present, but one is malformed  
 d. **Expected outcome:** An error is raised in all seven cases  
 e. **Assertion method:** `assertThrows(IllegalArgumentException)` for each

**Test 2.1.7.4**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** (a) `rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1`; (b) `rnbqkbnr/ppp1pppp/8/8/3pP3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 3` (a Black pawn on d4); (c) `rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3` (a White pawn on e5); (d) the position in (b) with `-` as the en passant field  
 c. **Scenario:** The en passant square counts only when the side to move has a pawn that could capture there. The app writes the square after every double pawn push, as in (a), where no capture is possible.  
 d. **Expected outcome:** The en passant feature (69) is `-` for (a), `e3` for (b), `d6` for (c) and `-` for (d). In (a) the stored FEN still contains `e3`, unchanged.  
 e. **Assertion method:** `assertEquals("-", a.category(69))`, `assertEquals("e3", b.category(69))`, `assertEquals("d6", c.category(69))`, `assertEquals("-", d.category(69))`, `assertEquals(fenA, a.getFen())`

**Test 2.1.7.5**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** The starting position `rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1`  
 c. **Scenario:** The piece counts of a normal position, and which features are numbers  
 d. **Expected outcome:** A position has 85 features. The twelve piece counts (features 72 to 83, in the order P N B R Q K p n b r q k) are 8, 2, 2, 2, 1, 1, 8, 2, 2, 2, 1, 1. The material balance (84) is 0. The half-move clock (70) is 0 and the full-move number (71) is 1. Features 0 to 69 are labels, and features 70 to 84 are numbers.  
 e. **Assertion method:** `assertEquals(85, PositionFen.FEATURES)`, `assertEquals(84, PositionFen.MATERIAL)`, `assertArrayEquals(new int[]{8,2,2,2,1,1,8,2,2,2,1,1}, counts)`, `assertEquals(0, position.number(84))`, `assertEquals(0, position.number(70))`, `assertEquals(1, position.number(71))`, `assertFalse(PositionFen.isNumeric(f))` for f from 0 to 69 and `assertTrue(PositionFen.isNumeric(f))` for f from 70 to 84

**Test 2.1.7.6**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** (a) the starting position without the White queen (`... PPPPPPPP/RNB1KBNR w KQkq - 0 1`); (b) `7k/P7/8/8/3q4/8/8/7K w - - 0 1`; (c) `k7/8/8/4q3/8/8/6P1/K7 b - - 12 40`; (d) `k7/8/8/8/8/8/8/K7 w - - 0 1`. The letters `P`, `K`, `p`, `k` and `x`, and `-`, are also looked up.  
 c. **Scenario:** The counts follow the pieces that are on the board, wherever they stand, and nothing else  
 d. **Expected outcome:** (a) counts 8, 2, 2, 2, 0, 1, 8, 2, 2, 2, 1, 1: only the White queen count changed. (b) and (c) are the same pieces on other squares and with another side to move and clocks, and both give 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 1. (d) has one king each and every other count is 0. The letters `P`, `K`, `p` and `k` map to features 72, 77, 78 and 83; `x` and `-` map to -1.  
 e. **Assertion method:** `assertArrayEquals(expectedCounts, counts)` for each position, `assertEquals(72, PositionFen.countFeature('P'))`, `assertEquals(77, PositionFen.countFeature('K'))`, `assertEquals(78, PositionFen.countFeature('p'))`, `assertEquals(83, PositionFen.countFeature('k'))`, `assertEquals(-1, PositionFen.countFeature('x'))`, `assertEquals(-1, PositionFen.countFeature('-'))`

**Test 2.1.7.7**  
 a. **Class::function for testing:** `PositionFen::fromFen`  
 b. **Input:** (a) the starting position; (b) the starting position without the White queen; (c) `k7/8/8/8/8/8/8/K7 w - - 0 1`; (d) `k7/8/8/8/8/2R5/8/K7 w - - 0 1`; (e) `kbn5/p7/8/8/8/2R5/P7/K7 b - - 3 20`; (f) the same pieces with White to move and other clocks, and (g) the same material on other squares with Black to move  
 c. **Scenario:** The material balance is White's piece points minus Black's, with pawn 1, knight 3, bishop 3, rook 5, queen 9 and the kings 0, wherever the pieces stand and whoever is to move  
 d. **Expected outcome:** The balance (feature 84) is 0 for (a), -9 for (b), 0 for (c), 5 for (d) and -1 for (e), (f) and (g): a White rook and pawn (6) against a Black knight, bishop and pawn (7).  
 e. **Assertion method:** `assertEquals(0, a.number(PositionFen.MATERIAL))`, `assertEquals(-9, b.number(PositionFen.MATERIAL))`, `assertEquals(0, c.number(PositionFen.MATERIAL))`, `assertEquals(5, d.number(PositionFen.MATERIAL))`, `assertEquals(-1, e.number(PositionFen.MATERIAL))` and the same for (f) and (g)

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

**Test 2.2.1.2**

 a. **Class::function for testing:** `Advantage::aheadText`

 b. **Input:** Each of WHITE, BLACK and NEUTRAL.

 c. **Scenario:** Unit test of the sentence the move list, the review panel, the timeline legend and the suggestion list show for a prediction. NEUTRAL is not a side, so it must not read "Neutral is ahead".

 d. **Expected outcome:** WHITE gives "White is ahead", BLACK gives "Black is ahead" and NEUTRAL gives "Neither side is ahead". None of the three contains the word "Neutral". The short names ("White", "Neutral", "Black") that the game-changing note uses are unchanged.

 e. **Assertion method:** `assertEquals` on each sentence and each short name; `assertFalse(text.contains("Neutral"))` for every label.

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

The trained forest is a model file made by the Trainer. These tests show that PredictionService works without it, picks it up when it is there, and that no layer except the application depends on the ml package.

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

 b. **Input:** Real PredictionService, with the model file set to (1) a file saved from a small forest trained on P0 (class WHITE) and H (class BLACK), (2) a file that does not exist, (3) a text file that is not a forest, (4) the file from (1) cut off at half its length, (5) a file saved from a forest trained on 18 rows with a White queen on six different squares (class WHITE) and 18 rows with only the two kings (class NEUTRAL).

 c. **Scenario:** Component test of how the one trained forest is picked up.

 d. **Expected outcome:** (1) installs the forest: version rf-v1, and P0 is predicted WHITE and H is predicted BLACK, both with that version. (2), (3) and (4) leave the service without a model: the version is no-model and predictions are UNAVAILABLE. (5) installs the forest, and a White queen on a square that was never in the training rows (`k7/8/8/8/3Q4/8/8/K7 w - - 0 1`) is predicted WHITE while the kings-only position is predicted NEUTRAL: the trees split on the queen count, and that survives saving and loading.

 e. **Assertion method:** `assertTrue`/`assertFalse` on `hasTrainedModel`; `assertEquals` on versions, labels and statuses.

#### 2.3.3 Package dependencies

**Test 2.3.3**

 a. **Class::function for testing:** Imports in all packages (`LayeringTest`)

 b. **Input:** The project’s source files.

 c. **Scenario:** Architecture test. Look for imports of the ml package in data, model, ui and the main class; for imports that point up the layers (model to application, data or ui; data to application or ui; application to ui); and for imports from ml to anything except model.

 d. **Expected outcome:** Only the application package imports ml, ml imports only model, and no import points upward, so the forest can change without a change in the other layers.

 e. **Assertion method:** `assertTrue` that both lists of offending files are empty.

## 3\. System-wise testing

### 3.1 Training

**Start state:** The Chess Evaluations CSV is on the computer and no model has been trained yet (or an older model file exists). **Goal:** A saved model and a training report.

#### Step 1\. Access the dataset

* CSV is present → system confirms the file and shows its row count.

* Wrong path or a path that is not a file → system prints “Not a file: <path>” and writes nothing.

#### Step 2\. Start the run and clean the data

* System cleans every row and outputs a cleaning summary: rows kept, rows dropped for a bad FEN (not a full six-field FEN), rows dropped for a missing or unreadable evaluation, and forced-mate rows converted to the cap.

* If fewer than 10 usable rows are left, system prints “Too few usable rows to train on.”, writes no model, and leaves any older model untouched.

#### Step 3\. Sign check and labels

* System checks the sign of the scores against the board, labels each row, then shows the class counts (White / Neutral / Black).

#### Step 4\. Train and Test

* System outputs the training and test set sizes (about 80% and 20%, split separately within each class).

* System outputs the training report: accuracy on the held-out 20%, what always answering the commonest class would score, a 3×3 confusion matrix whose counts sum to the test-set size, and the share of each class found. The cleaning summary is printed earlier in the same run.

* The 80% target is checked by reading the accuracy line of the report (test 4.1).

#### Step 5\. Save

* No model file exists yet → system saves it and shows the path.

* A model file already exists → Overwrite it.

**End state:** A model file and a report are on disk, and the person can now run a prediction.   **Pass criteria:** Every output above appears for the choice made; kept \+ dropped rows equals rows read; the saved model reloads and gives the same predictions on 100 test rows as the training session did; and running twice with the same seed gives the same accuracy.

### 3.2 Prediction

**Start state:** A trained model file exists.						 **Goal:** The person gets a White / Neutral / Black result for a position.

The program has no screen for typing in a FEN, so this test is run by passing each FEN to `PredictionService::predict` (see Testing results). “Person enters” below means the FEN that is passed in, and “system” means the EvaluationResult that comes back.

#### Step 1\. Load the model

* Model file is present and valid → system confirms it is loaded.

* File is missing → no model is installed: the status is UNAVAILABLE, the model version is no-model and there is no label.

* File is corrupt or truncated → the same as a missing file; the load error is printed once to the error output.

#### Step 2\. Enter the position

* Person enters a valid FEN → system accepts it.

* Person enters a FEN without move counters (4 fields) → system still accepts it.

* Person enters an empty entry, or a board that isn’t valid (no White king, a rank adding up to 9 squares) → the status is INVALID_POSITION and there is no label.

#### Step 3\. Classify

* System reads the position's full FEN (all squares, side to move, castling rights, en passant square, move counters and the count of each kind of piece) and runs it through the forest. The person sees only the result.

* A FEN without move counters (4 fields) is completed with the counters 0 and 1 first, and a class is still returned.

#### Step 4\. Result

* Example runs with the shipped model rf-v1:

  * Starting position → **Neutral**

  * White’s full army against a lone Black king → **White**

  * The same position with colors swapped and the side to move flipped → **Black**

* A checkmate or stalemate position returns one valid class without crashing: checkmate is decided by the rules (the side that gave mate is ahead) and stalemate is NEUTRAL.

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

# Testing results

The tests are run from a terminal with `mvn test` in the folder `code` (code/docs/TESTING.md). The final run of the 51 JUnit tests gave **51 run, 51 passed, 0 failed**. Every test has the ID of its test case at the start of its name, so a line in the output can be matched to the test case above. The user interface has no automated tests.

## Unit and component testing

| Test case | What is tested | JUnit class | Tests | Result |
| :------------------- | :--------------------------------------------- | :----------------------- | :------ | :----------- |
| 2.1.1.5 | `Dataset::balancedBootstrap` draws as many rows of each label as of every other | DatasetTest | 1 | Passed |
| 2.1.3.8 to 2.1.3.10 | `DecisionTree::splitNode` tries more features when the sampled ones cannot split a node, and splits on a piece count or on the material balance when no single square does | DecisionTreeTest | 4 | Passed |
| 2.1.5.5 | `RandomForest::votes` counts every tree once and `evaluate` follows the top vote | RandomForestTest | 1 | Passed |
| 2.1.7.5 to 2.1.7.7 | `PositionFen::fromFen` piece counts and material balance | PositionFenTest | 3 | Passed |
| 2.2.1.1 | `MoveRecord::create` flags only direct reversals | MoveRecordTest | 1 | Passed |
| 2.2.1.2 | `Advantage::aheadText` says who is ahead, and that neither side is when NEUTRAL | AdvantageTest | 1 | Passed |
| 2.2.2.1 | `HistoryService::recordAccepted` and `findGameChanging`; recording G1 leaves G2 alone | HistoryServiceTest | 2 | Passed |
| 2.2.2.2 | `HistoryService::loadHistory` returns the game that is still being played | HistoryServiceTest | 1 | Passed |
| 2.2.2.3 | `HistoryService::recordAccepted` reports a failed save and keeps the move | HistoryServiceTest | 1 | Passed |
| 2.2.3.1 to 2.2.3.3 | `ReplayService::createBranch`, `returnToOriginal` and `playAlternative`; bad requests change nothing | ReplayServiceTest | 3 | Passed |
| 2.2.4.1 | `MatchRepository::save`, `load` and `saveBranch`; the branch file decodes with the documented format | MatchRepositoryTest | 2 | Passed |
| 2.2.4.2 | `MatchRepository::load` rebuilds the flags from the evaluations | MatchRepositoryTest | 1 | Passed |
| 2.2.4.3 | `MatchRepository::list` skips unreadable files; `load` tells a missing game from a corrupt one | MatchRepositoryTest | 2 | Passed |
| 2.2.5.1 | `HintService::legalHints` for the fixed lists and limits | HintServiceTest | 1 | Passed |
| 2.2.5.2 | `HintService::legalHints` refuses a limit outside 1 to 3; still answers when the log cannot be written | HintServiceTest | 2 | Passed |
| 2.2.6.1 | `HintBudget::trySpend`, `reset` and `whiteToMove` | HintBudgetTest | 3 | Passed |
| 2.3.1 | `PredictionService::predict`: no model, unreadable FEN, failing classifier, caching | PredictionServiceTest | 4 | Passed |
| 2.3.2 | `PredictionService::withInstalledModel`: a good model file, a missing file, a file that is not a forest, a cut-off file, a forest that learned from piece counts | PredictionServiceTest | 5 | Passed |
| 2.3.3 | Package dependencies: only application uses ml, ml uses only model, layers depend downwards | LayeringTest | 2 | Passed |
| | **Subtotal** | | **40** | **40 passed** |

## System testing

| Test case | What is tested | JUnit class | Tests | Result |
| :-------- | :--------------------------------------------- | :----------------------- | :------ | :----------- |
| 3.3.1 | Play P0 to P3, reopen the game and check records and flags; the same with the prediction unavailable at P1 only | MatchHistorySystemTest | 2 | Passed |
| 3.3.2 | Try d2d4 and d7d5 from ply 1, return to the original, reopen G1 unchanged | AlternativeLineSystemTest | 1 | Passed |
| 3.4.1 | Suggestions in a saved game and on a branch change nothing; balanced moves as fallback; no legal moves; no classifier installed | RecommendationSystemTest | 4 | Passed |
| 3.5.1 | Three legal hints at P0 and at A1; no change to the game and no prediction call | LegalHintSystemTest | 1 | Passed |
| 3.5.2 | Three hint requests per side per game; a request with no legal moves is logged but not counted | LegalHintSystemTest | 2 | Passed |
| | **Subtotal** | | **10** | **10 passed** |

Tests 3.1 (training) and 3.2 (prediction) have no JUnit class; they are run by hand.

* **3.1 Training.** The Trainer is run from the command line (code/docs/CLASSIFIER_HANDOFF.md). The run that produced the shipped model used 100,000 rows sampled from the dataset, a neutral limit of 100 cp, 100 trees and 9 features per node, and reported an accuracy of 66.1% on the held-out 20% (see 4.1). The dataset file is not part of the repository, so this run was not repeated for this document.
* **3.2 Prediction.** The program has no screen for typing in a FEN, so each FEN was passed to `PredictionService::predict` with the shipped model (`PredictionService.withInstalledModel()`), once from a short test program. The results on 12 December 2026:

| Position | Status | Label |
| :------------------------------------------------ | :--------------- | :-------- |
| Starting position | OK | NEUTRAL |
| Starting position as a four-field FEN (no move counters) | OK | NEUTRAL |
| White’s full army against a lone Black king | OK | WHITE |
| The same with colors swapped and Black to move | OK | BLACK |
| Fool’s mate (White is checkmated) | OK | BLACK |
| Scholar’s mate (Black is checkmated) | OK | WHITE |
| Stalemate (`7k/5Q2/6K1/8/8/8/8/8 b - - 0 1`) | OK | NEUTRAL |
| Empty entry | INVALID\_POSITION | none |
| A board with no White king | INVALID\_POSITION | none |
| A rank that adds up to 9 squares | INVALID\_POSITION | none |

The starting position was classified ten times, with the cache cleared each time, and gave NEUTRAL every time. Every result was one of WHITE, NEUTRAL or BLACK.

## Acceptance testing

| Test case | Requirement | How it was run | Result |
| :------------- | :--------------------- | :--------------------------------------------- | :----------------- |
| 4.1 Accuracy | Accuracy of at least 80% on held-out data | The Trainer’s report for the shipped model: 66.1% on the held-out 20% of the sample. Always answering NEUTRAL would score 46.7% on the same rows. | **Failed** (66.1% against 80%) |
| 4.2 Usability | At least 8 of 10 participants complete all four tasks without help | Not run yet. It needs ten participants who did not build the application. The saved games in `code/samples/games` and the hint log are ready for the session. | Not run |
| 4.3 Performance | A position evaluation or move recommendation is returned in under 2 seconds | `PerformanceAcceptanceTest` (1 test) makes the 20 requests of the test case at the nine fixed positions with the shipped model rf-v1 and the real rules, prediction and recommendation services. In the final run the slowest request took 0.0081 s (a recommendation); the limit is 2.000 s. The test prints all 20 timings. | Passed |

The 51 tests are 40 unit and component tests, 10 system tests and 1 acceptance test.

## Requirements and the tests that check them

| Requirement | Checked by | Status |
| :------------------------------------------------- | :--------------------------- | :--------------------- |
| User and system requirements 1.1 and 1.2: train the classifier and judge a position | 2.1.1.5 to 2.1.7.7 (9 tests), 2.3.1, 2.3.2, 3.1 and 3.2 by hand | Passed |
| User and system requirement 2: match history, game-changing moves, replay | 2.2.1 to 2.2.4, 3.3.1, 3.3.2 | Passed |
| User and system requirement 3: suggested moves in the match history | 3.4.1 | Passed |
| User and system requirement 4: legal hints, three requests per side | 2.2.5, 2.2.6, 3.5.1, 3.5.2 | Passed |
| The classifier is reached only through PredictionService | 2.3.1 to 2.3.3 | Passed |
| Non-functional: accuracy | 4.1 | **Failed**, 66.1% against 80% |
| Non-functional: usability | 4.2 | Not run yet |
| Non-functional: performance | 4.3 | Passed |

# User’s Guide

## Starting the program

Install Java 17 and Maven (code/docs/SETUP.md has the steps for Linux, macOS and Windows), then run these commands in a terminal, in the folder `code` of the project:

```
mvn test
mvn clean package
java -jar target/checkmate.jar
```

`mvn test` runs the 51 tests; the last two commands build the program and open the window. Games are saved in `~/.checkmate`; a different folder can be given after the jar name, for example `java -jar target/checkmate.jar /tmp/chess-games`. The program has two screens, **Play** and **Match history**, which are chosen with the two buttons at the top of the window. The trained classifier is part of the jar, so nothing has to be trained first. To see the match history before any game has been played, copy the two sample games in `code/samples/games` into the `games` folder inside the storage folder (code/docs/SETUP.md shows the command for each system). One is a three-move toy game, the other is the Immortal Game, played in 1851, with two game-changing moves.

The screenshots below were taken from the running program with the trained classifier.

## Demonstrating execution of user requirements

| Requirement | What to do | What you should see |
| :------------------- | :------------------------------------- | :----------------------------------------- |
| Usability (play a game) | On **Play**, click a piece and then one of the marked squares (or drag the piece). | The move is made, the turn changes, the move appears in “Moves played” (Figure UG1). |
| 4. Legal hints | Press **Get moves**, then press one of the three moves shown. | Three legal moves, an arrow for the one chosen and a question whether to play it; the note says how many requests are left (Figures UG2 and UG3). |
| Usability (finish a game) | Play to a checkmate, or press **Resign**. | A card with the result, **Review this game** and **New game** (Figure UG4). |
| 1. Judge positions | Open **Match history** and choose a game. | Every move carries the classifier’s label, W, B or =, and the selected move says who is ahead (Figures UG5 and UG6). |
| 2. Match history | Open **Match history** and choose a game. | The list of saved games and, for the chosen one, its timeline, moves with their labels and the board (Figures UG5 and UG6). |
| 2. Game-changing moves | Choose the Immortal Game and look at “Game-changing moments”. | The flagged moves with the change, for example White → Black (Figure UG6). |
| 2. Replay an alternative | Choose a move, press **Try alternative** and play a different move; press **Return to original**. | An alternative line, with the original game unchanged (Figure UG7). |
| 3. Suggested moves | In a saved game choose a move and press **Suggested moves**. | A list of moves that leave the side to move ahead; **Use this move** plays the chosen one in an alternative line (Figure UG8). |

## Playing a game

![Figure UG1 Play screen](images/ug_01_play.png)

Figure UG1: the Play screen during a game. The board is on the left. On the right are whose turn it is, the moves played, the pieces each side has captured and the hint area. **New game** starts again and **Resign** asks which side resigns. The game is saved after every move. No evaluation is shown while a game is being played; it is kept for the match history.

![Figure UG2 Legal moves to try](images/ug_02_hints.png)

Figure UG2: after **Get moves** three different legal moves are shown. They are not ranked and do not say which move is good. The note under them says how many of the three requests the side to move has left in this game (here 2). A side that has used all three sees “No hint requests left for this player in this game.” and **Get moves** is disabled; **New game** gives both sides three requests again.

![Figure UG3 Previewing a hint](images/ug_03_hint-preview.png)

Figure UG3: pressing a hint shows the move as an arrow on the board. Nothing is played until **Play this move** is pressed; **Cancel** removes the arrow.

![Figure UG4 Game over](images/ug_04_checkmate.png)

Figure UG4: when the game ends (checkmate, stalemate, draw or resignation) a card gives the result. **Review this game** opens the game in the match history.

## Match history

![Figure UG5 Match history](images/ug_05_history-list.png)

Figure UG5: the list on the left shows every saved game, newest first, with its name, start time, number of plies and result. A name that is too long is cut short with three dots, and the whole name shows when the pointer rests on the row. The pencil renames a game, the cross deletes it (after a question), **Delete all games** removes every game and alternative line, and **Refresh** reads the list again. Choosing a game shows it on the right at its last move. The timeline and the move list show the classifier’s label after each move: W when White is ahead, B when Black is ahead and = when neither side is. A move can be chosen in the move list or on the timeline. The classifier labels most positions of an ordinary game with =, so a game often has few game-changing moves.

![Figure UG6 Game-changing moves](images/ug_06_history-flags.png)

Figure UG6: in the Immortal Game the card “Game-changing moments” lists the two moves after which the advantage went from one side to the other, 18. Bd6 (White → Black) and 23. Be7# (Black → White); they are also marked with a gold dot above the timeline and a gold bar beside the move in the move list. The second one is the checkmate, which the rules decide. Only a direct change from White to Black or the other way counts. **Flagged only** switches the card to **All moves**. Choosing a move shows its prediction and says whether it changed the advantage; the picture shows 18. Bd6, “Prediction: Black is ahead”.

![Figure UG7 Alternative line](images/ug_07_alternative.png)

Figure UG7: **Try alternative** replays the game from the position before the chosen move. In the picture the Immortal Game was replayed from the position before 18. Bd6 and White played Rb1 instead. The banner says that the original game is unchanged: the alternative line is stored in a file of its own. Moves are made on the board as in a game. **Return to original** goes back to the saved game at the same move.

## Suggested moves

![Figure UG8 Suggested moves](images/ug_08_suggestions.png)

Figure UG8: with 18. Bd6 chosen, **Suggested moves** looks at the position before it, with White to move, and lists the legal moves after which the classifier expects White to be ahead (here Rb1 and Qe2), with the classifier’s verdict on the right. The recommender looks one move ahead. If no move leaves the side to move ahead, the moves that keep the position level are listed instead, and if there are none the program says so. When the classifier labels every reply the same way, the list can be long. **Use this move** opens an alternative line from that position and plays the move there; **Cancel** closes the list. Suggested moves are offered only in the match history, on the saved-game screen and on the alternative-line screen, and never during a game.

## When the classifier cannot be loaded

The program loads the model file `rf-v1.model` from the jar, or the file named with `-Dcheckmate.model=<path>`. If that file is missing or damaged the program prints one line to the error output and still plays, saves and replays games. Every position is then stored as “prediction unavailable” with the model version `no-model`, so no move is flagged and the move list has no labels, and **Suggested moves** shows a notice instead of a list.

# Summary of completed and incomplete work

## Completed

| Item | Where in the code | Status |
| :----------------------------------------- | :----------------------------------- | :--------------------- |
| User and system requirement 1: training the Random Forest on cleaned Stockfish-labelled positions, saving the model file, and judging a position as White, Neutral or Black | ml: Dataset, PositionFen, DecisionTree, TreeNode, RandomForest, Trainer, ModelCheck; the model file `src/main/resources/rf-v1.model` | Complete; tests 2.1.x (8 of 39 automated), 2.3.2 and 3.2 pass |
| The classifier is part of the program: PredictionService loads the model once, caches answers and labels finished games from the rules | application: PredictionService; ml: RandomForest | Complete; tests 2.3.1 to 2.3.3 pass |
| Two-player game on one board with the standard rules (check, checkmate, stalemate, draw, castling, en passant, promotion), move list, captured pieces, resign and new game, and a result card | ui: GamePanel, BoardPanel, MoveList, PieceTray; application: GameService, RulesAdapter, Board | Complete |
| User and system requirement 2: every move is recorded with its evaluations, direct White↔Black reversals are flagged, each game is saved as a JSON file, saved games can be opened, renamed and deleted | application: HistoryService; data: MatchRepository, Json; ui: HistoryPanel, HistoryView, ReviewController | Complete; tests 2.2.1 to 2.2.4 and 3.3.1 pass |
| User and system requirement 2: replay from an earlier position in a separate alternative line and return to the original | application: ReplayService; model: ReplayBranch; ui: ReviewView | Complete; tests 2.2.3 and 3.3.2 pass |
| User and system requirement 3: suggested moves in the match history, from the position before the chosen move and from an alternative line | application: RecommenderService; ui: SuggestionDialog, GuidanceController | Complete; test 3.4.1 passes |
| User and system requirement 4: legal hints, three requests per side per game, each logged | application: HintService, HintBudget; data: HintUsageLog; ui: GuidanceController, GamePanel | Complete; tests 2.2.5, 2.2.6, 3.5.1 and 3.5.2 pass |
| Performance requirement | test 4.3 | Passed (slowest request 0.0081 s against a 2.000 s limit) |
| Documents: this report, README, setup guide for Linux, macOS and Windows, testing guide, storage format, classifier hand-over guide, two sample games | README.md, code/docs | Complete |
| Tests | tests/ | 51 tests, all passed |

## Incomplete, and why

| Item | Reason |
| :--------------------------- | :----------------------------------------------------------------------- |
| Accuracy of at least 80% (4.1) | The shipped forest reaches 66.1% on held-out data. It reads the squares, piece counts and material balance, but it cannot see a capture or a recapture, and the Stockfish labels depend on such tactics (code/docs/CLASSIFIER_HANDOFF.md). In the runs reported there, more rows and other settings gained half a point or less. As a result the forest labels most positions of an ordinary game NEUTRAL, so few moves are flagged as game-changing and the suggested moves can be the whole list of legal moves. |
| Usability test (4.2) has not been run | It needs ten participants who did not build the application. The test case is written, and the hint log and the sample games are ready for it. |
| Automated tests for 31 of the 39 test cases of section 2.1, and for 3.1, 3.2 and 4.1 | These cases are designed above. The classes they cover are exercised by the 8 automated 2.1.x tests and by the trained model, and 3.1, 3.2 and 4.1 were carried out by hand, but the remaining 2.1.x cases have no JUnit test yet. |
| Cross-validation and F1 for the accuracy requirement | The Trainer uses one stratified 80/20 split and reports accuracy, the score of always answering the commonest class and a confusion matrix; the requirement text was changed to say so. It does not report per-feature importances or F1. |
| No automated tests for the screens | The tests concentrate on the logic that is hard to check by hand. The screens were checked by playing the program (User’s Guide). |
| The recommender is simple | It looks one move ahead and keeps the moves after which the classifier says the side to move is ahead. It is not a chess engine and does not search deeper; building one was outside the scope. |

# AI-assisted meeting logs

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

# Location for GitHub repository

Repository link: [https://github.com/JGrodesky/CheckMate](https://github.com/JGrodesky/CheckMate)

The final version of the project is on the branch `final-submission` ([https://github.com/JGrodesky/CheckMate/tree/final-submission](https://github.com/JGrodesky/CheckMate/tree/final-submission)).

The repository has two folders at the top level, as the assignment asks:

| Folder | Contents |
| :------------- | :--------------------------------------------------------------------- |
| `code/` | The whole program. The classifier (dataset, Random Forest, trainer) is in `code/src/main/java/com/checkmate/ml/` and the trained model in `code/src/main/resources/rf-v1.model`. The game, history, replay, hints and recommender are in the other packages of `code/src/main/java/com/checkmate/`. `code/pom.xml` builds it; `code/samples` has the sample games, `code/tools` the dataset download script and `code/docs` the documents. |
| `tests/` | All JUnit tests, in the package folders `tests/com/checkmate/...`. The unit tests of the classifier are in `tests/com/checkmate/ml/`; the unit, system and acceptance tests of the rest of the program are in the other folders. |

`README.md`, `.gitignore` and `.gitattributes` are files at the top level. Run the tests with `mvn test` from the folder `code`; Maven reads the tests from `../tests`.

