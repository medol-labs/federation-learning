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
import { CopyableText } from "@/components/refine-ui/fields/copyable-text";

type TrainingRunConfigurationCatalogRecord = {
  trainingRunConfigurationId: string;
  configurationName: string;
  federationId: string;
  featureSchemaId: string;
  initialModelId: string;
  initialModelName: string;
  initialModelPlugin: string;
  initialModelVersion: string;
  federationName?: string;
  featureDomain?: string;
  featureSchemaVersion?: string;
  initialModelArtifactUri: string;
  initialModelRegistryRef: string;
  initialModelFormat: string;
  initialModelArtifactDigest: string;
  initialModelSignatureUri?: string;
  runtimeEngineProfileId: string;
  runtimeEngineProfileName?: string;
  runtimeEnginePluginProfile: string;
  runtimeEngineImage: string;
  runtimeEngineImageDigest?: string;
  strategyName: string;
  aggregationAlgorithm: string;
  personalizationMode?: string;
  personalizationScope?: string;
  personalizedArtifactPolicy?: string;
  personalizationMetric?: string;
  minimumPersonalizationLift?: string;
  maxRounds: number;
  minimumNodesPerRound: number;
  roundTimeoutSeconds: number;
  nodeResponseTimeoutSeconds: number;
  localEpochs: number;
  batchSize: number;
  learningRate: string;
  optimizer: string;
  lossFunction: string;
  modelInputConfig?: string;
  evaluationConfig?: string;
  selectionMetric?: string;
  targetScore?: string;
  patienceRounds?: number;
  gradientClippingNorm?: string;
  secureAggregationRequired: boolean;
  minimumAccuracy: string;
  minimumFairnessScore?: string;
  updateReason?: string;
  lockedByTrainingJobId?: string;
  state: "Draft" | "Locked";
};

const normalizeWorkflowState = (value: unknown) =>
  String(value ?? "").replace(/[^A-Za-z0-9]/g, "").toLowerCase();

