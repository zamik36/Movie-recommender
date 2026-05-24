import torch

from src.model import LSTMSequenceRecommender


def test_model_output_shape():
    model = LSTMSequenceRecommender(num_movies=10, embedding_dim=8, hidden_size=8)
    logits = model(torch.ones((4, 5), dtype=torch.long))

    assert logits.shape == (4, 11)
