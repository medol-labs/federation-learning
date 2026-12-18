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
import { FailTrainingRoundCommandSchema, type FailTrainingRoundCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const TrainingRoundProgressFailTrainingRound = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    trainingRunConfigurationId: searchParams.get("trainingRunConfigurationId") ?? undefined,
    featureSchemaId: searchParams.get("featureSchemaId") ?? undefined,
    roundId: searchParams.get("roundId") ?? undefined,
    selectedRuntimeCount: (() => { const value = searchParams.get("selectedRuntimeCount"); return value === null ? undefined : Number(value); })(),
    minimumNodesPerRound: (() => { const value = searchParams.get("minimumNodesPerRound"); return value === null ? undefined : Number(value); })(),
    failureReason: searchParams.get("failureReason") ?? undefined,
    trainingJobId: searchParams.get("trainingJobId") ?? undefined,
  } as unknown as Partial<FailTrainingRoundCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<FailTrainingRoundCommandInput, FailTrainingRoundCommandInput>({
    resource: "training_round_progress",
    command: "failTrainingRound",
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
      resolver: zodResolver(FailTrainingRoundCommandSchema) as never,
    },
  });

  async function onSubmit(values: FailTrainingRoundCommandInput) {
    const result = await runFormBehavior<FailTrainingRoundCommandInput>(
      frontendComposition,
      "behavior:training-round-progress:failTrainingRound",
      {
      ...defaultValues,
      ...values,
      } as FailTrainingRoundCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/training-round-progress");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.training_round_progress.commands.failTrainingRound.label", "Fail Training Round")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("FailTrainingRound validation failed", errors))} className="space-y-8">
          {defaultValues.trainingJobId !== undefined && defaultValues.trainingJobId !== null ? (
            <input type="hidden" {...form.register("trainingJobId" as never)} />
          ) : null}
          <FormField
            control={form.control}
            name="trainingRunConfigurationId"
            rules={{ required: "Training Run Configuration Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.failTrainingRound.fields.trainingRunConfigurationId.label", "Training Run Configuration Id")}</FormLabel>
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
                  placeholder={t("resources.training_round_progress.commands.failTrainingRound.fields.trainingRunConfigurationId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "trainingRunConfigurationId",
                    label: t("resources.training_round_progress.commands.failTrainingRound.fields.trainingRunConfigurationId.label", "Training Run Configuration Catalog"),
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
            name="featureSchemaId"
            rules={{ required: "Feature Schema Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.failTrainingRound.fields.featureSchemaId.label", "Feature Schema Id")}</FormLabel>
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
                  placeholder={t("resources.training_round_progress.commands.failTrainingRound.fields.featureSchemaId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "featureSchemaId",
                    label: t("resources.training_round_progress.commands.failTrainingRound.fields.featureSchemaId.label", "Feature Schema Catalog"),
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
            name="roundId"
            rules={{ required: "Round Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.failTrainingRound.fields.roundId.label", "Round Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.failTrainingRound.fields.roundId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="selectedRuntimeCount"
            rules={{ required: "Selected Runtime Count is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.failTrainingRound.fields.selectedRuntimeCount.label", "Selected Runtime Count")}</FormLabel>
                <FormControl>
                  <Input
                    type="number"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.failTrainingRound.fields.selectedRuntimeCount.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="minimumNodesPerRound"
            rules={{ required: "Minimum Nodes Per Round is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.failTrainingRound.fields.minimumNodesPerRound.label", "Minimum Nodes Per Round")}</FormLabel>
                <FormControl>
                  <Input
                    type="number"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.failTrainingRound.fields.minimumNodesPerRound.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="failureReason"
            rules={{ required: "Failure Reason is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.failTrainingRound.fields.failureReason.label", "Failure Reason")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.failTrainingRound.fields.failureReason.placeholder", "")}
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
