// Generated from config.json by the refine generator.
import { useTable } from "@refinedev/react-table";
import { useTranslate } from "@refinedev/core";
import { createColumnHelper } from "@tanstack/react-table";
import React from "react";

import { frontendComposition } from "@/app/composition/composition.resolved";
import { DataTableColumnHeader } from "@/components/data-table/data-table-column-header";
import { CommandButton } from "@/components/refine-ui/buttons/command";
import { ShowButton } from "@/components/refine-ui/buttons/show";
import { RefineDataTable } from "@/components/refine-ui/data-table/refine-data-table";
import { RowActionMenu } from "@/components/refine-ui/row-action-menu";
import {
  ListToolbar,
  ListView,
  ListViewHeader
} from "@/components/refine-ui/views/list-view";
import { Checkbox } from "@/components/ui/checkbox";
import { useDictionaryTranslation } from "@/lib/dictionary-i18n";
import { renderFieldOverride, renderSlotExtensions } from "@/platform/composition";

type TrainingJobDashboardRecord = {
  trainingJobId: string;
  federationId: string;
  trainingRunConfigurationId: string;
  featureSchemaId: string;
  federationName?: string;
  featureDomain?: string;
  featureSchemaVersion?: string;
  objective: string;
  strategyName?: string;
  aggregationAlgorithm?: string;
  personalizationMode?: string;
  personalizationScope?: string;
  personalizedArtifactPolicy?: string;
  secureAggregationRequired?: boolean;
  state: "Draft" | "Submitted" | "Running" | "Paused" | "Canceled" | "Completed" | "Failed";
  workflowStage: string;
  workflowStep: number;
  nextAction?: string;
  availableActions: string[];
  blockedReason?: string;
  canSubmit: boolean;
  canStartRound: boolean;
  canPause: boolean;
  canResume: boolean;
  canCancel: boolean;
  canComplete: boolean;
  currentRoundNumber: number;
  startedRuntimeCount: number;
  minimumNodesPerRound: number;
  maxRounds: number;
  roundProgressPercent: number;
  globalAccuracy?: string;
  finalModelId?: string;
  bestIteration?: number;
  selectionMetric?: string;
  bestScore?: string;
  personalizedModelCount: number;
  meanPersonalizedAccuracy?: string;
  worstPersonalizedAccuracy?: string;
  meanPersonalizationLift?: string;
  stopReason?: string;
};

const normalizeWorkflowState = (value: unknown) =>
  String(value ?? "").replace(/[^A-Za-z0-9]/g, "").toLowerCase();

const isCommandVisible = (
  record: TrainingJobDashboardRecord,
  enabledField?: string,
  stateField?: string,
  allowedStates: string[] = [],
) => {
  const row = record as Record<string, unknown>;
  if (enabledField && row[enabledField] === false) return false;
  if (allowedStates.length === 0) return true;
  if (!stateField) return false;
  const currentState = normalizeWorkflowState(row[stateField]);
  return allowedStates.map(normalizeWorkflowState).includes(currentState);
};

const formatValue = (
  value: unknown,
  t: ReturnType<typeof useTranslate>,
  dictionaryLabel: ReturnType<typeof useDictionaryTranslation>["dictionaryLabel"],
  options?: Array<{ label: string; value: string }>,
  dictionaryCode?: string,
): string => {
  if (value === null || value === undefined || value === "") return "-";
  if (Array.isArray(value)) {
    const formatted: string[] = value.map((item) => formatValue(item, t, dictionaryLabel, options, dictionaryCode)).filter((item) => item !== "-");
    return formatted.length > 0 ? formatted.join(", ") : "-";
  }
  if (typeof value === "boolean") return value ? t("values.boolean.true", "True") : t("values.boolean.false", "False");
  if (typeof value === "object") return JSON.stringify(value);
  const stringValue = String(value);
  if (dictionaryCode) return dictionaryLabel(dictionaryCode, stringValue, t(`dictionaries.${dictionaryCode}.${stringValue}`, stringValue));
  return options?.find((option) => option.value === stringValue)?.label ?? stringValue;
};

