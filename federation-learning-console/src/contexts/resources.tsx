// Generated from config.json by the refine generator.
import { type IResourceItem } from "@refinedev/core";
import { LayoutDashboard } from "lucide-react";

import { getAppConfig } from "@/providers/app-config";

export const backendModules = [
  {
    name: "federation-learning-platform",
    label: "Federation Learning Platform",
    dataProviderName: "federation-learning-platform",
    apiUrl: getAppConfig("VITE_FEDERATION_LEARNING_PLATFORM_API_URL", "http://localhost:8080"),
    homeRoute: "/current-recommended-feature-schema-catalog",
    resources: ["current-recommended-feature-schema-catalog","feature-schema-catalog","federation-membership-directory","federation-overview","model-artifact-catalog","organization-directory","personalized-model-catalog","runtime-agent-endpoint-catalog","runtime-capability-catalog","runtime-dataset-metadata-catalog","runtime-engine-profile-catalog","runtime-health-dashboard","runtime-identity-catalog","runtime-infrastructure-access-view","runtime-infrastructure-package-catalog","runtime-installation-guide","runtime-installation-plan-catalog","runtime-node-inventory-view","runtime-node-resource-latest","runtime-telemetry-latest","secure-aggregation-session-catalog","training-alert-catalog","training-job-dashboard","training-participant-eligibility","training-round-progress","training-run-configuration-catalog","user-organization-membership-directory"],
  },
  {
    name: "federation-learning-runtime-agent",
    label: "Federation Learning Runtime Agent",
    dataProviderName: "federation-learning-runtime-agent",
    apiUrl: getAppConfig("VITE_FEDERATION_LEARNING_RUNTIME_AGENT_API_URL", "http://localhost:8081"),
    homeRoute: "/dashboard",
    resources: [],
  },
  {
    name: "federation-learning-support",
    label: "Federation Learning Support",
    dataProviderName: "federation-learning-support",
    apiUrl: getAppConfig("VITE_FEDERATION_LEARNING_SUPPORT_API_URL", "http://localhost:8082"),
    homeRoute: "/data-export-job-catalog",
    resources: ["data-export-job-catalog","data-import-job-catalog","dictionary-catalog","dictionary-value-catalog","dictionary-value-translation-catalog","permission-catalog","role-catalog","role-permission-grant-catalog","service-account-api-token-catalog","system-notification-catalog","system-notification-summary","uploaded-file-catalog","user-account-catalog","user-role-assignment-catalog"],
  },
];

export const authBackendModule =
  backendModules.find((module) => module.name === "federation-learning-support")
  ?? backendModules[0];

export const fileUploadCapability = null;

export const resources: IResourceItem[] = [
  {
    name: "dashboard",
    list: "/dashboard",
    meta: {
      label: "Dashboard",
      i18nKey: "resources.dashboard.label",
      icon: <LayoutDashboard />,
    },
  },
];
