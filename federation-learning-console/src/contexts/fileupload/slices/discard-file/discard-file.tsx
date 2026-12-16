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
import { DiscardFileCommandSchema, type DiscardFileCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const UploadedFileCatalogDiscardFile = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    fileId: searchParams.get("fileId") ?? undefined,
    discardReason: searchParams.get("discardReason") ?? undefined,
  } as unknown as Partial<DiscardFileCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<DiscardFileCommandInput, DiscardFileCommandInput>({
    resource: "uploaded_file_catalog",
    command: "discardFile",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-support",
    queryDataProviderName: "federation-learning-support",
    meta: {
      tableName: "uploaded_file_catalog_read_model_entity",
      idField: "fileId",
      label: t("resources.uploaded_file_catalog.label", "Uploaded File Catalog"),
      aggregateRoute: "uploadedfile",
      queryRoute: "uploadedfilecatalog",
      dataProviderName: "federation-learning-support",
    },
    queryMeta: {
      tableName: "uploaded_file_catalog_read_model_entity",
      idField: "fileId",
      label: t("resources.uploaded_file_catalog.label", "Uploaded File Catalog"),
      aggregateRoute: "uploadedfile",
      queryRoute: "uploadedfilecatalog",
      dataProviderName: "federation-learning-support",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(DiscardFileCommandSchema) as never,
    },
  });

  async function onSubmit(values: DiscardFileCommandInput) {
    const result = await runFormBehavior<DiscardFileCommandInput>(
      frontendComposition,
      "behavior:uploaded-file-catalog:discardFile",
      {
      ...defaultValues,
      ...values,
      } as DiscardFileCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/uploaded-file-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.uploaded_file_catalog.commands.discardFile.label", "Discard File")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("DiscardFile validation failed", errors))} className="space-y-8">
          {defaultValues.fileId !== undefined && defaultValues.fileId !== null && defaultValues.fileId !== "" ? (
            <input type="hidden" {...form.register("fileId" as never)} />
          ) : (
          <FormField
            control={form.control}
            name="fileId"
            rules={{ required: "File Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.uploaded_file_catalog.commands.discardFile.fields.fileId.label", "File Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="uploaded_file_catalog"
                  dataProviderName="federation-learning-support"
                  optionLabel="originalFileName"
                  optionValue="fileId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.uploaded_file_catalog.commands.discardFile.fields.fileId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Available"}]}
                  meta={{
                    idField: "fileId",
                    label: t("resources.uploaded_file_catalog.commands.discardFile.fields.fileId.label", "Uploaded File Catalog"),
                    aggregateRoute: "uploadedfile",
                    queryRoute: "uploadedfilecatalog",
                    queryFields: ["purpose","state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          )}
          <FormField
            control={form.control}
            name="discardReason"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.uploaded_file_catalog.commands.discardFile.fields.discardReason.label", "Discard Reason")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.uploaded_file_catalog.commands.discardFile.fields.discardReason.placeholder", "")}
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
