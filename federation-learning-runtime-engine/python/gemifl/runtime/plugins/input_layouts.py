"""Versioned input contracts shared by plugins, the platform and the console."""

from copy import deepcopy

NAME = {"type": "string", "pattern": r"\S"}
NAMES = {"type": "array", "items": NAME, "uniqueItems": True}
NONEMPTY = {**NAMES, "minItems": 1}
HOURS = {"type": "integer", "minimum": 1, "maximum": 2147483647}
POSITIVE = {"type": "number", "exclusiveMinimum": 0}
NUMERIC = ["INTEGER", "DECIMAL"]


def layout(properties, example, rules, optional=()):
    return {
        "schema": {
            "$schema": "http://json-schema.org/draft-07/schema#",
            "type": "object",
            "properties": properties,
            "required": [key for key in properties if key not in optional],
            "additionalProperties": False,
        },
        "example": example,
        "rules": rules,
    }


def event_layout(grid):
    properties = {
        "eventsField": NAME, "variables": NONEMPTY, "staticFields": NAMES, "label": NAME,
        "lookbackHours": HOURS, "positiveWeight": POSITIVE,
        "stats": {"type": "object", "additionalProperties": {
            "type": "array", "minItems": 2, "maxItems": 2, "items": [{"type": "number"}, POSITIVE],
        }},
    }
    example = dict(eventsField="events", variables=["a", "b"], staticFields=["age"],
                   label="y", lookbackHours=72, stats={"a": [0, 1], "b": [0, 1], "age": [50, 15]})
    rules = {
        "features": {"eventsField": ["STRING", "TEXT"], "staticFields": NUMERIC},
        "labels": {"label": 2},
        "distinct": ["variables", "staticFields", "eventsField", "label"],
        "exactKeys": {"stats": ["variables", "staticFields"]},
    }
    if grid:
        properties["binHours"] = HOURS
        example["binHours"] = 6
        rules["grid"] = {"window": "lookbackHours", "width": "binHours", "maxBins": 2000}
    else:
        properties["categories"] = {"type": "object", "additionalProperties": NAMES}
        example["categories"] = {"a": ["positive"]}
        rules["subsetKeys"] = {"categories": ["variables"]}
    return layout(properties, example, rules, optional=("positiveWeight", "categories"))


INPUT_LAYOUTS = {
    "sequence-classifier-v1": layout(
        {"channels": {"type": "array", "minItems": 1, "items": NONEMPTY},
         "staticFields": NAMES, "label": NAME},
        {"channels": [["value_0", "value_1", "value_2"], ["interval_0", "interval_1", "interval_2"]],
         "staticFields": [], "label": "y"},
        {"features": {"channels": NUMERIC, "staticFields": NUMERIC}, "labels": {"label": 2},
         "distinct": ["channels", "staticFields", "label"], "equalLengths": ["channels"]},
    ),
    "event-sequence-v1": event_layout(False),
    "time-grid-v1": event_layout(True),
}


def optional_layout(properties, example, rules, optional=()):
    return {**layout(properties, example, rules, optional), "optional": True}


def tabular(min_features=1, counts=None):
    properties = {"features": {**NONEMPTY, "minItems": min_features}, "label": NAME}
    example = {"features": ["value_0", "value_1"], "label": "y"}
    if counts:
        properties["classCount"] = counts
        example["classCount"] = 2
    return optional_layout(properties, example, {
        "features": {"features": NUMERIC}, "labels": {"label": "classCount" if counts else 2},
        "distinct": ["features", "label"],
    })


COUNT = {"type": "integer", "minimum": 2, "maximum": 10000}
RGB = {"type": "array", "minItems": 3, "maxItems": 3}
INDEXES = {"type": "array", "items": {"type": "integer", "minimum": 0},
           "minItems": 1, "uniqueItems": True}


def segmentation(dim):
    indexes = {**INDEXES, "minItems": 3, "maxItems": 3} if dim == 2 else INDEXES
    return optional_layout(
        {"imageKey": NAME, "maskKey": NAME, "channels": indexes},
        {"imageKey": "images", "maskKey": "masks", "channels": [0, 1, 2] if dim == 2 else [0]},
        {"distinct": ["imageKey", "maskKey"]},
    )


