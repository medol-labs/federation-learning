"""Binary holdout scorers. Each yields one logit per validation row."""
import io
import json
import math


def sequence_scores(plugin, raw, config, data, rows):
    features, label = config["features"], config["label"]
    import pandas as pd
    import torch
    from .plugins.registry import get_model_plugin
    implementation = get_model_plugin(plugin)
    contract = dict(config["sequenceContract"], architecture=config["modelInputConfig"].get("modelArchitectureConfig"))
    if "eventsField" in contract:
        ordered = [contract["eventsField"], *contract["staticFields"]]
        if contract["label"] != label:
            raise ValueError("Event holdout label mismatch")
    else:
        ordered = [column for step in zip(*contract["mappedChannels"], strict=True) for column in step]
        ordered.extend(contract["staticFeatures"])
    if ordered != features:
        raise ValueError("Sequence holdout must match ordered columns")
    frame = pd.read_csv(io.BytesIO(data))
    if frame.empty:
        raise ValueError("Empty validation dataset")
    network, tensors, _ = implementation.prepare(frame, contract)
    checkpoint = torch.load(io.BytesIO(raw), map_location="cpu", weights_only=True)
    network.load_state_dict(checkpoint.get("state_dict", checkpoint))
    network.eval()
    with torch.inference_mode():
        return iter(network(*tensors).tolist())


def _numeric_rows(config, data, rows):
    mapping = config.get("modelInputConfig") or {}
    if "preprocessing" in mapping:
        import pandas as pd
        from .preprocessing import standardize_table
        table = standardize_table(pd.read_csv(io.BytesIO(data))[mapping["features"]], mapping)
        return table.itertuples(index=False, name=None)
    return ([float(row[f]) for f in config["features"]] for row in rows)


def mlp_scores(plugin, raw, config, data, rows):
    features = config["features"]
    import torch
    from .plugins.harmofgl.runtime import build_model
    checkpoint = torch.load(io.BytesIO(raw), map_location="cpu", weights_only=True)
    if checkpoint["schema"]["classes"] != 2 or checkpoint["schema"]["features"] != features:
        raise ValueError("HarmoFGL binary holdout must match the ordered model features")
    network = build_model(features, 2)
    network.load_state_dict(checkpoint["state_dict"])
    network.eval()

    @torch.no_grad()
    def predict(values):
        return network(torch.tensor([values], dtype=torch.float32))["logits"].item()
    return (predict(values) for values in _numeric_rows(config, data, rows))


def logistic_scores(plugin, raw, config, data, rows):
    features, label = config["features"], config["label"]
    model = json.loads(raw)
    expected = {"features": features, "label": label}
    if "preprocessing" in (config.get("modelInputConfig") or {}):
        expected["preprocessing"] = config["modelInputConfig"]["preprocessing"]
    if "inputMapping" in model and model["inputMapping"] not in (expected, dict(expected, taskType="BINARY_CLASSIFICATION")):
        raise ValueError("Holdout feature order or label differs from training")
    weights, bias = model["weights"], model["bias"]
    if len(weights) != len(features) or not weights or not all(math.isfinite(v) for v in [bias, *weights]):
        raise ValueError("Invalid logistic regression weights or feature schema")

    def predict(values):
        return bias + sum(w * v for w, v in zip(weights, values))
    return (predict(values) for values in _numeric_rows(config, data, rows))
