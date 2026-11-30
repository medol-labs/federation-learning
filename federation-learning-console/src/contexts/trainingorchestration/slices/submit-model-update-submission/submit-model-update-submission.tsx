// Generated from config.json by the refine generator.
import { useParsed } from "@refinedev/core";
import { useTranslate } from "@refinedev/core";
import { useNavigate, useSearchParams } from "react-router";

import {
  CreateView,
  CreateViewHeader,
} from "@/components/refine-ui/views/create-view";
import { frontendComposition } from "@/app/composition/composition.resolved";
import { Button } from "@/components/ui/button";
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useCommandForm } from "@/hooks/command/useCommandForm";
import { runFormBehavior } from "@/platform/composition";
import { zodResolver } from "@hookform/resolvers/zod";
import { SubmitModelUpdateSubmissionCommandSchema, type SubmitModelUpdateSubmissionCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const TrainingRoundProgressSubmitModelUpdateSubmission = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    trainingJobId: searchParams.get("trainingJobId") ?? undefined,
    trainingRunConfigurationId: searchParams.get("trainingRunConfigurationId") ?? undefined,
    roundId: searchParams.get("roundId") ?? undefined,
    featureSchemaId: searchParams.get("featureSchemaId") ?? undefined,
    secureAggregationRequired: (() => { const value = searchParams.get("secureAggregationRequired"); return value === null ? undefined : value === "true"; })(),
  } as unknown as Partial<SubmitModelUpdateSubmissionCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<SubmitModelUpdateSubmissionCommandInput, SubmitModelUpdateSubmissionCommandInput>({
    resource: "training_round_progress",
    command: "submitModelUpdateSubmission",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-platform",
    queryDataProviderName: "federation-learning-platform",
    meta: {
      tableName: "training_round_progress_read_model_entity",
      idField: "trainingJobId",
      label: t("resources.training_round_progress.label", "Training Round Progress"),
      aggregateRoute: "traininground",
      queryRoute: "trainingroundprogress",
      dataProviderName: "federation-learning-platform",
    },
    queryMeta: {
      tableName: "training_round_progress_read_model_entity",
      idField: "trainingJobId",
      label: t("resources.training_round_progress.label", "Training Round Progress"),
      aggregateRoute: "traininground",
      queryRoute: "trainingroundprogress",
      dataProviderName: "federation-learning-platform",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(SubmitModelUpdateSubmissionCommandSchema) as never,
    },
  });

  async function onSubmit(values: SubmitModelUpdateSubmissionCommandInput) {
    const result = await runFormBehavior<SubmitModelUpdateSubmissionCommandInput>(
      frontendComposition,
      "behavior:training-round-progress:submitModelUpdateSubmission",
      {
      ...defaultValues,
      ...values,
      } as SubmitModelUpdateSubmissionCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/training-round-progress");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.training_round_progress.commands.submitModelUpdateSubmission.label", "Submit Model Update Submission")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("SubmitModelUpdateSubmission validation failed", errors))} className="space-y-8">
          <FormField
            control={form.control}
            name="executionSessionId"
            rules={{ required: "Execution Session Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.executionSessionId.label", "Execution Session Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.executionSessionId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="executionPlanId"
            rules={{ required: "Execution Plan Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.executionPlanId.label", "Execution Plan Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.executionPlanId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="trainingJobId"
            rules={{ required: "Training Job Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingJobId.label", "Training Job Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="training_job_dashboard"
                  dataProviderName="federation-learning-platform"
                  optionLabel="federationName"
                  optionValue="trainingJobId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingJobId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "trainingJobId",
                    label: t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingJobId.label", "Training Job Dashboard"),
                    aggregateRoute: "trainingjob",
                    queryRoute: "trainingjobdashboard",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="trainingRunConfigurationId"
            rules={{ required: "Training Run Configuration Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="training_run_configuration_catalog"
                  dataProviderName="federation-learning-platform"
                  optionLabel="configurationName"
                  optionValue="trainingRunConfigurationId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingRunConfigurationId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "trainingRunConfigurationId",
                    label: t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingRunConfigurationId.label", "Training Run Configuration Catalog"),
                    aggregateRoute: "trainingrunconfiguration",
                    queryRoute: "trainingrunconfigurationcatalog",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="roundId"
            rules={{ required: "Round Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.roundId.label", "Round Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.roundId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="roundExecutionId"
            rules={{ required: "Round Execution Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.roundExecutionId.label", "Round Execution Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.roundExecutionId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="runtimeId"
            rules={{ required: "Runtime Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.runtimeId.label", "Runtime Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="runtime_identity_catalog"
                  dataProviderName="federation-learning-platform"
                  optionLabel="runtimeName"
                  optionValue="runtimeId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.runtimeId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "runtimeId",
                    label: t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.runtimeId.label", "Runtime Identity Catalog"),
                    aggregateRoute: "runtimeidentity",
                    queryRoute: "runtimeidentitycatalog",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="featureSchemaId"
            rules={{ required: "Feature Schema Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.featureSchemaId.label", "Feature Schema Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="feature_schema_catalog"
                  dataProviderName="federation-learning-platform"
                  optionLabel="featureDomain"
                  optionValue="featureSchemaId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.featureSchemaId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "featureSchemaId",
                    label: t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.featureSchemaId.label", "Feature Schema Catalog"),
                    aggregateRoute: "featureschema",
                    queryRoute: "featureschemacatalog",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationMode"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationMode.label", "Personalization Mode")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationMode.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationScope"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationScope.label", "Personalization Scope")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationScope.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedArtifactPolicy"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedArtifactPolicy.label", "Personalized Artifact Policy")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedArtifactPolicy.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationMetric"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationMetric.label", "Personalization Metric")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationMetric.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="minimumPersonalizationLift"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.minimumPersonalizationLift.label", "Minimum Personalization Lift")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.minimumPersonalizationLift.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationTargetType"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationTargetType.label", "Personalization Target Type")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationTargetType.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationTargetId"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationTargetId.label", "Personalization Target Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationTargetId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationCohortId"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationCohortId.label", "Personalization Cohort Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationCohortId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationProfileId"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationProfileId.label", "Personalization Profile Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationProfileId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="secureAggregationRequired"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.secureAggregationRequired.label", "Secure Aggregation Required")}</FormLabel>
                <Select
                  value={field.value === undefined || field.value === null ? undefined : String(field.value)}
                  onValueChange={(value) => field.onChange(value === "true")}
                >
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.secureAggregationRequired.placeholder", t("form.placeholder.select", "Select"))} />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem value="true">{t("values.boolean.true", "True")}</SelectItem>
                    <SelectItem value="false">{t("values.boolean.false", "False")}</SelectItem>
                  </SelectContent>
                </Select>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="secureAggregationSessionId"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.secureAggregationSessionId.label", "Secure Aggregation Session Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="secure_aggregation_session_catalog"
                  dataProviderName="federation-learning-platform"
                  optionLabel="publicKeyVersion"
                  optionValue="secureAggregationSessionId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.secureAggregationSessionId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "secureAggregationSessionId",
                    label: t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.secureAggregationSessionId.label", "Secure Aggregation Session Catalog"),
                    aggregateRoute: "secureaggregationsession",
                    queryRoute: "secureaggregationsessioncatalog",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="encryptionScheme"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.encryptionScheme.label", "Encryption Scheme")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.encryptionScheme.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="publicKeyVersion"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.publicKeyVersion.label", "Public Key Version")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.publicKeyVersion.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="localModelId"
            rules={{ required: "Local Model Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.localModelId.label", "Local Model Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.localModelId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="updateArtifactId"
            rules={{ required: "Update Artifact Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.updateArtifactId.label", "Update Artifact Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.updateArtifactId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="artifactRef"
            rules={{ required: "Artifact Ref is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.artifactRef.label", "Artifact Ref")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.artifactRef.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="artifactDigest"
            rules={{ required: "Artifact Digest is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.artifactDigest.label", "Artifact Digest")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.artifactDigest.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="updateProtectionType"
            rules={{ required: "Update Protection Type is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.updateProtectionType.label", "Update Protection Type")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.updateProtectionType.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="trainingLoss"
            rules={{ required: "Training Loss is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingLoss.label", "Training Loss")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.trainingLoss.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedArtifactAvailable"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedArtifactAvailable.label", "Personalized Artifact Available")}</FormLabel>
                <Select
                  value={field.value === undefined || field.value === null ? undefined : String(field.value)}
                  onValueChange={(value) => field.onChange(value === "true")}
                >
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedArtifactAvailable.placeholder", t("form.placeholder.select", "Select"))} />
                    </SelectTrigger>
                  </FormControl>
                  <SelectContent>
                    <SelectItem value="true">{t("values.boolean.true", "True")}</SelectItem>
                    <SelectItem value="false">{t("values.boolean.false", "False")}</SelectItem>
                  </SelectContent>
                </Select>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedModelId"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelId.label", "Personalized Model Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="personalized_model_catalog"
                  dataProviderName="federation-learning-platform"
                  optionLabel="personalizationMode"
                  optionValue="personalizedModelId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"PersonalizedResultRecorded"}]}
                  meta={{
                    idField: "personalizedModelId",
                    label: t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelId.label", "Personalized Model Catalog"),
                    aggregateRoute: "personalizedmodelresult",
                    queryRoute: "personalizedmodelcatalog",
                    queryFields: ["state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedModelArtifactRef"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelArtifactRef.label", "Personalized Model Artifact Ref")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelArtifactRef.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedModelArtifactDigest"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelArtifactDigest.label", "Personalized Model Artifact Digest")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedModelArtifactDigest.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedMetricsArtifactRef"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedMetricsArtifactRef.label", "Personalized Metrics Artifact Ref")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedMetricsArtifactRef.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizedAccuracy"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedAccuracy.label", "Personalized Accuracy")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizedAccuracy.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="personalizationLift"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationLift.label", "Personalization Lift")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.submitModelUpdateSubmission.fields.personalizationLift.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <div className="flex gap-2">
            <Button
              type="submit"
              disabled={form.formState.isSubmitting}
            >
              {form.formState.isSubmitting ? t("buttons.submitting", "Submitting...") : t("buttons.submit", "Submit")}
            </Button>
            <Button
              type="button"
              variant="outline"
              onClick={() => navigate(-1)}
            >
              {t("buttons.cancel", "Cancel")}
            </Button>
          </div>
        </form>
      </Form>
    </CreateView>
  );
};
