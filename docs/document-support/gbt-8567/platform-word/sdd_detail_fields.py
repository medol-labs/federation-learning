"""Select operation data elements from the current codegen model."""

import json
from pathlib import Path


ROLE_KINDS = {"输入": "commands", "结果": "events", "查询结果": "readmodels"}
CONTEXT_ONLY = {
    "projectionUpdatedAt", "userId", "sessionId", "correlationId", "causationId", "traceId", "tenantId",
}
RESULT_FIELDS = {
    "state", "status", "failureReason", "rejectionReason", "blockedReason", "observedStatus",
    "result", "successful", "reason", "schemaCompatible", "labelCompatible", "artifactRef",
}
HEADERS = ("类别", "字段名称/标识符", "数据类型", "可空", "来源或用途")


def load_field_selection():
    return json.loads(Path(__file__).with_name("sdd-detail-fields.json").read_text(encoding="utf-8"))


def fields_by_role(slice_):
    for role, kind in ROLE_KINDS.items():
        by_name = {}
        for item in slice_[kind]:
            for field in item.get("fields", ()):
                name = field["name"]
                prior = by_name.get(name)
                if prior is None:
                    by_name[name] = field
                else:
                    by_name[name] = {**prior, "optional": prior.get("optional") or field.get("optional")}
        yield role, by_name


def formatted_type(field):
    return field["type"] + ("[]" if field.get("cardinality") == "Multiple" else "")


def field_origin(field):
    if field.get("generated"):
        return "系统生成"
    if field.get("portOutput"):
        return "外部能力返回"
    source = field.get("source") or {}
    if source.get("kind") == "direct" and any("." in value and value.split(".", 1)[0].endswith(
        ("Catalog", "Overview", "Dashboard", "ReadModel")
    ) for value in source.get("from", ())):
        return "取自关联查询记录"
    origins = {
        "direct": "来自上游输入或事件",
        "context": "取自关联记录",
        "derived": "按业务规则取得",
    }
    return origins.get(source.get("kind"))


def detail_fields(row, selection, *, tabulate=False):
    groups = dict(fields_by_role(row["slice"]))
    if selection:
        elements = []
        for role, fields in selection.items():
            for name, description in fields.items():
                field = groups[role].get(name)
                if field is None:
                    raise ValueError(f"{row['id']} has no {role} field named {name}")
                origin = field_origin(field)
                note = f"{description.rstrip('。')}；{origin}。" if origin and origin not in description else description
                elements.append((role, name, formatted_type(field), "是" if field.get("optional") else "否", note))
        return elements

    summaries, elements = [], []
    for role, fields in groups.items():
        active = [f for f in fields.values() if f["name"] not in CONTEXT_ONLY or f.get("idAttribute") or f.get("query")]
        if not active:
            continue
        if role == "结果" and groups["输入"]:
            newer = [f for f in active if f["name"] not in groups["输入"] or f["name"] in RESULT_FIELDS]
            active = newer or [f for f in active if f.get("idAttribute")] or active[:1]
        limit = {"输入": 6, "结果": 4, "查询结果": 6}[role]
        prioritized = sorted(active, key=lambda f: (
            not (f.get("idAttribute") or f["name"] in RESULT_FIELDS),
            not (f.get("query") or f.get("display")),
            bool(f.get("technicalAttribute") and not f.get("idAttribute")),
        ))
        chosen = prioritized[:limit]
        if tabulate:
            for field in chosen:
                notes = field_origin(field) or ("业务关联标识" if field.get("idAttribute") else None)
                if notes is None and field.get("query"):
                    notes = "可作为查询条件"
                elements.append((role, field["name"], formatted_type(field),
                                 "是" if field.get("optional") else "否", notes or "—"))
        values = "、".join(f"{f['name']}（{formatted_type(f)}）" for f in chosen)
        summaries.append(f"{role}：{values}")
    return elements if tabulate else "；".join(summaries)
