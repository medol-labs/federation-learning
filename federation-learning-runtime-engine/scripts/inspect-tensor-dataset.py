"""Create a local, data-free binding summary for a trusted PyTorch segmentation dataset."""
import argparse
import hashlib
import json
from pathlib import Path

import torch


def summarize(path, image_key="images", mask_key="masks"):
    if not image_key.strip() or not mask_key.strip() or image_key == mask_key:
        raise ValueError("Expected distinct image and mask keys")
    with path.open("rb") as source:
        data = torch.load(source, map_location="cpu", weights_only=True)
        images, masks = data[image_key], data[mask_key]
        if not isinstance(images, torch.Tensor) or not isinstance(masks, torch.Tensor):
            raise ValueError("Expected image and mask tensors")
        if images.ndim not in (4, 5) or min(images.shape) <= 0 or masks.shape != (len(images), *images.shape[2:]):
            raise ValueError("Expected nonempty channel-first batches with matching spatial masks")
        for image, mask in zip(images, masks):
            if not torch.isfinite(image).all() or not ((mask == 0) | (mask == 1)).all():
                raise ValueError("Expected finite images and binary masks")
        source.seek(0)
        digest = hashlib.sha256()
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return dict(format="tensor-dataset-v1", sha256=digest.hexdigest(), imageKey=image_key, maskKey=mask_key,
                imageShape=list(images.shape), maskShape=list(masks.shape), finiteImages=True, binaryMasks=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dataset", type=Path)
    parser.add_argument("--image-key", default="images")
    parser.add_argument("--mask-key", default="masks")
    args = parser.parse_args()
    summary = summarize(args.dataset, args.image_key, args.mask_key)
    target = Path(str(args.dataset) + ".schema.json")
    target.write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    print(target)
