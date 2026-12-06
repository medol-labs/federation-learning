"""Paillier building blocks for floating-point PyTorch state dictionaries.

The caller authenticates participants and resolves the session key/weights
independently. No private factors are needed for either operation.
"""
import math

import torch
from phe import paillier


def encrypt_state(public_key, state, *, scale):
    if type(scale) is not int or scale < 1 or not state:
        raise ValueError("Expected a nonempty model and positive integer scale")
    tensors = {}
    for name, tensor in state.items():
        if not tensor.is_floating_point() or not torch.isfinite(tensor).all():
            raise ValueError("Only finite, floating-point parameters are supported")
        values = tensor.detach().cpu().reshape(-1).tolist()
        tensors[name] = {
            "shape": list(tensor.shape),
            "ciphertexts": [str(public_key.encrypt(round(value * scale)).ciphertext()) for value in values],
        }
    return tensors


def weighted_sum(public_key, contributions, *, shapes, sample_counts):
    """Use a trusted model layout and an independently sealed participant set."""
    if len(sample_counts) < 2 or set(contributions) != set(sample_counts) or not shapes:
        raise ValueError("Expected exactly the sealed participants and a nonempty model")
    if any(type(count) is not int or count <= 0 for count in sample_counts.values()):
        raise ValueError("Invalid participant sample count")
    result = {}
    for owner, state in contributions.items():
        if set(state) != set(shapes):
            raise ValueError("Unexpected state dictionary")
        for name, shape in shapes.items():
            values = state[name]["ciphertexts"]
            if state[name]["shape"] != list(shape) or len(values) != math.prod(shape):
                raise ValueError("Unexpected parameter shape")
            target = result.setdefault(name, [None] * len(values))
            for i, value in enumerate(values):
                ciphertext = int(value)
                if not 0 < ciphertext < public_key.nsquare or math.gcd(ciphertext, public_key.n) != 1:
                    raise ValueError("Invalid ciphertext")
                term = paillier.EncryptedNumber(public_key, ciphertext, 0) * sample_counts[owner]
                target[i] = term if target[i] is None else target[i] + term
    return result
