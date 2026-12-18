"""Two synthetic participants, real engine training, FedAvg, holdout and unlabeled inference."""
import argparse
import base64
import csv
import hashlib
import io
import json
import os
from pathlib import Path
import subprocess

from gemifl.runtime.evaluation import evaluate
from gemifl.runtime.initialization import initialize
from gemifl.runtime.predict import predict
from gemifl.runtime.steps import run_platform_step


def run(root, architecture, balanced, signal):
    fixture = Path(__file__).resolve().parents[1] / "fixtures/prepare-aki-fixtures.mjs"
    flags = ["--signal-control"] if signal else []
    subprocess.run(["node", str(fixture), str(root), architecture, *flags], check=True)
    spec = json.loads((root / "model-input-config.json").read_text())
    schema = json.loads((root / "seed-inputs.json").read_text())["featureSchema"]["featureSchemaId"]
    spec.update(taskType="BINARY_CLASSIFICATION", preprocessing=dict(
        method="STANDARDIZE_V1", missing="MASK", mean=[0]*5, std=[1]*5),
        binaryOptions=dict(randomSeed=711, samplingStrategy="BALANCED" if balanced else "SHUFFLE",
                           positiveWeight=1.0 if balanced else 2.0, decisionThreshold=.5))
    if signal:
        spec.update(modelArchitectureConfig=dict(hiddenSize=24, headSize=16, numLayers=2,
                                                bidirectional=True, dropout=.1),
                    trainingOptions=dict(weightDecay=.001, lrStepSize=4, lrGamma=.8))
    plugin = "PYTORCH_" + architecture + "_CLASSIFIER"
    params = dict(modelPlugin=plugin, modelInputConfig=spec, device="cpu", batchSize=8,
                  learningRate=.005 if signal else .001, epochs=6 if signal else 2,
                  aggregationAlgorithm="FED_AVG_PYTORCH_STATE_DICT")
    weight = root / "initial.pt"
    weight.write_bytes(initialize(dict(**params, initialSeed=711, modelFormat="PYTORCH_STATE_DICT")))
    os.environ["RUNTIME_ENGINE_EVALUATION_CONFIG"] = str(root / "holdout/manifest.json")
    holdout = list(csv.reader((root / "holdout/validation.csv").read_text().splitlines()))
    unseen = io.StringIO()
    csv.writer(unseen).writerows(row[:-1] for row in holdout)
    evidence = []
    for number in (1, 2):
        job = "round-" + str(number)
        params["baseModelArtifactDigest"] = "sha256:" + hashlib.sha256(weight.read_bytes()).hexdigest()
        common = dict(jobId=job, runtimeRoot=str(root), modelParameter=params)
        refs = []
        for site in ("center-1", "center-2"):
            dataset = root / site / "aki.csv"
            run_platform_step(dict(**common, operation="train", nodeName=site,
                                   input=dict(dataset=dict(path=str(dataset)), globalModel=str(weight))))
            refs.append(str(root / job / site / "local_update.json"))
        run_platform_step(dict(**common, operation="aggregate", nodeName="server", input=dict(updates=refs)))
        artifact = json.loads((root / job / "server/global_model.json").read_text())
        assert artifact["train_size"] == 64
        weight = Path(artifact["weightArtifact"])
        raw = weight.read_bytes()
        digest = hashlib.sha256(raw).hexdigest()
        info = dict(modelPlugin=plugin, modelInputConfig=spec, modelArtifactDigest=digest, featureSchemaId=schema)
        result = evaluate(dict(**info, modelContent=base64.b64encode(raw).decode()))
        assert result["evaluatedSampleCount"] == 17
        # Exercise the scorer against every checkpoint via a synthetic catalog row, not a publication.
        predictions = predict(dict(**info, modelScope="GLOBAL", selectedForJob=True), raw, unseen.getvalue().encode())
        assert len(predictions) == len(holdout)-1
        for actual, predicted, key in [(1,1,"truePositiveCount"), (1,0,"falseNegativeCount"),
                                       (0,1,"falsePositiveCount"), (0,0,"trueNegativeCount")]:
            assert result[key] == sum(int(row[-1]) == actual and p["prediction"] == predicted
                                      for row,p in zip(holdout[1:], predictions, strict=True))
        eligible = min(result["metrics"]["RECALL"] or 0, result["metrics"]["SPECIFICITY"] or 0) >= .5
        evidence.append(dict(round=number, eligible=eligible, **result))
    (root / "evidence.json").write_text(json.dumps(evidence, indent=2))
    winners = [row for row in evidence if row["eligible"]]
    if signal != bool(winners):
        raise AssertionError(f"Expected eligible checkpoint={signal}: {root}")
    if winners:
        winner = max(winners, key=lambda row: row["metrics"]["F1"])
        (root / "winner.json").write_text(json.dumps(winner, indent=2))
    print(architecture, [(e["truePositiveCount"], e["trueNegativeCount"], e["metrics"]["F1"]) for e in evidence])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("--signal-control", action="store_true")
    args = parser.parse_args()
    folder = args.output.resolve()
    folder.mkdir(parents=True)
    for name in ("LSTM", "GRU"):
        run(folder / name, name, name == "GRU", args.signal_control)
