"""Downloads the Chess Evaluations dataset from Kaggle and shows what is in it.

Run once, from anywhere:

    pip install kagglehub
    python download_dataset.py

It prints the folder the files were saved to (kagglehub keeps its own copy, so a second run does not
download again) and the first lines of every CSV file in it. The training step takes that folder
or file path as its input.
"""
from pathlib import Path

DATASET = "ronakbadhe/chess-evaluations"


def describe(folder, lines=5):
    """Prints the first few lines of every CSV file under folder."""
    for csv in sorted(Path(folder).rglob("*.csv")):
        print(f"\n{csv}")
        with open(csv, encoding="utf-8", errors="replace") as f:
            for _, line in zip(range(lines), f):
                print(line.rstrip())


def main():
    import kagglehub

    path = kagglehub.dataset_download(DATASET)
    print("Path to dataset files:", path)
    describe(path)


if __name__ == "__main__":
    main()
