"""Export all built-in contracts, independent of the locally enabled image profile."""
import argparse
import json
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "python"))
from gemifl.runtime.plugins.registry import AGGREGATION_PLUGIN_REGISTRY, MODEL_PLUGIN_REGISTRY, PROFILE_ALIASES
from gemifl.runtime.plugins.input_layouts import DATASET_FORMATS


def render():
    return json.dumps({
        "profileAliases": PROFILE_ALIASES,
        "inputLayouts": {p.input_layout: {**p.input_contract, "datasetFormats": DATASET_FORMATS[p.input_layout]}
                         for p in MODEL_PLUGIN_REGISTRY if p.input_layout},
        "models": [
            dict(code=p.code, **({"optimizer": p.optimizer} if p.optimizer else {}),
                 **({"inputLayout": p.input_layout} if p.input_layout else {}),
                 **({"lossFunction": p.loss_function} if p.loss_function else {}),
                 aliases=p.aliases, profiles=p.profiles, supportedTasks=p.supported_tasks, localAdaptation=p.local_adaptation,
                 taskLosses=p.task_losses, provides=p.provides, formats=p.supported_formats)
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
    parser.add_argument("--agent", type=Path, help="Export the same contracts for execution plan preflight")
    parser.add_argument("--input-examples", type=Path, help="Export console examples and adjacent model-input-contracts.json")
    args = parser.parse_args()
    for output in filter(None, (args.output, args.agent)):
        if args.check:
            if output.read_text() != render():
                sys.exit(f"Plugin contracts differ from the runtime registry: {output}")
        else:
            output.write_text(render())
    if args.input_examples:
        contracts = json.loads(render())["inputLayouts"]
        for contract in contracts.values():
            del contract["example"]
        snapshot = json.dumps({
            "algorithms": json.loads(render())["algorithms"],
            "models": json.loads(render())["models"],
            "profileAliases": PROFILE_ALIASES,
            "layouts": contracts,
            "optimizers": {code: p.optimizer for p in MODEL_PLUGIN_REGISTRY for code in (p.code, *p.aliases)},
            "losses": {code: p.task_losses for p in MODEL_PLUGIN_REGISTRY for code in (p.code, *p.aliases)},
            "plugins": {code: p.input_layout for p in MODEL_PLUGIN_REGISTRY
                        if p.input_layout for code in (p.code, *p.aliases)},
        }, indent=2) + "\n"
        destination = args.input_examples.with_name("model-input-contracts.json")
        if args.check:
            if not destination.exists() or destination.read_text() != snapshot:
                sys.exit("Console input contracts differ from the runtime registry")
        else:
            destination.write_text(snapshot)
        content = json.dumps({code: p.input_contract["example"] for p in MODEL_PLUGIN_REGISTRY
                              if p.input_layout for code in (p.code, *p.aliases)}, indent=2) + "\n"
        if args.check:
            if args.input_examples.read_text() != content:
                sys.exit("Console input examples differ from the runtime registry")
        else:
            args.input_examples.write_text(content)
