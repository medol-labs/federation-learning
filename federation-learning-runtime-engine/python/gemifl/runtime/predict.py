"""Offline binary inference from a trusted model-catalog export. No network access."""
import argparse
import csv
import hashlib
import io
import json
import math
from pathlib import Path

from jsonschema import Draft7Validator

from .evaluation import logit_threshold
from .plugins.registry import MODEL_PLUGIN_REGISTRY
from .preprocessing import sequence_contract


def predict(model, weights, data):
    if model.get("selectedForJob") is not True or model.get("modelScope") != "GLOBAL":
        raise ValueError("A selected global checkpoint is required")
    if hashlib.sha256(weights).hexdigest() != model["modelArtifactDigest"].lower().removeprefix("sha256:"):
        raise ValueError("Selected checkpoint SHA-256 mismatch")
    code = model["modelPlugin"]
    entry = next((p for p in MODEL_PLUGIN_REGISTRY if code == p.code or code in p.aliases), None)
    spec = model["modelInputConfig"]
    if isinstance(spec, str):
        spec = json.loads(spec)
    if not entry or not entry.binary_scorer or entry.input_layout not in (
            "sequence-classifier-v1", "tabular-v1", "mlp-v1"):
        raise ValueError("This plugin has no offline binary CSV inference adapter")
    Draft7Validator(entry.input_contract["schema"]).validate(spec)
    if spec.get("taskType", "BINARY_CLASSIFICATION") != "BINARY_CLASSIFICATION" or spec.get("classCount", 2) != 2:
        raise ValueError("Expected a binary classification checkpoint")
    config = dict(modelInputConfig=spec, label=spec["label"])
    if entry.input_layout == "sequence-classifier-v1":
        if "preprocessing" not in spec:
            raise ValueError("Sequence inference requires pinned normalization parameters")
        config["sequenceContract"] = sequence_contract(spec)
        features = [name for step in zip(*spec["channels"], strict=True) for name in step] + spec["staticFields"]
    else:
        features = spec["features"]
    config["features"] = features
    rows = csv.DictReader(io.StringIO(data.decode("utf-8-sig")))
    header = rows.fieldnames or []
    if len(set(header)) != len(header) or not set(features).issubset(header):
        raise ValueError("Missing or duplicate input columns")
    cutoff = logit_threshold(spec)
    scores = entry.binary_scorer(entry.code, weights, config, data, rows)
    output = []
    for index, score in enumerate(scores, 1):
        if not math.isfinite(score):
            raise ValueError("Non-finite prediction")
        exp = math.exp(-abs(score))
        probability = (1 if score >= 0 else exp) / (1 + exp)
        output.append(dict(row=index, probability=probability, prediction=int(score >= cutoff)))
    if not output:
        raise ValueError("No rows to predict")
    return output


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ("catalog", "weights", "input", "output"):
        parser.add_argument("--" + name, type=Path, required=True)
    args = parser.parse_args()
    metadata = json.loads(args.catalog.read_text())
    results = predict(metadata, args.weights.read_bytes(), args.input.read_bytes())
    with args.output.open("x", newline="", encoding="utf-8") as stream:
        writer = csv.DictWriter(stream, fieldnames=["row", "probability", "prediction"])
        writer.writeheader()
        writer.writerows(results)
