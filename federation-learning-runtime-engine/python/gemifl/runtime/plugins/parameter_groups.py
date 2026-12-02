"""Partition declarations shared by trainers, aggregators and probe adapters."""
HEADS = {
    "PYTORCH_TORCHVISION_DENSENET121_CLASSIFIER": "classifier",
    "PYTORCH_RESNET_CLASSIFIER": "fc",
}


def head_name(model_code):
    if model_code not in HEADS:
        raise ValueError(f"No parameter groups declared for {model_code}")
    return HEADS[model_code]


def set_training_phase(model, head, phase):
    if phase not in {"personal", "shared"}:
        raise ValueError(f"Unknown training phase: {phase}")
    # Frozen BatchNorm statistics and dropout must also stay in evaluation mode.
    model.train(phase == "shared")
    model.get_submodule(head).train(phase == "personal")
    for name, parameter in model.named_parameters():
        parameter.requires_grad_(name.startswith(head + ".") == (phase == "personal"))
