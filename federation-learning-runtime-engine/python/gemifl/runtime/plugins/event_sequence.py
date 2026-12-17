"""Binary classifiers over timestamped observations relative to a prediction cutoff."""
import json
import math
from collections import defaultdict

import pandas as pd
import torch
from torch import nn
from torch.nn.utils.rnn import pack_padded_sequence, pad_sequence

from .clinical_sequence import ClinicalPlugin, columns
from .input_layouts import INPUT_LAYOUTS


def observations(raw, config):
    events = json.loads(raw)
    if not isinstance(events, list):
        raise ValueError("Expected an array of events")
    result = []
    for row in events:
        if not isinstance(row, list) or len(row) not in (3, 4):
            raise ValueError("Expected [relativeHours, variable, value, optionalComparator]")
        hour, name, value = row[:3]
        op = row[3] if len(row) == 4 else ""
        if type(hour) not in (float, int) or not -config["lookbackHours"] <= hour <= 0:
            raise ValueError("Event outside observation window")
        if name not in config["variables"]:
            continue  # Fixed selection is shared across all participants.
        if op not in ("", "<", ">", "≤", "≥"):
            raise ValueError("Invalid comparison")
        if isinstance(value, str):
            if not value.strip() or op:
                raise ValueError("Invalid qualitative event")
        elif type(value) not in (int, float) or not math.isfinite(value):
            raise ValueError("Invalid measurement")
        else:
            mean, std = config["stats"][name]
            value = (value - mean) / std
        result.append((hour, config["variables"].index(name), value, op))
    return sorted(result, key=lambda r: r[0])


def encode_events(events, categories):
    prior = {}
    groups = defaultdict(list)
    for hour, index, value, op in events:
        groups[hour].append((index, value, op))
    rows, times = [], []
    previous = first = next(iter(groups), 0)
    for group, (hour, records) in enumerate(groups.items()):
        times.append([math.log1p((hour-first)/24), math.log1p((hour-previous)/24)])
        previous = hour
        for index, value, op in records:
            last, count = prior.get(index, (hour, 0))
            numeric = not isinstance(value, str)
            rows.append([group, index+1, categories.get((index, value), 0),
                         value if numeric else 0, numeric, op in ("<", "≤"), op in (">", "≥"),
                         0, 1, math.log1p(hour-last), math.log1p(count), count > 0])
        for index, _, _ in records:
            prior[index] = hour, prior.get(index, (0, 0))[1]+1
    return torch.tensor(rows or [[0.]*12], dtype=torch.float32), torch.tensor(times or [[0., 0.]])


class EventGRU(nn.Module):
    def __init__(self, n, cats, static):
        super().__init__()
        self.var = nn.Embedding(n+1, 24, padding_idx=0)
        self.cat = nn.Embedding(cats+1, 24, padding_idx=0)
        self.event = nn.Linear(33, 24)
        self.rnn = nn.GRU(26, 24, batch_first=True)
        self.head = nn.Sequential(nn.Linear(24+static, 24), nn.ReLU(), nn.Linear(24, 1))

    def forward(self, rows, times, lengths, static):
        batch, steps = times.shape[:2]
        valid = rows[:, :, 1] > 0
        data = rows[valid]
        ids = torch.arange(batch, device=rows.device)[:, None].expand_as(valid)[valid]
        group = ids * steps + data[:, 0].long()
        emb = self.var(data[:, 1].long()) + self.cat(data[:, 2].long())
        encoded = torch.tanh(self.event(torch.cat([emb, data[:, 3:]], 1)))
        pooled = encoded.new_zeros(batch*steps, 24).index_add_(0, group, encoded)
        pooled = pooled / torch.bincount(group, minlength=batch*steps).clamp_min(1)[:, None]
        seq = torch.cat([pooled.view(batch, steps, 24), times], 2)
        packed = pack_padded_sequence(seq, lengths.cpu(), batch_first=True, enforce_sorted=False)
        _, hidden = self.rnn(packed)
        return self.head(torch.cat([hidden[-1], static], 1)).squeeze(1)


def grid(events, config):
    width = config["binHours"]
    steps = config["lookbackHours"] // width
    cells = torch.zeros(steps, len(config["variables"]), 6)
    for hour, index, value, op in events:
        cell = cells[max(0, math.ceil((hour+config["lookbackHours"])/width)-1), index]
        cell[5] += 1
        if isinstance(value, str):
            cell[4] = 1
        else:
            k = 2 if op else 0
            cell[k] += value
            cell[k+1] += 1
    for k in (0, 2):
        cells[..., k] /= cells[..., k+1].clamp_min(1)
        cells[..., k+1].clamp_max_(1)
    cells[..., 5].log1p_()
    return cells


