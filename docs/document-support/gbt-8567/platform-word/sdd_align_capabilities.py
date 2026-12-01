"""Align the SDD's detailed designs and capability trace with SRS V0.8(14)."""

from argparse import ArgumentParser
from copy import deepcopy
from io import BytesIO
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.shared import Cm, Pt

from sdd_detail import detail_paragraph
from sdd_interfaces import save_section
from sdd_io_decisions import compact
from sdd_trace_summary import revise_trace_summary


QUERY_DESIGN = "公共设计：查询视图投影与目录同步/LBLS-GN-LBXX-COMMON"
QUERY_REQUIREMENT = "目录、看板与状态视图查询通用要求"
RUNTIME_REQUIREMENT = "运行时代理操作/LBLS-GN-LBXX-AGENT"
FL_REQUIREMENTS = "联邦学习模块能力需求/LBLS-GN-LBXX"
TWIN_REQUIREMENTS = "医疗数字人模块能力需求/LBLS-GN-SZR"
QUERY_FEEDBACK = (
    "**控制台状态反馈：**命令已受理但目录或看板尚未读到本次变更时，界面显示「受理中」；"
    "收到明确的业务失败结果时，显示「业务失败」及可取得的原因；查到本次变更结果后，显示「已更新」。"
    "界面应提供重新查询入口，保留当前筛选和排序。查询出错与查无记录分别提示；查询暂未返回更新不等于命令失败，"
    "重新查询不重复提交业务命令。"
)
TWIN_DESIGN = "医疗数字人模块详细设计"
RISK_DESIGN = "风险动态评估与管理模块详细设计"
DISEASE = "疾病信息/LBLS-GN-SZR-DISEASE"
DATA = (
    ("字段", "类型或取值", "来源", "设计用途"),
    ("diseaseName", "文本", "系统管理服务", "逐项展示的疾病名称。"),
    ("status", "active / inactive", "系统管理服务", "仅将启用记录纳入可展示清单。"),
    ("sort、diseaseId", "排序值、记录标识", "系统管理服务", "沿用接口排序；同序按记录标识排序。"),
    ("展示总数", "整数", "页面按结果计算", "可展示条目的实际数量，不是接口新增字段。"),
)
LOGIC = (
    "**查询与展示：**进入或刷新页面时，校验登录和疾病信息访问权限，通过查询疾病列表接口"
    "（JCYL-JK-NB-JBXX-LIST）读取系统管理维护的配置。按接口顺序保留启用记录，一次加载、不分页。"
    "每项只展示疾病名称，页面同时更新名称清单和总数，不展示模型状态或配置，也不提供疾病维护操作。",
    "**数据来源：**疾病信息清单与模型管理的适用疾病选项使用同一套配置；配置变更后，页面在下次进入或刷新时读取最新结果。"
    "正常配置有 10 种启用疾病；数量不符时按实际结果显示，并记录配置异常供运维核对。",
    "**异常处理：**无启用记录时显示空状态、总数为 0，并保留刷新入口。查询失败时区分于空状态，提示重试；"
    "首次加载未取得结果时总数用占位符。网络中断时保留已加载清单，恢复后由用户重新查询。"
    "无权限时不展示入口，直接访问应提示无权限并返回默认首页，服务端拒绝该请求并按访问日志规则留痕。",
)


def heading(paragraphs, title, level):
    return next(p for p in paragraphs if p.style.name == f"Heading {level}" and p.text.strip() == title)


def category(target, title, level):
    p = target.insert_paragraph_before(title, style=f"Heading {level}")
    p.paragraph_format.keep_with_next = True


def disease_table(doc, target):
    caption = target.insert_paragraph_before("表 5.2.9-1 疾病信息数据元素", style="RS-表-题注")
    caption.paragraph_format.keep_with_next = True
    table = doc.add_table(rows=0, cols=4)
    target._p.addprevious(table._tbl)
    table.style = "Table Grid"
    table.autofit = False
    widths = tuple(map(Cm, (3.6, 3.3, 3.2, 5.05)))
    for column, width in zip(table.columns, widths, strict=True):
        column.width = width
    for i, values in enumerate(DATA):
        row = table.add_row()
        props = row._tr.get_or_add_trPr()
        props.append(OxmlElement("w:cantSplit"))
        if i == 0:
            props.append(OxmlElement("w:tblHeader"))
        for cell, value, width in zip(row.cells, values, widths, strict=True):
            cell.width = width
            p = cell.paragraphs[0]
            compact(p)
            p.paragraph_format.keep_with_next = i == 0
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER if i == 0 else WD_ALIGN_PARAGRAPH.LEFT
            run = p.add_run(value)
            run.font.name = "Times New Roman"
            run.font.size = Pt(10.5)
            run.bold = i == 0


