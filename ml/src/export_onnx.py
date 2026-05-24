import torch

from .config import ARTIFACTS_DIR, read_json
from .model import LSTMSequenceRecommender


def export_onnx() -> None:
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
    model.eval()

    dummy_input = torch.randint(
        low=1,
        high=max(2, metadata["num_movies"]),
        size=(1, metadata["sequence_length"]),
        dtype=torch.long,
    )
    torch.onnx.export(
        model,
        dummy_input,
        ARTIFACTS_DIR / "model.onnx",
        input_names=[metadata["input_name"]],
        output_names=[metadata["output_name"]],
        dynamic_axes={
            metadata["input_name"]: {0: "batch_size"},
            metadata["output_name"]: {0: "batch_size"},
        },
        opset_version=17,
        dynamo=False,
    )
    print(f"Exported: {ARTIFACTS_DIR / 'model.onnx'}")


if __name__ == "__main__":
    export_onnx()