class GRUD(nn.Module):
    def __init__(self, n, static, width):
        super().__init__()
        self.width = width
        self.x_weight = nn.Parameter(torch.ones(n))
        self.x_bias = nn.Parameter(torch.zeros(n))
        self.b_weight = nn.Parameter(torch.ones(n))
        self.b_bias = nn.Parameter(torch.zeros(n))
        self.h_decay = nn.Linear(n, 24)
        self.cell = nn.GRUCell(n*6, 24)
        self.head = nn.Sequential(nn.Linear(24+static, 24), nn.ReLU(), nn.Linear(24, 1))

    def forward(self, cells, static):
        h = cells.new_zeros(len(cells), 24)
        last = bound = delta = torch.zeros_like(cells[:, 0, :, 0])
        for step in cells.unbind(1):
            x, mask, b, observed, text, count = step.unbind(-1)
            dx = torch.exp(-torch.relu(delta*self.x_weight+self.x_bias))
            db = torch.exp(-torch.relu(delta*self.b_weight+self.b_bias))
            inputs = torch.cat([x+(1-mask)*dx*last, mask, b+(1-observed)*db*bound,
                                observed, text, count], 1)
            h = self.cell(inputs, h * torch.exp(-torch.relu(self.h_decay(delta))))
            last, bound = x+(1-mask)*last, b+(1-observed)*bound
            delta = self.width + (1-torch.maximum(mask, observed))*delta
        return self.head(torch.cat([h, static], 1)).squeeze(1)


class EventPlugin(ClinicalPlugin):
    def initial_state(self, spec):
        count = sum(len(spec.get("categories", {}).get(name, [])) for name in spec["variables"])
        return EventGRU(len(spec["variables"]), count, len(spec["staticFields"])).state_dict()

    code = "PYTORCH_EVENT_GRU_CLASSIFIER"
    kind = "EVENT_GRU"

    def train(self, config):
        spec = config["modelParameter"]["modelInputConfig"]
        frame = pd.read_csv(config["input"]["dataset"]["path"])
        y = columns(frame, [spec["label"]]).flatten()
        if not len(y) or not ((y == 0) | (y == 1)).all():
            raise ValueError("Binary labels required")
        self.fit(config, frame, spec, y)

    def prepare(self, frame, spec):
        names, fields = spec["variables"], spec["staticFields"]
        keys = names + fields + [spec["label"], spec["eventsField"]]
        if (not names or len(set(keys)) != len(keys) or type(spec["lookbackHours"]) is not int
                or spec["lookbackHours"] <= 0 or not 0 < spec.get("positiveWeight", 1) < math.inf):
            raise ValueError("Invalid event mapping")
        for key in names + fields:
            mean, std = spec["stats"][key]
            if not math.isfinite(mean) or not math.isfinite(std) or std <= 0:
                raise ValueError("Invalid shared normalization")
        static = torch.empty(len(frame), len(fields))
        for i, field in enumerate(fields):
            mean, std = spec["stats"][field]
            static[:, i] = ((columns(frame, [field]).flatten()-mean)/std).nan_to_num(nan=0.)
        samples = [observations(raw, spec) for raw in frame[spec["eventsField"]]]
        model, tensors = self.encode(samples, spec)
        return model, (*tensors, static), nn.BCEWithLogitsLoss(pos_weight=torch.tensor(float(spec.get("positiveWeight", 1))))

    def encode(self, samples, spec):
        pairs = [(i, text) for i, name in enumerate(spec["variables"])
                 for text in spec.get("categories", {}).get(name, [])]
        cats = {pair: i+1 for i, pair in enumerate(pairs)}
        rows, times = zip(*(encode_events(events, cats) for events in samples))
        model = EventGRU(len(spec["variables"]), len(pairs), len(spec["staticFields"]))
        return model, (pad_sequence(rows, batch_first=True), pad_sequence(times, batch_first=True),
                       torch.tensor(list(map(len, times))))


class GridPlugin(EventPlugin):
    def initial_state(self, spec):
        return GRUD(len(spec["variables"]), len(spec["staticFields"]), spec["binHours"]).state_dict()

    code = "PYTORCH_GRUD_CLASSIFIER"
    kind = "GRUD"

    def encode(self, samples, spec):
        width = spec["binHours"]
        max_bins = INPUT_LAYOUTS["time-grid-v1"]["rules"]["grid"]["maxBins"]
        if type(width) is not int or width <= 0 or spec["lookbackHours"] % width or spec["lookbackHours"] // width > max_bins:
            raise ValueError("Invalid time grid")
        if len(samples) * (spec["lookbackHours"] // width) * len(spec["variables"]) * 6 > 200_000_000:
            raise ValueError("Time grid exceeds memory budget; increase binHours")
        return GRUD(len(spec["variables"]), len(spec["staticFields"]), width), (
            torch.stack([grid(events, spec) for events in samples]),)