INPUT_LAYOUTS.update({
    "tabular-v1": tabular(),
    "tabnet-v1": tabular(counts=COUNT),
    "mlp-v1": tabular(2, {"type": "integer", "enum": [2, 4]}),
    "image-v1": optional_layout(
        {"imageSize": {"type": "integer", "minimum": 32, "maximum": 4096},
         "mean": {**RGB, "items": {"type": "number"}}, "std": {**RGB, "items": POSITIVE},
         "classes": {**NAMES, "minItems": 2}},
        {"imageSize": 224, "mean": [0.485, 0.456, 0.406], "std": [0.229, 0.224, 0.225],
         "classes": ["negative", "positive"]}, {},
    ),
    "text-v1": optional_layout(
        {"textFields": NONEMPTY, "label": NAME, "classCount": COUNT,
         "maxLength": {"type": "integer", "minimum": 2, "maximum": 512},
         "delimiter": {"enum": [",", "\t"]}},
        {"textFields": ["text"], "label": "y", "classCount": 2, "maxLength": 128, "delimiter": ","},
        {"features": {"textFields": ["TEXT", "STRING"]}, "labels": {"label": "classCount"},
         "distinct": ["textFields", "label"]},
    ),
    "segmentation-2d-v1": segmentation(2),
    "segmentation-3d-v1": segmentation(3),
    "graph-v1": optional_layout(
        {"nodesKey": NAME, "adjacencyKey": NAME, "labelsKey": NAME,
         "featureIndices": INDEXES, "classCount": COUNT},
        {"nodesKey": "x", "adjacencyKey": "adj", "labelsKey": "y",
         "featureIndices": [0, 1], "classCount": 2},
        {"distinct": ["nodesKey", "adjacencyKey", "labelsKey"]},
    ),
    "bilstm-v1": optional_layout(
        {"channels": {"type": "array", "minItems": 10, "maxItems": 10,
                      "items": {**NONEMPTY, "oneOf": [{"minItems": n, "maxItems": n} for n in (12, 24)]}}, "label": NAME},
        {"channels": [[f"signal_{i}_{j}" for j in range(12)] for i in range(10)], "label": "target"},
        {"features": {"channels": NUMERIC}, "labels": {"label": 3},
         "equalLengths": ["channels"], "distinct": ["channels", "label"]},
    ),
})

# One fixed transform per input feature, or per channel followed by static fields.
sequence_options = INPUT_LAYOUTS["sequence-classifier-v1"]["schema"]["properties"]
sequence_options["modelArchitectureConfig"] = {
    "type": "object", "additionalProperties": False,
    "properties": {
        "hiddenSize": {"type": "integer", "minimum": 1, "maximum": 512, "default": 32},
        "numLayers": {"type": "integer", "minimum": 1, "maximum": 6, "default": 1},
        "headSize": {"type": "integer", "minimum": 1, "maximum": 1024, "default": 32},
        "dropout": {"type": "number", "minimum": 0, "exclusiveMaximum": 1, "default": 0.12},
        "bidirectional": {"type": "boolean", "default": False},
    },
}
sequence_options["binaryOptions"] = {
    "type": "object", "additionalProperties": False, "minProperties": 1,
    "properties": {
        "positiveWeight": {"type": "number", "exclusiveMinimum": 0, "maximum": 10000},
        "samplingStrategy": {"enum": ["SHUFFLE", "BALANCED"]},
        "decisionThreshold": {"type": "number", "exclusiveMinimum": 0, "exclusiveMaximum": 1},
        "randomSeed": {"type": "integer", "minimum": 0, "maximum": 2147483647},
    },
}

INPUT_LAYOUTS["tabnet-v1"]["schema"]["properties"]["modelArchitectureConfig"] = {
    "type": "object", "additionalProperties": False,
    "properties": {
        "decisionWidth": {"type": "integer", "minimum": 1, "maximum": 256, "default": 8},
        "attentionWidth": {"type": "integer", "minimum": 1, "maximum": 256, "default": 8},
        "decisionSteps": {"type": "integer", "minimum": 1, "maximum": 32, "default": 3},
        "relaxationFactor": {"type": "number", "minimum": 1, "maximum": 2, "default": 1.3},
    },
}

for key in ("sequence-classifier-v1", "bilstm-v1", "event-sequence-v1", "time-grid-v1", "tabnet-v1"):
    INPUT_LAYOUTS[key]["schema"]["properties"]["trainingOptions"] = {
        "type": "object", "additionalProperties": False,
        "properties": {
            "weightDecay": {"type": "number", "minimum": 0, "maximum": 1,
                            "default": .002 if key == "sequence-classifier-v1" else 0},
            "lrStepSize": {"type": "integer", "minimum": 1, "maximum": 100000},
            "lrGamma": {"type": "number", "exclusiveMinimum": 0, "maximum": 1},
        },
        "dependencies": {"lrStepSize": ["lrGamma"], "lrGamma": ["lrStepSize"]},
    }

