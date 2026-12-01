"""Distributed round adapters for the HarmoFGL v2 delivery."""
import io
from pathlib import Path
from uuid import UUID
from urllib.parse import urlsplit

import numpy as np
import pandas as pd
import torch
from torch import nn

from ..io import default_artifact_path, read_artifact_bytes, read_json, write_json
from .aggregation import aggregate_fedour, weighted_average
from .model import FedOURMLP


def build_model(features, classes):
    if classes not in (2, 4) or len(features) < 2:
        raise ValueError("HarmoFGL requires at least two features and two or four classes")
    model = FedOURMLP(len(features), rank=min(8, len(features) - 1))
    if classes == 4:
        model.head = nn.Linear(model.hidden_sizes[-1], classes)
    return model


def load_checkpoint(ref):
    return torch.load(io.BytesIO(read_artifact_bytes(ref)), map_location="cpu", weights_only=True)


def output_path(config, key, filename):
    path = Path(config.get("output", {}).get(key) or default_artifact_path(config, filename))
    path.parent.mkdir(parents=True, exist_ok=True)
    return path


class HarmoFGLTrainingPlugin:
    code = "HARMOFGL_MLP"

    def train(self, config):
        params = config["modelParameter"]
        dataset = config["input"]["dataset"]
        table = pd.read_csv(dataset["path"])
        labels = table.pop(dataset.get("labelColumn", "y"))
        if dataset.get("id") in table:
            table.pop(dataset["id"])
        features = list(table.columns)
        classes = int(params.get("numClasses", 2))
        if not len(table) or not labels.isin(range(classes)).all():
            raise ValueError("Expected nonempty numeric data with integer class labels")
        x = torch.tensor(table.to_numpy(dtype=np.float32))
        y = torch.tensor(labels.to_numpy(dtype=np.int64))
        seed = 2026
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
                optimizer.step()
                total += loss.item() * len(idx)
        weights = output_path(config, "weightArtifact", "model_state_dict.pt")
        torch.save(dict(schema=schema, state_dict=model.state_dict()), weights)
        write_json(output_path(config, "localUpdate", "local_update.json"),
                   dict(format="PYTORCH_STATE_DICT", weightArtifact=str(weights), train_size=len(x)))
        write_json(output_path(config, "metrics", "metrics.json"), dict(loss=total / (epochs * len(x)), samples=len(x)))


class HarmoFGLAggregationPlugin:
    code = "HARMOFGL_V2"

    def aggregate(self, config):
        states, counts, embeddings = {}, {}, {}
        schema = None
        for ref in config["input"]["updates"]:
            descriptor = read_json(ref)
            cid = str(UUID(descriptor["runtimeId"]))
            count = descriptor["train_size"]
            if cid in states or type(count) is not int or count <= 0:
                raise ValueError("Duplicate runtime or invalid sample count")
            weights = descriptor["weightArtifact"]
            origin, target = urlsplit(str(ref)), urlsplit(weights)
            if origin.scheme in ("http", "https") and (
                (origin.scheme, origin.netloc) != (target.scheme, target.netloc)
                or target.path.rsplit("/", 2)[0] != origin.path.rsplit("/", 2)[0]
                or target.path.rsplit("/", 1)[-1] != "content"
            ):
                raise ValueError("Expected weights on the managed update file service")
            checkpoint = load_checkpoint(weights)
            if schema is None:
                schema = checkpoint["schema"]
                features = schema["features"]
                model = build_model(features, schema["classes"])
                rng = np.random.default_rng(2026 + 777)
                probe = rng.normal(size=(64, len(features))).astype(np.float32)
                for name in schema["binaryFeatures"]:
                    probe[:, features.index(name)] = rng.integers(0, 2, size=len(probe))
                probes = torch.from_numpy(probe)
            if checkpoint["schema"] != schema:
                raise ValueError("Incompatible HarmoFGL participant feature schemas")
            states[cid] = checkpoint["state_dict"]
            counts[cid] = count
            model.load_state_dict(states[cid])
            with torch.no_grad():
                embeddings[cid] = model.functional_embedding(probes)
        if not states:
            raise ValueError("HarmoFGL requires participant updates")
        personal, _ = aggregate_fedour(states, counts, personal_keys=model.personal_keys(),
                                       coefficient_keys=model.coefficient_keys(), embeddings=embeddings,
                                       mode="fedpub", temperature=10., server_steps=0)
        weights = output_path(config, "weightArtifact", "global_model_state_dict.pt")
        torch.save(dict(schema=schema, state_dict=weighted_average(states, counts)), weights)
        for cid, state in personal.items():
            torch.save(dict(schema=schema, runtimeId=cid, state_dict=state), weights.parent / f"participant-{cid}.pt")
        write_json(output_path(config, "globalModel", "global_model.json"), dict(
            format="PYTORCH_STATE_DICT", weightArtifact=str(weights), participantRuntimeIds=sorted(personal),
            aggregationPlugin=self.code, train_size=sum(counts.values())))
