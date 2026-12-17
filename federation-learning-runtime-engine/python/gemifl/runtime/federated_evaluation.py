"""Pool validation counts without loading checkpoints or participant datasets."""
import hashlib
import json
import re


def fingerprint(value):
    data = json.dumps(value, sort_keys=True, separators=(",", ":"), allow_nan=False)
    return hashlib.sha256(data.encode()).hexdigest()


def contract(request):
    fields = ("trainingRunConfigurationId", "featureSchemaId", "roundId", "modelPlugin")
    identity = {key: request[key] for key in fields}
    if not all(isinstance(x, str) and x.strip() for x in identity.values()):
        raise ValueError("Incomplete evaluation identity")
    digest = request["modelArtifactDigest"].lower().removeprefix("sha256:")
    if not re.fullmatch("[0-9a-f]{64}", digest):
        raise ValueError("Invalid model digest")
    return fingerprint(dict(identity, modelArtifactDigest=digest, modelInputConfig=request["modelInputConfig"]))


def _count(value):
    if type(value) is not int or not 0 <= value <= 2**63 - 1:
        raise ValueError("Invalid evaluation count")
    return value


def summarize(task, samples, correct, pixels, tp, fp, fn):
    total = pixels if task == "SEGMENTATION" else samples
    if not samples or total < samples or correct > total or (pixels and task != "SEGMENTATION"):
        raise ValueError("Invalid evaluation totals")
    if not tp or not len(tp) == len(fp) == len(fn):
        raise ValueError("Invalid evaluation dimensions")
    if any(a + b + c > total for a, b, c in zip(tp, fp, fn)):
        raise ValueError("Confusion counts exceed evaluation size")
    hits, extra, missed = sum(tp), sum(fp), sum(fn)
    metrics = {"ACCURACY": correct / total}
    result = dict(taskType=task, evaluatedSampleCount=samples, globalAccuracy=correct / total, metrics=metrics)
    if task in ("BINARY_CLASSIFICATION", "SEGMENTATION"):
        if len(tp) != 1 or correct != total - extra - missed:
            raise ValueError("Inconsistent binary counts")
        if task == "BINARY_CLASSIFICATION":
            tn = correct - hits
            recall = hits / (hits + missed) if hits + missed else None
            specificity = tn / (tn + extra) if tn + extra else None
            metrics["SPECIFICITY"] = specificity
            metrics["BALANCED_ACCURACY"] = (recall + specificity) / 2 if None not in (recall, specificity) else None
            result.update(truePositiveCount=hits, trueNegativeCount=correct - hits,
                          falsePositiveCount=extra, falseNegativeCount=missed)
            metrics.update(PRECISION=hits / (hits + extra) if hits + extra else None,
                           RECALL=hits / (hits + missed) if hits + missed else None,
                           F1=2 * hits / (2 * hits + extra + missed) if hits + extra + missed else None)
        else:
            result.update(correctPixelCount=correct, evaluatedPixelCount=pixels)
            metrics["NON_DEGENERATE"] = int(0 < hits + extra < total and 0 < hits + missed < total and hits > 0)
            metrics.update(DICE=2 * hits / (2 * hits + extra + missed) if hits + extra + missed else 1.,
                           IOU=hits / (hits + extra + missed) if hits + extra + missed else 1.)
    elif task in ("MULTICLASS_CLASSIFICATION", "MULTILABEL_CLASSIFICATION"):
        if task == "MULTICLASS_CLASSIFICATION":
            if hits != correct or extra != missed or hits + missed != samples:
                raise ValueError("Inconsistent multiclass counts")
        elif not max(b + c for b, c in zip(fp, fn)) <= samples - correct <= extra + missed:
            raise ValueError("Inconsistent exact match counts")
        result.update(correctSampleCount=correct)
        if task == "MULTICLASS_CLASSIFICATION":
            metrics["NON_DEGENERATE"] = int(sum(a+b > 0 for a,b in zip(tp,fp)) > 1 and
                                            sum(a+c > 0 for a,c in zip(tp,fn)) > 1)
        else:
            varying = [(a,b,c) for a,b,c in zip(tp,fp,fn) if 0 < a+c < samples]
            metrics["NON_DEGENERATE"] = int(bool(varying) and all(0 < a+b < samples and a > 0 for a,b,c in varying))
        metrics.update(MACRO_F1=sum(2*a / max(1, 2*a+b+c) for a,b,c in zip(tp,fp,fn)) / len(tp),
                       MICRO_F1=2 * hits / (2 * hits + extra + missed) if hits + extra + missed else None)
    else:
        raise ValueError("Unsupported evaluation task")
    result["statistics"] = dict(samples=samples, correct=correct, pixels=pixels, tp=tp, fp=fp, fn=fn)
    return result


def merge(request):
    from .plugins.registry import MODEL_PLUGIN_REGISTRY
    expected = contract(request)
    spec = request["modelInputConfig"]
    task = spec["taskType"]
    plugin = request["modelPlugin"]
    entry = next((p for p in MODEL_PLUGIN_REGISTRY if plugin == p.code or plugin in p.aliases), None)
    if not entry or task not in entry.supported_tasks:
        raise ValueError("Invalid evaluation plugin or task")
    width = 1 if task in ("BINARY_CLASSIFICATION", "SEGMENTATION") else (
        spec.get("classCount") or len(spec.get("classes", [])))
    if entry.input_layout == "bilstm-v1":
        width = 3
    datasets = request["validationDatasets"]
    reports = request["reports"]
    if not request["validationDatasetVersion"].strip() or not datasets or len(reports) != len(datasets):
        raise ValueError("Missing or unexpected validation reports")
    if len({item["sha256"] for item in datasets.values()}) != len(datasets):
        raise ValueError("Duplicate validation dataset")
    seen = set()
    totals = [0, 0, 0]
    vectors = None
    for report in reports:
        runtime = report["runtimeId"]
        if runtime in seen or runtime not in datasets or report["contractDigest"] != expected:
            raise ValueError("Duplicate runtime or mismatched evaluation contract")
        seen.add(runtime)
        dataset = datasets[runtime]
        if (not dataset["version"].strip() or not re.fullmatch("[0-9a-f]{64}", dataset["sha256"])
                or report["validationDatasetVersion"] != dataset["version"]
                or report["validationDatasetDigest"] != dataset["sha256"]):
            raise ValueError("Unexpected validation dataset")
        stats = report["statistics"]
        scalars = [_count(stats[key]) for key in ("samples", "correct", "pixels")]
        counts = [[_count(n) for n in stats[key]] for key in ("tp", "fp", "fn")]
        if len(counts[0]) != width:
            raise ValueError("Unexpected class count")
        summarize(task, *scalars, *counts)
        totals = [_count(a+b) for a,b in zip(totals, scalars)]
        vectors = counts if vectors is None else [
            [_count(a+b) for a,b in zip(left, right)] for left,right in zip(vectors, counts)]
    return dict(summarize(task, *totals, *vectors),
                modelArtifactDigest=request["modelArtifactDigest"].lower().removeprefix("sha256:"),
                validationDatasetVersion=request["validationDatasetVersion"],
                validationDatasetDigest=fingerprint(datasets))
