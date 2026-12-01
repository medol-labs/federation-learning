"""Render chapter-level SDD trace tables from one bidirectional mapping."""

import json
import re
from argparse import ArgumentParser
from collections import defaultdict
from io import BytesIO
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from docx.table import Table

from sdd_interfaces import save_section
from sdd_io_decisions import compact, replace_text


INTRO = (
    "本章将需规中的功能和约束追溯到本说明第3章设计决策、第4章体系结构与接口设计及第5章详细设计。"
    "功能追溯以功能组为单位，不展开组内的具体操作。正向表从需求查找设计落点，"
    "逆向表按设计章节查找需求依据。表中对应关系用于核对设计覆盖范围，不代表实现或验收已完成。"
)
CAPABILITY_INTRO = (
    "本章仅追溯需规第 3.4.1 至 3.4.4 节的模块能力需求与本说明第 5 章的详细设计。"
    "功能追溯以功能组为单位，不展开组内的具体操作。正向表从能力需求查找详细设计，"
    "逆向表从详细设计查找能力需求依据。表中对应关系不代表实现或验收已完成。"
)


def heading_index(doc, first, last):
    index = defaultdict(list)
    counters = [2, 0, 0, 0, 0, 0]
    active = False
    for p in doc.paragraphs:
        if not (match := re.fullmatch(r"Heading ([1-6])", p.style.name)):
            continue
        title = p.text.strip()
        level = int(match[1])
        if level == 1 and title == first:
            active = True
        if not active:
            continue
        if level == 1 and title == last:
            return index
        counters[level - 1] += 1
        counters[level:] = [0] * (6 - level)
        index[title].append(tuple(counters[:level]))
    raise ValueError(f"Missing heading boundary: {last}")


def reference(index, title, chapter=None):
    numbers = [number for number in index.get(title, []) if chapter is None or number[0] == chapter]
    if len(numbers) != 1:
        raise ValueError(f"Missing or ambiguous trace reference: {title}")
    return numbers[0], f"{'.'.join(map(str, numbers[0]))} {title}"


def requirement_reference(doc, index, title, unnumbered):
    if title in index or title not in unnumbered:
        return reference(index, title)
    parent = unnumbered[title]
    number, _ = reference(index, parent)
    paragraphs = doc.paragraphs
    start, = [i for i, p in enumerate(paragraphs)
              if p.style.name == f"Heading {len(number)}" and p.text.strip() == parent]
    boundary = {f"Heading {level}" for level in range(1, len(number) + 1)}
    matches = 0
    for p in paragraphs[start + 1:]:
        if p.style.name in boundary:
            break
        if p.text.strip() == title:
            matches += 1
    if matches != 1:
        raise ValueError(f"Missing or ambiguous requirement {title} under {parent}")
    return number, f"{'.'.join(map(str, number))} {title}"


def mapping_rows(sdd, srs, config, *, capability_only=False):
    design_index = heading_index(sdd, "CSCI级设计决策", "需求可追踪性")
    requirement_index = heading_index(srs, "需求", "合格性规定")
    design = {key: tuple(sorted(reference(design_index, ref, chapter) for ref in refs))
              for groups, chapter in ((config["design_groups"], None), (config["detail_groups"], 5))
              for key, refs in groups.items()}
    if any(len(number) != 3 for key in config["detail_groups"] for number, _ in design[key]):
        raise ValueError("Chapter 5 traceability must stop at a functional group")
    forward = []
    inverse = defaultdict(set)
    mappings = list(config["requirements"])
    if not capability_only:
        mappings.extend(config.get("cross_chapter_requirements", ()))
    for req, groups in mappings:
        if capability_only:
            groups = [key for key in groups if key in config["detail_groups"]]
            if not groups:
                continue
        requirement_refs = tuple(sorted(requirement_reference(
            srs, requirement_index, ref, config.get("unnumbered_requirements", {})
        ) for ref in req))
        if capability_only:
            requirement_refs = tuple(ref for ref in requirement_refs
                                     if ref[0][:3] in ((3, 4, 1), (3, 4, 2), (3, 4, 3), (3, 4, 4)))
            if not requirement_refs:
                continue
        design_refs = tuple(sorted({ref for key in groups for ref in design[key]}))
        forward.append((requirement_refs, design_refs))
        for key in groups:
            inverse[key].update(requirement_refs)
    if not capability_only and inverse.keys() != design.keys():
        raise ValueError("Unmapped design group in trace configuration")
    if not forward:
        raise ValueError("No trace relationships in the selected scope")
    reverse = [(design[key], tuple(sorted(req))) for key, req in inverse.items()]
    return sorted(forward), sorted(reverse)


