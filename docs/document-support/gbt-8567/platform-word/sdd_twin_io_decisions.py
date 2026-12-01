"""Keep module-level decisions in 3.1 and move function-level designs to Chapter 5."""

import json
import re
from collections import Counter
from io import BytesIO
from pathlib import Path

from docx import Document
from docx.oxml.ns import qn
from docx.table import Table
from docx.text.paragraph import Paragraph

from sdd_chapter3 import write_decision_content
from sdd_interface_terms import replace_labels, text
from sdd_interfaces import save_section
from sdd_io_decisions import FEDERATION_TABLE, insert_io_table, replace_text

MODULES = {"SZR": 2, "FXPG": 3, "XTGL": 4}
CODE = re.compile(r"/(LBLS-GN-(SZR|FXPG|XTGL)(?:-[A-Z0-9]+)*)$")
CAPTION = re.compile(r"^([图表])\s*(\d+)\s*\S")
OLD_TRACE = re.compile(r"^3\.1\.[234](?:\.\d+)+\s*")
SECONDARY = {"输入/输出数据流图", "输入/输出说明", "行为设计决策"}
SUMMARY = "主要输入输出"
DATABASE = "CSCI的数据库/数据文件决策"


def section_heading(paragraphs, level, title):
    heading, = [p for p in paragraphs if p.style.name == f"Heading {level}" and p.text.strip() == title]
    return heading


def chapter_targets(paragraphs):
    start = paragraphs.index(section_heading(paragraphs, 1, "CSCI详细设计"))
    stop = paragraphs.index(section_heading(paragraphs, 1, "需求可追踪性"))
    headings = [p for p in paragraphs[start + 1:stop + 1] if re.fullmatch(r"Heading [1-6]", p.style.name)]
    counts = [0, 0]
    targets = {}
    for index, p in enumerate(headings[:-1]):
        if p.style.name == "Heading 2":
            counts = [0, 0]
        depth = {"Heading 3": 0, "Heading 4": 1}.get(p.style.name)
        if depth is None or not (match := CODE.search(p.text.strip())):
            continue
        counts[depth] += 1
        counts[depth + 1:] = [0] * (1 - depth)
        code, module = match.groups()
        number = ".".join(map(str, (5, MODULES[module], *counts[:depth + 1])))
        if code in targets:
            raise ValueError(f"Duplicate Chapter 5 design identifier: {code}")
        targets[code] = (headings[index + 1], number, p.text.strip())
    return targets


def module_sections(doc):
    paragraphs = doc.paragraphs
    end = section_heading(paragraphs, 2, DATABASE)
    start = section_heading(paragraphs, 2, "输入/输出设计决策")
    modules = [p for p in paragraphs[paragraphs.index(start):paragraphs.index(end)]
               if p.style.name == "Heading 3" and (match := CODE.search(p.text.strip()))
               and match[1] == f"LBLS-GN-{match[2]}"]
    if len(modules) != len(MODULES):
        raise ValueError("Missing module headings in section 3.1")
    for first, last in zip(modules, modules[1:] + [end], strict=True):
        yield first, last


def package_details(doc, first, last):
    code = None
    groups = {}
    node = first._p.getnext()
    while node is not last._p:
        if node is None or node.tag not in (qn("w:p"), qn("w:tbl")):
            raise ValueError("Unexpected element in detailed input/output material")
        if node.tag == qn("w:p") and Paragraph(node, doc._body).style.name.startswith("Heading"):
            if match := CODE.search(text(node).strip()):
                code = match[1]
                if code in groups:
                    raise ValueError(f"Duplicate source module function {code}")
                groups[code] = []
        if code is None:
            if text(node).strip():
                raise ValueError("Unexpected module introduction before function-level material")
            groups.setdefault(None, []).append(node)
        else:
            groups[code].append(node)
        node = node.getnext()
    return groups


def retain_caption_reference(node, prefix):
    fields = list(node.iter(qn("w:instrText")))
    numbered_ref = re.compile(rf"[表图]\s+{re.escape(prefix)}-\d+")
    if len(fields) != 1 or not re.match(r"^\s*REF\s+", fields[0].text or "") or not numbered_ref.search(text(node)):
        return
    # Keep the verified caption text, not a REF field pointing to an old draft's bookmark.
    for field in [fields[0], *node.iter(qn("w:fldChar"))]:
        field.getparent().remove(field)


