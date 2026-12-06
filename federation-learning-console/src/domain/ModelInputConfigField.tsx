import { useEffect, useRef } from "react";
import { useFormContext, useWatch } from "react-hook-form";
import { useOne } from "@refinedev/core";
import { FormControl, FormField, FormItem, FormLabel, FormMessage } from "@/components/ui/form";
import { Textarea } from "@/components/ui/textarea";
import examples from "./model-input-examples.json";

export default function ModelInputConfigField() {
  const form = useFormContext();
  const [plugin, schemaId] = useWatch({ control: form.control, name: ["initialModelPlugin", "featureSchemaId"] });
  const example = (examples as Record<string, unknown>)[plugin];
  const previous = useRef(plugin);
  useEffect(() => {
    if (previous.current && previous.current !== plugin) form.setValue("modelInputConfig", undefined);
    previous.current = plugin;
  }, [plugin, form]);
  const { result: schema } = useOne({
    resource: "feature_schema_catalog", dataProviderName: "federation-learning-platform", id: schemaId || "",
    meta: { aggregateRoute: "featureschema", queryRoute: "featureschemacatalog" },
    queryOptions: { enabled: !!example && !!schemaId },
  });
  if (!example) return null;
  return <FormField control={form.control} name="modelInputConfig" render={({ field }) => (
    <FormItem>
      <FormLabel>Model Input Config (JSON)</FormLabel>
      <FormControl><Textarea {...field} value={field.value ?? ""} rows={8}
        placeholder={JSON.stringify(example, null, 2)} spellCheck={false} /></FormControl>
      <button type="button" className="text-sm underline" disabled={!!field.value}
        onClick={() => field.onChange(JSON.stringify(example, null, 2))}>Use example</button>
      {schema && <div className="text-sm text-muted-foreground">
        <div>Features: {schema.features?.map((f: { featureName: string }) => f.featureName).join(", ")}</div>
        <div>Labels: {schema.labels?.map((l: { labelName: string }) => l.labelName).join(", ")}</div>
      </div>}
      <FormMessage />
    </FormItem>
  )} />;
}
