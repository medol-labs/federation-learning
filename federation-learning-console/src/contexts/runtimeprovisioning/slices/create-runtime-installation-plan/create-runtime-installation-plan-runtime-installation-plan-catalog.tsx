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
import { CreateRuntimeInstallationPlanCommandSchema, type CreateRuntimeInstallationPlanCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const RuntimeInstallationPlanCatalogCreateRuntimeInstallationPlan = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    organizationId: searchParams.get("organizationId") ?? undefined,
    runtimeInfrastructurePackageId: searchParams.get("runtimeInfrastructurePackageId") ?? undefined,
    runtimeName: searchParams.get("runtimeName") ?? undefined,
    agentInstallMode: searchParams.get("agentInstallMode") ?? undefined,
    expectedNodeCount: (() => { const value = searchParams.get("expectedNodeCount"); return value === null ? undefined : Number(value); })(),
    organizationName: searchParams.get("organizationName") ?? undefined,
    runtimeInfrastructurePackageName: searchParams.get("runtimeInfrastructurePackageName") ?? undefined,
    runtimeInfrastructurePackageVersion: searchParams.get("runtimeInfrastructurePackageVersion") ?? undefined,
    runtimeEnvironmentType: searchParams.get("runtimeEnvironmentType") ?? undefined,
  } as unknown as Partial<CreateRuntimeInstallationPlanCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<CreateRuntimeInstallationPlanCommandInput, CreateRuntimeInstallationPlanCommandInput>({
    resource: "runtime_installation_plan_catalog",
    command: "createRuntimeInstallationPlan",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-platform",
    queryDataProviderName: "federation-learning-platform",
    meta: {
      tableName: "runtime_installation_plan_catalog_read_model_entity",
      idField: "runtimeInstallationPlanId",
      label: t("resources.runtime_installation_plan_catalog.label", "Runtime Installation Plan Catalog"),
      aggregateRoute: "runtimeinstallationplan",
      queryRoute: "runtimeinstallationplancatalog",
      dataProviderName: "federation-learning-platform",
    },
    queryMeta: {
      tableName: "runtime_installation_plan_catalog_read_model_entity",
      idField: "runtimeInstallationPlanId",
      label: t("resources.runtime_installation_plan_catalog.label", "Runtime Installation Plan Catalog"),
      aggregateRoute: "runtimeinstallationplan",
      queryRoute: "runtimeinstallationplancatalog",
      dataProviderName: "federation-learning-platform",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(CreateRuntimeInstallationPlanCommandSchema) as never,
    },
  });

  async function onSubmit(values: CreateRuntimeInstallationPlanCommandInput) {
    const result = await runFormBehavior<CreateRuntimeInstallationPlanCommandInput>(
      frontendComposition,
      "behavior:runtime-installation-plan-catalog:createRuntimeInstallationPlan",
      {
      ...defaultValues,
      ...values,
      } as CreateRuntimeInstallationPlanCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/runtime-installation-plan-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.label", "Create Runtime Installation Plan")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("CreateRuntimeInstallationPlan validation failed", errors))} className="space-y-8">
          {defaultValues.organizationName !== undefined && defaultValues.organizationName !== null ? (
            <input type="hidden" {...form.register("organizationName" as never)} />
          ) : null}
          {defaultValues.runtimeInfrastructurePackageName !== undefined && defaultValues.runtimeInfrastructurePackageName !== null ? (
            <input type="hidden" {...form.register("runtimeInfrastructurePackageName" as never)} />
          ) : null}
          {defaultValues.runtimeInfrastructurePackageVersion !== undefined && defaultValues.runtimeInfrastructurePackageVersion !== null ? (
            <input type="hidden" {...form.register("runtimeInfrastructurePackageVersion" as never)} />
          ) : null}
          {defaultValues.runtimeEnvironmentType !== undefined && defaultValues.runtimeEnvironmentType !== null ? (
            <input type="hidden" {...form.register("runtimeEnvironmentType" as never)} />
          ) : null}
          <FormField
            control={form.control}
            name="organizationId"
            rules={{ required: "Organization Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.organizationId.label", "Organization Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="organization_directory"
                  dataProviderName="federation-learning-platform"
                  optionLabel="organizationName"
                  optionValue="organizationId"
                  value={field.value || ""}
                  onValueChange={(value, option) => {
                    field.onChange(value);
                    form.setValue(
                      "organizationName" as never,
                      String(option?.record?.["organizationName"] ?? option?.label ?? "") as never,
                      { shouldDirty: true, shouldValidate: true },
                    );
                  }}
                  placeholder={t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.organizationId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Active"}]}
                  meta={{
                    idField: "organizationId",
                    label: t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.organizationId.label", "Organization Directory"),
                    aggregateRoute: "organization",
                    queryRoute: "organizationdirectory",
                    queryFields: ["state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="runtimeInfrastructurePackageId"
            rules={{ required: "Runtime Infrastructure Package Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.runtimeInfrastructurePackageId.label", "Runtime Infrastructure Package Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="runtime_infrastructure_package_catalog"
                  dataProviderName="federation-learning-platform"
                  optionLabel="packageName"
                  optionValue="runtimeInfrastructurePackageId"
                  value={field.value || ""}
                  onValueChange={(value, option) => {
                    field.onChange(value);
                    form.setValue(
                      "runtimeInfrastructurePackageName" as never,
                      String(option?.record?.["packageName"] ?? option?.label ?? "") as never,
                      { shouldDirty: true, shouldValidate: true },
                    );
                    form.setValue(
                      "runtimeInfrastructurePackageVersion" as never,
                      String(option?.record?.["packageVersion"] ?? option?.label ?? "") as never,
                      { shouldDirty: true, shouldValidate: true },
                    );
                    form.setValue(
                      "runtimeEnvironmentType" as never,
                      String(option?.record?.["runtimeEnvironmentType"] ?? option?.label ?? "") as never,
                      { shouldDirty: true, shouldValidate: true },
                    );
                  }}
                  placeholder={t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.runtimeInfrastructurePackageId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Registered"}]}
                  meta={{
                    idField: "runtimeInfrastructurePackageId",
                    label: t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.runtimeInfrastructurePackageId.label", "Runtime Infrastructure Package Catalog"),
                    aggregateRoute: "runtimeinfrastructurepackage",
                    queryRoute: "runtimeinfrastructurepackagecatalog",
                    queryFields: ["state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="runtimeName"
            rules={{ required: "Runtime Name is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.runtimeName.label", "Runtime Name")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.runtimeName.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="agentInstallMode"
            rules={{ required: "Agent Install Mode is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.agentInstallMode.label", "Agent Install Mode")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="dictionary_value_catalog"
                  dataProviderName="federation-learning-support"
                  optionLabel="defaultDisplayName"
                  optionValue="valueCode"
                  optionI18nPrefix="dictionaries.RUNTIME_AGENT_INSTALL_MODE."
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.agentInstallMode.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"dictionaryCode","operator":"eq","value":"RUNTIME_AGENT_INSTALL_MODE"},{"field":"state","operator":"eq","value":"Active"}]}
                  sorters={[{"field":"displayOrder","order":"asc"}]}
                  pagination={{"currentPage":1,"pageSize":100,"mode":"server"}}
                  meta={{
                    idField: "dictionaryValueId",
                    label: t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.agentInstallMode.label", "Dictionary Value Catalog"),
                    aggregateRoute: "dictionaryvalue",
                    queryRoute: "dictionaryvaluecatalog",
                    queryFields: ["dictionaryCode","active","state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="expectedNodeCount"
            rules={{ required: "Expected Node Count is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.expectedNodeCount.label", "Expected Node Count")}</FormLabel>
                <FormControl>
                  <Input
                    type="number"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.runtime_installation_plan_catalog.commands.createRuntimeInstallationPlan.fields.expectedNodeCount.placeholder", "")}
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
