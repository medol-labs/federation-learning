"""Shared sufficient statistics for classification and binary-mask holdouts."""
import hashlib
import io
from pathlib import Path


def dataset_digest(path):
    path = Path(path)
    if path.is_file():
        with path.open("rb") as stream:
            return hashlib.file_digest(stream, "sha256").hexdigest()
    digest = hashlib.sha256()
    for item in sorted(path.rglob("*")):
        if item.is_symlink():
            raise ValueError("Validation folders cannot contain symbolic links")
        if item.is_file():
            digest.update(item.relative_to(path).as_posix().encode() + b"\0")
            digest.update(bytes.fromhex(dataset_digest(item)))
    return digest.hexdigest()


class Statistics:
    def __init__(self, task, classes):
        import torch
        self.task = task
        self.classes = classes
        self.tp, self.fp, self.fn = torch.zeros(3, classes, dtype=torch.long)
        self.samples = self.correct = self.pixels = 0

    def add(self, scores, labels):
        import torch
        if not torch.isfinite(scores).all():
            raise ValueError("Non-finite validation scores")
        self.samples += len(labels)
        if self.task == "SEGMENTATION":
            if scores.shape != labels.shape:
                raise ValueError("Predicted mask dimensions differ from labels")
            pred, truth = scores.ge(0).reshape(-1, 1), labels.bool().reshape(-1, 1)
            self.pixels += truth.numel()
        elif self.task == "MULTILABEL_CLASSIFICATION":
            if scores.shape != labels.shape or scores.ndim != 2 or scores.size(1) != self.classes:
                raise ValueError("Multilabel output dimensions differ from labels")
            pred, truth = scores.ge(0), labels.bool()
        else:
            if scores.shape != (len(labels), self.classes) or labels.ndim != 1:
                raise ValueError("Classification output dimensions differ from labels")
            pred = torch.nn.functional.one_hot(scores.argmax(1), self.classes).bool()
            truth = torch.nn.functional.one_hot(labels.long(), self.classes).bool()
        self.correct += int((pred == truth).all(1).sum())
        self.tp += (pred & truth).sum(0)
        self.fp += (pred & ~truth).sum(0)
        self.fn += (~pred & truth).sum(0)

    def result(self):
        from .federated_evaluation import summarize
        counts = [v.tolist() for v in (self.tp, self.fp, self.fn)]
        if self.task == "BINARY_CLASSIFICATION":
            counts = [[v[1]] for v in counts]
        result = summarize(self.task, self.samples, self.correct, self.pixels, *counts)
        return result


def evaluate_network(entry, task, spec, raw, config, root):
    import torch
    from .plugins.registry import get_model_plugin
    from .plugins.input_layouts import IMAGE_LAYOUTS
    from .plugins.mapped_inputs import image_dataset, labeled_table, mask_dataset, graph_data
    from torch.utils.data import DataLoader

    layout = entry.input_layout
    plugin = get_model_plugin(entry.code)
    checkpoint = torch.load(io.BytesIO(raw), map_location="cpu", weights_only=True)
    classes = spec.get("classCount") or len(spec.get("classes", []))
    if layout == "mlp-v1":
        from .plugins.harmofgl.runtime import build_model
        if checkpoint["schema"]["features"] != spec["features"] or checkpoint["schema"]["classes"] != classes:
            raise ValueError("MLP validation schema differs from checkpoint")
        model = build_model(spec["features"], classes)
    elif layout == "bilstm-v1":
        classes = 3
        model = None
    elif layout == "text-v1":
        from transformers import AutoTokenizer
        directory = root / config["pretrainedDirectory"]
        if not directory.is_dir():
            raise ValueError("Expected local pretrained model and tokenizer")
        model = plugin.evaluation_network(directory, classes)
        tokenizer = AutoTokenizer.from_pretrained(str(directory), local_files_only=True)
    else:
        model = plugin.build_network(spec)
    stats = Statistics(task, 1 if task == "SEGMENTATION" else classes)
    if model is not None:
        model.load_state_dict(checkpoint.get("state_dict", checkpoint))
        model.eval()
    shards = config.get("shards", [config])
    if not shards or len({s["sha256"] for s in shards}) != len(shards) or not config["version"].strip():
        raise ValueError("Expected distinct validation shards and a version")
    with torch.inference_mode():
        for shard in shards:
            path = root / shard["file"]
            if dataset_digest(path) != shard["sha256"]:
                raise ValueError("Invalid validation dataset SHA-256")
            if layout in ("mlp-v1", "tabnet-v1"):
                x, y = labeled_table(path, spec)
                for start in range(0, len(y), 128):
                    output = model(torch.tensor(x.iloc[start:start+128].to_numpy(), dtype=torch.float32))
                    stats.add(output["logits"] if layout == "mlp-v1" else output[0],
                              torch.tensor(y.iloc[start:start+128].to_numpy()))
            elif layout == "text-v1":
                from .plugins.mapped_inputs import text_dataset
                for ids, mask, labels in DataLoader(text_dataset(path, spec, tokenizer, False), batch_size=8):
                    output = model(ids, mask)
                    stats.add(getattr(output, "logits", output), labels)
            elif layout in IMAGE_LAYOUTS:
                for x, y in DataLoader(image_dataset(path, spec, False), batch_size=8):
                    stats.add(model(x), y)
            elif layout.startswith("segmentation-"):
                dim = 2 if layout == "segmentation-2d-v1" else 3
                for x, y in DataLoader(mask_dataset(path, spec, dim), batch_size=1):
                    output = model(x)
                    stats.add(output.squeeze(1) - .5 if dim == 2 else output, y)
            elif layout == "graph-v1":
                data = graph_data(path, spec)
                for x, adj, y in zip(data["x"], data["adj"], data["y"], strict=True):
                    output = model(torch.tensor(adj.toarray()), torch.tensor(x))
                    stats.add(output.reshape(1, -1), torch.tensor([y]))
            elif layout == "bilstm-v1":
                import pandas as pd
                frame = pd.read_csv(path)
                model, inputs, _ = plugin.prepare(frame, dict(config["sequenceContract"], mappedChannels=spec["channels"]))
                model.load_state_dict(checkpoint.get("state_dict", checkpoint))
                labels = frame[spec["label"]]
                if not labels.isin(range(classes)).all():
                    raise ValueError("Invalid BiLSTM labels")
                stats.add(model.eval()(*inputs), torch.tensor(labels.to_numpy()))
            else:
                raise ValueError(f"No validation reader for {layout}")
    digest = shards[0]["sha256"] if len(shards) == 1 else hashlib.sha256(
        b"".join(bytes.fromhex(s["sha256"]) for s in shards)).hexdigest()
    return dict(stats.result(), validationDatasetDigest=digest, validationDatasetVersion=config["version"])
