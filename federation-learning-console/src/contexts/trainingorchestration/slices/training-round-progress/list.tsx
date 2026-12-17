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
import type { GlobalEvaluationMetrics, TrainingRoundParticipant } from "@/contexts/domain/value-types";

type TrainingRoundProgressRecord = {
  trainingJobId: string;
  trainingRunConfigurationId: string;
  featureSchemaId: string;
  roundId: string;
  trainingJobObjective?: string;
  featureDomain?: string;
  featureSchemaVersion?: string;
  roundNumber: number;
  state: "ParticipantsSelected" | "Running" | "CollectingUpdates" | "Aggregating" | "EvaluatingGlobalModel" | "Completed" | "Failed";
  selectedOrganizationIds: string[];
  selectedParticipants: TrainingRoundParticipant[];
  selectedOrganizationCount: number;
  selectedRuntimeCount: number;
  targetRuntimeCount: number;
  executionPlanDispatchedCount: number;
  roundExecutionStartedCount: number;
  submittedModelUpdateCount: number;
  rejectedUpdateCount: number;
  acceptedModelUpdateCount: number;
  acceptedUpdateCount: number;
  pendingUpdateCount: number;
  failedRoundExecutionCount: number;
  completedRoundExecutionCount: number;
  retriedRoundExecutionCount: number;
  failedRoundExecutionRetryCount: number;
  quorumMet: boolean;
  quorumStatus: string;
  minimumNodesPerRound?: number;
  aggregationReady: boolean;
  secureAggregationRequired: boolean;
  secureAggregationStatus?: string;
  evaluationComplete: boolean;
  progressPercent: number;
  currentPhase: string;
  nextAction?: string;
  blockedReason?: string;
  delayedReason?: string;
  roundStartedAt?: string;
  contributionDeadlineAt?: string;
  aggregationStartedAt?: string;
  evaluationSubmittedAt?: string;
  completedAt?: string;
  failedAt?: string;
  baseModelId?: string;
  artifactRefs: string[];
  rejectedUpdateReasons: string[];
  aggregatedModelId?: string;
  globalAccuracy?: string;
  globalFairnessScore?: string;
  validationDatasetVersion?: string;
  validationDatasetDigest?: string;
  evaluatedSampleCount?: number;
  evaluationTaskType?: string;
  evaluationMetrics?: GlobalEvaluationMetrics;
  selectionMetric?: string;
  bestScore?: string;
  bestIteration?: number;
  bestEvaluationId?: string;
  bestModelId?: string;
  bestCheckpointDigest?: string;
  bestAccuracy?: string;
  trainingStopped?: boolean;
  stopReason?: string;
  truePositiveCount?: number;
  trueNegativeCount?: number;
  falsePositiveCount?: number;
  falseNegativeCount?: number;
  failureReason?: string;
};

const normalizeWorkflowState = (value: unknown) =>
  String(value ?? "").replace(/[^A-Za-z0-9]/g, "").toLowerCase();

