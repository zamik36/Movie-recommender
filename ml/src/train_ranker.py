import argparse
import json
import math
import random
import re
from collections import Counter

import numpy as np
import pandas as pd
import torch
from sklearn.metrics import average_precision_score, roc_auc_score
from torch import nn
from torch.utils.data import DataLoader, TensorDataset

from .config import ARTIFACTS_DIR, RAW_DIR, TrainingConfig, ensure_dirs, write_json
from .ranker_model import PointwiseRanker


GENRES = [
    "Action",
    "Adventure",
    "Animation",
    "Children",
    "Comedy",
    "Crime",
    "Documentary",
    "Drama",
    "Fantasy",
    "Film-Noir",
    "Horror",
    "IMAX",
    "Musical",
    "Mystery",
    "Romance",
    "Sci-Fi",
    "Thriller",
    "War",
    "Western",
]

FEATURE_NAMES = (
    [f"user_genre_{genre}" for genre in GENRES]
    + [f"movie_genre_{genre}" for genre in GENRES]
    + [
        "movie_release_year",
        "movie_quality_rating",
        "movie_popularity",
        "movie_genre_count",
        "user_mean_rating",
        "user_rating_std",
        "user_positive_share",
        "user_history_depth",
    ]
)


def set_seed(seed: int) -> None:
    random.seed(seed)
    np.random.seed(seed)
    torch.manual_seed(seed)


def parse_year(title: str) -> int | None:
    match = re.search(r"\((\d{4})\)\s*$", title or "")
    if not match:
        return None
    return int(match.group(1))


def split_genres(value: str) -> list[str]:
    if not value or value == "(no genres listed)":
        return []
    return [genre for genre in value.split("|") if genre]


def load_data(dataset_name: str) -> tuple[pd.DataFrame, pd.DataFrame]:
    dataset_dir = RAW_DIR / dataset_name
    ratings = pd.read_csv(dataset_dir / "ratings.csv", usecols=["userId", "movieId", "rating", "timestamp"])
    movies = pd.read_csv(dataset_dir / "movies.csv", usecols=["movieId", "title", "genres"])
    ratings = ratings.dropna().sort_values(["userId", "timestamp"])
    movies = movies.dropna(subset=["movieId", "title", "genres"]).copy()
    movies["year"] = movies["title"].map(parse_year)
    movies["genre_list"] = movies["genres"].map(split_genres)
    return ratings, movies


def movie_statistics(ratings: pd.DataFrame) -> dict[int, dict[str, float]]:
    grouped = ratings.groupby("movieId")["rating"].agg(["mean", "count"])
    max_log_count = math.log10(float(grouped["count"].max()) + 1.0)
    stats: dict[int, dict[str, float]] = {}
    for movie_id, row in grouped.iterrows():
        stats[int(movie_id)] = {
            "quality_rating": float(row["mean"]) / 5.0,
            "popularity": math.log10(float(row["count"]) + 1.0) / max(1.0, max_log_count),
        }
    return stats


def build_movie_lookup(movies: pd.DataFrame) -> dict[int, dict]:
    return {
        int(row.movieId): {
            "genres": list(row.genre_list),
            "year": None if pd.isna(row.year) else int(row.year),
        }
        for row in movies.itertuples(index=False)
    }


def profile_from_history(history: list[tuple[int, float]], movie_lookup: dict[int, dict]) -> dict:
    genre_weights: Counter[str] = Counter()
    history_ratings = [rating for _, rating in history]
    for movie_id, rating in history:
        movie = movie_lookup.get(movie_id)
        if movie is None:
            continue
        weight = max(0.2, rating / 5.0)
        for genre in movie["genres"]:
            genre_weights[genre] += weight
    total = sum(genre_weights.values())
    normalized = {genre: value / total for genre, value in genre_weights.items()} if total else {}
    return {
        "genres": normalized,
        "mean_rating": float(np.mean(history_ratings)) if history_ratings else 0.0,
        "rating_std": float(np.std(history_ratings)) if history_ratings else 0.0,
        "positive_share": float(np.mean([rating >= 4.0 for rating in history_ratings])) if history_ratings else 0.0,
        "history_depth": math.log10(len(history_ratings) + 1.0) / 4.0 if history_ratings else 0.0,
    }


