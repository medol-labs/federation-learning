"""Export all built-in contracts, independent of the locally enabled image profile."""
import argparse
import json
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "python"))
from gemifl.runtime.plugins.registry import AGGREGATION_PLUGIN_REGISTRY, MODEL_PLUGIN_REGISTRY


def render():
    return json.dumps({
        "models": [
            dict(code=p.code, **({"optimizer": p.optimizer} if p.optimizer else {}),
                 **({"inputLayout": p.input_layout} if p.input_layout else {}),
                 **({"lossFunction": p.loss_function} if p.loss_function else {}),
                 aliases=p.aliases, provides=p.provides, formats=p.supported_formats)
            for p in MODEL_PLUGIN_REGISTRY
        ],
        "algorithms": [
            dict(code=p.code, aliases=p.aliases, requires=p.requires, formats=p.supported_update_formats,
                 participantCheckpoints=p.participant_checkpoints)
            for p in AGGREGATION_PLUGIN_REGISTRY
        ],
    }, indent=2) + "\n"


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--input-examples", type=Path, help="Export console JSON input examples")
    args = parser.parse_args()
    if args.check:
        if args.output.read_text() != render():
            sys.exit("Platform plugin contracts differ from the runtime registry")
    else:
        args.output.write_text(render())
    if args.input_examples:
        example = {
            "channels": [["value_0", "value_1", "value_2"], ["interval_0", "interval_1", "interval_2"]],
            "staticFields": [], "label": "y",
        }
        examples = {"sequence-classifier-v1": example}
        events = dict(eventsField="events", variables=["a", "b"], staticFields=["age"],
                      label="y", lookbackHours=72, stats={"a": [0, 1], "b": [0, 1], "age": [50, 15]})
        examples["event-sequence-v1"] = dict(events, categories={"a": ["positive"]})
        examples["time-grid-v1"] = dict(events, binHours=6)
        content = json.dumps({p.code: examples[p.input_layout] for p in MODEL_PLUGIN_REGISTRY
                              if p.input_layout}, indent=2) + "\n"
        if args.check:
            if args.input_examples.read_text() != content:
                sys.exit("Console input examples differ from the runtime registry")
        else:
            args.input_examples.write_text(content)
