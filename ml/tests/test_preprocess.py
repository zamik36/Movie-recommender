import numpy as np
import pandas as pd

from src.preprocess import build_movie_mappings, pad_left, temporal_split


def test_movie_mapping_reserves_zero_for_padding():
    encoder, decoder = build_movie_mappings([10, 20, 10])

    assert set(encoder.values()) == {1, 2}
    assert "0" not in decoder
    assert decoder[str(encoder["10"])] == 10


def test_pad_left_keeps_fixed_sequence_length():
    assert pad_left([1, 2, 3], 5) == [0, 0, 1, 2, 3]
    assert pad_left([1, 2, 3, 4], 2) == [3, 4]


def test_temporal_split_preserves_last_items():
    histories = {1: [1, 2, 3, 4, 5], 2: [6, 7, 8, 9]}
    splits = temporal_split(histories, sequence_length=3)

    assert splits["val"][1].tolist() == [4, 8]
    assert splits["test"][1].tolist() == [5, 9]
    assert all(features.shape[1] == 3 for features, _ in splits.values())
