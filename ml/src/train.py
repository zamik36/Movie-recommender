import argparse
import json
import random

import numpy as np
import torch
from torch import nn
from torch.utils.data import DataLoader
from tqdm import tqdm

from .config import ARTIFACTS_DIR, PROCESSED_DIR, TrainingConfig, read_json, write_json
from .dataset import SequenceDataset
from .model import LSTMSequenceRecommender


def set_seed(seed: int) -> None:
    random.seed(seed)
    np.random.seed(seed)
    torch.manual_seed(seed)


def load_split(name: str) -> tuple[np.ndarray, np.ndarray]:
    data = np.load(PROCESSED_DIR / f"{name}.npz")
    return data["x"], data["y"]


def evaluate_model(model: nn.Module, loader: DataLoader, top_k: int, device: torch.device) -> dict[str, float]:
    model.eval()
    hits = 0.0
    ndcg = 0.0
    reciprocal_rank = 0.0
    total = 0
    with torch.no_grad():
        for features, targets in loader:
            features = features.to(device)
            logits = model(features)
            logits[:, 0] = -1e9
            top_indices = torch.topk(logits, k=min(top_k, logits.shape[1]), dim=1).indices.cpu()
            targets = targets.cpu()
            for row, target in zip(top_indices, targets):
                matches = (row == target).nonzero(as_tuple=False)
                total += 1
                if len(matches) == 0:
                    continue
                rank = int(matches[0].item()) + 1
                hits += 1.0
                ndcg += 1.0 / np.log2(rank + 1)
                reciprocal_rank += 1.0 / rank
    if total == 0:
        return {f"hit_rate@{top_k}": 0.0, f"recall@{top_k}": 0.0, f"precision@{top_k}": 0.0, f"ndcg@{top_k}": 0.0, f"mrr@{top_k}": 0.0}
    hit_rate = hits / total
    return {
        f"hit_rate@{top_k}": hit_rate,
        f"recall@{top_k}": hit_rate,
        f"precision@{top_k}": hit_rate / top_k if top_k else 0.0,
        f"ndcg@{top_k}": ndcg / total,
        f"mrr@{top_k}": reciprocal_rank / total,
    }


def train(config: TrainingConfig) -> dict:
    set_seed(config.random_seed)
    metadata = read_json(ARTIFACTS_DIR / "metadata.json")
    effective_config = TrainingConfig(
        dataset_name=metadata.get("dataset_name", config.dataset_name),
        sequence_length=metadata.get("sequence_length", config.sequence_length),
        min_user_interactions=metadata.get("min_user_interactions", config.min_user_interactions),
        min_movie_interactions=metadata.get("min_movie_interactions", config.min_movie_interactions),
        embedding_dim=config.embedding_dim,
        hidden_size=config.hidden_size,
        num_layers=config.num_layers,
        dropout=config.dropout,
        batch_size=config.batch_size,
        learning_rate=config.learning_rate,
        epochs=config.epochs,
        top_k=metadata.get("top_k", config.top_k),
        random_seed=config.random_seed,
        input_name=metadata.get("input_name", config.input_name),
        output_name=metadata.get("output_name", config.output_name),
    )
    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    print(f"Training device: {device}")
    if device.type == "cuda":
        print(f"GPU: {torch.cuda.get_device_name(0)}")

    train_x, train_y = load_split("train")
    val_x, val_y = load_split("val")
    pin_memory = device.type == "cuda"
    train_loader = DataLoader(SequenceDataset(train_x, train_y), batch_size=config.batch_size, shuffle=True, pin_memory=pin_memory)
    val_loader = DataLoader(SequenceDataset(val_x, val_y), batch_size=config.batch_size, pin_memory=pin_memory)

    model = LSTMSequenceRecommender(
        num_movies=metadata["num_movies"],
        embedding_dim=effective_config.embedding_dim,
        hidden_size=effective_config.hidden_size,
        num_layers=effective_config.num_layers,
        dropout=effective_config.dropout,
    ).to(device)
    criterion = nn.CrossEntropyLoss(ignore_index=0)
    optimizer = torch.optim.Adam(model.parameters(), lr=effective_config.learning_rate)

    history: list[dict] = []
    for epoch in range(1, effective_config.epochs + 1):
        model.train()
        total_loss = 0.0
        for features, targets in tqdm(train_loader, desc=f"epoch {epoch}/{effective_config.epochs}"):
            features = features.to(device)
            targets = targets.to(device)
            optimizer.zero_grad()
            logits = model(features)
            loss = criterion(logits, targets)
            loss.backward()
            optimizer.step()
            total_loss += float(loss.item()) * len(targets)
        checkpoint = {
            "model_state_dict": model.state_dict(),
            "config": {**metadata, **effective_config.to_dict()},
        }
        torch.save(checkpoint, ARTIFACTS_DIR / "model.pt")
        val_metrics = evaluate_model(model, val_loader, effective_config.top_k, device)
        history.append({"epoch": epoch, "loss": total_loss / max(1, len(train_loader.dataset)), **val_metrics})

    metadata.update(effective_config.to_dict())
    metadata["training_history"] = history
    write_json(ARTIFACTS_DIR / "metadata.json", metadata)
    return metadata


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--epochs", type=int, default=TrainingConfig.epochs)
    parser.add_argument("--batch-size", type=int, default=TrainingConfig.batch_size)
    args = parser.parse_args()
    config = TrainingConfig(epochs=args.epochs, batch_size=args.batch_size)
    metadata = train(config)
    print(json.dumps(metadata.get("training_history", []), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