def write_trace_table(doc, title, rows, *, reverse):
    caption, = [p for p in doc.paragraphs if re.fullmatch(rf"表\s+\d+\s+{title}", p.text.strip())]
    old = caption._p.getnext()
    if old is None or old.tag != qn("w:tbl"):
        raise ValueError(f"Missing table for {title}")
    previous = Table(old, doc._body)
    if len(previous.columns) not in (3, 4):
        raise ValueError(f"Unexpected table size for {title}")
    captions = ("需规需求名称/标识", "软设设计名称/标识")
    values = (("序号",), *((value,) for value in (captions[::-1] if reverse else captions)))
    table = doc.add_table(rows=0, cols=3)
    old.addprevious(table._tbl)
    old.getparent().remove(old)
    caption.paragraph_format.keep_with_next = True
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    widths = tuple(map(Cm, (1.0, 7.15, 7.15)))
    for column, width in zip(table.columns, widths, strict=True):
        column.width = width
    all_rows = [values] + [
        ((str(i),), *(tuple(ref[1] for ref in group) for group in pair))
        for i, pair in enumerate(rows, 1)
    ]
    for i, values in enumerate(all_rows):
        row = table.add_row()
        props = row._tr.get_or_add_trPr()
        props.append(OxmlElement("w:cantSplit"))
        if i == 0:
            props.append(OxmlElement("w:tblHeader"))
        for j, (cell, items, width) in enumerate(zip(row.cells, values, widths, strict=True)):
            cell.width = width
            for k, item in enumerate(items):
                p = cell.paragraphs[0] if k == 0 else cell.add_paragraph()
                compact(p)
                p.paragraph_format.line_spacing = Pt(14)
                p.paragraph_format.keep_with_next = i == 0
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER if j == 0 or i == 0 else WD_ALIGN_PARAGRAPH.LEFT
                run = p.add_run(item)
                run.font.name = "Times New Roman"
                run.font.size = Pt(10.5)
                run.bold = i == 0


def revise_trace_summary(source, requirements, *, capability_only=False):
    doc = Document(BytesIO(source))
    srs = Document(BytesIO(requirements))
    config = json.loads(Path(__file__).with_name("sdd-trace-summary.json").read_text(encoding="utf-8"))
    forward, reverse = mapping_rows(doc, srs, config, capability_only=capability_only)
    paragraphs = doc.paragraphs
    chapter, = [i for i, p in enumerate(paragraphs)
                if p.style.name == "Heading 1" and p.text.strip() == "需求可追踪性"]
    forward_heading = next(p for p in paragraphs[chapter + 1:] if p.style.name == "Heading 2")
    if forward_heading.text.strip() != "正向追溯":
        raise ValueError("Expected a forward trace section")
    introduction = paragraphs[chapter + 1:paragraphs.index(forward_heading)]
    candidates = [p for p in introduction if p.text.strip() == INTRO or "正向表" in p.text and "逆向表" in p.text]
    if len(candidates) != 1:
        raise ValueError("Missing or ambiguous section 6 trace introduction")
    replace_text(candidates[0], CAPABILITY_INTRO if capability_only else INTRO)
    write_trace_table(doc, "正向追溯表", forward, reverse=False)
    write_trace_table(doc, "逆向追溯表", reverse, reverse=True)
    return save_section(source, doc)


def main():
    parser = ArgumentParser(description=__doc__)
    for flag in ("input", "requirements", "output"):
        parser.add_argument(f"--{flag}", type=Path, required=True)
    parser.add_argument("--capability-only", action="store_true",
                        help="Trace only module capability requirements to Chapter 5 functional groups")
    args = parser.parse_args()
    if args.output.suffix.lower() != ".docx":
        parser.error("Output must be a .docx file")
    result = revise_trace_summary(args.input.read_bytes(), args.requirements.read_bytes(),
                                  capability_only=args.capability_only)
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("xb") as f:
        f.write(result)
    print(args.output.resolve())


if __name__ == "__main__":
    main()
