"""Evaluate an immutable binary logistic regression artifact on a fixed CSV holdout."""

import base64
import csv
import hashlib
import io
import json
import logging
import math
import os
from pathlib import Path


def evaluate(request):
    plugin = request["modelPlugin"]
    events = plugin in ("PYTORCH_EVENT_GRU_CLASSIFIER", "PYTORCH_GRUD_CLASSIFIER")
    sequence = events or plugin in ("PYTORCH_LSTM_CLASSIFIER", "PYTORCH_GRU_CLASSIFIER")
    if not sequence and plugin not in ("linear.LogisticRegression", "SKLEARN_LOGISTIC_REGRESSION", "HARMOFGL_MLP"):
        raise ValueError("Unsupported model plugin for binary holdout evaluation")
    raw = base64.b64decode(request["modelContent"], validate=True)
    digest = hashlib.sha256(raw).hexdigest()
    if digest != request["modelArtifactDigest"].lower().removeprefix("sha256:"):
        raise ValueError("Aggregated model SHA-256 mismatch")
    # A custom holdout must declare the ordered features used by training.
    configured = os.environ.get("RUNTIME_ENGINE_EVALUATION_CONFIG")
    if not configured:
        raise ValueError("RUNTIME_ENGINE_EVALUATION_CONFIG must identify a fixed validation manifest")
    config_path = Path(configured)
    config = json.loads(config_path.read_text())
    if config.get("featureSchemaId") and request.get("featureSchemaId") != config["featureSchemaId"]:
        raise ValueError("Validation dataset belongs to a different feature schema")
    data = (config_path.parent / config["file"]).read_bytes()
    data_digest = hashlib.sha256(data).hexdigest()
    if data_digest != config["sha256"] or not config["version"].strip():
        raise ValueError("Invalid validation dataset version or SHA-256")
    features, label = config["features"], config["label"]
    rows = csv.DictReader(io.StringIO(data.decode("utf-8-sig")))
    if len(set(features + [label])) != len(features) + 1 or not set(features + [label]).issubset(rows.fieldnames or []):
        raise ValueError("Validation schema does not match model")
    if sequence:
        import pandas as pd
        import torch
        from .plugins.clinical_sequence import GruClassifierPlugin, LstmClassifierPlugin
        contract = config["sequenceContract"]
        if events:
            from .plugins.registry import get_model_plugin
            implementation = get_model_plugin(plugin)
            ordered = [contract["eventsField"], *contract["staticFields"]]
            if contract["label"] != label:
                raise ValueError("Event holdout label mismatch")
        else:
            implementation = LstmClassifierPlugin() if plugin == "PYTORCH_LSTM_CLASSIFIER" else GruClassifierPlugin()
            ordered = [column for step in zip(*contract["mappedChannels"], strict=True) for column in step]
            ordered.extend(contract["staticFeatures"])
        if contract["modelPlugin"] != plugin or ordered != features:
            raise ValueError("Sequence holdout must match model plugin and ordered columns")
        frame = pd.read_csv(io.BytesIO(data))
        if frame.empty:
            raise ValueError("Empty validation dataset")
        network, tensors, _ = implementation.prepare(frame, contract)
        checkpoint = torch.load(io.BytesIO(raw), map_location="cpu", weights_only=True)
        network.load_state_dict(checkpoint.get("state_dict", checkpoint))
        network.eval()
        with torch.inference_mode():
            scores = iter(network(*tensors).tolist())
    elif request["modelPlugin"] == "HARMOFGL_MLP":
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
    else:
        model = json.loads(raw)
        weights, bias = model["weights"], model["bias"]
        if len(weights) != len(features) or not weights or not all(math.isfinite(v) for v in [bias, *weights]):
            raise ValueError("Invalid logistic regression weights or feature schema")

        def predict(values):
            return bias + sum(w * v for w, v in zip(weights, values))
    counts = [[0, 0], [0, 0]]
    for row in rows:
        score = next(scores) if sequence else predict([float(row[f]) for f in features])
        if row[label] not in ("0", "1") or not math.isfinite(score):
            raise ValueError("Invalid validation row")
        counts[int(row[label])][int(score >= 0)] += 1
    (tn, fp), (fn, tp) = counts
    n = tn + fp + fn + tp
    if not n:
        raise ValueError("Empty validation dataset")
    if tn + fp and fn + tp and (tp + fp == 0 or tn + fn == 0):
        logging.getLogger(__name__).warning(
            "Single-class predictions on mixed-label holdout: plugin=%s digest=%s "
            "predictedClass=%d samples=%d tp=%d tn=%d fp=%d fn=%d",
            plugin, digest, int(tp + fp > 0), n, tp, tn, fp, fn,
        )
    return dict(modelArtifactDigest=digest, validationDatasetVersion=config["version"],
                validationDatasetDigest=data_digest, evaluatedSampleCount=n,
                truePositiveCount=tp, trueNegativeCount=tn, falsePositiveCount=fp,
                falseNegativeCount=fn, globalAccuracy=(tp + tn) / n)
