"""Validate the public training options before constructing a trainer."""
import math


def validate_options(plugin, params):
    for key in ("batchSize", "epochs", "epoch"):
        if key in params and (type(params[key]) is not int or params[key] < 1):
            raise ValueError(f"{key} must be a positive integer")
    for key in ("learningRate", "gradientClippingNorm"):
        if key in params:
            value = params[key]
            if type(value) not in (int, float) or not math.isfinite(value) or value <= 0:
                raise ValueError(f"{key} must be a finite positive number")
    if params.get("optimizer", plugin.optimizer) != plugin.optimizer:
        raise ValueError(f"{plugin.code} requires optimizer={plugin.optimizer}")
    spec = params.get("modelInputConfig") or {}
    task = spec.get("taskType")
    if not task and spec.get("classCount") and "MULTICLASS_CLASSIFICATION" in plugin.supported_tasks:
        task = "BINARY_CLASSIFICATION" if spec["classCount"] == 2 else "MULTICLASS_CLASSIFICATION"
    losses = {plugin.task_losses[task]} if task else set(plugin.task_losses.values())
    if "lossFunction" in params and params["lossFunction"] not in losses:
        raise ValueError(f"{plugin.code} requires lossFunction in {sorted(losses)}")


def clip_gradients(model, params):
    limit = params.get("gradientClippingNorm")
    if limit is not None:
        from torch.nn.utils import clip_grad_norm_
        clip_grad_norm_(model.parameters(), limit, error_if_nonfinite=True)
