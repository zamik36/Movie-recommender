import json

import numpy as np
import torch
from torch.utils.data import DataLoader

from .config import ARTIFACTS_DIR, PROCESSED_DIR, read_json, write_json
from .dataset import SequenceDataset
from .model import LSTMSequenceRecommender
from .train import evaluate_model


def evaluate() -> dict:
    metadata = read_json(ARTIFACTS_DIR / "metadata.json")
    checkpoint = torch.load(ARTIFACTS_DIR / "model.pt", map_location="cpu")
    model = LSTMSequenceRecommender(
        num_movies=metadata["num_movies"],
        embedding_dim=metadata["embedding_dim"],
        hidden_size=metadata["hidden_size"],
        num_layers=metadata["num_layers"],
        dropout=metadata["dropout"],
    )
    model.load_state_dict(checkpoint["model_state_dict"])

    report = {
        "model": {
            "model_type": metadata["model_type"],
            "sequence_length": metadata["sequence_length"],
            "embedding_dim": metadata["embedding_dim"],
            "hidden_size": metadata["hidden_size"],
            "num_layers": metadata["num_layers"],
            "num_movies": metadata["num_movies"],
        },
        "dataset": {
            "dataset_name": metadata["dataset_name"],
            "num_users": metadata["num_users"],
            "num_ratings": metadata["num_ratings"],
            "splits": metadata["splits"],
        },
        "metrics": {},
    }

    for split in ("val", "test"):
        data = np.load(PROCESSED_DIR / f"{split}.npz")
        loader = DataLoader(SequenceDataset(data["x"], data["y"]), batch_size=metadata["batch_size"])
        report["metrics"][split] = evaluate_model(model, loader, metadata["top_k"], torch.device("cpu"))

    write_json(ARTIFACTS_DIR / "evaluation_report.json", report)
    return report


def main() -> None:
    print(json.dumps(evaluate(), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
