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


class MedicalLSTM(nn.Module):
    def __init__(self):
        super().__init__()
        self.lstm = nn.LSTM(10, 64, 2, batch_first=True, bidirectional=True)
        self.fc = nn.Linear(128, 3)

    def forward(self, sequence, observed):
        output, _ = self.lstm(sequence)
        valid = observed.any(dim=-1, keepdim=True)
        return self.fc((output * valid).sum(1) / valid.sum(1).clamp_min(1))


class SequenceClassifier(nn.Module):
    def __init__(self, kind, static_count, channel_count, architecture=None):
        super().__init__()
        cfg = architecture or {}
        width, head = cfg.get("hiddenSize", 32), cfg.get("headSize", 32)
        self.directions = 2 if cfg.get("bidirectional") else 1
        self.encoder = (nn.LSTM if kind == "LSTM" else nn.GRU)(
            2 * channel_count, width, num_layers=cfg.get("numLayers", 1),
            batch_first=True, bidirectional=self.directions == 2)
        self.head = nn.Sequential(nn.Linear(width * self.directions + 2 * static_count, head), nn.ReLU(),
                                  nn.Dropout(cfg.get("dropout", .12)), nn.Linear(head, 1))

    def forward(self, sequence, static, lengths):
        packed = pack_padded_sequence(sequence, lengths.cpu(), batch_first=True, enforce_sorted=False)
        _, hidden = self.encoder(packed)
        if isinstance(hidden, tuple):
            hidden = hidden[0]
        last = hidden[-self.directions:].transpose(0, 1).flatten(1)
        return self.head(torch.cat((last, static), dim=1)).squeeze(1)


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
        mapping = config.get("modelParameter", {}).get("modelInputConfig")
        if self.kind and mapping and "preprocessing" in mapping:
            from ..preprocessing import sequence_contract
            contract = sequence_contract(mapping)
        else:
            contract = read_json(str(path) + ".schema.json")
        contract.pop("mappedChannels", None)  # Only the dispatched plan may override the column mapping.
        if self.kind:
            if not isinstance(contract.get("staticFeatures"), list) or not isinstance(contract.get("stats"), list) or len(contract["stats"]) != 4:
                raise ValueError("Sequence dataset requires staticFeatures and four normalization arrays")
        elif not {"windowHours", "target"} <= contract.keys():
            raise ValueError("BiLSTM dataset requires windowHours and target")
        frame = pd.read_csv(path)
        if mapping is not None:
            keys = {"channels", "staticFields", "label"} if self.kind else {"channels", "label"}
            if not isinstance(mapping, dict) or set(mapping) - {"taskType", "preprocessing", "binaryOptions",
                                                              "trainingOptions", "modelArchitectureConfig"} != keys:
                raise ValueError("Unsupported modelInputConfig")
            channels, static, label = mapping["channels"], mapping.get("staticFields", []), mapping["label"]
            if (not isinstance(channels, list) or not channels
                    or any(not isinstance(c, list) or not c for c in channels)
                    or len({len(c) for c in channels}) != 1 or not isinstance(static, list)):
                raise ValueError("Expected nonempty ordered channels of equal length and a static field list")
            fields = [f for channel in channels for f in channel] + static + [label]
            if not all(isinstance(f, str) and f.strip() for f in fields) or len(set(fields)) != len(fields):
                raise ValueError("Mapped columns must be distinct nonempty names")
            if self.kind and static != contract["staticFeatures"]:
                raise ValueError("Static field order differs from the dataset normalization contract")
            contract = {**contract, "mappedChannels": channels, "architecture": mapping.get("modelArchitectureConfig")}
        else:
            if self.kind:
                raise ValueError("Sequence classifiers require modelInputConfig")
            label = source.get("labelColumn") or "y"
        if label in contract.get("staticFeatures", ()):
            raise ValueError("Label column cannot be a static feature")
        y = columns(frame, [label]).flatten()
        nclasses = 2 if self.kind else 3
        if not len(y) or not ((y == y.long()) & (y >= 0) & (y < nclasses)).all():
            raise ValueError("Invalid or empty clinical labels")
        self.fit(config, frame, contract, y)

    def fit(self, config, frame, contract, y):
        params = config.get("modelParameter", {})
        options = (params.get("modelInputConfig") or {}).get("binaryOptions", {})
        if options:
            from jsonschema import validate
            from .input_layouts import INPUT_LAYOUTS
            validate(options, INPUT_LAYOUTS["sequence-classifier-v1"]["schema"]["properties"]["binaryOptions"])
            if self.kind not in ("LSTM", "GRU"):
                raise ValueError("Unsupported binaryOptions")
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
            if self.kind in ("LSTM", "GRU") and self.kind in checkpoint:
                entry = checkpoint[self.kind]
                if entry["stats"] != contract["stats"]:
                    raise ValueError("Sequence preprocessing statistics differ from the initial model")
                checkpoint = entry["weights"]
            model.load_state_dict(checkpoint.get("state_dict", checkpoint), strict=True)
        if "positiveWeight" in options:
            loss_fn = nn.BCEWithLogitsLoss(pos_weight=torch.tensor(float(options["positiveWeight"])))
        model.to(device)
        loss_fn.to(device)
        use_adamw = self.kind in ("LSTM", "GRU")
        optimizer_cls = torch.optim.AdamW if use_adamw else torch.optim.Adam
        training = (params.get("modelInputConfig") or {}).get("trainingOptions", {})
        optimizer = optimizer_cls(model.parameters(), lr=float(params.get("learningRate", .002 if self.kind else .001)),
                                  weight_decay=training.get("weightDecay", .002 if use_adamw else 0))
        scheduler = (torch.optim.lr_scheduler.StepLR(optimizer, training["lrStepSize"], gamma=training["lrGamma"])
                     if "lrStepSize" in training else None)
        generator = None
        if "randomSeed" in options:
            seed = int(options["randomSeed"])
            torch.manual_seed(seed)
            generator = torch.Generator().manual_seed(seed)
        sampler = None
        if options.get("samplingStrategy") == "BALANCED":
            counts = torch.bincount(y.long(), minlength=2)
            if not counts.all():
                raise ValueError("Balanced sampling requires both classes at this participant")
            sampler = torch.utils.data.WeightedRandomSampler(
                counts.double().reciprocal()[y.long()], len(y), replacement=True, generator=generator)
        loader = DataLoader(TensorDataset(*inputs, y if self.kind else y.long()),
                            batch_size=int(params.get("batchSize", 64)), shuffle=sampler is None,
                            sampler=sampler, generator=generator)
        epochs = int(params.get("epochs", 1))
        if epochs < 1:
            raise ValueError("epochs must be positive")
        for _ in range(epochs):
            loss_sum = 0.
            for *xs, target in loader:
                optimizer.zero_grad()
                loss = loss_fn(model(*(x.to(device) for x in xs)), target.to(device))
                loss.backward()
                from ..training_options import clip_gradients
                clip_gradients(model, params)
                optimizer.step()
                loss_sum += loss.item() * len(target)
            if scheduler:
                scheduler.step()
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
    def initial_state(self, spec):
        return MedicalLSTM().state_dict()

    code = "PYTORCH_ELECTROLYTE_BILSTM"

    def prepare(self, frame, contract):
        hours, target = contract["windowHours"], contract["target"]
        if hours not in (12, 24) or target not in ("Na", "K"):
            raise ValueError("Expected Na/K and a 12/24 hour window")
        names = [f"{feature}_{t}" for t in range(hours) for feature in ELECTROLYTES]
        if "mappedChannels" in contract:
            channels = contract["mappedChannels"]
            if len(channels) != 10 or len(channels[0]) != hours:
                raise ValueError("BiLSTM channels must match the ten inputs and sidecar windowHours")
            names = [field for step in zip(*channels) for field in step]
        x = columns(frame, names).reshape(-1, hours, 10)
        mask = torch.isfinite(x)
        weights = [5., 1., 10.] if target == "K" else [3., 1., 2.]
        return MedicalLSTM(), (x.nan_to_num(), mask), nn.CrossEntropyLoss(weight=torch.tensor(weights))


