# Setup and running the project

This page lists everything you need to install, and the exact commands to run Check-Mate. It assumes
you have the project zip and nothing else.

## What you need

| What | Why |
| --- | --- |
| **JDK 17 or newer** | The app is written for Java 17. Java 21 also works. |
| **Maven 3.6+** | Builds the project, runs the tests and can start the app. Every command on this page uses it. |
| **A font with chess glyphs** *(optional)* | Draws the pieces as ♔ ♕ ♖ ♗ ♘ ♙ instead of letters. DejaVu Sans, Segoe UI Symbol, Noto Sans Symbols 2 or Apple Symbols all work. |
| **VS Code** *(optional)* | Only as an editor. Its built-in terminal (Terminal → New Terminal) is a convenient place to run the commands. |

Nothing else is required: the project has no third-party runtime libraries, no database, and no
network calls.

> **Included:** a trained model, `Code/checkmate/src/main/resources/rf-v1.model` (19.6 MB). You do
> not have to train anything or download the dataset to run the app. The trainer is only for making a
> replacement; see `docs/CLASSIFIER_HANDOFF.md`. If the file is ever missing, the app still runs and
> shows the advantage analysis as unavailable (see
> [Plugging in the trained model](../README.md#plugging-in-the-trained-model)).

## Install Java and Maven

Pick your system. Afterwards open a **new** terminal and run `java -version` and `mvn -version`.
Both should work, and `mvn -version` should list Java 17 or later.

### Linux

Debian / Ubuntu:

```bash
sudo apt update
sudo apt install openjdk-17-jdk maven
```

Fedora:

```bash
sudo dnf install java-17-openjdk-devel maven
```

Arch:

```bash
sudo pacman -S jdk17-openjdk maven
```

If `java -version` shows an older version on Debian / Ubuntu, choose 17 with
`sudo update-alternatives --config java`. For the chess glyphs install DejaVu Sans
(`sudo apt install fonts-dejavu`).

### macOS

With [Homebrew](https://brew.sh):

```bash
brew install --cask temurin@17
brew install maven
```

Then make Maven use Java 17 by adding this line to `~/.zshrc` and opening a new terminal:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
```

Without Homebrew, download the Temurin 17 `.pkg` from https://adoptium.net/temurin/releases/?version=17
and Maven from https://maven.apache.org/download.cgi (unpack it and add its `bin` folder to `PATH`).

### Windows

Open PowerShell and install the JDK with winget:

```powershell
winget install EclipseAdoptium.Temurin.17.JDK
```

Maven: download the binary zip from https://maven.apache.org/download.cgi, unpack it to a folder
such as `C:\Tools\apache-maven-3.9.x`, then add its `bin` folder to `Path`
(Start → "Edit the system environment variables" → Environment Variables → Path → Edit → New).

If you use Chocolatey, an administrator PowerShell can install both in one go:

```powershell
choco install temurin17 maven
```

Open a new PowerShell window afterwards. If `mvn -version` complains about `JAVA_HOME`, set it to
the JDK folder (for example `C:\Program Files\Eclipse Adoptium\jdk-17.x.x-hotspot`) in the same
Environment Variables window.

## Get the project onto your machine

Unzip the project zip. You get a folder called `CheckMate-2`:

```
CheckMate-2/
├── README.md
├── docs/                  SETUP.md, STORAGE.md, TESTING.md, CLASSIFIER_HANDOFF.md
└── Code/
    └── checkmate/         <- this is the project to build and run
        ├── pom.xml
        └── src/
```

Linux / macOS:

```bash
unzip CheckMate-2_final.zip -d ~/Documents
cd ~/Documents/CheckMate-2/Code/checkmate
```

Windows (PowerShell):

```powershell
Expand-Archive CheckMate-2_final.zip -DestinationPath C:\Projects
cd C:\Projects\CheckMate-2\Code\checkmate
```

Keep the folder somewhere simple, and avoid folders synced while the app runs (OneDrive/Dropbox),
because saves are written into your home folder and sync tools can lock files.

## Test, build and run

Every command is run in a terminal inside `CheckMate-2/Code/checkmate`, the folder that directly
contains `pom.xml`. In VS Code: **File → Open Folder…** on that folder, then **Terminal → New
Terminal**.

**1. Run the tests** (same command on every system)

```bash
mvn test
```

All 51 tests should pass in a few seconds. The output shows `Tests run: 48, Failures: 0, Errors: 0`
and ends with `BUILD SUCCESS`.

**2. Test, build and start the app with one command**

`mvn package` runs the whole test suite first. If a test fails the build stops, no jar is made and
the app is not started. When everything passes, a window titled *Check-Mate* opens with a fresh
game.

Linux and macOS:

```bash
mvn clean package && java -jar target/checkmate.jar
```

Windows, Command Prompt:

```bat
mvn clean package && java -jar target\checkmate.jar
```

Windows, PowerShell (version 5.1 does not understand `&&`, so use two lines):

```powershell
mvn clean package
java -jar target\checkmate.jar
```

**3. Start the app without building the jar** (same command on every system)

```bash
mvn compile exec:java
```

## Sample game for the usability session (test 4.2)

`Code/checkmate/samples/games/` holds a hand-written toy game, G1 (`e2e4`, `e7e5`, `g1f3`, with
two flagged moves, written in the format described in [`STORAGE.md`](STORAGE.md)). To make it
appear in **Match history**, copy it into the games folder and restart the app. Run these from the
outer `CheckMate-2` folder.

macOS / Linux:

```bash
mkdir -p ~/.checkmate/games
cp Code/checkmate/samples/games/00000000-0000-0000-0000-000000000001.json ~/.checkmate/games/
```

Windows (PowerShell):

```powershell
New-Item -ItemType Directory -Force "$HOME\.checkmate\games"
Copy-Item Code\checkmate\samples\games\00000000-0000-0000-0000-000000000001.json "$HOME\.checkmate\games\"
```

The game is listed as "Sample game with flagged moves". Delete it from the history screen when the
session is over.

## Where the games are saved

By default in `~/.checkmate` (`C:\Users\<you>\.checkmate` on Windows):

```
~/.checkmate/
├── games/<game-id>.json
├── branches/<branch-id>.json
└── hint-usage.csv
```

To keep them somewhere else, pass a folder as the only argument:

Linux and macOS:

```bash
java -jar target/checkmate.jar /tmp/checkmate-games
```

Windows:

```bat
java -jar target\checkmate.jar C:\Temp\checkmate-games
```

The format of those files is in [`STORAGE.md`](STORAGE.md).

## How the game behaves

- Two players share one keyboard and mouse. The classifier's opinion is not drawn on the board
  while playing; the analysis of a game is in **Match history**.
- **Get moves** shows up to three unranked legal moves, and each player may ask three times per
  game. A move from the list is previewed on the board and only played when you press
  **Play this move**.
- **Suggested moves** are only offered in **Match history**, for the position before the selected
  move or the current position of an alternative line. They need the trained classifier.
- **Resign** ends the game immediately and records which side resigned.
- Saved games can be **renamed** (pencil) or **deleted** (✕) from the history sidebar, or all deleted
  at once.

## Troubleshooting

| Symptom | Fix |
| --- | --- |
| `mvn: command not found` | Install Maven 3.6+, open a new terminal and check it with `mvn -version`. |
| `invalid target release: 17` or `release version 17 not supported` | Maven is using an older JDK. Run `mvn -version`, then point `JAVA_HOME` at a JDK 17 or newer and open a new terminal. |
| `HeadlessException` | The app is being started without a desktop session. Run it in a terminal on a machine with a display (or forward one with `ssh -X`). |
| Pieces look like letters | No installed font has the Unicode chess glyphs. Install DejaVu Sans and restart. |
| Games cannot be saved | The storage folder is not writable. Pass a different folder as the first argument. |
| `Could not find or load main class`, or `Unable to access jarfile` | You are in the wrong directory or have not built yet. `cd` into `CheckMate-2/Code/checkmate` and run `mvn clean package` first. |
