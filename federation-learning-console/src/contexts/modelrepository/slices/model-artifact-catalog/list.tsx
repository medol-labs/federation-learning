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

type ModelArtifactCatalogRecord = {
  modelId: string;
  modelName: string;
  modelPlugin: string;
  modelVersion: string;
  modelDescription?: string;
  sourceType?: string;
  modelScope?: string;
  modelArtifactUri: string;
  modelRegistryRef: string;
  modelFormat: string;
  modelArtifactDigest: string;
  modelSignatureUri?: string;
  modelSizeBytes?: number;
  personalizedModelStorageLocation?: string;
  platformManagedArtifactRef?: string;
  trainingJobId?: string;
  roundId?: string;
  trainingJobObjective?: string;
  personalizationMode?: string;
  personalizationTargetType?: string;
  personalizationTargetId?: string;
  personalizationCohortId?: string;
  baseGlobalModelId?: string;
  trainingRunConfigurationId?: string;
  featureSchemaId?: string;
  featureSchemaVersion?: string;
  roundNumber?: number;
  modelInputConfig?: string;
  trainingSnapshot?: string;
  evaluationTaskType?: string;
  evaluationSummary?: string;
  validationDatasetVersion?: string;
  validationDatasetDigest?: string;
  evaluatedSampleCount?: number;
  globalAccuracy?: string;
  selectedForJob?: boolean;
  state: "Registered";
  registeredAt?: string;
};

const normalizeWorkflowState = (value: unknown) =>
  String(value ?? "").replace(/[^A-Za-z0-9]/g, "").toLowerCase();