export const TrainingJobDashboardList = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const columns = React.useMemo(() => {
    const columnHelper = createColumnHelper<TrainingJobDashboardRecord>();
    return [
      columnHelper.display({
        id: "select",
        header: ({ table }) => (
          <Checkbox
            checked={table.getIsAllPageRowsSelected() || (table.getIsSomePageRowsSelected() && "indeterminate")}
            onCheckedChange={(value) => table.toggleAllPageRowsSelected(!!value)}
            aria-label={t("table.selectAll", "Select all")}
          />
        ),
        cell: ({ row }) => (
          <Checkbox
            checked={row.getIsSelected()}
            onCheckedChange={(value) => row.toggleSelected(!!value)}
            aria-label={t("table.selectRow", "Select row")}
          />
        ),
        size: 32,
        enableSorting: false,
        enableHiding: false,
      }),
      columnHelper.accessor("trainingJobId", {
        id: "trainingJobId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.trainingJobId.label", "Training Job Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.trainingJobId.label", "Training Job Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:trainingJobId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "trainingJobId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("federationId", {
        id: "federationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.federationId.label", "Federation Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.federationId.label", "Federation Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:federationId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "federationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingRunConfigurationId", {
        id: "trainingRunConfigurationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.trainingRunConfigurationId.label", "Training Run Configuration Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:trainingRunConfigurationId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "trainingRunConfigurationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaId", {
        id: "featureSchemaId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.featureSchemaId.label", "Feature Schema Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.featureSchemaId.label", "Feature Schema Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:featureSchemaId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "featureSchemaId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("federationName", {
        id: "federationName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.federationName.label", "Federation Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.federationName.label", "Federation Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:federationName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "federationName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureDomain", {
        id: "featureDomain",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.featureDomain.label", "Feature Domain")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.featureDomain.label", "Feature Domain"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:featureDomain",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "featureDomain",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaVersion", {
        id: "featureSchemaVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.featureSchemaVersion.label", "Feature Schema Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.featureSchemaVersion.label", "Feature Schema Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:featureSchemaVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "featureSchemaVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("objective", {
        id: "objective",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.objective.label", "Objective")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.objective.label", "Objective"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:objective",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "objective",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("strategyName", {
        id: "strategyName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.strategyName.label", "Strategy Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.strategyName.label", "Strategy Name"),
          dictionaryCode: "TRAINING_STRATEGY",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:strategyName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "strategyName",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "TRAINING_STRATEGY"),
      }),
      columnHelper.accessor("aggregationAlgorithm", {
        id: "aggregationAlgorithm",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.aggregationAlgorithm.label", "Aggregation Algorithm")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.aggregationAlgorithm.label", "Aggregation Algorithm"),
          dictionaryCode: "AGGREGATION_ALGORITHM",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:aggregationAlgorithm",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "aggregationAlgorithm",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "AGGREGATION_ALGORITHM"),
      }),
      columnHelper.accessor("personalizationMode", {
        id: "personalizationMode",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.personalizationMode.label", "Personalization Mode")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.personalizationMode.label", "Personalization Mode"),
          dictionaryCode: "PERSONALIZATION_MODE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:personalizationMode",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "personalizationMode",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZATION_MODE"),
      }),
      columnHelper.accessor("personalizationScope", {
        id: "personalizationScope",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.personalizationScope.label", "Personalization Scope")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.personalizationScope.label", "Personalization Scope"),
          dictionaryCode: "PERSONALIZATION_SCOPE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:personalizationScope",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "personalizationScope",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZATION_SCOPE"),
      }),
      columnHelper.accessor("personalizedArtifactPolicy", {
        id: "personalizedArtifactPolicy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.personalizedArtifactPolicy.label", "Personalized Artifact Policy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.personalizedArtifactPolicy.label", "Personalized Artifact Policy"),
          dictionaryCode: "PERSONALIZED_ARTIFACT_POLICY",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:personalizedArtifactPolicy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "personalizedArtifactPolicy",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZED_ARTIFACT_POLICY"),
      }),
      columnHelper.accessor("secureAggregationRequired", {
        id: "secureAggregationRequired",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.secureAggregationRequired.label", "Secure Aggregation Required")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.secureAggregationRequired.label", "Secure Aggregation Required"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:secureAggregationRequired",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "secureAggregationRequired",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("state", {
        id: "state",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.state.label", "State")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.state.label", "State"),
          variant: "multiSelect",
          filterOperator: "inArray",
          options: [
            { label: t("resources.training_job_dashboard.fields.state.options.Draft", "Draft"), value: "Draft" },
            { label: t("resources.training_job_dashboard.fields.state.options.Submitted", "Submitted"), value: "Submitted" },
            { label: t("resources.training_job_dashboard.fields.state.options.Running", "Running"), value: "Running" },
            { label: t("resources.training_job_dashboard.fields.state.options.Paused", "Paused"), value: "Paused" },
            { label: t("resources.training_job_dashboard.fields.state.options.Canceled", "Canceled"), value: "Canceled" },
            { label: t("resources.training_job_dashboard.fields.state.options.Completed", "Completed"), value: "Completed" },
            { label: t("resources.training_job_dashboard.fields.state.options.Failed", "Failed"), value: "Failed" },
          ],
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:state",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "state",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, [
            { label: t("resources.training_job_dashboard.fields.state.options.Draft", "Draft"), value: "Draft" },
            { label: t("resources.training_job_dashboard.fields.state.options.Submitted", "Submitted"), value: "Submitted" },
            { label: t("resources.training_job_dashboard.fields.state.options.Running", "Running"), value: "Running" },
            { label: t("resources.training_job_dashboard.fields.state.options.Paused", "Paused"), value: "Paused" },
            { label: t("resources.training_job_dashboard.fields.state.options.Canceled", "Canceled"), value: "Canceled" },
            { label: t("resources.training_job_dashboard.fields.state.options.Completed", "Completed"), value: "Completed" },
            { label: t("resources.training_job_dashboard.fields.state.options.Failed", "Failed"), value: "Failed" },
          ]),
      }),
      columnHelper.accessor("workflowStage", {
        id: "workflowStage",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.workflowStage.label", "Workflow Stage")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.workflowStage.label", "Workflow Stage"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:workflowStage",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "workflowStage",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("workflowStep", {
        id: "workflowStep",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.workflowStep.label", "Workflow Step")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.workflowStep.label", "Workflow Step"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:workflowStep",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "workflowStep",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("nextAction", {
        id: "nextAction",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.nextAction.label", "Next Action")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.nextAction.label", "Next Action"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:nextAction",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "nextAction",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("availableActions", {
        id: "availableActions",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.availableActions.label", "Available Actions")} />
        ),
        enableSorting: true,
        enableColumnFilter: false,
        meta: {
          label: t("resources.training_job_dashboard.fields.availableActions.label", "Available Actions"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:availableActions",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "availableActions",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("blockedReason", {
        id: "blockedReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.blockedReason.label", "Blocked Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.blockedReason.label", "Blocked Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:blockedReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "blockedReason",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("canSubmit", {
        id: "canSubmit",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.canSubmit.label", "Can Submit")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.canSubmit.label", "Can Submit"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:canSubmit",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "canSubmit",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("canStartRound", {
        id: "canStartRound",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.canStartRound.label", "Can Start Round")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.canStartRound.label", "Can Start Round"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:canStartRound",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "canStartRound",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("canPause", {
        id: "canPause",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.canPause.label", "Can Pause")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.canPause.label", "Can Pause"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:canPause",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "canPause",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("canResume", {
        id: "canResume",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.canResume.label", "Can Resume")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.canResume.label", "Can Resume"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:canResume",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "canResume",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("canCancel", {
        id: "canCancel",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.canCancel.label", "Can Cancel")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.canCancel.label", "Can Cancel"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:canCancel",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "canCancel",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("canComplete", {
        id: "canComplete",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.canComplete.label", "Can Complete")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.canComplete.label", "Can Complete"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:canComplete",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "canComplete",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("currentRoundNumber", {
        id: "currentRoundNumber",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.currentRoundNumber.label", "Current Round Number")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.currentRoundNumber.label", "Current Round Number"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:currentRoundNumber",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "currentRoundNumber",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("startedRuntimeCount", {
        id: "startedRuntimeCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.startedRuntimeCount.label", "Started Runtime Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.startedRuntimeCount.label", "Started Runtime Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:startedRuntimeCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "startedRuntimeCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("minimumNodesPerRound", {
        id: "minimumNodesPerRound",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:minimumNodesPerRound",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "minimumNodesPerRound",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("maxRounds", {
        id: "maxRounds",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.maxRounds.label", "Max Rounds")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.maxRounds.label", "Max Rounds"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:maxRounds",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "maxRounds",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundProgressPercent", {
        id: "roundProgressPercent",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.roundProgressPercent.label", "Round Progress Percent")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.roundProgressPercent.label", "Round Progress Percent"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:roundProgressPercent",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "roundProgressPercent",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("globalAccuracy", {
        id: "globalAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.globalAccuracy.label", "Global Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.globalAccuracy.label", "Global Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:globalAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "globalAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("finalModelId", {
        id: "finalModelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.finalModelId.label", "Final Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.finalModelId.label", "Final Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:finalModelId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "finalModelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestIteration", {
        id: "bestIteration",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.bestIteration.label", "Best Iteration")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.bestIteration.label", "Best Iteration"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:bestIteration",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "bestIteration",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("selectionMetric", {
        id: "selectionMetric",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.selectionMetric.label", "Selection Metric")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.selectionMetric.label", "Selection Metric"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:selectionMetric",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "selectionMetric",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestScore", {
        id: "bestScore",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.bestScore.label", "Best Score")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.bestScore.label", "Best Score"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:bestScore",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "bestScore",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("personalizedModelCount", {
        id: "personalizedModelCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.personalizedModelCount.label", "Personalized Model Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.personalizedModelCount.label", "Personalized Model Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:personalizedModelCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "personalizedModelCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("meanPersonalizedAccuracy", {
        id: "meanPersonalizedAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.meanPersonalizedAccuracy.label", "Mean Personalized Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.meanPersonalizedAccuracy.label", "Mean Personalized Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:meanPersonalizedAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "meanPersonalizedAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("worstPersonalizedAccuracy", {
        id: "worstPersonalizedAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.worstPersonalizedAccuracy.label", "Worst Personalized Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.worstPersonalizedAccuracy.label", "Worst Personalized Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:worstPersonalizedAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "worstPersonalizedAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("meanPersonalizationLift", {
        id: "meanPersonalizationLift",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.meanPersonalizationLift.label", "Mean Personalization Lift")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.meanPersonalizationLift.label", "Mean Personalization Lift"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:meanPersonalizationLift",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "meanPersonalizationLift",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("stopReason", {
        id: "stopReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_job_dashboard.fields.stopReason.label", "Stop Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_job_dashboard.fields.stopReason.label", "Stop Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingJobDashboardRecord>(
            frontendComposition,
            "field:training-job-dashboard:display:stopReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-job-dashboard",
              field: "stopReason",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.display({
        id: "actions",
        header: t("table.actions", "Actions"),
        cell: ({ row }) => (
          <div className="flex gap-2">
            {isCommandVisible(row.original, "canCancel", "", []) && (
            <CommandButton
              variant="outline"
              command="cancelTrainingJob"
              recordItemId={row.original.trainingJobId}
              size="sm"
            />
            )}
            <RowActionMenu>
              {renderSlotExtensions<TrainingJobDashboardRecord>(
                frontendComposition,
                "row-actions:training-job-dashboard:list",
                "rowActions.before",
                { resource: "training-job-dashboard", record: row.original },
              )}
                {isCommandVisible(row.original, "canSubmit", "state", ["Draft"]) && (
                  <CommandButton
                    variant="ghost"
                    command="submitTrainingJob"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                  />
                )}
                {isCommandVisible(row.original, "canPause", "", []) && (
                  <CommandButton
                    variant="ghost"
                    command="pauseTrainingJob"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                  />
                )}
                {isCommandVisible(row.original, "canResume", "state", ["Paused"]) && (
                  <CommandButton
                    variant="ghost"
                    command="resumeTrainingJob"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                  />
                )}
              <ShowButton variant="ghost" recordItemId={row.original.trainingJobId} size="sm" />
              {renderSlotExtensions<TrainingJobDashboardRecord>(
                frontendComposition,
                "row-actions:training-job-dashboard:list",
                "rowActions.after",
                { resource: "training-job-dashboard", record: row.original },
              )}
            </RowActionMenu>
          </div>
        ),
        enableSorting: false,
        size: 32,
      }),
    ];
  }, [dictionaryLabel, t]);

  const table = useTable({
    columns,
    initialState: {
      columnPinning: { right: ["actions"], left: ["select"] },
    },
    getRowId: (row) => String(row.trainingJobId),
    refineCoreProps: {
      dataProviderName: "federation-learning-platform",
      syncWithLocation: false,
      meta: {
        tableName: "training_job_dashboard_read_model_entity",
        idField: "trainingJobId",
        idFields: ["trainingJobId"],
        queryFields: ["trainingJobId","federationId","trainingRunConfigurationId","featureSchemaId","federationName","featureDomain","featureSchemaVersion","objective","strategyName","aggregationAlgorithm","personalizationMode","personalizationScope","personalizedArtifactPolicy","secureAggregationRequired","state","workflowStage","workflowStep","nextAction","blockedReason","canSubmit","canStartRound","canPause","canResume","canCancel","canComplete","currentRoundNumber","startedRuntimeCount","minimumNodesPerRound","maxRounds","roundProgressPercent","globalAccuracy","finalModelId","bestIteration","selectionMetric","bestScore","personalizedModelCount","meanPersonalizedAccuracy","worstPersonalizedAccuracy","meanPersonalizationLift","stopReason"],
        label: t("resources.training_job_dashboard.label", "Training Job Dashboard"),
        aggregateRoute: "trainingjob",
        queryRoute: "trainingjobdashboard",
        dataProviderName: "federation-learning-platform",
      },
    },
  });


  return (
    <ListView>
      <ListViewHeader canCreate={false}>
        {renderSlotExtensions(frontendComposition, "toolbar:training-job-dashboard:list", "toolbar.before", { resource: "training-job-dashboard", table })}
        <CommandButton variant="default" command="createTrainingJob" />
        {renderSlotExtensions(frontendComposition, "toolbar:training-job-dashboard:list", "toolbar.actions", { resource: "training-job-dashboard", table })}
      </ListViewHeader>
      <RefineDataTable table={table} actionBar={
        <CommandButton variant="destructive" command="cancelTrainingJob" size="sm" />
      }>
        <ListToolbar
          table={table.reactTable}
          isQuerying={table.refineCore.tableQuery.isFetching}
          onQuery={() => table.refineCore.tableQuery.refetch()}
        >
        </ListToolbar>
        {renderSlotExtensions(frontendComposition, "toolbar:training-job-dashboard:list", "toolbar.after", { resource: "training-job-dashboard", table })}
      </RefineDataTable>
    </ListView>
  );
};