for key in ("sequence-classifier-v1", "tabular-v1", "mlp-v1", "tabnet-v1"):
    contract = INPUT_LAYOUTS[key]
    sequence = key == "sequence-classifier-v1"
    contract["rules"]["normalizationAxes"] = ["channels", "staticFields"] if sequence else ["features"]
    contract["schema"]["properties"]["preprocessing"] = {
        "type": "object", "additionalProperties": False,
        "required": ["method", "missing", "mean", "std"],
        "properties": {
            "method": {"const": "STANDARDIZE_V1"},
            "missing": {"enum": ["MASK"] if sequence else ["REJECT", "MEAN"]},
            "mean": {"type": "array", "items": {"type": "number"}},
            "std": {"type": "array", "items": POSITIVE},
        },
    }

# Dataset binding formats refer to physical files, not serialized model weights.
DATASET_FORMATS = {
    "sequence-classifier-v1": ("CSV",),
    "event-sequence-v1": ("CSV",),
    "time-grid-v1": ("CSV",),
    "bilstm-v1": ("CSV",),
    "tabular-v1": ("CSV",),
    "tabnet-v1": ("CSV",),
    "mlp-v1": ("CSV",),
    "text-v1": ("CSV", "TSV"),
    "image-v1": ("IMAGE_FOLDER",),
    "segmentation-2d-v1": ("TENSOR_DATASET",),
    "segmentation-3d-v1": ("TENSOR_DATASET",),
    "graph-v1": ("GRAPH_JSON",),
}

BINARY = "BINARY_CLASSIFICATION"
MULTI = "MULTICLASS_CLASSIFICATION"
MULTILABEL = "MULTILABEL_CLASSIFICATION"
SEGMENTATION = "SEGMENTATION"


def declare_tasks(layout_id, *tasks, count_field=None):
    contract = INPUT_LAYOUTS[layout_id]
    schema = contract["schema"]
    # Existing mappings without an explicit task retain their native behavior.
    schema["properties"]["taskType"] = {"type": "string", "enum": list(tasks)}
    contract["example"]["taskType"] = tasks[0]
    if count_field:
        binary, multi = ({"maxItems": 2}, {"minItems": 3}) if count_field == "classes" else (
            {"const": 2}, {"minimum": 3})
        schema["allOf"] = [
            {"if": {"required": ["taskType"], "properties": {"taskType": {"const": task}}},
             "then": {"properties": {count_field: constraint}}}
            for task, constraint in ((BINARY, binary), (MULTI, multi))
        ]


for key in ("sequence-classifier-v1", "time-grid-v1", "event-sequence-v1", "tabular-v1"):
    declare_tasks(key, BINARY)
declare_tasks("bilstm-v1", MULTI)
for key in ("mlp-v1", "text-v1", "tabnet-v1"):
    declare_tasks(key, BINARY, MULTI, count_field="classCount")
declare_tasks("image-v1", BINARY, MULTI, count_field="classes")

# Share the image mapping, but only offer settings implemented by each network.
IMAGE_LAYOUTS = ("image-v1", "resnet-image-v1", "densenet-image-v1")
for key in IMAGE_LAYOUTS[1:]:
    INPUT_LAYOUTS[key] = deepcopy(INPUT_LAYOUTS["image-v1"])
    DATASET_FORMATS[key] = DATASET_FORMATS["image-v1"]


def image_options(key, **options):
    INPUT_LAYOUTS[key]["schema"]["properties"]["modelArchitectureConfig"] = {
        "type": "object", "additionalProperties": False, "properties": options,
    }


dropout = {"type": "number", "minimum": 0, "exclusiveMaximum": 1, "default": 0}
image_options("image-v1", dropout=dropout)
image_options("resnet-image-v1", **{
    f"stage{i}Blocks": {"type": "integer", "minimum": 1, "maximum": 8, "default": 2}
    for i in range(1, 5)
})
image_options("densenet-image-v1",
              growthRate={"type": "integer", "minimum": 4, "maximum": 48, "default": 12},
              initialFeatures={"type": "integer", "minimum": 8, "maximum": 128, "default": 24},
              compression={"type": "number", "minimum": .25, "maximum": 1, "default": .5},
              smallInputs={"type": "boolean", "default": False}, dropout=dropout,
              **{f"block{i}Layers": {"type": "integer", "minimum": 1, "maximum": 32, "default": 16}
                 for i in range(1, 4)})
declare_tasks("graph-v1", MULTILABEL)
for key in ("segmentation-2d-v1", "segmentation-3d-v1"):
    declare_tasks(key, SEGMENTATION)