class LstmClassifierPlugin(ClinicalPlugin):
    def initial_state(self, spec):
        return SequenceClassifier(self.kind, len(spec["staticFields"]), len(spec["channels"]),
                                  spec.get("modelArchitectureConfig")).state_dict()

    code = "PYTORCH_LSTM_CLASSIFIER"
    kind = "LSTM"

    def prepare(self, frame, contract):
        names = contract["staticFeatures"]
        if not isinstance(names, list) or len(set(names)) != len(names):
            raise ValueError("Expected ordered distinct staticFeatures")
        channels = contract["mappedChannels"]
        steps = len(channels[0])
        seq = columns(frame, [name for step in zip(*channels) for name in step]).reshape(len(frame), steps, len(channels))
        static = columns(frame, names)
        valid = torch.isfinite(seq[:, :, 0])
        lengths = valid.sum(1)
        if (lengths == 0).any() or (valid[:, :-1] & ~valid[:, 1:]).any():
            raise ValueError("Expected nonempty, left-padded sequences")
        sm, sd, tm, td = contract["stats"]

        def encode(x, mean, std):
            mean, std = torch.tensor(mean), torch.tensor(std)
            if (mean.shape != (x.shape[-1],) or std.shape != mean.shape or not torch.isfinite(mean).all()
                    or not torch.isfinite(std).all() or (std <= 0).any()):
                raise ValueError("Invalid sequence normalization statistics")
            return torch.cat((((x - mean) / std).clamp(-8, 8).nan_to_num(), torch.isfinite(x)), dim=-1)

        seq = encode(seq, sm, sd)
        # pack_padded_sequence expects valid observations first, in chronological order.
        indices = (torch.arange(steps)[None, :] + steps - lengths[:, None]).clamp_max(steps - 1)
        seq = seq.gather(1, indices.unsqueeze(-1).expand_as(seq))
        model = SequenceClassifier(self.kind, len(names), len(channels), contract.get("architecture"))
        return model, (seq, encode(static, tm, td), lengths), nn.BCEWithLogitsLoss()


class GruClassifierPlugin(LstmClassifierPlugin):
    code = "PYTORCH_GRU_CLASSIFIER"
    kind = "GRU"
