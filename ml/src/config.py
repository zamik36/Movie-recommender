from dataclasses import asdict, dataclass
from pathlib import Path
import json


ROOT_DIR = Path(__file__).resolve().parents[1]
DATA_DIR = ROOT_DIR / "data"
RAW_DIR = DATA_DIR / "raw"
PROCESSED_DIR = DATA_DIR / "processed"
ARTIFACTS_DIR = ROOT_DIR / "artifacts"


@dataclass(frozen=True)
class TrainingConfig:
    dataset_name: str = "ml-latest-small"
    sequence_length: int = 20
    min_user_interactions: int = 5
    min_movie_interactions: int = 2
    embedding_dim: int = 128
    hidden_size: int = 128
    num_layers: int = 1
    dropout: float = 0.2
    batch_size: int = 128
    learning_rate: float = 0.001
    epochs: int = 3
    top_k: int = 10
    random_seed: int = 42
    input_name: str = "input_ids"
    output_name: str = "logits"

    def to_dict(self) -> dict:
        return asdict(self)


def ensure_dirs() -> None:
    for path in (RAW_DIR, PROCESSED_DIR, ARTIFACTS_DIR):
        path.mkdir(parents=True, exist_ok=True)


def write_json(path: Path, data: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")


def read_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))