def features_for_movie(movie_id: int, profile: dict, movie_lookup: dict[int, dict], stats: dict[int, dict[str, float]]) -> list[float]:
    movie = movie_lookup.get(movie_id, {"genres": [], "year": None})
    movie_stats = stats.get(movie_id, {"quality_rating": 0.0, "popularity": 0.0})
    profile_genres = profile["genres"]
    movie_genres = set(movie["genres"])
    year = movie["year"]
    return (
        [profile_genres.get(genre, 0.0) for genre in GENRES]
        + [1.0 if genre in movie_genres else 0.0 for genre in GENRES]
        + [
            0.0 if year is None else float(np.clip((year - 1900) / 130.0, 0.0, 1.0)),
            movie_stats["quality_rating"],
            movie_stats["popularity"],
            min(1.0, len(movie["genres"]) / 5.0),
            profile["mean_rating"] / 5.0,
            min(1.0, profile["rating_std"] / 2.5),
            profile["positive_share"],
            min(1.0, profile["history_depth"]),
        ]
    )


def build_training_rows(ratings: pd.DataFrame, movies: pd.DataFrame, max_rows: int) -> tuple[np.ndarray, np.ndarray]:
    movie_lookup = build_movie_lookup(movies)
    stats = movie_statistics(ratings)
    features: list[list[float]] = []
    labels: list[float] = []
    grouped_users = ratings.groupby("userId", sort=False)
    user_ids = list(grouped_users.groups.keys())
    random.shuffle(user_ids)
    for user_id in user_ids:
        user_ratings = grouped_users.get_group(user_id)
        history: list[tuple[int, float]] = []
        for row in user_ratings.itertuples(index=False):
            movie_id = int(row.movieId)
            rating = float(row.rating)
            if len(history) >= 3:
                profile = profile_from_history(history, movie_lookup)
                features.append(features_for_movie(movie_id, profile, movie_lookup, stats))
                labels.append(1.0 if rating >= 4.0 else 0.0)
            history.append((movie_id, rating))
            if len(features) >= max_rows:
                break
        if len(features) >= max_rows:
            break
    return np.asarray(features, dtype=np.float32), np.asarray(labels, dtype=np.float32)


def train_ranker(dataset_name: str, epochs: int, max_rows: int) -> dict:
    ensure_dirs()
    set_seed(TrainingConfig.random_seed)
    ratings, movies = load_data(dataset_name)
    x, y = build_training_rows(ratings, movies, max_rows)
    indices = np.arange(len(y))
    np.random.shuffle(indices)
    split = int(len(indices) * 0.85)
    train_idx = indices[:split]
    val_idx = indices[split:]

    model = PointwiseRanker(input_dim=len(FEATURE_NAMES))
    optimizer = torch.optim.Adam(model.parameters(), lr=0.001)
    criterion = nn.BCELoss()
    loader = DataLoader(
        TensorDataset(torch.from_numpy(x[train_idx]), torch.from_numpy(y[train_idx]).unsqueeze(1)),
        batch_size=256,
        shuffle=True,
    )

    history: list[dict] = []
    for epoch in range(1, epochs + 1):
        model.train()
        total_loss = 0.0
        for batch_x, batch_y in loader:
            optimizer.zero_grad()
            predictions = model(batch_x)
            loss = criterion(predictions, batch_y)
            loss.backward()
            optimizer.step()
            total_loss += float(loss.item()) * len(batch_y)

        model.eval()
        with torch.no_grad():
            validation_scores = model(torch.from_numpy(x[val_idx])).numpy().reshape(-1)
        validation_labels = y[val_idx]
        history.append({
            "epoch": epoch,
            "loss": total_loss / max(1, len(train_idx)),
            "roc_auc": float(roc_auc_score(validation_labels, validation_scores)),
            "average_precision": float(average_precision_score(validation_labels, validation_scores)),
        })

    model.eval()
    torch.save({"model_state_dict": model.state_dict(), "feature_names": FEATURE_NAMES}, ARTIFACTS_DIR / "ranker.pt")
    dummy = torch.zeros((1, len(FEATURE_NAMES)), dtype=torch.float32)
    torch.onnx.export(
        model,
        dummy,
        ARTIFACTS_DIR / "ranker.onnx",
        input_names=["features"],
        output_names=["score"],
        dynamic_axes={"features": {0: "batch"}, "score": {0: "batch"}},
        opset_version=17,
        dynamo=False,
    )
    metadata = {
        "model_type": "PointwiseRanker",
        "dataset_name": dataset_name,
        "feature_names": FEATURE_NAMES,
        "input_name": "features",
        "output_name": "score",
        "training_rows": int(len(y)),
        "positive_rate": float(np.mean(y)),
        "training_history": history,
    }
    write_json(ARTIFACTS_DIR / "ranker_metadata.json", metadata)
    return metadata


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--dataset", default=TrainingConfig.dataset_name)
    parser.add_argument("--epochs", type=int, default=8)
    parser.add_argument("--max-rows", type=int, default=120_000)
    args = parser.parse_args()
    print(json.dumps(train_ranker(args.dataset, args.epochs, args.max_rows), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
