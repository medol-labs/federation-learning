"""Import the non-federation execution plans from another edition of the SDD."""

from argparse import ArgumentParser
from copy import deepcopy
from io import BytesIO
from pathlib import Path

from docx import Document
from docx.oxml.ns import qn
from lxml import etree

from sdd_interfaces import save_section


EXECUTION_MODULES = (
    "医疗数字人模块执行方案",
    "风险动态评估与管理模块执行方案",
    "系统管理模块执行方案",
)
REL_NS = qn("r:embed").split("}", 1)[0] + "}"


def execution_range(doc):
    namespace = tuple(p for p in doc.paragraphs if p.style.name in ("Heading 2", "Heading 3"))
    start, = [i for i, p in enumerate(namespace) if p.style.name == "Heading 2" and p.text.strip() == "执行概念"]
    stop = next(i for i in range(start + 1, len(namespace)) if namespace[i].style.name == "Heading 2")
    if namespace[stop].text.strip() != "接口设计":
        raise ValueError("Expected the interface chapter after the execution concept")
    block = [p for p in namespace[start + 1:stop] if p.text.strip() in EXECUTION_MODULES]
    if tuple(p.text.strip() for p in block) != EXECUTION_MODULES:
        raise ValueError("Missing or out-of-order non-federation execution plans")
    body = list(doc.element.body)
    a = body.index(block[0]._p)
    b = body.index(namespace[stop]._p)
    return body[:a], body[a:b], body[b:]


def validate_styles(target, donor, nodes):
    for usage, element, id_attr, parts in (
        (("w:pStyle", "w:rStyle", "w:tblStyle"), "w:style", "w:styleId", (target.styles.element, donor.styles.element)),
        (("w:numId",), "w:num", "w:numId", tuple(d.part.numbering_part.element for d in (target, donor))),
    ):
        used = {e.get(qn("w:val")) for n in nodes for tag in usage for e in n.iter(qn(tag))}
        maps = [{s.get(qn(id_attr)): s for s in root.iter(qn(element))} for root in parts]
        for identifier in used:
            if identifier == "0" and element == "w:num":
                continue
            if any(identifier not in styles for styles in maps) or etree.tostring(
                maps[0][identifier], method="c14n"
            ) != etree.tostring(maps[1][identifier], method="c14n"):
                raise ValueError(f"Incompatible source definition: {element} {identifier}")


def node_ids(nodes, tag, attr):
    return {entry.get(attr) for node in nodes for entry in node.iter(qn(tag))}


def validate_anchors(outside, original, replacement):
    attr = qn("w:name")
    bookmarks = node_ids(replacement, "w:bookmarkStart", attr)
    if bookmarks != node_ids(original, "w:bookmarkStart", attr):
        raise ValueError("The source must retain the plan bookmarks used by the existing table of contents")
    for tag, attr in (("w:bookmarkStart", qn("w:name")), ("w:bookmarkStart", qn("w:id")), ("wp:docPr", "id")):
        if node_ids(replacement, tag, attr) & node_ids(outside, tag, attr):
            raise ValueError(f"Anchor collision in imported section: {tag}")


def merge_other_execution(source, donor_source):
    doc, donor = (Document(BytesIO(item)) for item in (source, donor_source))
    before, original, after = execution_range(doc)
    _, updates, _ = execution_range(donor)
    validate_styles(doc, donor, updates)
    validate_anchors(before + after, original, updates)
    assets = {}
    for node in updates:
        if next(node.iter(qn("w:sectPr")), None) is not None:
            raise ValueError("Unexpected section layout break in the imported plans")
        copied = deepcopy(node)
        for element in copied.iter():
            for attr, rid in tuple(element.attrib.items()):
                if not attr.startswith(REL_NS):
                    continue
                if attr != qn("r:embed") or element.tag != qn("a:blip"):
                    raise ValueError(f"Unsupported relationship in the imported plans: {attr}")
                if rid not in assets:
                    image = donor.part.related_parts[rid]
                    if image.content_type != "image/png":
                        raise ValueError(f"Unsupported image format in the imported plans: {image.content_type}")
                    assets[rid] = doc.part.get_or_add_image(BytesIO(image.blob))[0]
                element.set(attr, assets[rid])
        after[0].addprevious(copied)
    for node in original:
        node.getparent().remove(node)
    return save_section(source, doc)


def main():
    parser = ArgumentParser(description=__doc__)
    for arg in ("input", "donor", "output"):
        parser.add_argument(f"--{arg}", type=Path, required=True)
    args = parser.parse_args()
    if args.output.suffix.lower() != ".docx":
        parser.error("Output must be a .docx file")
    result = merge_other_execution(args.input.read_bytes(), args.donor.read_bytes())
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("xb") as f:
        f.write(result)
    print(args.output.resolve())


if __name__ == "__main__":
    main()
