"""Update the federation learning execution concept and its operating-mode trace."""

from copy import deepcopy
from io import BytesIO
from pathlib import Path

from docx import Document
from docx.oxml.ns import qn

from sdd_interfaces import save_section

FIGURE = Path(__file__).resolve().parents[3] / "generated/diagrams/federation-learning-training-execution.png"
SCOPE = (
    "本节沿用前文「部署单元与承载关系」中的单元划分和命名，说明联邦学习平台服务、运行时代理、"
    "参与机构侧训练引擎、联邦学习支撑服务和联邦学习平台侧聚合引擎在接入、训练和工件交付中的动态协作。"
    "泳道中的人员和应用推理侧是交付参与方，不作为联邦学习内部部署单元；静态组成及调用边界见图 41。"
)
CONTROL = (
    "（1）控制流与数据流。平台受理作业后按轮次选点，为每个合格运行时分别下发执行计划。"
    "运行时代理校验计划与数据集绑定，接受后提交本地训练作业；参与机构侧训练引擎只在机构内读取原始训练数据。"
    "代理向联邦学习支撑服务上传模型更新工件，从支撑服务取得工件引用和摘要，再连同训练指标上报平台。"
    "平台验收更新后，由平台按轮次条件发起聚合作业。"
)
PARALLEL = (
    "（2）并行执行与轮次汇合。同一轮的多个机构独立并行执行。平台按作业、轮次和计划匹配各自的上报；"
    "计划送达、训练完成和更新已验收是三个不同结果。只有已验收且属于本轮的有效更新参与聚合判定，"
    "是否需要等待其他结果由本轮配置和适用的聚合规则决定，不默认等待全部机构。"
    "达到条件后，平台按配置发起普通聚合或安全聚合；聚合产出后，根据全局模型评估结果和停止条件安排下一轮或登记最终模型。"
)
FAILURES = (
    "（3）异常与资源释放。计划下发失败、本地校验或训练失败、更新被拒绝及聚合失败，分别记录发生阶段和原因。"
    "失败计划与未验收更新不计入有效更新，聚合失败时不登记本轮有效的全局模型。"
    "仅在已有重试规则允许时对相应阶段重试，并保持与原作业、轮次和执行计划的关联。"
    "运行时代理按本地作业流程释放训练作业占用的资源；聚合作业由平台侧管理，结束作业不等于停用引擎服务。"
)
OFFLINE = (
    "（4）部分运行时代理失联。平台保留作业查询和状态管理能力。保持连接且具备执行条件的代理"
    "可继续执行已接收的计划并上报结果。受影响轮次不把失联计划视为已完成，也不因单个代理失联直接判定整项作业失败；"
    "平台按已接收的有效更新和本轮聚合规则继续收集、发起聚合或执行相应的轮次处置。"
)
INDEPENDENT_TWIN = (
    "（1）联邦学习不可用时，已部署且可用的模型由应用侧独立调用，风险动态评估可使用已有业务输入继续执行，"
    "医疗数字人可继续查询和展示可用的评估结果；需要联邦学习的训练、模型更新或新工件交付暂停。"
    "该关系以应用侧模型及其依赖可用为前提，不表示孪生会自动改用其他版本。"
)
INDEPENDENT_FL = (
    "（2）医疗数字人或风险动态评估不可用时，联邦学习仍可执行具备训练条件的作业，"
    "提供进度查询并完成全局模型评估、保存模型及评估结果。联邦训练不以孪生应用在线为前提；"
    "授权下载和应用侧部署由各自流程完成，应用验证反馈通过人工协作形成，不作为系统自动回传接口。"
)
SRS = "3.1 所需的状态和方式"
TRACE = (
    ("（1）联邦学习下线，孪生侧使用已部署且可用的模型",
     "（1）4.4「模型工件交付」中的独立运行说明及「风险动态评估与管理模块执行方案」中的推理调用"),
    ("（2）孪生相关模块下线，联邦学习继续执行满足条件的作业",
     "（2）4.4「模型工件交付」中的独立运行说明及「联邦训练执行」"),
    ("（3）部分运行时代理下线，平台与其余代理继续运行",
     "（3）4.4「联邦训练执行」第（4）项：部分运行时代理失联"),
)


