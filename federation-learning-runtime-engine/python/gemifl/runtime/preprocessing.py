"""Fixed, job-scoped transforms. No fitting on participant or validation data."""
import math


def validate_preprocessing(spec):
    if "preprocessing" not in spec:
        return
    params = spec["preprocessing"]
    sequence = "channels" in spec
    width = len(spec["channels"]) + len(spec["staticFields"]) if sequence else len(spec["features"])
    policies = ("MASK",) if sequence else ("MEAN", "REJECT")
    if params["method"] != "STANDARDIZE_V1" or params["missing"] not in policies:
        raise ValueError("Invalid numeric preprocessing method or missing-value policy")
    for key in ("mean", "std"):
        values = params[key]
        if len(values) != width or not all(math.isfinite(v) and (key != "std" or v > 0) for v in values):
            raise ValueError(f"Expected {width} finite preprocessing.{key} values and positive standard deviations")


def sequence_contract(spec):
    validate_preprocessing(spec)
    split = len(spec["channels"])
    mean, std = spec["preprocessing"]["mean"], spec["preprocessing"]["std"]
    return dict(mappedChannels=spec["channels"], staticFeatures=spec["staticFields"],
                stats=[mean[:split], std[:split], mean[split:], std[split:]])


def standardize_table(frame, spec):
    import numpy as np

    validate_preprocessing(spec)
    params = spec["preprocessing"]
    values = frame.astype("float64")
    if params["missing"] == "MEAN":
        values = values.fillna(dict(zip(spec["features"], params["mean"], strict=True)))
    result = (values - params["mean"]) / params["std"]
    if not np.isfinite(result.to_numpy()).all():
        raise ValueError("Missing or non-finite numeric features after preprocessing")
    return result
