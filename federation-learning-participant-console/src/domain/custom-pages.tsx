import type { CustomPage } from "@/providers/custom-page-contract";
import { ExecutionJournal, Workbench } from "./execution-workbench";

export const customPages: readonly CustomPage[] = [
  { path: "/analytics/execution", menuParent: "runtimeagentoperations", label: "本地执行工作台", resource: "round_execution_catalog", element: <Workbench /> },
  { path: "/analytics/execution-journal", activeMenuKey: "/analytics/execution", label: "本地执行日志", resource: "round_execution_catalog", element: <ExecutionJournal /> },
];
