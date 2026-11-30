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
import { DisableDictionaryValueCommandSchema, type DisableDictionaryValueCommandInput } from "@/contexts/domain/schemas";

export const DictionaryValueCatalogDisableDictionaryValue = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    disabledReason: searchParams.get("disabledReason") ?? undefined,
    dictionaryCode: searchParams.get("dictionaryCode") ?? undefined,
    valueCode: searchParams.get("valueCode") ?? undefined,
    dictionaryValueId: searchParams.get("dictionaryValueId") ?? undefined,
  } as unknown as Partial<DisableDictionaryValueCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<DisableDictionaryValueCommandInput, DisableDictionaryValueCommandInput>({
    resource: "dictionary_value_catalog",
    command: "disableDictionaryValue",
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
      resolver: zodResolver(DisableDictionaryValueCommandSchema) as never,
    },
  });

  async function onSubmit(values: DisableDictionaryValueCommandInput) {
    const result = await runFormBehavior<DisableDictionaryValueCommandInput>(
      frontendComposition,
      "behavior:dictionary-value-catalog:disableDictionaryValue",
      {
      ...defaultValues,
      ...values,
      } as DisableDictionaryValueCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/dictionary-value-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.dictionary_value_catalog.commands.disableDictionaryValue.label", "Disable Dictionary Value")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("DisableDictionaryValue validation failed", errors))} className="space-y-8">
          {defaultValues.dictionaryCode !== undefined && defaultValues.dictionaryCode !== null ? (
            <input type="hidden" {...form.register("dictionaryCode" as never)} />
          ) : null}
          {defaultValues.valueCode !== undefined && defaultValues.valueCode !== null ? (
            <input type="hidden" {...form.register("valueCode" as never)} />
          ) : null}
          {defaultValues.dictionaryValueId !== undefined && defaultValues.dictionaryValueId !== null ? (
            <input type="hidden" {...form.register("dictionaryValueId" as never)} />
          ) : null}
          <FormField
            control={form.control}
            name="disabledReason"
            rules={{ required: "Disabled Reason is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.dictionary_value_catalog.commands.disableDictionaryValue.fields.disabledReason.label", "Disabled Reason")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.dictionary_value_catalog.commands.disableDictionaryValue.fields.disabledReason.placeholder", "")}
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
