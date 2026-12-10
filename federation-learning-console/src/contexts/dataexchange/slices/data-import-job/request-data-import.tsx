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
import { RequestDataImportCommandSchema, type RequestDataImportCommandInput } from "@/contexts/domain/schemas";

export const DataImportJobCatalogRequestDataImport = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    dataImportJobId: searchParams.get("dataImportJobId") ?? undefined,
    commandName: searchParams.get("commandName") ?? undefined,
    resourceName: searchParams.get("resourceName") ?? undefined,
    originalFileName: searchParams.get("originalFileName") ?? undefined,
    filePath: searchParams.get("filePath") ?? undefined,
    requestedLocale: searchParams.get("requestedLocale") ?? undefined,
    requestedAt: searchParams.get("requestedAt") ?? undefined,
    requestHash: searchParams.get("requestHash") ?? undefined,
    status: searchParams.get("status") ?? undefined,
  } as unknown as Partial<RequestDataImportCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<RequestDataImportCommandInput, RequestDataImportCommandInput>({
    resource: "data_import_job_catalog",
    command: "requestDataImport",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-support",
    queryDataProviderName: "federation-learning-support",
    meta: {
      tableName: "data_import_job_catalog_read_model_entity",
      idField: "dataImportJobId",
      label: t("resources.data_import_job_catalog.label", "Data Import Job Catalog"),
      aggregateRoute: "dataimportjob",
      queryRoute: "dataimportjobcatalog",
      dataProviderName: "federation-learning-support",
    },
    queryMeta: {
      tableName: "data_import_job_catalog_read_model_entity",
      idField: "dataImportJobId",
      label: t("resources.data_import_job_catalog.label", "Data Import Job Catalog"),
      aggregateRoute: "dataimportjob",
      queryRoute: "dataimportjobcatalog",
      dataProviderName: "federation-learning-support",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(RequestDataImportCommandSchema) as never,
    },
  });

  async function onSubmit(values: RequestDataImportCommandInput) {
    const result = await runFormBehavior<RequestDataImportCommandInput>(
      frontendComposition,
      "behavior:data-import-job-catalog:requestDataImport",
      {
      ...defaultValues,
      ...values,
      } as RequestDataImportCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/data-import-job-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.data_import_job_catalog.commands.requestDataImport.label", "Request Data Import")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("RequestDataImport validation failed", errors))} className="space-y-8">
          <FormField
            control={form.control}
            name="dataImportJobId"
            rules={{ required: "Data Import Job Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.dataImportJobId.label", "Data Import Job Id")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.dataImportJobId.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="commandName"
            rules={{ required: "Command Name is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.commandName.label", "Command Name")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.commandName.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="resourceName"
            rules={{ required: "Resource Name is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.resourceName.label", "Resource Name")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.resourceName.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="originalFileName"
            rules={{ required: "Original File Name is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.originalFileName.label", "Original File Name")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.originalFileName.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="filePath"
            rules={{ required: "File Path is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.filePath.label", "File Path")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.filePath.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="requestedLocale"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.requestedLocale.label", "Requested Locale")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.requestedLocale.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="requestedAt"
            rules={{ required: "Requested At is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.requestedAt.label", "Requested At")}</FormLabel>
                <FormControl>
                  <Input
                    type="datetime-local"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.requestedAt.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="requestHash"
            rules={{ required: "Request Hash is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.requestHash.label", "Request Hash")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.requestHash.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="status"
            rules={{ required: "Status is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.data_import_job_catalog.commands.requestDataImport.fields.status.label", "Status")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.data_import_job_catalog.commands.requestDataImport.fields.status.placeholder", "")}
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
