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
import { RecordRuntimeDatasetApprovalCommandSchema, type RecordRuntimeDatasetApprovalCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const OrganizationDirectoryRecordRuntimeDatasetApproval = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    organizationId: searchParams.get("organizationId") ?? undefined,
  } as unknown as Partial<RecordRuntimeDatasetApprovalCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<RecordRuntimeDatasetApprovalCommandInput, RecordRuntimeDatasetApprovalCommandInput>({
    resource: "organization_directory",
    command: "recordRuntimeDatasetApproval",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-platform",
    queryDataProviderName: "federation-learning-platform",
    meta: {
      tableName: "organization_directory_read_model_entity",
      idField: "organizationId",
      label: t("resources.organization_directory.label", "Organization Directory"),
      aggregateRoute: "runtimedatasetapprovalreport",
      queryRoute: "organizationdirectory",
      dataProviderName: "federation-learning-platform",
    },
    queryMeta: {
      tableName: "organization_directory_read_model_entity",
      idField: "organizationId",
      label: t("resources.organization_directory.label", "Organization Directory"),
      aggregateRoute: "organization",
      queryRoute: "organizationdirectory",
      dataProviderName: "federation-learning-platform",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(RecordRuntimeDatasetApprovalCommandSchema) as never,
    },
  });

  async function onSubmit(values: RecordRuntimeDatasetApprovalCommandInput) {
    const result = await runFormBehavior<RecordRuntimeDatasetApprovalCommandInput>(
      frontendComposition,
      "behavior:organization-directory:recordRuntimeDatasetApproval",
      {
      ...defaultValues,
      ...values,
      } as RecordRuntimeDatasetApprovalCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/organization-directory");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.organization_directory.commands.recordRuntimeDatasetApproval.label", "Record Runtime Dataset Approval")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("RecordRuntimeDatasetApproval validation failed", errors))} className="space-y-8">
          <FormField
            control={form.control}
            name="organizationId"
            rules={{ required: "Organization Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.organizationId.label", "Organization Id")}</FormLabel>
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
                  placeholder={t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.organizationId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "organizationId",
                    label: t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.organizationId.label", "Organization Directory"),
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
                <FormLabel required>{t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.sourceOccurredAt.label", "Source Occurred At")}</FormLabel>
                <FormControl>
                  <Input
                    type="datetime-local"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.sourceOccurredAt.placeholder", "")}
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
                <FormLabel required>{t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.sourceSequence.label", "Source Sequence")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.sourceSequence.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="datasetId"
            rules={{ required: "Dataset Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.datasetId.label", "Dataset Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.datasetId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="approvalStatus"
            rules={{ required: "Approval Status is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.approvalStatus.label", "Approval Status")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.organization_directory.commands.recordRuntimeDatasetApproval.fields.approvalStatus.placeholder", "")}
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
