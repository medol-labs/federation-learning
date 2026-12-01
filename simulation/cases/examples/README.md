# 旅程用例交接样例

`journey-cases.json-example` 用于校验新旅程格式、模型来源及应用接口覆盖。它对应生成样例时的 `.medol/codegen-model.json`，其中工作区、快照和审核人是示例标识。可运行用例继续由项目当前用例目录管理。

样例引用 `simulation/extensions/journey-preparation.json` 中登记的准备流程。该流程复用现有 Kubernetes 训练数据准备，按参数准备参与方和共享训练配置。每轮最低参与方数沿用现有准备流程的规则，与参与方数量相同。流程提供配置 ID 和各参与方的运行时 ID、部署槽位。用例的 Given 随后查询配置并创建任务，When 只负责提交本次任务。

从项目根目录使用同一模型生成平台和 Runtime Agent 的契约，再用生成器的 `journey-case-bundle.mjs` 校验样例。模型变更后，按新快照重新检查引用和验收预期。

导入配置示例在 `simulation/journey-import.json-example`。配置中的端点别名对应已有 HTTP 执行配置，实际地址由部署清单提供。生成 Simulation 时，可把配置内容放到 `simulation.config.json` 的 `journey` 下，首次登记所选用例。

已有 Simulation 时，在项目根目录依次预览、采用和取出已登记计划。将预览返回的 token 设为 `JOURNEY_PREVIEW_TOKEN`。

```sh
node simulation/src/journey-adoption.mjs preview simulation/cases/journeys simulation/journey-import.json-example
node simulation/src/journey-adoption.mjs adopt simulation/cases/journeys simulation/journey-import.json-example "$JOURNEY_PREVIEW_TOKEN"
node simulation/src/journey-adoption.mjs plan simulation/cases/journeys two-round-global-model-lineage /tmp/training-plan.json
```

准备阶段可用 `prepare <用例ID> <新数据清单路径> <运行配置JSON>`。运行配置包含部署清单路径 `environment`、配套基线清单路径 `baseline`、准备流程注册文件路径 `preparation`、`runId` 和 `inputs`，例如 `{"participantCount": 2}`。再把计划、部署清单、数据清单和现有 HTTP 执行配置传给 `execute-cases.mjs`。通过 `plan` 或 `prepare` 的末尾版本参数可选择历史计划。同一个用例版本若有多个应用绑定版本，再附加计划指纹。
