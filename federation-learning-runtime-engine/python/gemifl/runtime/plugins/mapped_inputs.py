"""Input adapters shared by configured training and validation splits."""
import json
from types import SimpleNamespace

import pandas as pd

from .input_layouts import IMAGE_LAYOUTS


def labeled_table(path, spec):
    frame = pd.read_csv(path, sep=spec.get("delimiter", ","))
    fields = spec.get("features") or spec["textFields"]
    label = spec["label"]
    if label in fields or len(set(fields)) != len(fields):
        raise ValueError("Input fields must be distinct from the label")
    if not set(fields + [label]) <= set(frame.columns):
        raise ValueError("Missing configured columns in dataset")
    y = frame[label]
    if frame.empty or not y.isin(range(spec.get("classCount", 2))).all():
        raise ValueError("Expected nonempty data with zero-based integer labels")
    inputs = frame[fields]
    if "preprocessing" in spec:
        from ..preprocessing import standardize_table
        inputs = standardize_table(inputs, spec)
    return inputs, y.astype("int64")


def image_dataset(path, spec, training):
    from torchvision import datasets, transforms

    steps = [transforms.Resize((spec["imageSize"], spec["imageSize"]))]
    if training:
        steps.append(transforms.RandomHorizontalFlip())
    steps.extend([transforms.ToTensor(), transforms.Normalize(spec["mean"], spec["std"])])
    data = datasets.ImageFolder(path, transform=transforms.Compose(steps))
    classes = spec["classes"]
    if set(classes) != set(data.classes) or len(classes) != len(data.classes):
        raise ValueError("ImageFolder classes must match the configured classes")
    # ImageFolder sorts folders alphabetically. Keep the model's declared class order.
    index = {name: i for i, name in enumerate(classes)}
    data.imgs = data.samples = [(file, index[data.classes[i]]) for file, i in data.samples]
    data.targets = [i for _, i in data.samples]
    data.classes, data.class_to_idx = classes, index
    return data


def text_dataset(path, spec, tokenizer, one_hot):
    import torch
    from torch.utils.data import TensorDataset

    table, y = labeled_table(path, spec)
    if table.isna().any().any():
        raise ValueError("Missing text input")
    texts = table.astype(str).agg(" ".join, axis=1).tolist()
    encoded = tokenizer(texts, padding="max_length", truncation=True,
                        max_length=spec["maxLength"], return_tensors="pt")
    labels = torch.tensor(y.to_numpy(), dtype=torch.long)
    if one_hot:
        labels = torch.nn.functional.one_hot(labels, spec["classCount"]).float()
    return TensorDataset(encoded["input_ids"], encoded["attention_mask"], labels)


def mask_dataset(path, spec, dim):
    import torch
    from torch.utils.data import TensorDataset

    data = torch.load(path, map_location="cpu", weights_only=True)
    x, y = data[spec["imageKey"]], data[spec["maskKey"]]
    if x.ndim != dim + 2 or not len(x) or y.shape != (len(x), *x.shape[2:]):
        raise ValueError("Expected channel-first image batches and matching spatial masks")
    if not ((y == 0) | (y == 1)).all():
        raise ValueError("Expected binary segmentation masks")
    return TensorDataset(x[:, spec["channels"]].float(), y.float() if dim == 2 else y[:, None].float())


def graph_data(path, spec):
    import numpy as np
    from scipy.sparse import csr_matrix

    with open(path, encoding="utf-8") as file:
        data = json.load(file)
    graphs = {"x": [], "adj": [], "y": []}
    for nodes, edges, labels in zip(data[spec["nodesKey"]], data[spec["adjacencyKey"]],
                                    data[spec["labelsKey"]], strict=True):
        x = np.asarray(nodes, dtype=np.float32)
        adj = csr_matrix(edges, dtype=np.float32)
        if x.ndim != 2 or not len(x) or adj.shape != (len(x), len(x)):
            raise ValueError("Graph node and adjacency dimensions differ")
        if len(labels) != spec["classCount"] or not set(labels) <= {0, 1}:
            raise ValueError("Expected one binary value per graph category")
        graphs["x"].append(x[:, spec["featureIndices"]])
        graphs["adj"].append(adj)
        graphs["y"].append(labels)
    if not graphs["y"]:
        raise ValueError("Empty graph dataset")
    return graphs


