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
import { ArchiveDictionaryCommandSchema, type ArchiveDictionaryCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const DictionaryCatalogArchiveDictionary = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    dictionaryId: searchParams.get("dictionaryId") ?? undefined,
    archiveReason: searchParams.get("archiveReason") ?? undefined,
    dictionaryCode: searchParams.get("dictionaryCode") ?? undefined,
  } as unknown as Partial<ArchiveDictionaryCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<ArchiveDictionaryCommandInput, ArchiveDictionaryCommandInput>({
    resource: "dictionary_catalog",
    command: "archiveDictionary",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-support",
    queryDataProviderName: "federation-learning-support",
    meta: {
      tableName: "dictionary_catalog_read_model_entity",
      idField: "dictionaryId",
      label: t("resources.dictionary_catalog.label", "Dictionary Catalog"),
      aggregateRoute: "dictionary",
      queryRoute: "dictionarycatalog",
      dataProviderName: "federation-learning-support",
    },
    queryMeta: {
      tableName: "dictionary_catalog_read_model_entity",
      idField: "dictionaryId",
      label: t("resources.dictionary_catalog.label", "Dictionary Catalog"),
      aggregateRoute: "dictionary",
      queryRoute: "dictionarycatalog",
      dataProviderName: "federation-learning-support",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(ArchiveDictionaryCommandSchema) as never,
    },
  });

  async function onSubmit(values: ArchiveDictionaryCommandInput) {
    const result = await runFormBehavior<ArchiveDictionaryCommandInput>(
      frontendComposition,
      "behavior:dictionary-catalog:archiveDictionary",
      {
      ...defaultValues,
      ...values,
      } as ArchiveDictionaryCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/dictionary-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.dictionary_catalog.commands.archiveDictionary.label", "Archive Dictionary")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("ArchiveDictionary validation failed", errors))} className="space-y-8">
          {defaultValues.dictionaryCode !== undefined && defaultValues.dictionaryCode !== null ? (
            <input type="hidden" {...form.register("dictionaryCode" as never)} />
          ) : null}
          {defaultValues.dictionaryId !== undefined && defaultValues.dictionaryId !== null && defaultValues.dictionaryId !== "" ? (
            <input type="hidden" {...form.register("dictionaryId" as never)} />
          ) : (
          <FormField
            control={form.control}
            name="dictionaryId"
            rules={{ required: "Dictionary Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_catalog.commands.archiveDictionary.fields.dictionaryId.label", "Dictionary Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="dictionary_catalog"
                  dataProviderName="federation-learning-support"
                  optionLabel="dictionaryName"
                  optionValue="dictionaryId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.dictionary_catalog.commands.archiveDictionary.fields.dictionaryId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Registered"}]}
                  meta={{
                    idField: "dictionaryId",
                    label: t("resources.dictionary_catalog.commands.archiveDictionary.fields.dictionaryId.label", "Dictionary Catalog"),
                    aggregateRoute: "dictionary",
                    queryRoute: "dictionarycatalog",
                    queryFields: ["dictionaryCode","state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          )}
          <FormField
            control={form.control}
            name="archiveReason"
            rules={{ required: "Archive Reason is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_catalog.commands.archiveDictionary.fields.archiveReason.label", "Archive Reason")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.dictionary_catalog.commands.archiveDictionary.fields.archiveReason.placeholder", "")}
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
