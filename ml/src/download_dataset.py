import argparse
import zipfile
from pathlib import Path
from urllib.request import urlretrieve

from .config import RAW_DIR, ensure_dirs


DATASETS = {
    "ml-latest-small": "https://files.grouplens.org/datasets/movielens/ml-latest-small.zip",
    "ml-25m": "https://files.grouplens.org/datasets/movielens/ml-25m.zip",
}


def download_dataset(dataset: str = "ml-latest-small", raw_dir: Path = RAW_DIR) -> Path:
    if dataset not in DATASETS:
        raise ValueError(f"Unsupported dataset '{dataset}'. Supported: {', '.join(DATASETS)}")

    ensure_dirs()
    dataset_dir = raw_dir / dataset
    ratings_file = dataset_dir / "ratings.csv"
    movies_file = dataset_dir / "movies.csv"
    if ratings_file.exists() and movies_file.exists():
        return dataset_dir

    archive_path = raw_dir / f"{dataset}.zip"
    if not archive_path.exists():
        urlretrieve(DATASETS[dataset], archive_path)

    with zipfile.ZipFile(archive_path, "r") as archive:
        archive.extractall(raw_dir)

    if not ratings_file.exists() or not movies_file.exists():
        raise FileNotFoundError(f"Dataset archive did not produce expected files in {dataset_dir}")
    return dataset_dir


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--dataset", default="ml-latest-small", choices=sorted(DATASETS))
    args = parser.parse_args()
    path = download_dataset(args.dataset)
    print(f"Dataset ready: {path}")


if __name__ == "__main__":
    main()
