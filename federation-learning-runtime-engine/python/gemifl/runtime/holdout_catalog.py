"""Build an immutable evaluation index from trusted, locally mounted manifests."""
import argparse
import hashlib
import json
import re
from pathlib import Path
from uuid import UUID

from .task_evaluation import dataset_digest


def build_catalog(root, schema_id, datasets, training=()):
    root = Path(root).resolve(strict=True)
    schema_id = str(UUID(schema_id))
    seen = {dataset_digest(Path(item).resolve(strict=True)) for item in training}
    index, plan = {}, {"mode": "CENTRAL_VALIDATION"}
    for role, key, relative in datasets:
        if role not in ("validation", "test") or role + "Dataset" in plan:
            raise ValueError("Expected one validation and at most one test dataset")
        if not re.fullmatch(r"[a-zA-Z0-9_-]{1,128}", key) or key in index:
            raise ValueError("Invalid or duplicate dataset ID")
        manifest = (root / relative).resolve(strict=True)
        entry = json.loads(manifest.read_text())
        version = entry["version"]
        if entry.get("featureSchemaId") != schema_id or not isinstance(version, str) or not version.strip():
            raise ValueError("Feature schema mismatch or missing dataset version")
        parts = entry.get("shards", [entry])
        if not parts or ("shards" in entry and len(parts) == 1):
            raise ValueError("Use file for a single dataset or shards for multiple files")
        hashes = []
        for part in parts:
            source = (manifest.parent / part["file"]).resolve(strict=True)
            if not source.is_relative_to(root) or not (source.is_file() or source.is_dir()):
                raise ValueError("Dataset must be inside the catalog")
            digest = dataset_digest(source)
            if digest != part["sha256"]:
                raise ValueError("Dataset digest mismatch")
            if digest in seen:
                raise ValueError("Duplicate data across training, validation or test")
            seen.add(digest)
            hashes.append(digest)
        digest = hashes[0] if len(hashes) == 1 else hashlib.sha256(bytes.fromhex("".join(hashes))).hexdigest()
        index[key] = dict(role=role, manifest=manifest.relative_to(root).as_posix())
        plan[role + "Dataset"] = dict(id=key, version=version, sha256=digest)
    if "validationDataset" not in plan:
        raise ValueError("A validation dataset is required")
    return {"datasets": index}, plan


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("directory", type=Path)
    parser.add_argument("--schema-id", required=True)
    parser.add_argument("--validation", nargs=2, required=True, metavar=("ID", "MANIFEST"))
    parser.add_argument("--test", nargs=2, metavar=("ID", "MANIFEST"))
    parser.add_argument("--training", action="append", default=[], metavar="PATH")
    args = parser.parse_args()
    entries = [("validation", *args.validation)]
    if args.test:
        entries.append(("test", *args.test))
    index, plan = build_catalog(args.directory, args.schema_id, entries, args.training)
    with (args.directory / "index.json").open("x") as output:
        json.dump(index, output, indent=2)
    print(json.dumps(plan, indent=2))


if __name__ == "__main__":
    main()
