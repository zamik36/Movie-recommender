import json

import numpy as np
import onnxruntime as ort
import torch

from .config import ARTIFACTS_DIR, PROCESSED_DIR, read_json, write_json
from .metrics import top_k_indices
from .model import LSTMSequenceRecommender


def validate_onnx(samples: int = 16) -> dict:
    metadata = read_json(ARTIFACTS_DIR / "metadata.json")
    test = np.load(PROCESSED_DIR / "test.npz")
    features = test["x"][:samples].astype(np.int64)

    checkpoint = torch.load(ARTIFACTS_DIR / "model.pt", map_location="cpu")
    model = LSTMSequenceRecommender(
        num_movies=metadata["num_movies"],
        embedding_dim=metadata["embedding_dim"],
        hidden_size=metadata["hidden_size"],
        num_layers=metadata["num_layers"],
        dropout=metadata["dropout"],
    )
    model.load_state_dict(checkpoint["model_state_dict"])
    model.eval()

    with torch.no_grad():
        torch_logits = model(torch.as_tensor(features, dtype=torch.long)).numpy()

    session = ort.InferenceSession(str(ARTIFACTS_DIR / "model.onnx"), providers=["CPUExecutionProvider"])
    onnx_logits = session.run([metadata["output_name"]], {metadata["input_name"]: features})[0]

    torch_top = top_k_indices(torch_logits, metadata["top_k"])
    onnx_top = top_k_indices(onnx_logits, metadata["top_k"])
    exact_top_k_match_rate = float(np.mean([set(a.tolist()) == set(b.tolist()) for a, b in zip(torch_top, onnx_top)]))
    max_abs_diff = float(np.max(np.abs(torch_logits - onnx_logits)))

    result = {
        "samples": int(len(features)),
        "max_abs_diff": max_abs_diff,
        "exact_top_k_match_rate": exact_top_k_match_rate,
        "passed": bool(max_abs_diff < 1e-3 or exact_top_k_match_rate >= 0.95),
    }
    write_json(ARTIFACTS_DIR / "onnx_validation_report.json", result)
    return result


def main() -> None:
    result = validate_onnx()
    print(json.dumps(result, ensure_ascii=False, indent=2))
    if not result["passed"]:
        raise SystemExit("ONNX validation failed")


if __name__ == "__main__":
    main()