const isCommandVisible = (
  record: TrainingRunConfigurationCatalogRecord,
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

export const TrainingRunConfigurationCatalogList = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const columns = React.useMemo(() => {
    const columnHelper = createColumnHelper<TrainingRunConfigurationCatalogRecord>();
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
      columnHelper.accessor("trainingRunConfigurationId", {
        id: "trainingRunConfigurationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.trainingRunConfigurationId.label", "Training Run Configuration Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:trainingRunConfigurationId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "trainingRunConfigurationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("configurationName", {
        id: "configurationName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.configurationName.label", "Configuration Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.configurationName.label", "Configuration Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:configurationName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "configurationName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("federationId", {
        id: "federationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.federationId.label", "Federation Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.federationId.label", "Federation Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:federationId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "federationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaId", {
        id: "featureSchemaId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.featureSchemaId.label", "Feature Schema Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.featureSchemaId.label", "Feature Schema Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:featureSchemaId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "featureSchemaId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelId", {
        id: "initialModelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelId.label", "Initial Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelId.label", "Initial Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelName", {
        id: "initialModelName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelName.label", "Initial Model Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelName.label", "Initial Model Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelPlugin", {
        id: "initialModelPlugin",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelPlugin.label", "Initial Model Plugin")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelPlugin.label", "Initial Model Plugin"),
          dictionaryCode: "MODEL_PLUGIN",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelPlugin",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelPlugin",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "MODEL_PLUGIN"),
      }),
      columnHelper.accessor("initialModelVersion", {
        id: "initialModelVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelVersion.label", "Initial Model Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelVersion.label", "Initial Model Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("federationName", {
        id: "federationName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.federationName.label", "Federation Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.federationName.label", "Federation Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:federationName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "federationName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureDomain", {
        id: "featureDomain",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.featureDomain.label", "Feature Domain")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.featureDomain.label", "Feature Domain"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:featureDomain",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "featureDomain",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaVersion", {
        id: "featureSchemaVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.featureSchemaVersion.label", "Feature Schema Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.featureSchemaVersion.label", "Feature Schema Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:featureSchemaVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "featureSchemaVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelArtifactUri", {
        id: "initialModelArtifactUri",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelArtifactUri.label", "Initial Model Artifact Uri")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelArtifactUri.label", "Initial Model Artifact Uri"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelArtifactUri",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelArtifactUri",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelRegistryRef", {
        id: "initialModelRegistryRef",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelRegistryRef.label", "Initial Model Registry Ref")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelRegistryRef.label", "Initial Model Registry Ref"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelRegistryRef",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelRegistryRef",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelFormat", {
        id: "initialModelFormat",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelFormat.label", "Initial Model Format")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelFormat.label", "Initial Model Format"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelFormat",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelFormat",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelArtifactDigest", {
        id: "initialModelArtifactDigest",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelArtifactDigest.label", "Initial Model Artifact Digest")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelArtifactDigest.label", "Initial Model Artifact Digest"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelArtifactDigest",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelArtifactDigest",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("initialModelSignatureUri", {
        id: "initialModelSignatureUri",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.initialModelSignatureUri.label", "Initial Model Signature Uri")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.initialModelSignatureUri.label", "Initial Model Signature Uri"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:initialModelSignatureUri",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "initialModelSignatureUri",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("runtimeEngineProfileId", {
        id: "runtimeEngineProfileId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.runtimeEngineProfileId.label", "Runtime Engine Profile Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.runtimeEngineProfileId.label", "Runtime Engine Profile Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:runtimeEngineProfileId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "runtimeEngineProfileId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("runtimeEngineProfileName", {
        id: "runtimeEngineProfileName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.runtimeEngineProfileName.label", "Runtime Engine Profile Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.runtimeEngineProfileName.label", "Runtime Engine Profile Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:runtimeEngineProfileName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "runtimeEngineProfileName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("runtimeEnginePluginProfile", {
        id: "runtimeEnginePluginProfile",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.runtimeEnginePluginProfile.label", "Runtime Engine Plugin Profile")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.runtimeEnginePluginProfile.label", "Runtime Engine Plugin Profile"),
          dictionaryCode: "RUNTIME_ENGINE_PLUGIN_PROFILE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:runtimeEnginePluginProfile",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "runtimeEnginePluginProfile",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "RUNTIME_ENGINE_PLUGIN_PROFILE"),
      }),
      columnHelper.accessor("runtimeEngineImage", {
        id: "runtimeEngineImage",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.runtimeEngineImage.label", "Runtime Engine Image")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.runtimeEngineImage.label", "Runtime Engine Image"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:runtimeEngineImage",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "runtimeEngineImage",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("runtimeEngineImageDigest", {
        id: "runtimeEngineImageDigest",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.runtimeEngineImageDigest.label", "Runtime Engine Image Digest")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.runtimeEngineImageDigest.label", "Runtime Engine Image Digest"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:runtimeEngineImageDigest",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "runtimeEngineImageDigest",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("strategyName", {
        id: "strategyName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.strategyName.label", "Strategy Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.strategyName.label", "Strategy Name"),
          dictionaryCode: "TRAINING_STRATEGY",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:strategyName",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "strategyName",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "TRAINING_STRATEGY"),
      }),
      columnHelper.accessor("aggregationAlgorithm", {
        id: "aggregationAlgorithm",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.aggregationAlgorithm.label", "Aggregation Algorithm")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.aggregationAlgorithm.label", "Aggregation Algorithm"),
          dictionaryCode: "AGGREGATION_ALGORITHM",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:aggregationAlgorithm",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "aggregationAlgorithm",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "AGGREGATION_ALGORITHM"),
      }),
      columnHelper.accessor("personalizationMode", {
        id: "personalizationMode",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.personalizationMode.label", "Personalization Mode")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.personalizationMode.label", "Personalization Mode"),
          dictionaryCode: "PERSONALIZATION_MODE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:personalizationMode",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "personalizationMode",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZATION_MODE"),
      }),
      columnHelper.accessor("personalizationScope", {
        id: "personalizationScope",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.personalizationScope.label", "Personalization Scope")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.personalizationScope.label", "Personalization Scope"),
          dictionaryCode: "PERSONALIZATION_SCOPE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:personalizationScope",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "personalizationScope",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZATION_SCOPE"),
      }),
      columnHelper.accessor("personalizedArtifactPolicy", {
        id: "personalizedArtifactPolicy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.personalizedArtifactPolicy.label", "Personalized Artifact Policy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.personalizedArtifactPolicy.label", "Personalized Artifact Policy"),
          dictionaryCode: "PERSONALIZED_ARTIFACT_POLICY",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:personalizedArtifactPolicy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "personalizedArtifactPolicy",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZED_ARTIFACT_POLICY"),
      }),
      columnHelper.accessor("personalizationMetric", {
        id: "personalizationMetric",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.personalizationMetric.label", "Personalization Metric")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.personalizationMetric.label", "Personalization Metric"),
          dictionaryCode: "MODEL_EVALUATION_METRIC",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:personalizationMetric",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "personalizationMetric",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "MODEL_EVALUATION_METRIC"),
      }),
      columnHelper.accessor("minimumPersonalizationLift", {
        id: "minimumPersonalizationLift",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.minimumPersonalizationLift.label", "Minimum Personalization Lift")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.minimumPersonalizationLift.label", "Minimum Personalization Lift"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:minimumPersonalizationLift",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "minimumPersonalizationLift",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("maxRounds", {
        id: "maxRounds",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.maxRounds.label", "Max Rounds")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.maxRounds.label", "Max Rounds"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:maxRounds",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "maxRounds",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("minimumNodesPerRound", {
        id: "minimumNodesPerRound",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:minimumNodesPerRound",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "minimumNodesPerRound",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundTimeoutSeconds", {
        id: "roundTimeoutSeconds",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.roundTimeoutSeconds.label", "Round Timeout Seconds")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.roundTimeoutSeconds.label", "Round Timeout Seconds"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:roundTimeoutSeconds",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "roundTimeoutSeconds",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("nodeResponseTimeoutSeconds", {
        id: "nodeResponseTimeoutSeconds",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.nodeResponseTimeoutSeconds.label", "Node Response Timeout Seconds")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.nodeResponseTimeoutSeconds.label", "Node Response Timeout Seconds"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:nodeResponseTimeoutSeconds",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "nodeResponseTimeoutSeconds",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("localEpochs", {
        id: "localEpochs",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.localEpochs.label", "Local Epochs")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.localEpochs.label", "Local Epochs"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:localEpochs",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "localEpochs",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("batchSize", {
        id: "batchSize",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.batchSize.label", "Batch Size")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.batchSize.label", "Batch Size"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:batchSize",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "batchSize",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("learningRate", {
        id: "learningRate",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.learningRate.label", "Learning Rate")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.learningRate.label", "Learning Rate"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:learningRate",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "learningRate",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("optimizer", {
        id: "optimizer",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.optimizer.label", "Optimizer")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.optimizer.label", "Optimizer"),
          dictionaryCode: "TRAINING_OPTIMIZER",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:optimizer",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "optimizer",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "TRAINING_OPTIMIZER"),
      }),
      columnHelper.accessor("lossFunction", {
        id: "lossFunction",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.lossFunction.label", "Loss Function")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.lossFunction.label", "Loss Function"),
          dictionaryCode: "TRAINING_LOSS_FUNCTION",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:lossFunction",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "lossFunction",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "TRAINING_LOSS_FUNCTION"),
      }),
      columnHelper.accessor("modelInputConfig", {
        id: "modelInputConfig",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.modelInputConfig.label", "Model Input Config")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.modelInputConfig.label", "Model Input Config"),
          variant: "text",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:modelInputConfig",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "modelInputConfig",
              view: "display",
              compact: true,
            },
          ) ?? <CopyableText value={getValue()} compact />,
      }),
      columnHelper.accessor("evaluationConfig", {
        id: "evaluationConfig",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.evaluationConfig.label", "Evaluation Config")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.evaluationConfig.label", "Evaluation Config"),
          variant: "text",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:evaluationConfig",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "evaluationConfig",
              view: "display",
              compact: true,
            },
          ) ?? <CopyableText value={getValue()} compact />,
      }),
      columnHelper.accessor("selectionMetric", {
        id: "selectionMetric",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.selectionMetric.label", "Selection Metric")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.selectionMetric.label", "Selection Metric"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:selectionMetric",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "selectionMetric",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("targetScore", {
        id: "targetScore",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.targetScore.label", "Target Score")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.targetScore.label", "Target Score"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:targetScore",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "targetScore",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("patienceRounds", {
        id: "patienceRounds",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.patienceRounds.label", "Patience Rounds")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.patienceRounds.label", "Patience Rounds"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:patienceRounds",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "patienceRounds",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("gradientClippingNorm", {
        id: "gradientClippingNorm",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.gradientClippingNorm.label", "Gradient Clipping Norm")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.gradientClippingNorm.label", "Gradient Clipping Norm"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:gradientClippingNorm",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "gradientClippingNorm",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("secureAggregationRequired", {
        id: "secureAggregationRequired",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.secureAggregationRequired.label", "Secure Aggregation Required")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.secureAggregationRequired.label", "Secure Aggregation Required"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:secureAggregationRequired",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "secureAggregationRequired",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("minimumAccuracy", {
        id: "minimumAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.minimumAccuracy.label", "Minimum Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.minimumAccuracy.label", "Minimum Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:minimumAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "minimumAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("minimumFairnessScore", {
        id: "minimumFairnessScore",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.minimumFairnessScore.label", "Minimum Fairness Score")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.minimumFairnessScore.label", "Minimum Fairness Score"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:minimumFairnessScore",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "minimumFairnessScore",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("updateReason", {
        id: "updateReason",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.updateReason.label", "Update Reason")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.updateReason.label", "Update Reason"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:updateReason",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "updateReason",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("lockedByTrainingJobId", {
        id: "lockedByTrainingJobId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.lockedByTrainingJobId.label", "Locked By Training Job Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.lockedByTrainingJobId.label", "Locked By Training Job Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:lockedByTrainingJobId",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "lockedByTrainingJobId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("state", {
        id: "state",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.training_run_configuration_catalog.fields.state.label", "State")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.training_run_configuration_catalog.fields.state.label", "State"),
          variant: "multiSelect",
          filterOperator: "inArray",
          options: [
            { label: t("resources.training_run_configuration_catalog.fields.state.options.Draft", "Draft"), value: "Draft" },
            { label: t("resources.training_run_configuration_catalog.fields.state.options.Locked", "Locked"), value: "Locked" },
          ],
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<TrainingRunConfigurationCatalogRecord>(
            frontendComposition,
            "field:training-run-configuration-catalog:display:state",
            {
              value: getValue(),
              record: row.original,
              resource: "training-run-configuration-catalog",
              field: "state",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, [
            { label: t("resources.training_run_configuration_catalog.fields.state.options.Draft", "Draft"), value: "Draft" },
            { label: t("resources.training_run_configuration_catalog.fields.state.options.Locked", "Locked"), value: "Locked" },
          ]),
      }),
      columnHelper.display({
        id: "actions",
        header: t("table.actions", "Actions"),
        cell: ({ row }) => (
          <div className="flex gap-2">
            <RowActionMenu>
              {renderSlotExtensions<TrainingRunConfigurationCatalogRecord>(
                frontendComposition,
                "row-actions:training-run-configuration-catalog:list",
                "rowActions.before",
                { resource: "training-run-configuration-catalog", record: row.original },
              )}
                {isCommandVisible(row.original, "", "state", ["Draft"]) && (
                  <CommandButton
                    variant="ghost"
                    command="updateTrainingRunConfiguration"
                    recordItemId={row.original.trainingRunConfigurationId}
                    size="sm"
                    query={{
                      configurationName: row.original.configurationName,
                      federationId: row.original.federationId,
                      featureSchemaId: row.original.featureSchemaId,
                      initialModelId: row.original.initialModelId,
                      runtimeEngineProfileId: row.original.runtimeEngineProfileId,
                      strategyName: row.original.strategyName,
                      aggregationAlgorithm: row.original.aggregationAlgorithm,
                      personalizationMode: row.original.personalizationMode,
                      personalizationScope: row.original.personalizationScope,
                      personalizedArtifactPolicy: row.original.personalizedArtifactPolicy,
                      personalizationMetric: row.original.personalizationMetric,
                      minimumPersonalizationLift: row.original.minimumPersonalizationLift,
                      maxRounds: row.original.maxRounds,
                      minimumNodesPerRound: row.original.minimumNodesPerRound,
                      roundTimeoutSeconds: row.original.roundTimeoutSeconds,
                      nodeResponseTimeoutSeconds: row.original.nodeResponseTimeoutSeconds,
                      localEpochs: row.original.localEpochs,
                      batchSize: row.original.batchSize,
                      learningRate: row.original.learningRate,
                      optimizer: row.original.optimizer,
                      lossFunction: row.original.lossFunction,
                      modelInputConfig: row.original.modelInputConfig,
                      evaluationConfig: row.original.evaluationConfig,
                      selectionMetric: row.original.selectionMetric,
                      targetScore: row.original.targetScore,
                      patienceRounds: row.original.patienceRounds,
                      gradientClippingNorm: row.original.gradientClippingNorm,
                      secureAggregationRequired: row.original.secureAggregationRequired,
                      minimumAccuracy: row.original.minimumAccuracy,
                      minimumFairnessScore: row.original.minimumFairnessScore,
                      updateReason: row.original.updateReason,
                    }}
                  />
                )}
                {isCommandVisible(row.original, "", "state", ["Draft"]) && (
                  <CommandButton
                    variant="ghost"
                    command="createTrainingJob"
                    recordItemId={row.original.trainingRunConfigurationId}
                    size="sm"
                    query={{
                      federationId: row.original.federationId,
                      trainingRunConfigurationId: row.original.trainingRunConfigurationId,
                    }}
                  />
                )}
              <ShowButton variant="ghost" recordItemId={row.original.trainingRunConfigurationId} size="sm" />
              {renderSlotExtensions<TrainingRunConfigurationCatalogRecord>(
                frontendComposition,
                "row-actions:training-run-configuration-catalog:list",
                "rowActions.after",
                { resource: "training-run-configuration-catalog", record: row.original },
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
    getRowId: (row) => String(row.trainingRunConfigurationId),
    refineCoreProps: {
      dataProviderName: "federation-learning-platform",
      syncWithLocation: false,
      meta: {
        tableName: "training_run_configuration_catalog_read_model_entity",
        idField: "trainingRunConfigurationId",
        idFields: ["trainingRunConfigurationId"],
        queryFields: ["trainingRunConfigurationId","configurationName","federationId","featureSchemaId","initialModelId","initialModelName","initialModelPlugin","initialModelVersion","federationName","featureDomain","featureSchemaVersion","initialModelArtifactUri","initialModelRegistryRef","initialModelFormat","initialModelArtifactDigest","initialModelSignatureUri","runtimeEngineProfileId","runtimeEngineProfileName","runtimeEnginePluginProfile","runtimeEngineImage","runtimeEngineImageDigest","strategyName","aggregationAlgorithm","personalizationMode","personalizationScope","personalizedArtifactPolicy","personalizationMetric","minimumPersonalizationLift","maxRounds","minimumNodesPerRound","roundTimeoutSeconds","nodeResponseTimeoutSeconds","localEpochs","batchSize","learningRate","optimizer","lossFunction","modelInputConfig","evaluationConfig","selectionMetric","targetScore","patienceRounds","gradientClippingNorm","secureAggregationRequired","minimumAccuracy","minimumFairnessScore","updateReason","lockedByTrainingJobId","state"],
        label: t("resources.training_run_configuration_catalog.label", "Training Run Configuration Catalog"),
        aggregateRoute: "trainingrunconfiguration",
        queryRoute: "trainingrunconfigurationcatalog",
        dataProviderName: "federation-learning-platform",
      },
    },
  });


  return (
    <ListView>
      <ListViewHeader canCreate={false}>
        {renderSlotExtensions(frontendComposition, "toolbar:training-run-configuration-catalog:list", "toolbar.before", { resource: "training-run-configuration-catalog", table })}
        <CommandButton variant="default" command="defineTrainingRunConfiguration" />
        {renderSlotExtensions(frontendComposition, "toolbar:training-run-configuration-catalog:list", "toolbar.actions", { resource: "training-run-configuration-catalog", table })}
      </ListViewHeader>
      <RefineDataTable table={table} actionBar={
        null
      }>
        <ListToolbar
          table={table.reactTable}
          isQuerying={table.refineCore.tableQuery.isFetching}
          onQuery={() => table.refineCore.tableQuery.refetch()}
        >
        </ListToolbar>
        {renderSlotExtensions(frontendComposition, "toolbar:training-run-configuration-catalog:list", "toolbar.after", { resource: "training-run-configuration-catalog", table })}
      </RefineDataTable>
    </ListView>
  );
};
