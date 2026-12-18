"""Evaluate a selected checkpoint using a separate pinned test manifest."""
import argparse
import base64
import json
from pathlib import Path

from gemifl.runtime.evaluation import evaluate_holdout


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("checkpoint", type=Path)
    parser.add_argument("request", type=Path, help="Selected model metadata including modelArtifactDigest and evaluationConfig")
    args = parser.parse_args()
    request = json.loads(args.request.read_text())
    for key in ("evaluationConfig", "modelInputConfig"):
        if isinstance(request.get(key), str):
            request[key] = json.loads(request[key])
    request["modelContent"] = base64.b64encode(args.checkpoint.read_bytes()).decode()
    print(json.dumps(evaluate_holdout(request, request.pop("evaluationConfig")), allow_nan=False))


if __name__ == "__main__":
    main()