def configure_legacy(params, layout):
    spec = params["modelInputConfig"]
    net = params["net_config"] = dict(params.get("net_config", {}))
    if layout in IMAGE_LAYOUTS:
        net["num_classes"] = len(spec["classes"])
        cfg = spec.get("modelArchitectureConfig", {})
        if layout == "resnet-image-v1":
            net["blocks_num"] = [cfg.get(f"stage{i}Blocks", 2) for i in range(1, 5)]
        elif layout == "densenet-image-v1":
            net.update(block_config=[cfg.get(f"block{i}Layers", 16) for i in range(1, 4)],
                       growth_rate=cfg.get("growthRate", 12), compression=cfg.get("compression", .5),
                       num_init_features=cfg.get("initialFeatures", 24), small_inputs=cfg.get("smallInputs", False),
                       drop_rate=cfg.get("dropout", 0))
    elif layout == "tabnet-v1":
        net["seed"] = int(params.get("initialSeed", 711))
        net.update(input_dim=len(spec["features"]), output_dim=spec["classCount"])
        architecture = spec.get("modelArchitectureConfig", {})
        for field, param in (("decisionWidth", "n_d"), ("attentionWidth", "n_a"),
                             ("decisionSteps", "n_steps"), ("relaxationFactor", "gamma")):
            if field in architecture:
                net[param] = architecture[field]
    elif layout == "text-v1":
        if "num_class" in params:
            params.update(num_class=spec["classCount"], task_type="multiclass_onehot")
        else:
            params["num_labels"] = spec["classCount"]
    elif layout == "segmentation-2d-v1":
        params["task_type"] = "segmentation"
        net["n_classes"] = 1
    elif layout == "segmentation-3d-v1":
        params["task_type"] = "segmentation"
        net.update(in_channels=len(spec["channels"]), n_classes=1)
    elif layout == "graph-v1":
        params["task_type"] = "multiclass1"
        net.update(feat_dim=len(spec["featureIndices"]), num_categories=spec["classCount"])
    else:
        raise ValueError(f"Unsupported legacy input layout: {layout}")


def mapped_trainer(base, layout):
    # Legacy trainers call get_data during construction and sometimes again per epoch.
    class MappedTrainer(base):
        def evaluate(self, task_type):
            if task_type != "segmentation":
                return super().evaluate(task_type)
            import torch

            self.model.eval()
            total = 0.0
            with torch.inference_mode():
                for images, masks in self.dataloaders["val"]:
                    output = self.model(images.to(self.device))
                    if layout == "segmentation-2d-v1":
                        predicted = output.squeeze(1) >= 0.5
                    else:
                        predicted = output >= 0
                    truth = masks.to(self.device).bool()
                    axes = tuple(range(1, truth.ndim))
                    intersection = (predicted & truth).sum(axes)
                    size = predicted.sum(axes) + truth.sum(axes)
                    total += torch.where(size == 0, 1., 2 * intersection / size.clamp_min(1)).sum().item()
            dice = total / self.data_sizes["val"]
            return {"dice": dice, "best_score": dice}

        def get_data(self):
            from torch.utils.data import DataLoader

            params = self.config.model_parameter
            spec = params["modelInputConfig"]
            paths = self.config.get_nodes_parameter(self.my_node_name)["data_source"]
            if layout == "graph-v1":
                self.train_dataloader = graph_data(paths["train"], spec)
                self.test_dataloader = graph_data(paths["val"], spec)
                self.data_sizes = {"train": len(self.train_dataloader["y"])}
                return
            if layout == "text-v1":
                from transformers import AutoTokenizer
                tokenizer = AutoTokenizer.from_pretrained(params.get("load_token_path") or params["pretrain"])
            self.dataloaders, self.data_sizes = {}, {}
            for split in ("train", "val"):
                path = paths[split]
                training = split == "train"
                if layout == "tabnet-v1":
                    x, y = labeled_table(path, spec)
                    if training and y.nunique() != spec["classCount"]:
                        raise ValueError("TabNet training split must contain all configured classes")
                    self.dataloaders[split] = (x.to_numpy(dtype="float32"), y.to_numpy())
                    self.data_sizes[split] = len(x)
                    continue
                if layout == "text-v1":
                    dataset = text_dataset(path, spec, tokenizer, "num_class" in params)
                elif layout in IMAGE_LAYOUTS:
                    dataset = image_dataset(path, spec, training)
                else:
                    dataset = mask_dataset(path, spec, 2 if layout == "segmentation-2d-v1" else 3)
                batch = self.train_batch_size if training else self.valid_batch_size
                self.dataloaders[split] = DataLoader(dataset, batch_size=batch, shuffle=training)
                self.data_sizes[split] = len(dataset)
            if layout == "text-v1" and "num_class" not in params:
                self.data_loader = SimpleNamespace(train_loader=self.dataloaders["train"],
                                                   test_loader=self.dataloaders["val"])
    return MappedTrainer
