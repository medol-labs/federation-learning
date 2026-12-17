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

export const TrainingRunConfigurationCatalogShow = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const { result: record } = useShow({
    dataProviderName: "federation-learning-platform",
    meta: {
      tableName: "training_run_configuration_catalog_read_model_entity",
      idField: "trainingRunConfigurationId",
      label: t("resources.training_run_configuration_catalog.label", "Training Run Configuration Catalog"),
      aggregateRoute: "trainingrunconfiguration",
      queryRoute: "trainingrunconfigurationcatalog",
      dataProviderName: "federation-learning-platform",
    },
  });

  return (
    <ShowView>
      <ShowViewHeader />
      <div className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle>{record?.trainingRunConfigurationId ?? t("resources.training_run_configuration_catalog.label", "Training Run Configuration Catalog")}</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:trainingRunConfigurationId", { value: record?.trainingRunConfigurationId, record, resource: "training-run-configuration-catalog", field: "trainingRunConfigurationId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.trainingRunConfigurationId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.configurationName.label", "Configuration Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:configurationName", { value: record?.configurationName, record, resource: "training-run-configuration-catalog", field: "configurationName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.configurationName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.federationId.label", "Federation Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:federationId", { value: record?.federationId, record, resource: "training-run-configuration-catalog", field: "federationId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.federationId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.featureSchemaId.label", "Feature Schema Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:featureSchemaId", { value: record?.featureSchemaId, record, resource: "training-run-configuration-catalog", field: "featureSchemaId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.featureSchemaId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelId.label", "Initial Model Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelId", { value: record?.initialModelId, record, resource: "training-run-configuration-catalog", field: "initialModelId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelName.label", "Initial Model Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelName", { value: record?.initialModelName, record, resource: "training-run-configuration-catalog", field: "initialModelName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelPlugin.label", "Initial Model Plugin")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelPlugin", { value: record?.initialModelPlugin, record, resource: "training-run-configuration-catalog", field: "initialModelPlugin", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelPlugin, t, dictionaryLabel, undefined, "MODEL_PLUGIN")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelVersion.label", "Initial Model Version")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelVersion", { value: record?.initialModelVersion, record, resource: "training-run-configuration-catalog", field: "initialModelVersion", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelVersion, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.federationName.label", "Federation Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:federationName", { value: record?.federationName, record, resource: "training-run-configuration-catalog", field: "federationName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.federationName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.featureDomain.label", "Feature Domain")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:featureDomain", { value: record?.featureDomain, record, resource: "training-run-configuration-catalog", field: "featureDomain", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.featureDomain, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.featureSchemaVersion.label", "Feature Schema Version")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:featureSchemaVersion", { value: record?.featureSchemaVersion, record, resource: "training-run-configuration-catalog", field: "featureSchemaVersion", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.featureSchemaVersion, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelArtifactUri.label", "Initial Model Artifact Uri")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelArtifactUri", { value: record?.initialModelArtifactUri, record, resource: "training-run-configuration-catalog", field: "initialModelArtifactUri", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelArtifactUri, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelRegistryRef.label", "Initial Model Registry Ref")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelRegistryRef", { value: record?.initialModelRegistryRef, record, resource: "training-run-configuration-catalog", field: "initialModelRegistryRef", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelRegistryRef, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelFormat.label", "Initial Model Format")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelFormat", { value: record?.initialModelFormat, record, resource: "training-run-configuration-catalog", field: "initialModelFormat", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelFormat, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelArtifactDigest.label", "Initial Model Artifact Digest")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelArtifactDigest", { value: record?.initialModelArtifactDigest, record, resource: "training-run-configuration-catalog", field: "initialModelArtifactDigest", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelArtifactDigest, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.initialModelSignatureUri.label", "Initial Model Signature Uri")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:initialModelSignatureUri", { value: record?.initialModelSignatureUri, record, resource: "training-run-configuration-catalog", field: "initialModelSignatureUri", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.initialModelSignatureUri, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.runtimeEngineProfileId.label", "Runtime Engine Profile Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:runtimeEngineProfileId", { value: record?.runtimeEngineProfileId, record, resource: "training-run-configuration-catalog", field: "runtimeEngineProfileId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.runtimeEngineProfileId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.runtimeEngineProfileName.label", "Runtime Engine Profile Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:runtimeEngineProfileName", { value: record?.runtimeEngineProfileName, record, resource: "training-run-configuration-catalog", field: "runtimeEngineProfileName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.runtimeEngineProfileName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.runtimeEnginePluginProfile.label", "Runtime Engine Plugin Profile")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:runtimeEnginePluginProfile", { value: record?.runtimeEnginePluginProfile, record, resource: "training-run-configuration-catalog", field: "runtimeEnginePluginProfile", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.runtimeEnginePluginProfile, t, dictionaryLabel, undefined, "RUNTIME_ENGINE_PLUGIN_PROFILE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.runtimeEngineImage.label", "Runtime Engine Image")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:runtimeEngineImage", { value: record?.runtimeEngineImage, record, resource: "training-run-configuration-catalog", field: "runtimeEngineImage", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.runtimeEngineImage, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.runtimeEngineImageDigest.label", "Runtime Engine Image Digest")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:runtimeEngineImageDigest", { value: record?.runtimeEngineImageDigest, record, resource: "training-run-configuration-catalog", field: "runtimeEngineImageDigest", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.runtimeEngineImageDigest, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.strategyName.label", "Strategy Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:strategyName", { value: record?.strategyName, record, resource: "training-run-configuration-catalog", field: "strategyName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.strategyName, t, dictionaryLabel, undefined, "TRAINING_STRATEGY")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.aggregationAlgorithm.label", "Aggregation Algorithm")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:aggregationAlgorithm", { value: record?.aggregationAlgorithm, record, resource: "training-run-configuration-catalog", field: "aggregationAlgorithm", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.aggregationAlgorithm, t, dictionaryLabel, undefined, "AGGREGATION_ALGORITHM")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.personalizationMode.label", "Personalization Mode")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:personalizationMode", { value: record?.personalizationMode, record, resource: "training-run-configuration-catalog", field: "personalizationMode", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationMode, t, dictionaryLabel, undefined, "PERSONALIZATION_MODE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.personalizationScope.label", "Personalization Scope")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:personalizationScope", { value: record?.personalizationScope, record, resource: "training-run-configuration-catalog", field: "personalizationScope", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationScope, t, dictionaryLabel, undefined, "PERSONALIZATION_SCOPE")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.personalizedArtifactPolicy.label", "Personalized Artifact Policy")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:personalizedArtifactPolicy", { value: record?.personalizedArtifactPolicy, record, resource: "training-run-configuration-catalog", field: "personalizedArtifactPolicy", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizedArtifactPolicy, t, dictionaryLabel, undefined, "PERSONALIZED_ARTIFACT_POLICY")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.personalizationMetric.label", "Personalization Metric")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:personalizationMetric", { value: record?.personalizationMetric, record, resource: "training-run-configuration-catalog", field: "personalizationMetric", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.personalizationMetric, t, dictionaryLabel, undefined, "MODEL_EVALUATION_METRIC")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.minimumPersonalizationLift.label", "Minimum Personalization Lift")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:minimumPersonalizationLift", { value: record?.minimumPersonalizationLift, record, resource: "training-run-configuration-catalog", field: "minimumPersonalizationLift", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.minimumPersonalizationLift, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.maxRounds.label", "Max Rounds")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:maxRounds", { value: record?.maxRounds, record, resource: "training-run-configuration-catalog", field: "maxRounds", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.maxRounds, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:minimumNodesPerRound", { value: record?.minimumNodesPerRound, record, resource: "training-run-configuration-catalog", field: "minimumNodesPerRound", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.minimumNodesPerRound, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.roundTimeoutSeconds.label", "Round Timeout Seconds")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:roundTimeoutSeconds", { value: record?.roundTimeoutSeconds, record, resource: "training-run-configuration-catalog", field: "roundTimeoutSeconds", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.roundTimeoutSeconds, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.nodeResponseTimeoutSeconds.label", "Node Response Timeout Seconds")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:nodeResponseTimeoutSeconds", { value: record?.nodeResponseTimeoutSeconds, record, resource: "training-run-configuration-catalog", field: "nodeResponseTimeoutSeconds", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.nodeResponseTimeoutSeconds, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.localEpochs.label", "Local Epochs")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:localEpochs", { value: record?.localEpochs, record, resource: "training-run-configuration-catalog", field: "localEpochs", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.localEpochs, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.batchSize.label", "Batch Size")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:batchSize", { value: record?.batchSize, record, resource: "training-run-configuration-catalog", field: "batchSize", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.batchSize, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.learningRate.label", "Learning Rate")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:learningRate", { value: record?.learningRate, record, resource: "training-run-configuration-catalog", field: "learningRate", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.learningRate, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.optimizer.label", "Optimizer")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:optimizer", { value: record?.optimizer, record, resource: "training-run-configuration-catalog", field: "optimizer", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.optimizer, t, dictionaryLabel, undefined, "TRAINING_OPTIMIZER")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.lossFunction.label", "Loss Function")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:lossFunction", { value: record?.lossFunction, record, resource: "training-run-configuration-catalog", field: "lossFunction", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.lossFunction, t, dictionaryLabel, undefined, "TRAINING_LOSS_FUNCTION")}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.modelInputConfig.label", "Model Input Config")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:modelInputConfig", { value: record?.modelInputConfig, record, resource: "training-run-configuration-catalog", field: "modelInputConfig", view: "display" }) ?? <CopyableText value={record?.modelInputConfig} />}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.gradientClippingNorm.label", "Gradient Clipping Norm")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:gradientClippingNorm", { value: record?.gradientClippingNorm, record, resource: "training-run-configuration-catalog", field: "gradientClippingNorm", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.gradientClippingNorm, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.secureAggregationRequired.label", "Secure Aggregation Required")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:secureAggregationRequired", { value: record?.secureAggregationRequired, record, resource: "training-run-configuration-catalog", field: "secureAggregationRequired", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.secureAggregationRequired, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.evaluationConfig.label", "Evaluation Config")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:evaluationConfig", { value: record?.evaluationConfig, record, resource: "training-run-configuration-catalog", field: "evaluationConfig", view: "display" }) ?? <CopyableText value={record?.evaluationConfig} />}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.selectionMetric.label", "Selection Metric")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:selectionMetric", { value: record?.selectionMetric, record, resource: "training-run-configuration-catalog", field: "selectionMetric", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.selectionMetric, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.targetScore.label", "Target Score")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:targetScore", { value: record?.targetScore, record, resource: "training-run-configuration-catalog", field: "targetScore", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.targetScore, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.patienceRounds.label", "Patience Rounds")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:patienceRounds", { value: record?.patienceRounds, record, resource: "training-run-configuration-catalog", field: "patienceRounds", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.patienceRounds, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.minimumAccuracy.label", "Minimum Accuracy")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:minimumAccuracy", { value: record?.minimumAccuracy, record, resource: "training-run-configuration-catalog", field: "minimumAccuracy", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.minimumAccuracy, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.minimumFairnessScore.label", "Minimum Fairness Score")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:minimumFairnessScore", { value: record?.minimumFairnessScore, record, resource: "training-run-configuration-catalog", field: "minimumFairnessScore", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.minimumFairnessScore, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.updateReason.label", "Update Reason")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:updateReason", { value: record?.updateReason, record, resource: "training-run-configuration-catalog", field: "updateReason", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.updateReason, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.lockedByTrainingJobId.label", "Locked By Training Job Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:lockedByTrainingJobId", { value: record?.lockedByTrainingJobId, record, resource: "training-run-configuration-catalog", field: "lockedByTrainingJobId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.lockedByTrainingJobId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.training_run_configuration_catalog.fields.state.label", "State")}</h4>
              {renderFieldOverride(frontendComposition, "field:training-run-configuration-catalog:display:state", { value: record?.state, record, resource: "training-run-configuration-catalog", field: "state", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.state, t, dictionaryLabel, [
                { label: t("resources.training_run_configuration_catalog.fields.state.options.Draft", "Draft"), value: "Draft" },
                { label: t("resources.training_run_configuration_catalog.fields.state.options.Locked", "Locked"), value: "Locked" },
              ])}</p>}
            </div>
            <Separator />
          </CardContent>
        </Card>
      </div>
    </ShowView>
  );
};
