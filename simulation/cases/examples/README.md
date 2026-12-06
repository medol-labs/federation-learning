# 旅程用例交接样例

`journey-cases.json-example` 用于校验新旅程格式、模型来源及应用接口覆盖。v3 与当前 `.medol/codegen-model.json` 和平台、Runtime Agent 的全量契约配对。样例工作区、快照及审核人均为测试标识。可运行用例继续由项目当前用例目录管理。

样例引用 `simulation/extensions/journey-preparation.json` 中登记的准备流程。该流程复用现有 Kubernetes 训练数据准备，按参数准备参与方和共享训练配置。每轮最低参与方数沿用现有准备流程的规则，与参与方数量相同。流程提供配置 ID 和各参与方的运行时 ID、部署槽位。用例的 Given 随后查询配置并创建任务，When 只负责提交本次任务。

从项目根目录使用同一模型生成平台和 Runtime Agent 的契约，再用生成器的 `journey-case-bundle.mjs` 校验样例。模型变更后，按新快照重新检查引用和验收预期，保存新用例版本并重新生成完整契约。局部 slice 生成的契约单独写入 `journey-interface.selected.json`。

导入配置示例在 `simulation/journey-import.json-example`。配置中的端点别名对应已有 HTTP 执行配置，实际地址由部署清单提供。生成 Simulation 时，可把配置内容放到 `simulation.config.json` 的 `journey` 下，首次登记所选用例。

已有 Simulation 时，在项目根目录依次预览、采用和取出已登记计划。将预览返回的 token 设为 `JOURNEY_PREVIEW_TOKEN`。

```sh
node simulation/src/journey-adoption.mjs preview simulation/cases/journeys simulation/journey-import.json-example
node simulation/src/journey-adoption.mjs adopt simulation/cases/journeys simulation/journey-import.json-example "$JOURNEY_PREVIEW_TOKEN"
node simulation/src/journey-adoption.mjs plan simulation/cases/journeys two-round-global-model-lineage /tmp/training-plan.json
```

准备阶段可用 `prepare <用例ID> <新数据清单路径> <运行配置JSON>`。运行配置包含部署清单路径 `environment`、配套基线清单路径 `baseline`、准备流程注册文件路径 `preparation`、`runId`，以及参数来源。例如选择随用例导出的参数组可填写：

```json
{
  "parameterSet": {"id": "local-example", "version": 1}
}
```

参数组在预览和采用时随用例登记。已有计划可以重跑采用步骤补登记参数组。相同参数组版本的值变更会被阻止，修改参数时请重新导出一个新版本。也可以使用 `"inputs": {"participantCount": 2}` 直接传值。两种方式选其一。预检还需指定 `executor`，本项目 Kubernetes 入口可用 `simulation/pipelines/http-executor.json`。准备清单和执行报告沿用配置中的 `runId`，选择参数组时也记录其 ID 和版本。再把计划、部署清单、数据清单和现有 HTTP 执行配置传给 `execute-cases.mjs`。通过 `plan` 或 `prepare` 的末尾版本参数可选择历史计划。同一个用例版本若有多个应用绑定版本，再附加计划指纹。

从项目根目录启动准备和执行时，使用同一个 `runId`。记录保存在
`simulation/reports/workflows/<runId>/`。同一请求重试会复用已完成的结果；
同一标识配上不同的计划、环境或参数会被拒绝。阶段已登记但尚无结果时，
先通过状态查询确认是否仍在执行或需要对账，再决定是否发起新的运行。

```sh
node simulation/src/journey-adoption.mjs status simulation/cases/journeys RUN_ID
```
