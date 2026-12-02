"""Convert one participant's preprocessed X/M/Y split without reading raw records."""
import argparse
import json
from pathlib import Path
import sys

import pandas as pd
import torch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "python"))
from gemifl.runtime.plugins.clinical_sequence import ELECTROLYTES, ElectrolytePlugin


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--target", choices=["Na", "K"], required=True)
    parser.add_argument("--hours", type=int, choices=[12, 24], required=True)
    parser.add_argument("--split", choices=["train", "val", "test"], default="train")
    args = parser.parse_args()
    prefix = f"{args.target}_{args.hours}h_{args.split}"
    x, m, y = [torch.load(args.directory / f"{prefix}_{key}.pt", map_location="cpu", weights_only=True)
               for key in ("X", "M", "Y")]
    if x.shape != m.shape or x.shape[1:] != (10, args.hours) or len(x) != y.numel():
        raise ValueError("X/M/Y shapes do not match the requested dataset contract")
    names = [f"{f}_{t}" for t in range(args.hours) for f in ELECTROLYTES]
    table = pd.DataFrame(x.float().masked_fill(~m.bool(), float("nan")).transpose(1, 2)
                         .reshape(len(x), -1).numpy(), columns=names)
    table["y"] = y.reshape(-1).numpy()
    table.to_csv(args.output, index=False, mode="x")
    with Path(str(args.output) + ".schema.json").open("x") as handle:
        json.dump(dict(modelPlugin=ElectrolytePlugin.code, target=args.target, windowHours=args.hours), handle)


if __name__ == "__main__":
    main()