def align_detailed_design(source):
    doc = Document(BytesIO(source))
    paragraphs = doc.paragraphs
    query = heading(paragraphs, QUERY_DESIGN, 3)
    twin = heading(paragraphs, TWIN_DESIGN, 2)
    risk = heading(paragraphs, RISK_DESIGN, 2)
    query_start, twin_start, risk_start = (paragraphs.index(p) for p in (query, twin, risk))
    if not query_start < twin_start < risk_start:
        raise ValueError("Unexpected order of detailed design headings")
    common = paragraphs[query_start + 1:twin_start]
    if not any(p.text.startswith("控制台状态反馈：") for p in common):
        anchor, = [p for p in common if p.text.startswith("代理目录同步：")]
        detail_paragraph(anchor, QUERY_FEEDBACK)
    if not any(p.text.strip() == DISEASE for p in paragraphs[twin_start + 1:risk_start]):
        category(risk, DISEASE, 3)
        detail_paragraph(risk, "医疗数字人控制台提供疾病名称的只读概览，使用系统管理服务维护的疾病配置。")
        category(risk, "数据元素", 4)
        disease_table(doc, risk)
        category(risk, "所用逻辑", 4)
        for line in LOGIC:
            detail_paragraph(risk, line)
    return save_section(source, doc)


def number_query_requirement(source):
    doc = Document(BytesIO(source))
    paragraphs = doc.paragraphs
    first = paragraphs.index(heading(paragraphs, FL_REQUIREMENTS, 3))
    last = paragraphs.index(heading(paragraphs, TWIN_REQUIREMENTS, 3))
    section = paragraphs[first + 1:last]
    sibling = heading(section, RUNTIME_REQUIREMENT, 4)
    target, = [p for p in section if p.text.strip() == QUERY_REQUIREMENT]
    if section.index(target) <= section.index(sibling):
        raise ValueError("Unexpected order of query requirements")
    if target.style.name == "Heading 4":
        return source
    if target.style.name != "Normal":
        raise ValueError("Unexpected style of the query requirement")
    if target._p.pPr is not None:
        target._p.remove(target._p.pPr)
    target._p.insert(0, deepcopy(sibling._p.pPr))
    template = sibling.runs[0]._r.rPr
    for run in target.runs:
        if run._r.rPr is not None:
            run._r.remove(run._r.rPr)
        if template is not None:
            run._r.insert(0, deepcopy(template))
    return save_section(source, doc)


def main():
    parser = ArgumentParser(description=__doc__)
    for flag in ("input", "requirements", "output"):
        parser.add_argument(f"--{flag}", type=Path, required=True)
    parser.add_argument("--numbered-requirements-output", type=Path,
                        help="Save a revised SRS with the query requirement as a numbered heading")
    args = parser.parse_args()
    outputs = [args.output]
    if args.numbered_requirements_output is not None:
        outputs.append(args.numbered_requirements_output)
    if len({path.resolve() for path in outputs}) != len(outputs):
        parser.error("The SDD and SRS outputs must be different files")
    for path in outputs:
        if path.suffix.lower() != ".docx" or path.exists():
            parser.error(f"Output must be a new .docx file: {path}")
    requirements = args.requirements.read_bytes()
    if args.numbered_requirements_output is not None:
        requirements = number_query_requirement(requirements)
    design = align_detailed_design(args.input.read_bytes())
    result = revise_trace_summary(design, requirements, capability_only=True)
    for path, contents in zip(outputs, (result, requirements)):
        path.parent.mkdir(parents=True, exist_ok=True)
        with path.open("xb") as file:
            file.write(contents)
        print(path.resolve())


if __name__ == "__main__":
    main()
