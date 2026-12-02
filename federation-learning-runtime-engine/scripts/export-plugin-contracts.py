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
            dict(code=p.code, aliases=p.aliases, provides=p.provides, formats=p.supported_formats)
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
    args = parser.parse_args()
    if args.check:
        if args.output.read_text() != render():
            sys.exit("Platform plugin contracts differ from the runtime registry")
    else:
        args.output.write_text(render())
