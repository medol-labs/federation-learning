"""FedOUR-MLP-PUB 的表格模型；客户端聚合由独立的联邦模块负责。"""
from math import isfinite
from numbers import Integral, Real

import torch
from torch import nn
from torch.nn import functional as F


def _positive_integer(value, name):
    if isinstance(value, bool) or not isinstance(value, Integral) or value <= 0:
        raise ValueError(f"{name} 必须是正整数")
    return int(value)


class IFC(nn.Module):
    """共享与个性化低秩交互，沿特征维进行 L1 归一化。"""

    def __init__(self, input_dim, rank):
        super().__init__()
        self.U_u = nn.Parameter(torch.empty(input_dim, rank))
        self.U_s = nn.Parameter(torch.empty(input_dim, rank))
        nn.init.xavier_uniform_(self.U_u)
        nn.init.xavier_uniform_(self.U_s)

    @staticmethod
    def interaction(x, factor):
        # 保留低秩顺序，避免构造 d × d 的投影矩阵。
        raw = x * ((x @ factor) @ factor.T)
        return F.normalize(raw, p=1, dim=1, eps=1e-12)

    def forward(self, x):
        return self.interaction(x, self.U_u), self.interaction(x, self.U_s)


class BasisLinear(nn.Module):
    """共享基矩阵与普通可训练系数组成的全连接层。"""

    def __init__(self, input_dim, output_dim, num_bases):
        super().__init__()
        self.bases = nn.Parameter(torch.empty(num_bases, input_dim, output_dim))
        self.coefficients = nn.Parameter(torch.full((num_bases,), 1.0 / num_bases))
        self.bias = nn.Parameter(torch.zeros(output_dim))
        for basis in self.bases:
            nn.init.xavier_uniform_(basis)

    def forward(self, x):
        # 系数允许为负且不做 softmax，L1 才能提供预期的稀疏约束。
        weight = (self.coefficients[:, None, None] * self.bases).sum(dim=0)
        return x @ weight + self.bias


class FedOURMLP(nn.Module):
    """两层字典 MLP，输出未经过 sigmoid 的一维二分类 logits。

    U_s 与两层 coefficients 为个性化状态，其余状态共享。
    本模型只定义可训练计算，不执行客户端聚合或使用患者标签。
    """

    def __init__(self, input_dim, hidden_sizes=(64, 32), rank=8, num_bases=2, dropout=0.1,
                 use_feature_augmentation=True, use_mlp_decomposition=True):
        super().__init__()
        input_dim = _positive_integer(input_dim, "input_dim")
        rank = _positive_integer(rank, "rank")
        num_bases = _positive_integer(num_bases, "num_bases")
        if rank >= input_dim:
            raise ValueError("rank 必须小于 input_dim")
        try:
            hidden_sizes = tuple(hidden_sizes)
        except TypeError as exc:
            raise ValueError("hidden_sizes 必须包含两个正整数") from exc
        if len(hidden_sizes) != 2:
            raise ValueError("hidden_sizes 必须包含两个正整数")
        hidden_sizes = tuple(_positive_integer(size, "hidden_sizes") for size in hidden_sizes)
        if (isinstance(dropout, bool) or not isinstance(dropout, Real)
                or not isfinite(dropout) or not 0 <= dropout < 1):
            raise ValueError("dropout 必须是 [0, 1) 内的有限实数")

        if type(use_feature_augmentation) is not bool or type(use_mlp_decomposition) is not bool:
            raise ValueError("结构开关必须为布尔值")
        self.use_feature_augmentation = use_feature_augmentation
        self.use_mlp_decomposition = use_mlp_decomposition
        self.input_dim = input_dim
        self.hidden_sizes = hidden_sizes
        self.rank = rank
        self.num_bases = num_bases
        self.ifc = IFC(input_dim, rank) if use_feature_augmentation else None
        first_dim = 2 * input_dim if use_feature_augmentation else input_dim
        if use_mlp_decomposition:
            layers = [BasisLinear(first_dim, hidden_sizes[0], num_bases),
                      BasisLinear(hidden_sizes[0], hidden_sizes[1], num_bases)]
        else:
            layers = [nn.Linear(first_dim, hidden_sizes[0]), nn.Linear(hidden_sizes[0], hidden_sizes[1])]
        self.layers = nn.ModuleList(layers)
        self.dropout = nn.Dropout(float(dropout))
        self.head = nn.Linear(hidden_sizes[-1], 1)

    def _validate_input(self, x):
        if not isinstance(x, torch.Tensor):
            raise TypeError("输入必须为 torch.Tensor")
        if x.ndim != 2 or x.shape[1] != self.input_dim:
            raise ValueError(f"输入形状必须为 (n, {self.input_dim})")
        if not x.is_floating_point():
            raise TypeError("输入必须为浮点张量")
        if not torch.isfinite(x).all():
            raise ValueError("输入包含非有限值")

    def forward(self, x):
        self._validate_input(x)
        if self.ifc is None:
            z_u = z_s = torch.zeros_like(x)
            hidden = x
        else:
            z_u, z_s = self.ifc(x)
            hidden = torch.cat((x, z_u + z_s), dim=1)
        for layer in self.layers:
            hidden = self.dropout(F.relu(layer(hidden)))
        return {"logits": self.head(hidden).squeeze(-1),
                "z_u": z_u, "z_s": z_s, "hidden": hidden}

    def regularization(self, output, *, compute_hsic=True):
        """返回未加权的线性核 HSIC 和两层系数的 L1 标量。"""
        z_u, z_s = output["z_u"], output["z_s"]
        n = z_u.shape[0]
        if not compute_hsic or self.ifc is None:
            hsic = output["logits"].sum() * 0.0
        elif n < 2:
            # 与两个 IFC 分支相连，即使单样本也可单独 backward。
            hsic = (z_u.sum() + z_s.sum()) * 0.0
        else:
            centered_u = z_u - z_u.mean(dim=0, keepdim=True)
            centered_s = z_s - z_s.mean(dim=0, keepdim=True)
            # ||Z_u^T H Z_s||_F² 等于 trace(K_u H K_s H)。
            cross_covariance = centered_u.T @ centered_s
            hsic = cross_covariance.square().sum() / ((n - 1) ** 2)
        sparsity = (sum(layer.coefficients.abs().sum() for layer in self.layers)
                    if self.use_mlp_decomposition else output["logits"].sum() * 0.0)
        return {"hsic": hsic, "sparsity": sparsity}

    def functional_embedding(self, probes):
        """返回个性化 IFC 的探针均值 (d,)，与 dropout 状态无关。"""
        self._validate_input(probes)
        if probes.shape[0] == 0:
            raise ValueError("探针必须包含至少一行")
        if self.ifc is None:
            return probes.new_zeros(self.input_dim)
        return self.ifc.interaction(probes, self.ifc.U_s).mean(dim=0)

    def personal_keys(self):
        """完整 state_dict 中的个性化参数键。"""
        return (("ifc.U_s",) if self.ifc is not None else ()) + self.coefficient_keys()

    def coefficient_keys(self):
        """供服务器系数协调使用的完整 state_dict 键。"""
        return (tuple(f"layers.{index}.coefficients" for index in range(len(self.layers)))
                if self.use_mlp_decomposition else ())