const isCommandVisible = (
  record: TrainingRoundProgressRecord,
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

export const TrainingRoundProgressList = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const columns = React.useMemo(() => {
    const columnHelper = createColumnHelper<TrainingRoundProgressRecord>();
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
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.trainingJobId.label", "Training Job Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.trainingJobId.label", "Training Job Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:trainingJobId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "trainingJobId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingRunConfigurationId", {
        id: "trainingRunConfigurationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.trainingRunConfigurationId.label", "Training Run Configuration Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:trainingRunConfigurationId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "trainingRunConfigurationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaId", {
        id: "featureSchemaId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.featureSchemaId.label", "Feature Schema Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.featureSchemaId.label", "Feature Schema Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:featureSchemaId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "featureSchemaId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundId", {
        id: "roundId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.roundId.label", "Round Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.roundId.label", "Round Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:roundId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "roundId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingJobObjective", {
        id: "trainingJobObjective",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.trainingJobObjective.label", "Training Job Objective")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.trainingJobObjective.label", "Training Job Objective"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:trainingJobObjective",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "trainingJobObjective",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureDomain", {
        id: "featureDomain",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.featureDomain.label", "Feature Domain")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.featureDomain.label", "Feature Domain"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:featureDomain",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "featureDomain",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaVersion", {
        id: "featureSchemaVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.featureSchemaVersion.label", "Feature Schema Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.featureSchemaVersion.label", "Feature Schema Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:featureSchemaVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "featureSchemaVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundNumber", {
        id: "roundNumber",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.roundNumber.label", "Round Number")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.roundNumber.label", "Round Number"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:roundNumber",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "roundNumber",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("state", {
        id: "state",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.state.label", "State")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.state.label", "State"),
          variant: "multiSelect",
          filterOperator: "inArray",
          options: [
            { label: t("resources.training_round_progress.fields.state.options.ParticipantsSelected", "Participants Selected"), value: "ParticipantsSelected" },
            { label: t("resources.training_round_progress.fields.state.options.Running", "Running"), value: "Running" },
            { label: t("resources.training_round_progress.fields.state.options.CollectingUpdates", "Collecting Updates"), value: "CollectingUpdates" },
            { label: t("resources.training_round_progress.fields.state.options.Aggregating", "Aggregating"), value: "Aggregating" },
            { label: t("resources.training_round_progress.fields.state.options.EvaluatingGlobalModel", "Evaluating Global Model"), value: "EvaluatingGlobalModel" },
            { label: t("resources.training_round_progress.fields.state.options.Completed", "Completed"), value: "Completed" },
            { label: t("resources.training_round_progress.fields.state.options.Failed", "Failed"), value: "Failed" },
          ],
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:state",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "state",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, [
            { label: t("resources.training_round_progress.fields.state.options.ParticipantsSelected", "Participants Selected"), value: "ParticipantsSelected" },
            { label: t("resources.training_round_progress.fields.state.options.Running", "Running"), value: "Running" },
            { label: t("resources.training_round_progress.fields.state.options.CollectingUpdates", "Collecting Updates"), value: "CollectingUpdates" },
            { label: t("resources.training_round_progress.fields.state.options.Aggregating", "Aggregating"), value: "Aggregating" },
            { label: t("resources.training_round_progress.fields.state.options.EvaluatingGlobalModel", "Evaluating Global Model"), value: "EvaluatingGlobalModel" },
            { label: t("resources.training_round_progress.fields.state.options.Completed", "Completed"), value: "Completed" },
            { label: t("resources.training_round_progress.fields.state.options.Failed", "Failed"), value: "Failed" },
          ]),
      }),
      columnHelper.accessor("selectedOrganizationIds", {
        id: "selectedOrganizationIds",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.selectedOrganizationIds.label", "Selected Organization Ids")} />
        ),
        enableSorting: true,
        enableColumnFilter: false,
        meta: {
          label: t("resources.training_round_progress.fields.selectedOrganizationIds.label", "Selected Organization Ids"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:selectedOrganizationIds",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "selectedOrganizationIds",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("selectedParticipants", {
        id: "selectedParticipants",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.selectedParticipants.label", "Selected Participants")} />
        ),
        enableSorting: true,
        enableColumnFilter: false,
        meta: {
          label: t("resources.training_round_progress.fields.selectedParticipants.label", "Selected Participants"),
          placeholder: t("resources.training_round_progress.fields.selectedParticipants.placeholder", "[\n  {\n    \"organizationId\": \"\",\n    \"runtimeId\": \"\",\n    \"datasetId\": \"\",\n    \"personalizationTargetType\": \"\",\n    \"personalizationTargetId\": \"\",\n    \"personalizationCohortId\": \"\",\n    \"personalizationProfileId\": \"\"\n  }\n]"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:selectedParticipants",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "selectedParticipants",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("selectedOrganizationCount", {
        id: "selectedOrganizationCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.selectedOrganizationCount.label", "Selected Organization Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.selectedOrganizationCount.label", "Selected Organization Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:selectedOrganizationCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "selectedOrganizationCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("selectedRuntimeCount", {
        id: "selectedRuntimeCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.selectedRuntimeCount.label", "Selected Runtime Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.selectedRuntimeCount.label", "Selected Runtime Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:selectedRuntimeCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "selectedRuntimeCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("targetRuntimeCount", {
        id: "targetRuntimeCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.targetRuntimeCount.label", "Target Runtime Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.targetRuntimeCount.label", "Target Runtime Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:targetRuntimeCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "targetRuntimeCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("executionPlanDispatchedCount", {
        id: "executionPlanDispatchedCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.executionPlanDispatchedCount.label", "Execution Plan Dispatched Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.executionPlanDispatchedCount.label", "Execution Plan Dispatched Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:executionPlanDispatchedCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "executionPlanDispatchedCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundExecutionStartedCount", {
        id: "roundExecutionStartedCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.roundExecutionStartedCount.label", "Round Execution Started Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.roundExecutionStartedCount.label", "Round Execution Started Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:roundExecutionStartedCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "roundExecutionStartedCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("submittedModelUpdateCount", {
        id: "submittedModelUpdateCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.submittedModelUpdateCount.label", "Submitted Model Update Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.submittedModelUpdateCount.label", "Submitted Model Update Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:submittedModelUpdateCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "submittedModelUpdateCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("rejectedUpdateCount", {
        id: "rejectedUpdateCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.rejectedUpdateCount.label", "Rejected Update Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.rejectedUpdateCount.label", "Rejected Update Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:rejectedUpdateCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "rejectedUpdateCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("acceptedModelUpdateCount", {
        id: "acceptedModelUpdateCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.acceptedModelUpdateCount.label", "Accepted Model Update Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.acceptedModelUpdateCount.label", "Accepted Model Update Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:acceptedModelUpdateCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "acceptedModelUpdateCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("acceptedUpdateCount", {
        id: "acceptedUpdateCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.acceptedUpdateCount.label", "Accepted Update Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.acceptedUpdateCount.label", "Accepted Update Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:acceptedUpdateCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "acceptedUpdateCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("pendingUpdateCount", {
        id: "pendingUpdateCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.pendingUpdateCount.label", "Pending Update Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.pendingUpdateCount.label", "Pending Update Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:pendingUpdateCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "pendingUpdateCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("failedRoundExecutionCount", {
        id: "failedRoundExecutionCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.failedRoundExecutionCount.label", "Failed Round Execution Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.failedRoundExecutionCount.label", "Failed Round Execution Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:failedRoundExecutionCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "failedRoundExecutionCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("completedRoundExecutionCount", {
        id: "completedRoundExecutionCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.completedRoundExecutionCount.label", "Completed Round Execution Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.completedRoundExecutionCount.label", "Completed Round Execution Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:completedRoundExecutionCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "completedRoundExecutionCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("retriedRoundExecutionCount", {
        id: "retriedRoundExecutionCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.retriedRoundExecutionCount.label", "Retried Round Execution Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.retriedRoundExecutionCount.label", "Retried Round Execution Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:retriedRoundExecutionCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "retriedRoundExecutionCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("failedRoundExecutionRetryCount", {
        id: "failedRoundExecutionRetryCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.failedRoundExecutionRetryCount.label", "Failed Round Execution Retry Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.failedRoundExecutionRetryCount.label", "Failed Round Execution Retry Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:failedRoundExecutionRetryCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "failedRoundExecutionRetryCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("quorumMet", {
        id: "quorumMet",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.quorumMet.label", "Quorum Met")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.quorumMet.label", "Quorum Met"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:quorumMet",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "quorumMet",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("quorumStatus", {
        id: "quorumStatus",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.quorumStatus.label", "Quorum Status")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.quorumStatus.label", "Quorum Status"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:quorumStatus",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "quorumStatus",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("minimumNodesPerRound", {
        id: "minimumNodesPerRound",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:minimumNodesPerRound",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "minimumNodesPerRound",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("aggregationReady", {
        id: "aggregationReady",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.aggregationReady.label", "Aggregation Ready")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.aggregationReady.label", "Aggregation Ready"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:aggregationReady",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "aggregationReady",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("secureAggregationRequired", {
        id: "secureAggregationRequired",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.secureAggregationRequired.label", "Secure Aggregation Required")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.secureAggregationRequired.label", "Secure Aggregation Required"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:secureAggregationRequired",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "secureAggregationRequired",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("secureAggregationStatus", {
        id: "secureAggregationStatus",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.secureAggregationStatus.label", "Secure Aggregation Status")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.secureAggregationStatus.label", "Secure Aggregation Status"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:secureAggregationStatus",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "secureAggregationStatus",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("evaluationComplete", {
        id: "evaluationComplete",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.evaluationComplete.label", "Evaluation Complete")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.evaluationComplete.label", "Evaluation Complete"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:evaluationComplete",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "evaluationComplete",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("progressPercent", {
        id: "progressPercent",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.progressPercent.label", "Progress Percent")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.progressPercent.label", "Progress Percent"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:progressPercent",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "progressPercent",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("currentPhase", {
        id: "currentPhase",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.currentPhase.label", "Current Phase")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.currentPhase.label", "Current Phase"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:currentPhase",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "currentPhase",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("nextAction", {
        id: "nextAction",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.nextAction.label", "Next Action")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.nextAction.label", "Next Action"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:nextAction",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "nextAction",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("blockedReason", {
        id: "blockedReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.blockedReason.label", "Blocked Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.blockedReason.label", "Blocked Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:blockedReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "blockedReason",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("delayedReason", {
        id: "delayedReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.delayedReason.label", "Delayed Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.delayedReason.label", "Delayed Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:delayedReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "delayedReason",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundStartedAt", {
        id: "roundStartedAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.roundStartedAt.label", "Round Started At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.roundStartedAt.label", "Round Started At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:roundStartedAt",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "roundStartedAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.accessor("contributionDeadlineAt", {
        id: "contributionDeadlineAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.contributionDeadlineAt.label", "Contribution Deadline At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.contributionDeadlineAt.label", "Contribution Deadline At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:contributionDeadlineAt",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "contributionDeadlineAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.accessor("aggregationStartedAt", {
        id: "aggregationStartedAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.aggregationStartedAt.label", "Aggregation Started At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.aggregationStartedAt.label", "Aggregation Started At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:aggregationStartedAt",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "aggregationStartedAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.accessor("evaluationSubmittedAt", {
        id: "evaluationSubmittedAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.evaluationSubmittedAt.label", "Evaluation Submitted At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.evaluationSubmittedAt.label", "Evaluation Submitted At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:evaluationSubmittedAt",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "evaluationSubmittedAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.accessor("completedAt", {
        id: "completedAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.completedAt.label", "Completed At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.completedAt.label", "Completed At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:completedAt",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "completedAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.accessor("failedAt", {
        id: "failedAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.failedAt.label", "Failed At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.failedAt.label", "Failed At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:failedAt",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "failedAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.accessor("baseModelId", {
        id: "baseModelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.baseModelId.label", "Base Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.baseModelId.label", "Base Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:baseModelId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "baseModelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("artifactRefs", {
        id: "artifactRefs",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.artifactRefs.label", "Artifact Refs")} />
        ),
        enableSorting: true,
        enableColumnFilter: false,
        meta: {
          label: t("resources.training_round_progress.fields.artifactRefs.label", "Artifact Refs"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:artifactRefs",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "artifactRefs",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("rejectedUpdateReasons", {
        id: "rejectedUpdateReasons",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.rejectedUpdateReasons.label", "Rejected Update Reasons")} />
        ),
        enableSorting: true,
        enableColumnFilter: false,
        meta: {
          label: t("resources.training_round_progress.fields.rejectedUpdateReasons.label", "Rejected Update Reasons"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:rejectedUpdateReasons",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "rejectedUpdateReasons",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("aggregatedModelId", {
        id: "aggregatedModelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.aggregatedModelId.label", "Aggregated Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.aggregatedModelId.label", "Aggregated Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:aggregatedModelId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "aggregatedModelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("globalAccuracy", {
        id: "globalAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.globalAccuracy.label", "Global Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.globalAccuracy.label", "Global Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:globalAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "globalAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("globalFairnessScore", {
        id: "globalFairnessScore",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.globalFairnessScore.label", "Global Fairness Score")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.globalFairnessScore.label", "Global Fairness Score"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:globalFairnessScore",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "globalFairnessScore",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("validationDatasetVersion", {
        id: "validationDatasetVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.validationDatasetVersion.label", "Validation Dataset Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.validationDatasetVersion.label", "Validation Dataset Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:validationDatasetVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "validationDatasetVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("validationDatasetDigest", {
        id: "validationDatasetDigest",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.validationDatasetDigest.label", "Validation Dataset Digest")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.validationDatasetDigest.label", "Validation Dataset Digest"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:validationDatasetDigest",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "validationDatasetDigest",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("evaluatedSampleCount", {
        id: "evaluatedSampleCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.evaluatedSampleCount.label", "Evaluated Sample Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.evaluatedSampleCount.label", "Evaluated Sample Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:evaluatedSampleCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "evaluatedSampleCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("evaluationTaskType", {
        id: "evaluationTaskType",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.evaluationTaskType.label", "Evaluation Task Type")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.evaluationTaskType.label", "Evaluation Task Type"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:evaluationTaskType",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "evaluationTaskType",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("evaluationMetrics", {
        id: "evaluationMetrics",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.evaluationMetrics.label", "Evaluation Metrics")} />
        ),
        enableSorting: true,
        enableColumnFilter: false,
        meta: {
          label: t("resources.training_round_progress.fields.evaluationMetrics.label", "Evaluation Metrics"),
          placeholder: t("resources.training_round_progress.fields.evaluationMetrics.placeholder", "{\n  \"observations\": []\n}"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:evaluationMetrics",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "evaluationMetrics",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("selectionMetric", {
        id: "selectionMetric",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.selectionMetric.label", "Selection Metric")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.selectionMetric.label", "Selection Metric"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:selectionMetric",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "selectionMetric",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestScore", {
        id: "bestScore",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.bestScore.label", "Best Score")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.bestScore.label", "Best Score"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:bestScore",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "bestScore",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestIteration", {
        id: "bestIteration",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.bestIteration.label", "Best Iteration")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.bestIteration.label", "Best Iteration"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:bestIteration",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "bestIteration",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestEvaluationId", {
        id: "bestEvaluationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.bestEvaluationId.label", "Best Evaluation Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.bestEvaluationId.label", "Best Evaluation Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:bestEvaluationId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "bestEvaluationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestModelId", {
        id: "bestModelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.bestModelId.label", "Best Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.bestModelId.label", "Best Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:bestModelId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "bestModelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestCheckpointDigest", {
        id: "bestCheckpointDigest",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.bestCheckpointDigest.label", "Best Checkpoint Digest")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.bestCheckpointDigest.label", "Best Checkpoint Digest"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:bestCheckpointDigest",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "bestCheckpointDigest",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("bestAccuracy", {
        id: "bestAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.bestAccuracy.label", "Best Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.bestAccuracy.label", "Best Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:bestAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "bestAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingStopped", {
        id: "trainingStopped",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.trainingStopped.label", "Training Stopped")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.trainingStopped.label", "Training Stopped"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:trainingStopped",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "trainingStopped",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("stopReason", {
        id: "stopReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.stopReason.label", "Stop Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.stopReason.label", "Stop Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:stopReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "stopReason",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("truePositiveCount", {
        id: "truePositiveCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.truePositiveCount.label", "True Positive Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.truePositiveCount.label", "True Positive Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:truePositiveCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "truePositiveCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trueNegativeCount", {
        id: "trueNegativeCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.trueNegativeCount.label", "True Negative Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.trueNegativeCount.label", "True Negative Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:trueNegativeCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "trueNegativeCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("falsePositiveCount", {
        id: "falsePositiveCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.falsePositiveCount.label", "False Positive Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.falsePositiveCount.label", "False Positive Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:falsePositiveCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "falsePositiveCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("falseNegativeCount", {
        id: "falseNegativeCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.falseNegativeCount.label", "False Negative Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.falseNegativeCount.label", "False Negative Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:falseNegativeCount",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "falseNegativeCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("failureReason", {
        id: "failureReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_round_progress.fields.failureReason.label", "Failure Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_round_progress.fields.failureReason.label", "Failure Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRoundProgressRecord>(
            frontendComposition,
            "field:training-round-progress:display:failureReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-round-progress",
              field: "failureReason",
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
            {isCommandVisible(row.original, "", "", []) && (
            <CommandButton
              variant="outline"
              command="cancelTrainingJob"
              recordItemId={row.original.trainingJobId}
              size="sm"
            />
            )}
            <RowActionMenu>
              {renderSlotExtensions<TrainingRoundProgressRecord>(
                frontendComposition,
                "row-actions:training-round-progress:list",
                "rowActions.before",
                { resource: "training-round-progress", record: row.original },
              )}
                {isCommandVisible(row.original, "", "", []) && (
                  <CommandButton
                    variant="ghost"
                    command="submitModelUpdateSubmission"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                    query={{
                      trainingJobId: row.original.trainingJobId,
                      trainingRunConfigurationId: row.original.trainingRunConfigurationId,
                      roundId: row.original.roundId,
                      featureSchemaId: row.original.featureSchemaId,
                      secureAggregationRequired: row.original.secureAggregationRequired,
                    }}
                  />
                )}
                {isCommandVisible(row.original, "", "", []) && (
                  <CommandButton
                    variant="ghost"
                    command="retryTrainingRoundParticipantSelection"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                  />
                )}
                {isCommandVisible(row.original, "", "", []) && (
                  <CommandButton
                    variant="ghost"
                    command="recoverHistoricalTrainingRound"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                    query={{
                      trainingJobId: row.original.trainingJobId,
                    }}
                  />
                )}
                {isCommandVisible(row.original, "", "state", ["Draft"]) && (
                  <CommandButton
                    variant="ghost"
                    command="submitTrainingJob"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                  />
                )}
                {isCommandVisible(row.original, "", "", []) && (
                  <CommandButton
                    variant="ghost"
                    command="pauseTrainingJob"
                    recordItemId={row.original.trainingJobId}
                    size="sm"
                  />
                )}
              <ShowButton variant="ghost" recordItemId={row.original.trainingJobId} size="sm" />
              {renderSlotExtensions<TrainingRoundProgressRecord>(
                frontendComposition,
                "row-actions:training-round-progress:list",
                "rowActions.after",
                { resource: "training-round-progress", record: row.original },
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
    getRowId: (row) => String(row.trainingJobId) + ":" + String(row.roundId),
    refineCoreProps: {
      dataProviderName: "federation-learning-platform",
      syncWithLocation: false,
      meta: {
        tableName: "training_round_progress_read_model_entity",
        idField: "trainingJobId",
        idFields: ["trainingJobId","roundId"],
        queryFields: ["trainingJobId","trainingRunConfigurationId","featureSchemaId","roundId","trainingJobObjective","featureDomain","featureSchemaVersion","roundNumber","state","selectedOrganizationCount","selectedRuntimeCount","targetRuntimeCount","executionPlanDispatchedCount","roundExecutionStartedCount","submittedModelUpdateCount","rejectedUpdateCount","acceptedModelUpdateCount","acceptedUpdateCount","pendingUpdateCount","failedRoundExecutionCount","completedRoundExecutionCount","retriedRoundExecutionCount","failedRoundExecutionRetryCount","quorumMet","quorumStatus","minimumNodesPerRound","aggregationReady","secureAggregationRequired","secureAggregationStatus","evaluationComplete","progressPercent","currentPhase","nextAction","blockedReason","delayedReason","roundStartedAt","contributionDeadlineAt","aggregationStartedAt","evaluationSubmittedAt","completedAt","failedAt","baseModelId","aggregatedModelId","globalAccuracy","globalFairnessScore","validationDatasetVersion","validationDatasetDigest","evaluatedSampleCount","evaluationTaskType","selectionMetric","bestScore","bestIteration","bestEvaluationId","bestModelId","bestCheckpointDigest","bestAccuracy","trainingStopped","stopReason","truePositiveCount","trueNegativeCount","falsePositiveCount","falseNegativeCount","failureReason"],
        label: t("resources.training_round_progress.label", "Training Round Progress"),
        aggregateRoute: "traininground",
        queryRoute: "trainingroundprogress",
        dataProviderName: "federation-learning-platform",
      },
    },
  });


  return (
    <ListView>
      <ListViewHeader canCreate={false}>
        {renderSlotExtensions(frontendComposition, "toolbar:training-round-progress:list", "toolbar.before", { resource: "training-round-progress", table })}
        {renderSlotExtensions(frontendComposition, "toolbar:training-round-progress:list", "toolbar.actions", { resource: "training-round-progress", table })}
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
        {renderSlotExtensions(frontendComposition, "toolbar:training-round-progress:list", "toolbar.after", { resource: "training-round-progress", table })}
      </RefineDataTable>
    </ListView>
  );
};
