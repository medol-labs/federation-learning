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
import { createElement, type ComponentType } from "react";
import { runFormBehavior } from "@/platform/composition";
import { zodResolver } from "@hookform/resolvers/zod";
import { AddDictionaryValueCommandSchema, type AddDictionaryValueCommandInput } from "@/contexts/domain/schemas";
const descriptionEditor = import.meta.glob<{ default: ComponentType }>(
  "/src/domain/command-fields/*/*.tsx", { eager: true },
)["/src/domain/command-fields/addDictionaryValue/description.tsx"]?.default;
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const DictionaryValueCatalogAddDictionaryValue = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    dictionaryId: searchParams.get("dictionaryId") ?? undefined,
    dictionaryCode: searchParams.get("dictionaryCode") ?? undefined,
    valueCode: searchParams.get("valueCode") ?? undefined,
    defaultDisplayName: searchParams.get("defaultDisplayName") ?? undefined,
    displayOrder: (() => { const value = searchParams.get("displayOrder"); return value === null ? undefined : Number(value); })(),
    description: searchParams.get("description") ?? undefined,
    active: (() => { const value = searchParams.get("active"); return value === null ? undefined : value === "true"; })(),
  } as unknown as Partial<AddDictionaryValueCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<AddDictionaryValueCommandInput, AddDictionaryValueCommandInput>({
    resource: "dictionary_value_catalog",
    command: "addDictionaryValue",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-support",
    queryDataProviderName: "federation-learning-support",
    meta: {
      tableName: "dictionary_value_catalog_read_model_entity",
      idField: "dictionaryValueId",
      label: t("resources.dictionary_value_catalog.label", "Dictionary Value Catalog"),
      aggregateRoute: "dictionaryvalue",
      queryRoute: "dictionaryvaluecatalog",
      dataProviderName: "federation-learning-support",
    },
    queryMeta: {
      tableName: "dictionary_value_catalog_read_model_entity",
      idField: "dictionaryValueId",
      label: t("resources.dictionary_value_catalog.label", "Dictionary Value Catalog"),
      aggregateRoute: "dictionaryvalue",
      queryRoute: "dictionaryvaluecatalog",
      dataProviderName: "federation-learning-support",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(AddDictionaryValueCommandSchema) as never,
    },
  });

  async function onSubmit(values: AddDictionaryValueCommandInput) {
    const result = await runFormBehavior<AddDictionaryValueCommandInput>(
      frontendComposition,
      "behavior:dictionary-value-catalog:addDictionaryValue",
      {
      ...defaultValues,
      ...values,
      } as AddDictionaryValueCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/dictionary-value-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.dictionary_value_catalog.commands.addDictionaryValue.label", "Add Dictionary Value")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("AddDictionaryValue validation failed", errors))} className="space-y-8">
          <FormField
            control={form.control}
            name="dictionaryId"
            rules={{ required: "Dictionary Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.dictionaryId.label", "Dictionary Id")}</FormLabel>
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
                  placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.dictionaryId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Registered"}]}
                  meta={{
                    idField: "dictionaryId",
                    label: t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.dictionaryId.label", "Dictionary Catalog"),
                    aggregateRoute: "dictionary",
                    queryRoute: "dictionarycatalog",
                    queryFields: ["dictionaryCode","state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="dictionaryCode"
            rules={{ required: "Dictionary Code is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.dictionaryCode.label", "Dictionary Code")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="dictionary_catalog"
                  dataProviderName="federation-learning-support"
                  optionLabel="dictionaryName"
                  optionValue="dictionaryCode"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.dictionaryCode.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Registered"}]}
                  meta={{
                    idField: "dictionaryId",
                    label: t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.dictionaryCode.label", "Dictionary Catalog"),
                    aggregateRoute: "dictionary",
                    queryRoute: "dictionarycatalog",
                    queryFields: ["dictionaryCode","state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="valueCode"
            rules={{ required: "Value Code is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.valueCode.label", "Value Code")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.valueCode.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="defaultDisplayName"
            rules={{ required: "Default Display Name is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.defaultDisplayName.label", "Default Display Name")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.defaultDisplayName.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="displayOrder"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.displayOrder.label", "Display Order")}</FormLabel>
                <FormControl>
                  <Input
                    type="number"
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.displayOrder.placeholder", "")}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          {descriptionEditor ? createElement(descriptionEditor) : (
          <FormField
            control={form.control}
            name="description"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.description.label", "Description")}</FormLabel>
                <FormControl>
                  <Textarea
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.description.placeholder", "")}
                    rows={8}
                  />
                </FormControl>
                <FormMessage />
              </FormItem>
            )}
          />
          )}
          <FormField
            control={form.control}
            name="active"
            rules={{}}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.active.label", "Active")}</FormLabel>
                <Select
                  value={field.value === undefined || field.value === null ? undefined : String(field.value)}
                  onValueChange={(value) => field.onChange(value === "true")}
                >
                  <FormControl>
                    <SelectTrigger>
                      <SelectValue placeholder={t("resources.dictionary_value_catalog.commands.addDictionaryValue.fields.active.placeholder", t("form.placeholder.select", "Select"))} />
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
