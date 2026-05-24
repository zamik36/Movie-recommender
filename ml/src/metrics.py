import math

import numpy as np


def top_k_indices(logits: np.ndarray, k: int) -> np.ndarray:
    if logits.ndim != 2:
        raise ValueError("logits must have shape [batch, num_classes]")
    k = min(k, logits.shape[1])
    unordered = np.argpartition(-logits, kth=k - 1, axis=1)[:, :k]
    row_scores = np.take_along_axis(logits, unordered, axis=1)
    order = np.argsort(-row_scores, axis=1)
    return np.take_along_axis(unordered, order, axis=1)


def ranking_metrics(logits: np.ndarray, targets: np.ndarray, k: int) -> dict[str, float]:
    top_k = top_k_indices(logits, k)
    hits = []
    ndcg = []
    reciprocal_ranks = []

    for row, target in zip(top_k, targets):
        positions = np.where(row == target)[0]
        if len(positions) == 0:
            hits.append(0.0)
            ndcg.append(0.0)
            reciprocal_ranks.append(0.0)
            continue
        rank = int(positions[0]) + 1
        hits.append(1.0)
        ndcg.append(1.0 / math.log2(rank + 1))
        reciprocal_ranks.append(1.0 / rank)

    hit_rate = float(np.mean(hits)) if hits else 0.0
    return {
        f"hit_rate@{k}": hit_rate,
        f"recall@{k}": hit_rate,
        f"precision@{k}": hit_rate / k if k else 0.0,
        f"ndcg@{k}": float(np.mean(ndcg)) if ndcg else 0.0,
        f"mrr@{k}": float(np.mean(reciprocal_ranks)) if reciprocal_ranks else 0.0,
    }
