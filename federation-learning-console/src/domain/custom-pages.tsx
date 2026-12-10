import { CanAccess } from "@refinedev/core";
import type { CustomPage } from "@/providers/custom-page-contract";
import { ErrorComponent } from "@/components/refine-ui/layout/error-component";
import { EligibilityPage } from "./job-analysis";
import { eligibilityPath, monitorPath, Overview, overviewPaths, RoundMonitor } from "./training-overviews";

export const customPages: readonly CustomPage[] = [
  { path: overviewPaths["training-job-dashboard"], activeMenuKey: "dashboard", label: "训练任务统计", resource: "training_job_dashboard", element: <Overview key="jobs" board="training-job-dashboard" /> },
  { path: overviewPaths["training-round-progress"], activeMenuKey: "dashboard", label: "训练轮次统计", resource: "training_round_progress", element: <Overview key="rounds" board="training-round-progress" /> },
  { path: overviewPaths["personalized-model-catalog"], activeMenuKey: "dashboard", label: "模型结果分析", resource: "personalized_model_catalog", element: <Overview key="models" board="personalized-model-catalog" /> },
  { menuParent: "trainingorchestration", path: eligibilityPath, label: "参与方就绪分析", resource: "training_participant_eligibility", element: <EligibilityPage /> },
  {
    menuParent: "trainingorchestration", path: monitorPath,
    label: "跨机构训练监控",
    resource: "training_round_progress",
    element: <CanAccess resource="training_job_dashboard" action="list" fallback={<ErrorComponent />}><RoundMonitor /></CanAccess>,
  },
];