const isCommandVisible = (
  record: ModelArtifactCatalogRecord,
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

export const ModelArtifactCatalogList = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const columns = React.useMemo(() => {
    const columnHelper = createColumnHelper<ModelArtifactCatalogRecord>();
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
      columnHelper.accessor("modelId", {
        id: "modelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelId.label", "Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelId.label", "Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelName", {
        id: "modelName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelName.label", "Model Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelName.label", "Model Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelName",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelPlugin", {
        id: "modelPlugin",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelPlugin.label", "Model Plugin")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelPlugin.label", "Model Plugin"),
          dictionaryCode: "MODEL_PLUGIN",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelPlugin",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelPlugin",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "MODEL_PLUGIN"),
      }),
      columnHelper.accessor("modelVersion", {
        id: "modelVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelVersion.label", "Model Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelVersion.label", "Model Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelDescription", {
        id: "modelDescription",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelDescription.label", "Model Description")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelDescription.label", "Model Description"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelDescription",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelDescription",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("sourceType", {
        id: "sourceType",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.sourceType.label", "Source Type")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.sourceType.label", "Source Type"),
          dictionaryCode: "MODEL_ARTIFACT_SOURCE_TYPE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:sourceType",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "sourceType",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "MODEL_ARTIFACT_SOURCE_TYPE"),
      }),
      columnHelper.accessor("modelScope", {
        id: "modelScope",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelScope.label", "Model Scope")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelScope.label", "Model Scope"),
          dictionaryCode: "MODEL_SCOPE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelScope",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelScope",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "MODEL_SCOPE"),
      }),
      columnHelper.accessor("modelArtifactUri", {
        id: "modelArtifactUri",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelArtifactUri.label", "Model Artifact Uri")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelArtifactUri.label", "Model Artifact Uri"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelArtifactUri",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelArtifactUri",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelRegistryRef", {
        id: "modelRegistryRef",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelRegistryRef.label", "Model Registry Ref")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelRegistryRef.label", "Model Registry Ref"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelRegistryRef",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelRegistryRef",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelFormat", {
        id: "modelFormat",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelFormat.label", "Model Format")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelFormat.label", "Model Format"),
          dictionaryCode: "MODEL_FORMAT",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelFormat",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelFormat",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "MODEL_FORMAT"),
      }),
      columnHelper.accessor("modelArtifactDigest", {
        id: "modelArtifactDigest",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelArtifactDigest.label", "Model Artifact Digest")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelArtifactDigest.label", "Model Artifact Digest"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelArtifactDigest",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelArtifactDigest",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelSignatureUri", {
        id: "modelSignatureUri",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelSignatureUri.label", "Model Signature Uri")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelSignatureUri.label", "Model Signature Uri"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelSignatureUri",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelSignatureUri",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelSizeBytes", {
        id: "modelSizeBytes",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelSizeBytes.label", "Model Size Bytes")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelSizeBytes.label", "Model Size Bytes"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelSizeBytes",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelSizeBytes",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("personalizedModelStorageLocation", {
        id: "personalizedModelStorageLocation",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.personalizedModelStorageLocation.label", "Personalized Model Storage Location")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.personalizedModelStorageLocation.label", "Personalized Model Storage Location"),
          dictionaryCode: "PERSONALIZED_MODEL_STORAGE_LOCATION",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:personalizedModelStorageLocation",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "personalizedModelStorageLocation",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZED_MODEL_STORAGE_LOCATION"),
      }),
      columnHelper.accessor("platformManagedArtifactRef", {
        id: "platformManagedArtifactRef",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.platformManagedArtifactRef.label", "Platform Managed Artifact Ref")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.platformManagedArtifactRef.label", "Platform Managed Artifact Ref"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:platformManagedArtifactRef",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "platformManagedArtifactRef",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingJobId", {
        id: "trainingJobId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.trainingJobId.label", "Training Job Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.trainingJobId.label", "Training Job Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:trainingJobId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "trainingJobId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundId", {
        id: "roundId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.roundId.label", "Round Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.roundId.label", "Round Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:roundId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "roundId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingJobObjective", {
        id: "trainingJobObjective",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.trainingJobObjective.label", "Training Job Objective")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.trainingJobObjective.label", "Training Job Objective"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:trainingJobObjective",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "trainingJobObjective",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("personalizationMode", {
        id: "personalizationMode",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.personalizationMode.label", "Personalization Mode")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.personalizationMode.label", "Personalization Mode"),
          dictionaryCode: "PERSONALIZATION_MODE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:personalizationMode",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "personalizationMode",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZATION_MODE"),
      }),
      columnHelper.accessor("personalizationTargetType", {
        id: "personalizationTargetType",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.personalizationTargetType.label", "Personalization Target Type")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.personalizationTargetType.label", "Personalization Target Type"),
          dictionaryCode: "PERSONALIZATION_TARGET_TYPE",
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:personalizationTargetType",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "personalizationTargetType",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, undefined, "PERSONALIZATION_TARGET_TYPE"),
      }),
      columnHelper.accessor("personalizationTargetId", {
        id: "personalizationTargetId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.personalizationTargetId.label", "Personalization Target Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.personalizationTargetId.label", "Personalization Target Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:personalizationTargetId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "personalizationTargetId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("personalizationCohortId", {
        id: "personalizationCohortId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.personalizationCohortId.label", "Personalization Cohort Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.personalizationCohortId.label", "Personalization Cohort Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:personalizationCohortId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "personalizationCohortId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("baseGlobalModelId", {
        id: "baseGlobalModelId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.baseGlobalModelId.label", "Base Global Model Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.baseGlobalModelId.label", "Base Global Model Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:baseGlobalModelId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "baseGlobalModelId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("trainingRunConfigurationId", {
        id: "trainingRunConfigurationId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.trainingRunConfigurationId.label", "Training Run Configuration Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:trainingRunConfigurationId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "trainingRunConfigurationId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaId", {
        id: "featureSchemaId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.featureSchemaId.label", "Feature Schema Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.featureSchemaId.label", "Feature Schema Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:featureSchemaId",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "featureSchemaId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("featureSchemaVersion", {
        id: "featureSchemaVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.featureSchemaVersion.label", "Feature Schema Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.featureSchemaVersion.label", "Feature Schema Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:featureSchemaVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "featureSchemaVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("roundNumber", {
        id: "roundNumber",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.roundNumber.label", "Round Number")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.roundNumber.label", "Round Number"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:roundNumber",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "roundNumber",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("modelInputConfig", {
        id: "modelInputConfig",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.modelInputConfig.label", "Model Input Config")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.modelInputConfig.label", "Model Input Config"),
          variant: "text",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:modelInputConfig",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "modelInputConfig",
              view: "display",
              compact: true,
            },
          ) ?? <CopyableText value={getValue()} compact />,
      }),
      columnHelper.accessor("trainingSnapshot", {
        id: "trainingSnapshot",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.trainingSnapshot.label", "Training Snapshot")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.trainingSnapshot.label", "Training Snapshot"),
          variant: "text",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:trainingSnapshot",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "trainingSnapshot",
              view: "display",
              compact: true,
            },
          ) ?? <CopyableText value={getValue()} compact />,
      }),
      columnHelper.accessor("evaluationTaskType", {
        id: "evaluationTaskType",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.evaluationTaskType.label", "Evaluation Task Type")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.evaluationTaskType.label", "Evaluation Task Type"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:evaluationTaskType",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "evaluationTaskType",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("evaluationSummary", {
        id: "evaluationSummary",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.evaluationSummary.label", "Evaluation Summary")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.evaluationSummary.label", "Evaluation Summary"),
          variant: "text",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:evaluationSummary",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "evaluationSummary",
              view: "display",
              compact: true,
            },
          ) ?? <CopyableText value={getValue()} compact />,
      }),
      columnHelper.accessor("validationDatasetVersion", {
        id: "validationDatasetVersion",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.validationDatasetVersion.label", "Validation Dataset Version")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.validationDatasetVersion.label", "Validation Dataset Version"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:validationDatasetVersion",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "validationDatasetVersion",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("validationDatasetDigest", {
        id: "validationDatasetDigest",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.validationDatasetDigest.label", "Validation Dataset Digest")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.validationDatasetDigest.label", "Validation Dataset Digest"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:validationDatasetDigest",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "validationDatasetDigest",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("evaluatedSampleCount", {
        id: "evaluatedSampleCount",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.evaluatedSampleCount.label", "Evaluated Sample Count")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.evaluatedSampleCount.label", "Evaluated Sample Count"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:evaluatedSampleCount",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "evaluatedSampleCount",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("globalAccuracy", {
        id: "globalAccuracy",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.globalAccuracy.label", "Global Accuracy")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.globalAccuracy.label", "Global Accuracy"),
          variant: "number",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:globalAccuracy",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "globalAccuracy",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("selectedForJob", {
        id: "selectedForJob",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.selectedForJob.label", "Selected For Job")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.selectedForJob.label", "Selected For Job"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:selectedForJob",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "selectedForJob",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("state", {
        id: "state",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.state.label", "State")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.state.label", "State"),
          variant: "multiSelect",
          filterOperator: "inArray",
          options: [
            { label: t("resources.model_artifact_catalog.fields.state.options.Registered", "Registered"), value: "Registered" },
          ],
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:state",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "state",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, [
            { label: t("resources.model_artifact_catalog.fields.state.options.Registered", "Registered"), value: "Registered" },
          ]),
      }),
      columnHelper.accessor("registeredAt", {
        id: "registeredAt",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.model_artifact_catalog.fields.registeredAt.label", "Registered At")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.model_artifact_catalog.fields.registeredAt.label", "Registered At"),
          variant: "date",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<ModelArtifactCatalogRecord>(
            frontendComposition,
            "field:model-artifact-catalog:display:registeredAt",
            {
              value: getValue(),
              record: row.original,
              resource: "model-artifact-catalog",
              field: "registeredAt",
              view: "display",
              compact: true,
            },
          ) ?? getValue() ? new Date(String(getValue())).toLocaleString() : "-",
      }),
      columnHelper.display({
        id: "actions",
        header: t("table.actions", "Actions"),
        cell: ({ row }) => (
          <div className="flex gap-2">
            <RowActionMenu>
              {renderSlotExtensions<ModelArtifactCatalogRecord>(
                frontendComposition,
                "row-actions:model-artifact-catalog:list",
                "rowActions.before",
                { resource: "model-artifact-catalog", record: row.original },
              )}
                {isCommandVisible(row.original, "", "state", ["Registered"]) && (
                  <CommandButton
                    variant="ghost"
                    command="downloadModelArtifact"
                    recordItemId={row.original.modelId}
                    size="sm"
                    query={{
                      modelName: row.original.modelName,
                      modelVersion: row.original.modelVersion,
                      modelId: row.original.modelId,
                      modelArtifactUri: row.original.modelArtifactUri,
                      modelFormat: row.original.modelFormat,
                      modelSignatureUri: row.original.modelSignatureUri,
                      personalizedModelStorageLocation: row.original.personalizedModelStorageLocation,
                      trainingJobId: row.original.trainingJobId,
                      roundId: row.original.roundId,
                      personalizationTargetId: row.original.personalizationTargetId,
                      personalizationCohortId: row.original.personalizationCohortId,
                      baseGlobalModelId: row.original.baseGlobalModelId,
                      trainingRunConfigurationId: row.original.trainingRunConfigurationId,
                      featureSchemaId: row.original.featureSchemaId,
                      featureSchemaVersion: row.original.featureSchemaVersion,
                      validationDatasetVersion: row.original.validationDatasetVersion,
                    }}
                  />
                )}
              <ShowButton variant="ghost" recordItemId={row.original.modelId} size="sm" />
              {renderSlotExtensions<ModelArtifactCatalogRecord>(
                frontendComposition,
                "row-actions:model-artifact-catalog:list",
                "rowActions.after",
                { resource: "model-artifact-catalog", record: row.original },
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
    getRowId: (row) => String(row.modelId),
    refineCoreProps: {
      dataProviderName: "federation-learning-platform",
      syncWithLocation: false,
      meta: {
        tableName: "model_artifact_catalog_read_model_entity",
        idField: "modelId",
        idFields: ["modelId"],
        queryFields: ["modelId","modelName","modelPlugin","modelVersion","modelDescription","sourceType","modelScope","modelArtifactUri","modelRegistryRef","modelFormat","modelArtifactDigest","modelSignatureUri","modelSizeBytes","personalizedModelStorageLocation","platformManagedArtifactRef","trainingJobId","roundId","trainingJobObjective","personalizationMode","personalizationTargetType","personalizationTargetId","personalizationCohortId","baseGlobalModelId","trainingRunConfigurationId","featureSchemaId","featureSchemaVersion","roundNumber","modelInputConfig","trainingSnapshot","evaluationTaskType","evaluationSummary","validationDatasetVersion","validationDatasetDigest","evaluatedSampleCount","globalAccuracy","selectedForJob","state","registeredAt"],
        label: t("resources.model_artifact_catalog.label", "Model Artifact Catalog"),
        aggregateRoute: "modelartifact",
        queryRoute: "modelartifactcatalog",
        dataProviderName: "federation-learning-platform",
      },
    },
  });


  return (
    <ListView>
      <ListViewHeader canCreate={false}>
        {renderSlotExtensions(frontendComposition, "toolbar:model-artifact-catalog:list", "toolbar.before", { resource: "model-artifact-catalog", table })}
        <CommandButton variant="default" command="registerModelArtifact" />
        {renderSlotExtensions(frontendComposition, "toolbar:model-artifact-catalog:list", "toolbar.actions", { resource: "model-artifact-catalog", table })}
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
        {renderSlotExtensions(frontendComposition, "toolbar:model-artifact-catalog:list", "toolbar.after", { resource: "model-artifact-catalog", table })}
      </RefineDataTable>
    </ListView>
  );
};
