// Generated from config.json by the refine generator.
import { useShow, useTranslate } from "@refinedev/core";

import { frontendComposition } from "@/app/composition/composition.resolved";
import { ShowView, ShowViewHeader } from "@/components/refine-ui/views/show-view";
import { CopyableText } from "@/components/refine-ui/fields/copyable-text";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { useDictionaryTranslation } from "@/lib/dictionary-i18n";
import { Separator } from "@/components/ui/separator";
import { renderFieldOverride } from "@/platform/composition";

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

export const ModelArtifactCatalogShow = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const { result: record } = useShow({
    dataProviderName: "federation-learning-platform",
    meta: {
      tableName: "model_artifact_catalog_read_model_entity",
      idField: "modelId",
      label: t("resources.model_artifact_catalog.label", "Model Artifact Catalog"),
      aggregateRoute: "modelartifact",
      queryRoute: "modelartifactcatalog",
      dataProviderName: "federation-learning-platform",
    },
  });

  return (
    <ShowView>
      <ShowViewHeader />
      <div className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle>{record?.modelId ?? t("resources.model_artifact_catalog.label", "Model Artifact Catalog")}</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelId.label", "Model Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelId", { value: record?.modelId, record, resource: "model-artifact-catalog", field: "modelId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelName.label", "Model Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelName", { value: record?.modelName, record, resource: "model-artifact-catalog", field: "modelName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelPlugin.label", "Model Plugin")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelPlugin", { value: record?.modelPlugin, record, resource: "model-artifact-catalog", field: "modelPlugin", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelPlugin, t, dictionaryLabel, undefined, "MODEL_PLUGIN")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelVersion.label", "Model Version")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelVersion", { value: record?.modelVersion, record, resource: "model-artifact-catalog", field: "modelVersion", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelVersion, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelDescription.label", "Model Description")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelDescription", { value: record?.modelDescription, record, resource: "model-artifact-catalog", field: "modelDescription", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelDescription, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.sourceType.label", "Source Type")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:sourceType", { value: record?.sourceType, record, resource: "model-artifact-catalog", field: "sourceType", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.sourceType, t, dictionaryLabel, undefined, "MODEL_ARTIFACT_SOURCE_TYPE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelScope.label", "Model Scope")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelScope", { value: record?.modelScope, record, resource: "model-artifact-catalog", field: "modelScope", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelScope, t, dictionaryLabel, undefined, "MODEL_SCOPE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelArtifactUri.label", "Model Artifact Uri")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelArtifactUri", { value: record?.modelArtifactUri, record, resource: "model-artifact-catalog", field: "modelArtifactUri", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelArtifactUri, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelRegistryRef.label", "Model Registry Ref")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelRegistryRef", { value: record?.modelRegistryRef, record, resource: "model-artifact-catalog", field: "modelRegistryRef", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelRegistryRef, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelFormat.label", "Model Format")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelFormat", { value: record?.modelFormat, record, resource: "model-artifact-catalog", field: "modelFormat", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelFormat, t, dictionaryLabel, undefined, "MODEL_FORMAT")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelArtifactDigest.label", "Model Artifact Digest")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelArtifactDigest", { value: record?.modelArtifactDigest, record, resource: "model-artifact-catalog", field: "modelArtifactDigest", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelArtifactDigest, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelSignatureUri.label", "Model Signature Uri")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelSignatureUri", { value: record?.modelSignatureUri, record, resource: "model-artifact-catalog", field: "modelSignatureUri", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelSignatureUri, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelSizeBytes.label", "Model Size Bytes")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelSizeBytes", { value: record?.modelSizeBytes, record, resource: "model-artifact-catalog", field: "modelSizeBytes", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.modelSizeBytes, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.personalizedModelStorageLocation.label", "Personalized Model Storage Location")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:personalizedModelStorageLocation", { value: record?.personalizedModelStorageLocation, record, resource: "model-artifact-catalog", field: "personalizedModelStorageLocation", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizedModelStorageLocation, t, dictionaryLabel, undefined, "PERSONALIZED_MODEL_STORAGE_LOCATION")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.platformManagedArtifactRef.label", "Platform Managed Artifact Ref")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:platformManagedArtifactRef", { value: record?.platformManagedArtifactRef, record, resource: "model-artifact-catalog", field: "platformManagedArtifactRef", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.platformManagedArtifactRef, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.trainingJobId.label", "Training Job Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:trainingJobId", { value: record?.trainingJobId, record, resource: "model-artifact-catalog", field: "trainingJobId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.trainingJobId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.roundId.label", "Round Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:roundId", { value: record?.roundId, record, resource: "model-artifact-catalog", field: "roundId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.roundId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.trainingJobObjective.label", "Training Job Objective")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:trainingJobObjective", { value: record?.trainingJobObjective, record, resource: "model-artifact-catalog", field: "trainingJobObjective", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.trainingJobObjective, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.personalizationMode.label", "Personalization Mode")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:personalizationMode", { value: record?.personalizationMode, record, resource: "model-artifact-catalog", field: "personalizationMode", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationMode, t, dictionaryLabel, undefined, "PERSONALIZATION_MODE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.personalizationTargetType.label", "Personalization Target Type")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:personalizationTargetType", { value: record?.personalizationTargetType, record, resource: "model-artifact-catalog", field: "personalizationTargetType", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationTargetType, t, dictionaryLabel, undefined, "PERSONALIZATION_TARGET_TYPE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.personalizationTargetId.label", "Personalization Target Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:personalizationTargetId", { value: record?.personalizationTargetId, record, resource: "model-artifact-catalog", field: "personalizationTargetId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationTargetId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.personalizationCohortId.label", "Personalization Cohort Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:personalizationCohortId", { value: record?.personalizationCohortId, record, resource: "model-artifact-catalog", field: "personalizationCohortId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationCohortId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.baseGlobalModelId.label", "Base Global Model Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:baseGlobalModelId", { value: record?.baseGlobalModelId, record, resource: "model-artifact-catalog", field: "baseGlobalModelId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.baseGlobalModelId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.state.label", "State")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:state", { value: record?.state, record, resource: "model-artifact-catalog", field: "state", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.state, t, dictionaryLabel, [
                { label: t("resources.model_artifact_catalog.fields.state.options.Registered", "Registered"), value: "Registered" },
              ])}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:trainingRunConfigurationId", { value: record?.trainingRunConfigurationId, record, resource: "model-artifact-catalog", field: "trainingRunConfigurationId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.trainingRunConfigurationId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.featureSchemaId.label", "Feature Schema Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:featureSchemaId", { value: record?.featureSchemaId, record, resource: "model-artifact-catalog", field: "featureSchemaId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.featureSchemaId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.featureSchemaVersion.label", "Feature Schema Version")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:featureSchemaVersion", { value: record?.featureSchemaVersion, record, resource: "model-artifact-catalog", field: "featureSchemaVersion", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.featureSchemaVersion, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.roundNumber.label", "Round Number")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:roundNumber", { value: record?.roundNumber, record, resource: "model-artifact-catalog", field: "roundNumber", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.roundNumber, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.modelInputConfig.label", "Model Input Config")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:modelInputConfig", { value: record?.modelInputConfig, record, resource: "model-artifact-catalog", field: "modelInputConfig", view: "display" }) ?? <CopyableText value={record?.modelInputConfig} />}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.trainingSnapshot.label", "Training Snapshot")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:trainingSnapshot", { value: record?.trainingSnapshot, record, resource: "model-artifact-catalog", field: "trainingSnapshot", view: "display" }) ?? <CopyableText value={record?.trainingSnapshot} />}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.evaluationTaskType.label", "Evaluation Task Type")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:evaluationTaskType", { value: record?.evaluationTaskType, record, resource: "model-artifact-catalog", field: "evaluationTaskType", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.evaluationTaskType, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.evaluationSummary.label", "Evaluation Summary")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:evaluationSummary", { value: record?.evaluationSummary, record, resource: "model-artifact-catalog", field: "evaluationSummary", view: "display" }) ?? <CopyableText value={record?.evaluationSummary} />}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.validationDatasetVersion.label", "Validation Dataset Version")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:validationDatasetVersion", { value: record?.validationDatasetVersion, record, resource: "model-artifact-catalog", field: "validationDatasetVersion", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.validationDatasetVersion, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.validationDatasetDigest.label", "Validation Dataset Digest")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:validationDatasetDigest", { value: record?.validationDatasetDigest, record, resource: "model-artifact-catalog", field: "validationDatasetDigest", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.validationDatasetDigest, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.evaluatedSampleCount.label", "Evaluated Sample Count")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:evaluatedSampleCount", { value: record?.evaluatedSampleCount, record, resource: "model-artifact-catalog", field: "evaluatedSampleCount", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.evaluatedSampleCount, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.globalAccuracy.label", "Global Accuracy")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:globalAccuracy", { value: record?.globalAccuracy, record, resource: "model-artifact-catalog", field: "globalAccuracy", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.globalAccuracy, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.selectedForJob.label", "Selected For Job")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:selectedForJob", { value: record?.selectedForJob, record, resource: "model-artifact-catalog", field: "selectedForJob", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.selectedForJob, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.model_artifact_catalog.fields.registeredAt.label", "Registered At")}</h4>
              {renderFieldOverride(frontendComposition, "field:model-artifact-catalog:display:registeredAt", { value: record?.registeredAt, record, resource: "model-artifact-catalog", field: "registeredAt", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.registeredAt, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
          </CardContent>
        </Card>
      </div>
    </ShowView>
  );
};
