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
import { RecordParticipantExecutionStatusCommandSchema, type RecordParticipantExecutionStatusCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const TrainingRoundProgressRecordParticipantExecutionStatus = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    trainingJobId: searchParams.get("trainingJobId") ?? undefined,
    roundId: searchParams.get("roundId") ?? undefined,
    roundNumber: (() => { const value = searchParams.get("roundNumber"); return value === null ? undefined : Number(value); })(),
    failureReason: searchParams.get("failureReason") ?? undefined,
  } as unknown as Partial<RecordParticipantExecutionStatusCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<RecordParticipantExecutionStatusCommandInput, RecordParticipantExecutionStatusCommandInput>({
    resource: "training_round_progress",
    command: "recordParticipantExecutionStatus",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-platform",
    queryDataProviderName: "federation-learning-platform",
    meta: {
      tableName: "training_round_progress_read_model_entity",
      idField: "trainingJobId",
      label: t("resources.training_round_progress.label", "Training Round Progress"),
      aggregateRoute: "participantexecutionstatusreport",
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
      resolver: zodResolver(RecordParticipantExecutionStatusCommandSchema) as never,
    },
  });

  async function onSubmit(values: RecordParticipantExecutionStatusCommandInput) {
    const result = await runFormBehavior<RecordParticipantExecutionStatusCommandInput>(
      frontendComposition,
      "behavior:training-round-progress:recordParticipantExecutionStatus",
      {
      ...defaultValues,
      ...values,
      } as RecordParticipantExecutionStatusCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/training-round-progress");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.label", "Record Participant Execution Status")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("RecordParticipantExecutionStatus validation failed", errors))} className="space-y-8">
          <FormField
            control={form.control}
            name="organizationId"
            rules={{ required: "Organization Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.organizationId.label", "Organization Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="organization_directory"
                  dataProviderName="federation-learning-platform"
                  optionLabel="organizationName"
                  optionValue="organizationId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.organizationId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "organizationId",
                    label: t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.organizationId.label", "Organization Directory"),
                    aggregateRoute: "organization",
                    queryRoute: "organizationdirectory",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="sourceOccurredAt"
            rules={{ required: "Source Occurred At is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.sourceOccurredAt.label", "Source Occurred At")}</FormLabel>
                <FormControl>
                  <Input
                    type="datetime-local"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.sourceOccurredAt.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="sourceSequence"
            rules={{ required: "Source Sequence is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.sourceSequence.label", "Source Sequence")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.sourceSequence.placeholder", "")}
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
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.trainingJobId.label", "Training Job Id")}</FormLabel>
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
                  placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.trainingJobId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "trainingJobId",
                    label: t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.trainingJobId.label", "Training Job Dashboard"),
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
            name="roundId"
            rules={{ required: "Round Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.roundId.label", "Round Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.roundId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="roundNumber"
            rules={{ required: "Round Number is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.roundNumber.label", "Round Number")}</FormLabel>
                <FormControl>
                  <Input
                    type="number"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.roundNumber.placeholder", "")}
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
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.runtimeId.label", "Runtime Id")}</FormLabel>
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
                  placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.runtimeId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "runtimeId",
                    label: t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.runtimeId.label", "Runtime Identity Catalog"),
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
            name="executionPlanId"
            rules={{ required: "Execution Plan Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.executionPlanId.label", "Execution Plan Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.executionPlanId.placeholder", "")}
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
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.roundExecutionId.label", "Round Execution Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.roundExecutionId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="runtimeEngineJobId"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.runtimeEngineJobId.label", "Runtime Engine Job Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.runtimeEngineJobId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="executionStatus"
            rules={{ required: "Execution Status is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.executionStatus.label", "Execution Status")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.executionStatus.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="failureReason"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.failureReason.label", "Failure Reason")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.training_round_progress.commands.recordParticipantExecutionStatus.fields.failureReason.placeholder", "")}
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
