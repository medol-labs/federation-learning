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
import { RevalidateAgentDatasetAccessCommandSchema, type RevalidateAgentDatasetAccessCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const AgentDatasetAccessValidationCatalogRevalidateAgentDatasetAccess = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    runtimeDatasetBindingId: searchParams.get("runtimeDatasetBindingId") ?? undefined,
    datasetAccessValidationId: searchParams.get("datasetAccessValidationId") ?? undefined,
  } as unknown as Partial<RevalidateAgentDatasetAccessCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<RevalidateAgentDatasetAccessCommandInput, RevalidateAgentDatasetAccessCommandInput>({
    resource: "agent_dataset_access_validation_catalog",
    command: "revalidateAgentDatasetAccess",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-runtime-agent",
    queryDataProviderName: "federation-learning-runtime-agent",
    meta: {
      tableName: "agent_dataset_access_validation_catalog_read_model_entity",
      idField: "datasetAccessValidationId",
      label: t("resources.agent_dataset_access_validation_catalog.label", "Agent Dataset Access Validation Catalog"),
      aggregateRoute: "revalidateagentdatasetaccess",
      queryRoute: "agentdatasetaccessvalidationcatalog",
      dataProviderName: "federation-learning-runtime-agent",
    },
    queryMeta: {
      tableName: "agent_dataset_access_validation_catalog_read_model_entity",
      idField: "datasetAccessValidationId",
      label: t("resources.agent_dataset_access_validation_catalog.label", "Agent Dataset Access Validation Catalog"),
      aggregateRoute: "agentdatasetaccessvalidation",
      queryRoute: "agentdatasetaccessvalidationcatalog",
      dataProviderName: "federation-learning-runtime-agent",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(RevalidateAgentDatasetAccessCommandSchema) as never,
    },
  });

  async function onSubmit(values: RevalidateAgentDatasetAccessCommandInput) {
    const result = await runFormBehavior<RevalidateAgentDatasetAccessCommandInput>(
      frontendComposition,
      "behavior:agent-dataset-access-validation-catalog:revalidateAgentDatasetAccess",
      {
      ...defaultValues,
      ...values,
      } as RevalidateAgentDatasetAccessCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/agent-dataset-access-validation-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.agent_dataset_access_validation_catalog.commands.revalidateAgentDatasetAccess.label", "Revalidate Agent Dataset Access")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("RevalidateAgentDatasetAccess validation failed", errors))} className="space-y-8">
          {defaultValues.datasetAccessValidationId !== undefined && defaultValues.datasetAccessValidationId !== null ? (
            <input type="hidden" {...form.register("datasetAccessValidationId" as never)} />
          ) : null}
          <FormField
            control={form.control}
            name="runtimeDatasetBindingId"
            rules={{ required: "Runtime Dataset Binding Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.agent_dataset_access_validation_catalog.commands.revalidateAgentDatasetAccess.fields.runtimeDatasetBindingId.label", "Runtime Dataset Binding Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="runtime_dataset_binding_catalog"
                  dataProviderName="federation-learning-runtime-agent"
                  optionLabel="datasetName"
                  optionValue="runtimeDatasetBindingId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.agent_dataset_access_validation_catalog.commands.revalidateAgentDatasetAccess.fields.runtimeDatasetBindingId.placeholder", t("form.placeholder.select", "Select"))}
                  meta={{
                    idField: "runtimeDatasetBindingId",
                    label: t("resources.agent_dataset_access_validation_catalog.commands.revalidateAgentDatasetAccess.fields.runtimeDatasetBindingId.label", "Runtime Dataset Binding Catalog"),
                    aggregateRoute: "runtimedatasetbinding",
                    queryRoute: "runtimedatasetbindingcatalog",
                  }}
                />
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
