from urllib.parse import urlsplit
from uuid import UUID

import numpy as np
import torch

from ..io import read_json, write_json
from ..image_artifacts import IMAGE_ARTIFACTS
from .aggregation import aggregate_fedour, weighted_average
from .artifact_io import load_checkpoint, output_path


class HarmoFGLAggregationPlugin:
    code = "HARMOFGL_V2"

    def aggregate(self, config):
        states, counts, embeddings = {}, {}, {}
        schema = None
        contract = None
        buffers = {}
        model_code = config.get("modelParameter", {}).get("modelPlugin")
        for ref in config["input"]["updates"]:
            descriptor = read_json(ref)
            cid = str(UUID(descriptor["runtimeId"]))
            count = descriptor["train_size"]
            if cid in states or type(count) is not int or count <= 0:
                raise ValueError("Duplicate runtime or invalid sample count")
            weights = descriptor["weightArtifact"]
            origin, target = urlsplit(str(ref)), urlsplit(weights)
            if origin.scheme in ("http", "https") and (
                (origin.scheme, origin.netloc) != (target.scheme, target.netloc)
                or target.path.rsplit("/", 2)[0] != origin.path.rsplit("/", 2)[0]
                or target.path.rsplit("/", 1)[-1] != "content"
            ):
                raise ValueError("Expected weights on the managed update file service")
            checkpoint = load_checkpoint(weights)
            metadata = checkpoint.get("harmofgl")
            if metadata is None and model_code in IMAGE_ARTIFACTS:
                state = checkpoint.get("state_dict", checkpoint)
                metadata = IMAGE_ARTIFACTS[model_code].prepare(state, model_code, descriptor.get("classes"))
                # BatchNorm counters reflect local batch counts; do not average them.
                buffers[cid] = {k: v for k, v in state.items() if not v.is_floating_point()}
                checkpoint = {"state_dict": {k: v for k, v in state.items() if k not in buffers[cid]}}
            if metadata is not None:
                # Runtime-specific embedding; all other contract fields must agree.
                keys = metadata["personalKeys"]
                coefficients = metadata["coefficientKeys"]
                probe_id = metadata["probeId"]
                if not isinstance(probe_id, str) or not probe_id.strip() or not all(
                    isinstance(group, list) and all(isinstance(k, str) for k in group)
                    and len(group) == len(set(group)) for group in (keys, coefficients)
                ):
                    raise ValueError("Invalid HarmoFGL probe or parameter groups")
                current = (probe_id, sorted(keys), sorted(coefficients))
                if states and current != contract:
                    raise ValueError("Incompatible HarmoFGL aggregation contracts")
                contract = current
                embedding = metadata["embedding"]
                if not torch.is_tensor(embedding) or not embedding.is_floating_point() or embedding.ndim != 1:
                    raise ValueError("HarmoFGL requires a floating-point probe embedding vector")
                embeddings[cid] = embedding.float()
                states[cid] = checkpoint["state_dict"]
                counts[cid] = count
                continue
            if contract is not None or not isinstance(checkpoint.get("schema"), dict):
                raise ValueError("Expected a HarmoFGL aggregation contract or a compatible MLP checkpoint")
            if schema is None:
                schema = checkpoint["schema"]
                features = schema["features"]
                from .runtime import build_model
                model = build_model(features, schema["classes"])
                rng = np.random.default_rng(2026 + 777)
                probe = rng.normal(size=(64, len(features))).astype(np.float32)
                for name in schema["binaryFeatures"]:
                    probe[:, features.index(name)] = rng.integers(0, 2, size=len(probe))
                probes = torch.from_numpy(probe)
            if checkpoint["schema"] != schema:
                raise ValueError("Incompatible HarmoFGL participant feature schemas")
            states[cid] = checkpoint["state_dict"]
            counts[cid] = count
            model.load_state_dict(states[cid])
            with torch.no_grad():
                embeddings[cid] = model.functional_embedding(probes)
        if not states:
            raise ValueError("HarmoFGL requires participant updates")
        personal_keys, coefficient_keys = contract[1:] if contract else (model.personal_keys(), model.coefficient_keys())
        personal, _ = aggregate_fedour(states, counts, personal_keys=personal_keys,
                                       coefficient_keys=coefficient_keys, embeddings=embeddings,
                                       mode="fedpub", temperature=10., server_steps=0)
        weights = output_path(config, "weightArtifact", "global_model_state_dict.pt")
        header = {"schema": schema} if schema is not None else {}
        baseline = weighted_average(states, counts)
        if buffers:
            if buffers.keys() != states.keys():
                raise ValueError("Cannot mix image adapter and explicit checkpoint contracts")
            for key in buffers[min(buffers)]:
                baseline[key] = torch.stack([state[key] for state in buffers.values()]).amax(dim=0)
        torch.save(dict(**header, state_dict=baseline), weights)
        for cid, state in personal.items():
            state.update(buffers.get(cid, {}))
            torch.save(dict(**header, runtimeId=cid, state_dict=state), weights.parent / f"participant-{cid}.pt")
        write_json(output_path(config, "globalModel", "global_model.json"), dict(
            format="PYTORCH_STATE_DICT", weightArtifact=str(weights), participantRuntimeIds=sorted(personal),
            aggregationPlugin=self.code, train_size=sum(counts.values())))
