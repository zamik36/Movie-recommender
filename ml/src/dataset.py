import numpy as np
import torch
from torch.utils.data import Dataset


class SequenceDataset(Dataset):
    def __init__(self, features: np.ndarray, targets: np.ndarray):
        if features.ndim != 2:
            raise ValueError("features must have shape [samples, sequence_length]")
        if len(features) != len(targets):
            raise ValueError("features and targets must contain the same number of samples")
        self.features = torch.as_tensor(features, dtype=torch.long)
        self.targets = torch.as_tensor(targets, dtype=torch.long)

    def __len__(self) -> int:
        return len(self.targets)

    def __getitem__(self, index: int) -> tuple[torch.Tensor, torch.Tensor]:
        return self.features[index], self.targets[index]