def only(items, predicate, label):
    matches = [item for item in items if predicate(item)]
    if len(matches) != 1:
        raise ValueError(f"无法唯一定位执行概念内容：{label}")
    return matches[0]


def replace(paragraph, value):
    runs = [run for run in paragraph.runs if run.text]
    if not runs:
        raise ValueError("执行概念段落缺少文字")
    runs[0].text = value
    for run in runs[1:]:
        run.text = ""
    return runs[0]


def insert_before(anchor, example, value):
    paragraph = anchor.insert_paragraph_before(value, style=example.style)
    if example._p.pPr is not None:
        paragraph._p.replace(paragraph._p.get_or_add_pPr(), deepcopy(example._p.pPr))
    run = next((run for run in example.runs if run.text and run._r.rPr is not None), None)
    if run is not None:
        paragraph.runs[0]._r.insert(0, deepcopy(run._r.rPr))
    return paragraph


def update_state_trace(doc):
    rows = [
        row for table in doc.tables for row in table.rows
        if len(row.cells) >= 3 and row.cells[0].text.strip() == "30"
    ]
    for requirement_col, design_col in ((1, 2), (2, 1)):
        row = only(rows, lambda r: r.cells[requirement_col].text.partition("\n")[0].strip() == SRS
                   and r.cells[design_col].text.startswith("4.4 执行概念"), SRS)
        for column, heading, entries in (
            (requirement_col, SRS, [pair[0] for pair in TRACE]),
            (design_col, "4.4 执行概念", [pair[1] for pair in TRACE]),
        ):
            run = replace(row.cells[column].paragraphs[0], heading)
            for entry in entries:
                run.add_break()
                run.add_text(entry)


def revise_execution(source, *, figure=FIGURE):
    doc = Document(BytesIO(source))
    paragraphs = doc.paragraphs
    start = only(range(len(paragraphs)), lambda i: paragraphs[i].text.strip() == "联邦学习模块执行方案", "联邦学习模块执行方案")
    end = next((i for i in range(start + 1, len(paragraphs))
                if paragraphs[i].text.strip() == "医疗数字人模块执行方案"), None)
    if end is None:
        raise ValueError("未找到联邦学习执行方案的末尾")
    section = paragraphs[start + 1:end]
    if not any(p.text == SCOPE for p in section):
        onboarding = only(section, lambda p: p.text.strip() == "参与机构接入", "参与机构接入")
        anchor = only(section, lambda p: p.text.startswith("图 72-3 展示"), "图 72-3 引导段")
        insert_before(onboarding, anchor, SCOPE)
        replace(anchor, "图 72-3 展示平台分别下发计划、各机构并行执行并上报、"
                "平台根据已验收结果决定是否聚合，以及按评估结果推进训练轮次的动态交互。")
        for prefix, value in (("（1）执行顺序", CONTROL), ("（2）并行与轮次推进", PARALLEL),
                              ("（3）异常和资源释放", FAILURES)):
            p = only(section, lambda p: p.text.startswith(prefix), prefix)
            replace(p, value)
        handover = only(section, lambda p: p.text.strip() == "模型工件交付", "模型工件交付")
        insert_before(handover, p, OFFLINE)
        for value in (INDEPENDENT_TWIN, INDEPENDENT_FL):
            insert_before(paragraphs[end], p, value)
    caption = only(section, lambda p: p.text.startswith("图 72-3 联邦学习训练执行泳道图"), "图 72-3 题注")
    blips = list(caption._p.getprevious().iter(qn("a:blip")))
    if len(blips) != 1:
        raise ValueError("无法唯一定位图 72-3 的嵌入图")
    if not figure.is_file():
        raise ValueError(f"请先导出图 72-3：{figure}")
    blips[0].set(qn("r:embed"), doc.part.get_or_add_image(str(figure))[0])
    update_state_trace(doc)
    return save_section(source, doc)
