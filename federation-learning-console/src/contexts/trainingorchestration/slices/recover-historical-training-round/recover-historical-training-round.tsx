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
import { RecoverHistoricalTrainingRoundCommandSchema, type RecoverHistoricalTrainingRoundCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const TrainingRoundProgressRecoverHistoricalTrainingRound = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    trainingJobId: searchParams.get("trainingJobId") ?? undefined,
    roundId: searchParams.get("roundId") ?? undefined,
  } as unknown as Partial<RecoverHistoricalTrainingRoundCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<RecoverHistoricalTrainingRoundCommandInput, RecoverHistoricalTrainingRoundCommandInput>({
    resource: "training_round_progress",
    command: "recoverHistoricalTrainingRound",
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
      resolver: zodResolver(RecoverHistoricalTrainingRoundCommandSchema) as never,
    },
  });

  async function onSubmit(values: RecoverHistoricalTrainingRoundCommandInput) {
    const result = await runFormBehavior<RecoverHistoricalTrainingRoundCommandInput>(
      frontendComposition,
      "behavior:training-round-progress:recoverHistoricalTrainingRound",
      {
      ...defaultValues,
      ...values,
      } as RecoverHistoricalTrainingRoundCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/training-round-progress");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.training_round_progress.commands.recoverHistoricalTrainingRound.label", "Recover Historical Training Round")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("RecoverHistoricalTrainingRound validation failed", errors))} className="space-y-8">
          {defaultValues.roundId !== undefined && defaultValues.roundId !== null ? (
            <input type="hidden" {...form.register("roundId" as never)} />
          ) : null}
          <FormField
            control={form.control}
            name="trainingJobId"
            rules={{ required: "Training Job Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recoverHistoricalTrainingRound.fields.trainingJobId.label", "Training Job Id")}</FormLabel>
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
                  placeholder={t("resources.training_round_progress.commands.recoverHistoricalTrainingRound.fields.trainingJobId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "trainingJobId",
                    label: t("resources.training_round_progress.commands.recoverHistoricalTrainingRound.fields.trainingJobId.label", "Training Job Dashboard"),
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
            name="recoveryDigest"
            rules={{ required: "Recovery Digest is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recoverHistoricalTrainingRound.fields.recoveryDigest.label", "Recovery Digest")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recoverHistoricalTrainingRound.fields.recoveryDigest.placeholder", "")}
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
