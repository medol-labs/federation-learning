"""按客户端ID聚合；共享参数、个性化IFC和系数采用不同规则。"""
import math

import torch
import torch.nn.functional as F


def clone_state(state):
    return {key: value.detach().clone() for key, value in state.items()}


def weighted_average(states, weights):
    ids = sorted(states)
    if not ids or set(weights) != set(ids):
        raise ValueError("参数与权重的客户端ID不一致或为空")
    values = [float(weights[cid]) for cid in ids]
    if any(not math.isfinite(v) or v < 0 for v in values) or sum(values) <= 0:
        raise ValueError("聚合权重必须非负、有限，且总和大于0")
    keys = set(states[ids[0]])
    if any(set(states[cid]) != keys for cid in ids):
        raise ValueError("客户端参数键不一致")
    result = {}
    for key in states[ids[0]]:
        tensors = [states[cid][key].detach() for cid in ids]
        if any(t.shape != tensors[0].shape or t.dtype != tensors[0].dtype or t.device != tensors[0].device for t in tensors):
            raise ValueError(f"参数 {key} 的形状、类型或设备不一致")
        if not all(torch.isfinite(t).all() for t in tensors):
            raise ValueError(f"参数 {key} 存在非有限值")
        if not tensors[0].is_floating_point():
            if not all(torch.equal(t, tensors[0]) for t in tensors):
                raise ValueError("不支持聚合取值不同的整数buffer")
            result[key] = tensors[0].clone()
        else:
            w = tensors[0].new_tensor(values) / sum(values)
            stacked = torch.stack(tensors)
            result[key] = torch.tensordot(w, stacked, dims=([0], [0])).detach().clone()
    return result


def similarity_weights(embeddings, *, temperature=10.0, mode="fedpub"):
    ids = sorted(embeddings)
    if not ids or not math.isfinite(temperature) or temperature < 0 or mode not in {"fedpub", "harmofgl"}:
        raise ValueError("函数表示、温度或聚合模式无效")
    vectors = [embeddings[cid].detach().flatten() for cid in ids]
    if not vectors[0].numel() or any(v.shape != vectors[0].shape for v in vectors):
        raise ValueError("函数表示必须非空且维数相同")
    matrix = torch.stack(vectors)
    if not torch.isfinite(matrix).all():
        raise ValueError("函数表示存在非有限值")
    zero = torch.linalg.vector_norm(matrix, dim=1) <= 1e-12
    unit = F.normalize(matrix, p=2, dim=1, eps=1e-12)
    cosine = (unit @ unit.T).clamp(-1, 1)
    if mode == "fedpub":
        weights = torch.softmax(temperature * cosine, dim=1)
    else:
        positive = cosine.clamp_min(0)
        weights = positive / positive.sum(dim=1, keepdim=True).clamp_min(1e-12)
    # 无信息的探针表示回退到自身，避免零向量导致NaN或随机跨机构混合。
    weights[zero] = torch.eye(len(ids), device=matrix.device, dtype=matrix.dtype)[zero]
    return ids, weights, cosine


def aggregate_fedour(states, train_counts, *, personal_keys, coefficient_keys, embeddings,
                     temperature=10.0, mode="fedpub", server_lr=0.001, lambda_server=0.001,
                     server_steps=1, laplacian_weight=1.0):
    if set(states) != set(embeddings):
        raise ValueError("参数与探针的客户端ID不一致")
    shared = weighted_average(states, train_counts)
    personal_keys, coefficient_keys = set(personal_keys), tuple(coefficient_keys)
    if not personal_keys <= set(shared) or not set(coefficient_keys) <= personal_keys:
        raise ValueError("个性化／系数参数范围无效")
    if server_lr < 0 or lambda_server < 0 or not isinstance(server_steps, int) or server_steps < 0:
        raise ValueError("服务器协调参数无效")
    if (isinstance(laplacian_weight, bool) or not isinstance(laplacian_weight, (int, float))
            or not math.isfinite(laplacian_weight) or laplacian_weight < 0):
        raise ValueError("拉普拉斯权重必须为非负有限数值")
    ids, weights, cosine = similarity_weights(embeddings, temperature=temperature, mode=mode)
    output = {cid: clone_state(shared) for cid in ids}
    for row, cid in enumerate(ids):
        for key in personal_keys - set(coefficient_keys):
            tensors = torch.stack([states[other][key].detach() for other in ids])
            output[cid][key] = torch.tensordot(weights[row], tensors, dims=([0], [0])).detach().clone()
        for key in coefficient_keys:
            output[cid][key] = states[cid][key].detach().clone()
    before, after = 0.0, 0.0
    if coefficient_keys and server_steps > 0:
        sizes = [states[ids[0]][key].numel() for key in coefficient_keys]
        E = torch.stack([torch.cat([states[cid][key].detach().flatten() for key in coefficient_keys])
                         for cid in ids]).clone().requires_grad_(True)
        S = cosine.detach().clamp_min(0)
        S = (S + S.T) / 2
        S = S + torch.diag((S.sum(dim=1) <= 1e-12).to(S.dtype))
        inverse = S.sum(dim=1).rsqrt()
        L = torch.eye(len(ids), device=S.device, dtype=S.dtype) - inverse[:, None] * S * inverse[None, :]

        def objective(value):
            return (laplacian_weight * torch.sum(value * (L @ value))
                    + lambda_server * torch.linalg.vector_norm(value, dim=0).sum())

        before = float(objective(E).detach().cpu())
        for _ in range(server_steps):
            loss = objective(E)
            gradient, = torch.autograd.grad(loss, E)
            if not torch.isfinite(gradient).all():
                raise ValueError("服务器系数梯度出现非有限值")
            E = (E - server_lr * gradient).detach().requires_grad_(True)
        after = float(objective(E).detach().cpu())
        for row, cid in enumerate(ids):
            offset = 0
            for key, size in zip(coefficient_keys, sizes):
                output[cid][key] = E[row, offset:offset + size].detach().reshape_as(states[cid][key]).clone()
                offset += size
    diagnostic = {"client_ids": ids, "weights": weights.cpu().tolist(), "cosine": cosine.cpu().tolist(),
                  "coefficient_objective_before": before, "coefficient_objective_after": after}
    return output, diagnostic
