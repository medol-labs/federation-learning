"""Clinical recurrent architectures trained one federated round at a time."""
import io
from pathlib import Path

import pandas as pd
import torch
from torch import nn
from torch.nn.utils.rnn import pack_padded_sequence
from torch.utils.data import DataLoader, TensorDataset

from ..device import resolve_torch_device
from .io import default_artifact_path, read_artifact_bytes, read_json, write_json


ELECTROLYTES = ("potassium", "chloride", "previous_sodium", "glucose", "magnesium",
                "urea_nitrogen", "calcium_total", "bicarbonate", "saline_volume_ml_proxy", "fluid_net_ml_proxy")
TRAJECTORY = ("scr", "scr_to_index_h", "scr_interval_h", "scr_delta_from_latest")


class MedicalLSTM(nn.Module):
    def __init__(self):
        super().__init__()
        self.lstm = nn.LSTM(10, 64, 2, batch_first=True, bidirectional=True)
        self.fc = nn.Linear(128, 3)

    def forward(self, sequence, observed):
        output, _ = self.lstm(sequence)
        valid = observed.any(dim=-1, keepdim=True)
        return self.fc((output * valid).sum(1) / valid.sum(1).clamp_min(1))


class AkiSequence(nn.Module):
    def __init__(self, kind, static_count):
        super().__init__()
        self.encoder = (nn.LSTM if kind == "LSTM" else nn.GRU)(8, 32, batch_first=True)
        self.head = nn.Sequential(nn.Linear(32 + 2 * static_count, 32), nn.ReLU(),
                                  nn.Dropout(0.12), nn.Linear(32, 1))

    def forward(self, sequence, static, lengths):
        packed = pack_padded_sequence(sequence, lengths.cpu(), batch_first=True, enforce_sorted=False)
        _, hidden = self.encoder(packed)
        if isinstance(hidden, tuple):
            hidden = hidden[0]
        return self.head(torch.cat((hidden[-1], static), dim=1)).squeeze(1)


def columns(frame, names):
    missing = set(names) - set(frame.columns)
    if missing:
        raise ValueError(f"Missing clinical input columns: {sorted(missing)}")
    result = torch.from_numpy(frame[names].to_numpy(dtype="float32", copy=True))
    if result.isinf().any():
        raise ValueError("Clinical input contains infinity")
    return result


class ClinicalPlugin:
    kind = None

    def train(self, config):
        source = config["input"]["dataset"]
        path = Path(source["path"])
        contract = read_json(str(path) + ".schema.json")
        if contract.get("modelPlugin") != self.code:
            raise ValueError("Dataset contract does not match modelPlugin")
        frame = pd.read_csv(path)
        label = source.get("labelColumn") or "y"
        if label in contract.get("staticFeatures", ()):
            raise ValueError("Label column cannot be a static feature")
        y = columns(frame, [label]).flatten()
        nclasses = 2 if self.kind else 3
        if not len(y) or not ((y == y.long()) & (y >= 0) & (y < nclasses)).all():
            raise ValueError("Invalid or empty clinical labels")
        params = config.get("modelParameter", {})
        device = resolve_torch_device(params, torch)
        owner = config["input"].get("personalizedBaseModel")
        artifact = owner or config["input"].get("globalModel")
        checkpoint = None
        if artifact and not artifact.startswith("builtin://"):
            if artifact.endswith(".json"):
                artifact = read_json(artifact)["weightArtifact"]
            checkpoint = torch.load(io.BytesIO(read_artifact_bytes(artifact)), weights_only=True, map_location="cpu")
            if owner and (not params.get("runtimeId") or checkpoint.get("runtimeId") != params["runtimeId"]):
                raise ValueError("Checkpoint belongs to a different participant")
        # All participants start from the same weights, including builtin round one.
        with torch.random.fork_rng(devices=[]):
            torch.manual_seed(int(params.get("initialSeed", 711)))
            model, inputs, loss_fn = self.prepare(frame, contract)
        if checkpoint is not None:
            if self.kind and self.kind in checkpoint:
                entry = checkpoint[self.kind]
                if entry["stats"] != contract["stats"]:
                    raise ValueError("AKI preprocessing statistics differ from the initial model")
                checkpoint = entry["weights"]
            model.load_state_dict(checkpoint.get("state_dict", checkpoint), strict=True)
        model.to(device)
        loss_fn.to(device)
        optimizer_cls = torch.optim.AdamW if self.kind else torch.optim.Adam
        optimizer = optimizer_cls(model.parameters(), lr=float(params.get("learningRate", .002 if self.kind else .001)),
                                  weight_decay=.002 if self.kind else 0)
        loader = DataLoader(TensorDataset(*inputs, y if self.kind else y.long()),
                            batch_size=int(params.get("batchSize", 64)), shuffle=True)
        epochs = int(params.get("epochs", 1))
        if epochs < 1:
            raise ValueError("epochs must be positive")
        for _ in range(epochs):
            loss_sum = 0.
            for *xs, target in loader:
                optimizer.zero_grad()
                loss = loss_fn(model(*(x.to(device) for x in xs)), target.to(device))
                loss.backward()
                optimizer.step()
                loss_sum += loss.item() * len(target)
        output = config.get("output", {})

        def destination(key, filename):
            path = Path(output.get(key) or default_artifact_path(config, filename))
            path.parent.mkdir(parents=True, exist_ok=True)
            return str(path)

        weight = destination("weightArtifact", "model_state_dict.pt")
        state = model.cpu().state_dict()
        torch.save(state, weight)
        if output.get("modelArtifact"):
            torch.save(state, destination("modelArtifact", "model.pt"))
        write_json(destination("localUpdate", "local_update.json"),
                   dict(format="PYTORCH_STATE_DICT", weightArtifact=weight, modelPlugin=self.code, train_size=len(y)))
        write_json(destination("metrics", "metrics.json"), dict(samples=len(y), loss=loss_sum / len(y)))


