"""Update platform boundary and federation learning input/output decisions in 3.1."""

import json
import re
from io import BytesIO
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from docx.table import Table

from sdd_federation_decisions import update_federation_decision
from sdd_interfaces import save_section

START = "联邦学习模块输入/输出设计决策/LBLS-GN-LBXX"
END = "医疗数字人模块输入/输出设计决策/LBLS-GN-SZR"
PLATFORM_TITLE = "输入/输出设计决策"
PLATFORM_TABLE = re.compile(r"^(表\s+\d+(?:-\d+)?)\s+平台总体输入/输出$")
FEDERATION_TABLE = re.compile(r"^(表\s+\d+(?:-\d+)?)\s+联邦学习模块输入/输出设计决策$")
IO_HEADERS = ("交换场景", "主要输入", "主要输出", "设计决策")


def compact(paragraph):
    fmt = paragraph.paragraph_format
    fmt.first_line_indent = fmt.left_indent = fmt.right_indent = Pt(0)
    fmt.space_before, fmt.space_after, fmt.line_spacing = Pt(0), Pt(2), 1.2
    props = paragraph._p.get_or_add_pPr()
    indent = props.get_or_add_ind()
    for attribute in ("firstLineChars", "leftChars", "rightChars"):
        indent.set(qn(f"w:{attribute}"), "0")
    grid = props.find(qn("w:snapToGrid"))
    if grid is None:
        grid = OxmlElement("w:snapToGrid")
        props.insert_element_before(grid, "w:spacing", "w:ind")
    grid.set(qn("w:val"), "0")


def replace_text(paragraph, value):
    runs = [run for run in paragraph.runs if run.text]
    if not runs:
        paragraph.add_run(value)
        return
    runs[0].text = value
    for run in runs[1:]:
        run.text = ""


def update_platform_overview(doc, federation, content):
    heading, = [p for p in doc.paragraphs if p.text.strip() == PLATFORM_TITLE and p.style.name == "Heading 2"]
    overview = content["platform_overview"]
    node = heading._p.getnext()
    if node is federation._p:
        # Older layout packs lack the platform table and already use table 3 elsewhere.
        federation.insert_paragraph_before(overview)
        return
    section = [p for p in doc.paragraphs if p._p is node]
    if len(section) != 1:
        raise ValueError("Unexpected introduction in section 3.1")
    intro = section[0]
    if node.getnext() is federation._p and intro.text == overview:
        return
    caption, = [p for p in doc.paragraphs if p._p is node.getnext() and PLATFORM_TABLE.fullmatch(p.text.strip())]
    table_node = caption._p.getnext()
    if table_node is None or table_node.tag != qn("w:tbl") or table_node.getnext() is not federation._p:
        raise ValueError("Unexpected platform input/output table in section 3.1")
    number = PLATFORM_TABLE.fullmatch(caption.text.strip())[1]
    replace_text(intro, overview + content["platform_table_reference"].format(table=number))
    caption.paragraph_format.keep_with_next = True
    table = Table(table_node, doc._body)
    expected = ("序号", "类型", "信息内容", "来源/去向", "承载方式", "设计约束")
    if tuple(cell.text.strip() for cell in table.rows[0].cells) != expected or len(table.rows) != len(content["platform_rows"]) + 1:
        raise ValueError("Unexpected platform input/output table layout")
    for index, (row, values) in enumerate(zip(table.rows, [expected, *content["platform_rows"]], strict=True)):
        properties = row._tr.get_or_add_trPr()
        if properties.find(qn("w:cantSplit")) is None:
            properties.append(OxmlElement("w:cantSplit"))
        for cell, value in zip(row.cells, values, strict=True):
            if len(cell.paragraphs) != 1:
                raise ValueError("Unexpected platform input/output table cell layout")
            paragraph = cell.paragraphs[0]
            compact(paragraph)
            paragraph.paragraph_format.line_spacing = Pt(15)
            paragraph.paragraph_format.keep_with_next = index == 0
            if index:
                replace_text(paragraph, value)


def revise_io_decisions(source):
    content = json.loads(Path(__file__).with_name("sdd-io-decisions.json").read_text(encoding="utf-8"))
    doc = Document(BytesIO(source))
    anchors = [p for p in doc.paragraphs if p.text.strip() in (START, END)]
    if [p.text.strip() for p in anchors] != [START, END]:
        raise ValueError("Missing or ambiguous boundaries for 3.1.1")
    first, end = anchors
    update_platform_overview(doc, first, content)
    nodes = []
    node = first._p.getnext()
    while node is not end._p:
        if node is None:
            raise ValueError("Unterminated section 3.1.1")
        nodes.append(node)
        node = node.getnext()
    table_caption = content["caption"]
    for node in nodes:
        if node.tag == qn("w:p") and not list(node.iter(qn("w:drawing"))):
            wording = "".join(t.text or "" for t in node.iter(qn("w:t"))).strip()
            if FEDERATION_TABLE.fullmatch(wording):
                table_caption = wording
            continue
        if node.tag == qn("w:tbl") and tuple(c.text for c in Table(node, first._parent).rows[0].cells
                                             ) == tuple(content["headers"]):
            continue
        raise ValueError("Unexpected content in 3.1.1, not replacing it")
    for node in nodes:
        node.getparent().remove(node)

    end.insert_paragraph_before(content["overview"])
    number = FEDERATION_TABLE.fullmatch(table_caption)[1]
    end.insert_paragraph_before(content["reference"].format(table=number)).paragraph_format.keep_with_next = True
    insert_io_table(doc, end, table_caption, content["rows"])
    update_federation_decision(doc, "behavior")
    return save_section(source, doc)


def insert_io_table(doc, end, title, rows):
    caption = end.insert_paragraph_before()
    compact(caption)
    caption.alignment = WD_ALIGN_PARAGRAPH.CENTER
    caption.paragraph_format.keep_with_next = True
    caption.add_run(title).font.size = Pt(12)

    widths = (2.75, 3.65, 3.6, 5.0)
    table = doc.add_table(rows=0, cols=len(widths))
    end._p.addprevious(table._tbl)
    table.style = "Table Grid"
    table.autofit = False
    for column, width in zip(table.columns, widths, strict=True):
        column.width = Cm(width)
    for index, values in enumerate([IO_HEADERS, *rows]):
        row = table.add_row()
        properties = row._tr.get_or_add_trPr()
        properties.append(OxmlElement("w:cantSplit"))
        if index == 0:
            properties.append(OxmlElement("w:tblHeader"))
        for cell, text, width in zip(row.cells, values, widths, strict=True):
            cell.width = Cm(width)
            p = cell.paragraphs[0]
            compact(p)
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER if index == 0 else WD_ALIGN_PARAGRAPH.LEFT
            run = p.add_run(text)
            run.font.size, run.bold = Pt(10.5), index == 0
