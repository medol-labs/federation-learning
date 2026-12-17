"""Optional reference trainer for the HarmoFGL v2 CSV example."""

import numpy as np
import pandas as pd
import torch
from torch import nn

from ..io import write_json
from .artifact_io import load_checkpoint, output_path
from .model import FedOURMLP


def build_model(features, classes):
    if classes not in (2, 4) or len(features) < 2:
        raise ValueError("HarmoFGL requires at least two features and two or four classes")
    model = FedOURMLP(len(features), rank=min(8, len(features) - 1))
    if classes == 4:
        model.head = nn.Linear(model.hidden_sizes[-1], classes)
    return model


class HarmoFGLTrainingPlugin:
    def initial_state(self, spec):
        schema = dict(features=spec["features"], classes=spec["classCount"], binaryFeatures=[])
        return dict(schema=schema, state_dict=build_model(schema["features"], schema["classes"]).state_dict())

    code = "HARMOFGL_MLP"

    def train(self, config):
        params = config["modelParameter"]
        dataset = config["input"]["dataset"]
        spec = params.get("modelInputConfig")
        if spec is not None:
            from ..mapped_inputs import labeled_table
            table, labels = labeled_table(dataset["path"], spec)
        else:
            table = pd.read_csv(dataset["path"])
            labels = table.pop(dataset.get("labelColumn", "y"))
            if dataset.get("id") in table:
                table.pop(dataset["id"])
        features = list(table.columns)
        classes = spec["classCount"] if spec else int(params.get("numClasses", 2))
        if not len(table) or not labels.isin(range(classes)).all():
            raise ValueError("Expected nonempty numeric data with integer class labels")
        x = torch.tensor(table.to_numpy(dtype=np.float32))
        y = torch.tensor(labels.to_numpy(dtype=np.int64))
        seed = int(params.get("initialSeed", 2026))
        torch.manual_seed(seed)
        model = build_model(features, classes)
        binary_features = list(params.get("binaryFeatures", []))
        if len(set(binary_features)) != len(binary_features) or not set(binary_features) <= set(features):
            raise ValueError("Invalid binary probe features")
        schema = dict(features=features, classes=classes, binaryFeatures=binary_features)
        base = config["input"].get("personalizedBaseModel") or config["input"].get("globalModel")
        if base:
            checkpoint = load_checkpoint(base)
            owner = checkpoint.get("runtimeId")
            if config["input"].get("personalizedBaseModel"):
                if owner is None or owner != params.get("runtimeId"):
                    raise ValueError("Personalized checkpoint does not belong to the executing runtime")
            elif owner is not None:
                raise ValueError("Expected a public global checkpoint")
            if checkpoint["schema"] != schema:
                raise ValueError("HarmoFGL checkpoint and local feature schema differ")
            model.load_state_dict(checkpoint["state_dict"])
        optimizer = torch.optim.Adam(model.parameters(), lr=float(params.get("learningRate", .001)), weight_decay=.0001)
        epochs, batch = int(params.get("epochs", 1)), int(params.get("batchSize", 32))
        if min(epochs, batch) < 1:
            raise ValueError("epochs and batchSize must be positive")
        # Optional federation-wide class weights must be identical across participants.
        class_weights = torch.tensor(params.get("classWeights", [1.] * classes), dtype=torch.float32)
        if class_weights.shape != (classes,) or not torch.isfinite(class_weights).all() or not (class_weights > 0).all():
            raise ValueError("Expected one positive finite training weight per class")
        criterion = (nn.BCEWithLogitsLoss(pos_weight=class_weights[1] / class_weights[0]) if classes == 2
                     else nn.CrossEntropyLoss(weight=class_weights))
        torch.manual_seed(seed + int(config.get("roundId", 1)))
        total = 0.
        for _ in range(epochs):
            for idx in torch.randperm(len(x)).split(batch):
                optimizer.zero_grad()
                out = model(x[idx])
                logits = out["logits"]
                loss = criterion(logits, y[idx].float() if classes == 2 else y[idx])
                loss = loss + .001 * model.regularization(out, compute_hsic=False)["sparsity"]
                if not torch.isfinite(loss):
                    raise ValueError("Nonfinite HarmoFGL training loss")
                loss.backward()
                from ...training_options import clip_gradients
                clip_gradients(model, params)
                optimizer.step()
                total += loss.item() * len(idx)
        weights = output_path(config, "weightArtifact", "model_state_dict.pt")
        torch.save(dict(schema=schema, state_dict=model.state_dict()), weights)
        write_json(output_path(config, "localUpdate", "local_update.json"),
                   dict(format="PYTORCH_STATE_DICT", weightArtifact=str(weights), train_size=len(x)))
        write_json(output_path(config, "metrics", "metrics.json"), dict(loss=total / (epochs * len(x)), samples=len(x)))