class ElectrolytePlugin(ClinicalPlugin):
    code = "PYTORCH_ELECTROLYTE_BILSTM"

    def prepare(self, frame, contract):
        hours, target = contract["windowHours"], contract["target"]
        if hours not in (12, 24) or target not in ("Na", "K"):
            raise ValueError("Expected Na/K and a 12/24 hour window")
        names = [f"{feature}_{t}" for t in range(hours) for feature in ELECTROLYTES]
        x = columns(frame, names).reshape(-1, hours, 10)
        mask = torch.isfinite(x)
        weights = [5., 1., 10.] if target == "K" else [3., 1., 2.]
        return MedicalLSTM(), (x.nan_to_num(), mask), nn.CrossEntropyLoss(weight=torch.tensor(weights))


class AkiLstmPlugin(ClinicalPlugin):
    code = "PYTORCH_AKI_LSTM"
    kind = "LSTM"

    def prepare(self, frame, contract):
        names = contract["staticFeatures"]
        if not isinstance(names, list) or not names or len(set(names)) != len(names):
            raise ValueError("Expected ordered distinct staticFeatures")
        seq = columns(frame, [f"{f}_{t}" for t in range(6) for f in TRAJECTORY]).reshape(-1, 6, 4)
        static = columns(frame, names)
        valid = torch.isfinite(seq[:, :, 0])
        lengths = valid.sum(1)
        if (lengths == 0).any() or (valid[:, :-1] & ~valid[:, 1:]).any():
            raise ValueError("Expected nonempty, left-padded AKI trajectories")
        sm, sd, tm, td = contract["stats"]

        def encode(x, mean, std):
            mean, std = torch.tensor(mean), torch.tensor(std)
            if (mean.shape != (x.shape[-1],) or std.shape != mean.shape or not torch.isfinite(mean).all()
                    or not torch.isfinite(std).all() or (std <= 0).any()):
                raise ValueError("Invalid fixed AKI normalization statistics")
            return torch.cat((((x - mean) / std).clamp(-8, 8).nan_to_num(), torch.isfinite(x)), dim=-1)

        seq = encode(seq, sm, sd)
        # pack_padded_sequence expects valid observations first, in chronological order.
        indices = (torch.arange(6)[None, :] + 6 - lengths[:, None]).clamp_max(5)
        seq = seq.gather(1, indices.unsqueeze(-1).expand_as(seq))
        return AkiSequence(self.kind, len(names)), (seq, encode(static, tm, td), lengths), nn.BCEWithLogitsLoss()


class AkiGruPlugin(AkiLstmPlugin):
    code = "PYTORCH_AKI_GRU"
    kind = "GRU"