def move_details(doc, nodes, target, number):
    labels = {}
    counts = Counter()
    for node in nodes:
        if node.tag != qn("w:p"):
            continue
        p = Paragraph(node, doc._body)
        if p.style.name in ("RS-图-题注", "RS-表-题注") and (match := CAPTION.match(p.text.strip())):
            kind, old = match.groups()
            counts[kind] += 1
            label = f"{kind} {number}-{counts[kind]}"
            for spelling in (f"{kind} {old}", f"{kind}{old}"):
                labels[spelling] = label
    if labels:
        alternatives = "|".join(re.escape(k) for k in sorted(labels, key=len, reverse=True))
        pattern = re.compile(rf"(?:{alternatives})(?![\d.\-])")

    for index, node in enumerate(nodes):
        if node.tag == qn("w:p"):
            p = Paragraph(node, doc._body)
            if index == 0:
                if len(nodes) == 1 and next(node.iter(qn("w:bookmarkStart")), None) is None:
                    node.getparent().remove(node)
                    continue
                p.style = "Normal"
                replace_text(p, "本功能的输入、输出与行为")
                p.paragraph_format.keep_with_next = True
                for run in p.runs:
                    run.bold = True
            elif p.style.name.startswith("Heading") and p.text.strip() in SECONDARY:
                p.style = "Normal"
                p.paragraph_format.keep_with_next = True
                for run in p.runs:
                    run.bold = True
            if labels:
                replace_labels(node, pattern, labels)
                retain_caption_reference(node, number)
        elif node.tag == qn("w:tbl"):
            table = Table(node, doc._body)
            headers = [cell.text.strip() for cell in table.rows[0].cells]
            if "响应时间" in headers:
                column = headers.index("响应时间")
                for row in list(table.rows)[1:]:
                    cell = row.cells[column]
                    if re.fullmatch(r"≤\s*\d+(?:\.\d+)?\s*s", cell.text.strip()) and len(cell.paragraphs) == 1:
                        replace_text(cell.paragraphs[0], "见需规对应指标")
        target._p.addprevious(node)


def update_trace(doc, targets):
    for p in doc.paragraphs:
        label = p.text.strip()
        reverse = label.endswith("逆向追溯表")
        if not (reverse or label.endswith("正向追溯表")) or not label.startswith("表"):
            continue
        node = p._p.getnext()
        if node is None or node.tag != qn("w:tbl"):
            raise ValueError("Missing trace table")
        for row in list(Table(node, doc._body).rows)[1:]:
            cell = row.cells[1 if reverse else 2]
            value = cell.text.strip()
            if not OLD_TRACE.match(value):
                continue
            match = CODE.search(value)
            if match is None or match[1] not in targets or len(cell.paragraphs) != 1:
                raise ValueError(f"Cannot locate Chapter 5 target for {value}")
            _, number, title = targets[match[1]]
            replace_text(cell.paragraphs[0], f"{number} {title}")


def revise_twin_io_decisions(source):
    doc = Document(BytesIO(source))
    sections = list(module_sections(doc))
    matches = [match[1] for p in doc.paragraphs if (match := FEDERATION_TABLE.fullmatch(p.text.strip()))]
    if len(matches) > 1:
        raise ValueError("Ambiguous federation learning input/output table")
    first_number = matches[0] if matches else "表 2-1"
    content = json.loads(Path(__file__).with_name("sdd-twin-io-decisions.json").read_text(encoding="utf-8"))
    targets = None
    changed = False
    for first, last in sections:
        module = CODE.search(first.text.strip())[2]
        decision = content[module]
        number = f"{first_number}-{MODULES[module] - 1}"
        caption = f"{number} {first.text.rpartition('/')[0]}"
        first_body = first._p.getnext()
        if text(first_body).strip() == decision["overview"]:
            continue
        if text(first_body).strip() == SUMMARY:
            node = first_body
            while node is not last._p:
                if node is None or node.tag != qn("w:p") or next(node.iter(qn("w:drawing")), None) is not None:
                    raise ValueError("Unexpected content in module-level decisions")
                following = node.getnext()
                node.getparent().remove(node)
                node = following
        else:
            if targets is None:
                targets = chapter_targets(doc.paragraphs)
            for code, nodes in package_details(doc, first, last).items():
                if code is None:
                    for node in nodes:
                        node.getparent().remove(node)
                    continue
                if code not in targets:
                    raise ValueError(f"Missing Chapter 5 target for {code}")
                target, design_number, _ = targets[code]
                move_details(doc, nodes, target, design_number)
        last.insert_paragraph_before(decision["overview"])
        reference = last.insert_paragraph_before(
            f"主要输入、输出和设计决策见{number}。接口设计见 4.5，逐功能的处理见 5.{MODULES[module]}。"
        )
        reference.paragraph_format.keep_with_next = True
        insert_io_table(doc, last, caption, decision["rows"])
        write_decision_content(last, [(4, "行为设计决策"),
                                      *((None, f"（{i}）{value}") for i, value in enumerate(decision["behavior"], 1))])
        changed = True
    if targets is not None:
        update_trace(doc, targets)
    return save_section(source, doc) if changed else source
