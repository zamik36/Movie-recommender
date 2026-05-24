import argparse
import json
from collections import Counter
from pathlib import Path

import numpy as np
import pandas as pd

from .config import PROCESSED_DIR, RAW_DIR, ARTIFACTS_DIR, TrainingConfig, ensure_dirs, write_json


def load_movielens(dataset_dir: Path) -> tuple[pd.DataFrame, pd.DataFrame]:
    ratings_path = dataset_dir / "ratings.csv"
    movies_path = dataset_dir / "movies.csv"
    if not ratings_path.exists() or not movies_path.exists():
        raise FileNotFoundError(f"Expected ratings.csv and movies.csv in {dataset_dir}")

    ratings = pd.read_csv(ratings_path, usecols=["userId", "movieId", "rating", "timestamp"])
    movies = pd.read_csv(movies_path, usecols=["movieId", "title", "genres"])
    ratings = ratings.dropna().sort_values(["userId", "timestamp"])
    movies = movies.dropna(subset=["movieId", "title"])
    return ratings, movies


def filter_interactions(
    ratings: pd.DataFrame,
    min_user_interactions: int,
    min_movie_interactions: int,
) -> pd.DataFrame:
    filtered = ratings.copy()
    while True:
        start_size = len(filtered)
        user_counts = filtered["userId"].value_counts()
        movie_counts = filtered["movieId"].value_counts()
        filtered = filtered[
            filtered["userId"].isin(user_counts[user_counts >= min_user_interactions].index)
            & filtered["movieId"].isin(movie_counts[movie_counts >= min_movie_interactions].index)
        ]
        if len(filtered) == start_size:
            break
    return filtered.sort_values(["userId", "timestamp"]).reset_index(drop=True)


def build_movie_mappings(movie_ids: list[int]) -> tuple[dict[str, int], dict[str, int]]:
    ordered_ids = sorted(set(int(movie_id) for movie_id in movie_ids))
    encoder = {str(movie_id): index + 1 for index, movie_id in enumerate(ordered_ids)}
    decoder = {str(index): int(movie_id) for movie_id, index in encoder.items()}
    return encoder, decoder


def encode_ratings(ratings: pd.DataFrame, encoder: dict[str, int]) -> pd.DataFrame:
    encoded = ratings.copy()
    encoded["movieIndex"] = encoded["movieId"].map(lambda movie_id: encoder[str(int(movie_id))])
    return encoded


def user_histories(encoded_ratings: pd.DataFrame) -> dict[int, list[int]]:
    return {
        int(user_id): group.sort_values("timestamp")["movieIndex"].astype(int).tolist()
        for user_id, group in encoded_ratings.groupby("userId")
    }


def pad_left(sequence: list[int], sequence_length: int) -> list[int]:
    clipped = sequence[-sequence_length:]
    return [0] * max(0, sequence_length - len(clipped)) + clipped


def build_sliding_window_samples(history: list[int], sequence_length: int) -> list[tuple[list[int], int]]:
    samples: list[tuple[list[int], int]] = []
    for target_pos in range(1, len(history)):
        source = history[max(0, target_pos - sequence_length):target_pos]
        target = history[target_pos]
        samples.append((pad_left(source, sequence_length), target))
    return samples


def temporal_split(histories: dict[int, list[int]], sequence_length: int) -> dict[str, tuple[np.ndarray, np.ndarray]]:
    train_x: list[list[int]] = []
    train_y: list[int] = []
    val_x: list[list[int]] = []
    val_y: list[int] = []
    test_x: list[list[int]] = []
    test_y: list[int] = []

    for history in histories.values():
        if len(history) < 3:
            continue
        train_history = history[:-2]
        for source, target in build_sliding_window_samples(train_history, sequence_length):
            train_x.append(source)
            train_y.append(target)
        val_x.append(pad_left(history[:-2], sequence_length))
        val_y.append(history[-2])
        test_x.append(pad_left(history[:-1], sequence_length))
        test_y.append(history[-1])

    return {
        "train": (np.asarray(train_x, dtype=np.int64), np.asarray(train_y, dtype=np.int64)),
        "val": (np.asarray(val_x, dtype=np.int64), np.asarray(val_y, dtype=np.int64)),
        "test": (np.asarray(test_x, dtype=np.int64), np.asarray(test_y, dtype=np.int64)),
    }


def movie_popularity(encoded_ratings: pd.DataFrame) -> list[int]:
    counts = Counter(encoded_ratings["movieIndex"].astype(int).tolist())
    return [movie_index for movie_index, _ in counts.most_common()]


def preprocess(config: TrainingConfig = TrainingConfig()) -> dict:
    ensure_dirs()
    dataset_dir = RAW_DIR / config.dataset_name
    ratings, movies = load_movielens(dataset_dir)
    ratings = filter_interactions(ratings, config.min_user_interactions, config.min_movie_interactions)

    encoder, decoder = build_movie_mappings(ratings["movieId"].astype(int).tolist())
    encoded = encode_ratings(ratings, encoder)
    histories = user_histories(encoded)
    splits = temporal_split(histories, config.sequence_length)

    for split_name, (features, targets) in splits.items():
        np.savez_compressed(PROCESSED_DIR / f"{split_name}.npz", x=features, y=targets)

    movies = movies[movies["movieId"].isin(ratings["movieId"].unique())].copy()
    movies.to_csv(PROCESSED_DIR / "movies.csv", index=False)
    encoded.to_csv(PROCESSED_DIR / "ratings_encoded.csv", index=False)

    write_json(ARTIFACTS_DIR / "movie_encoder.json", encoder)
    write_json(ARTIFACTS_DIR / "movie_decoder.json", decoder)

    metadata = {
        **config.to_dict(),
        "model_type": "LSTMSequenceRecommender",
        "num_movies": len(encoder),
        "num_users": len(histories),
        "num_ratings": int(len(encoded)),
        "splits": {
            name: {"samples": int(len(values[1]))}
            for name, values in splits.items()
        },
    }
    write_json(ARTIFACTS_DIR / "metadata.json", metadata)
    write_json(ARTIFACTS_DIR / "popular_movies.json", {"movie_indices": movie_popularity(encoded)})
    return metadata


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--dataset", default=TrainingConfig.dataset_name)
    parser.add_argument("--sequence-length", type=int, default=TrainingConfig.sequence_length)
    parser.add_argument("--min-user-interactions", type=int, default=TrainingConfig.min_user_interactions)
    parser.add_argument("--min-movie-interactions", type=int, default=TrainingConfig.min_movie_interactions)
    args = parser.parse_args()

    config = TrainingConfig(
        dataset_name=args.dataset,
        sequence_length=args.sequence_length,
        min_user_interactions=args.min_user_interactions,
        min_movie_interactions=args.min_movie_interactions,
    )
    metadata = preprocess(config)
    print(json.dumps(metadata, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
