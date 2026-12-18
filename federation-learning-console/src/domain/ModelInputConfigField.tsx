import { useEffect, useRef } from "react";
import { useFormContext, useWatch } from "react-hook-form";
import { useOne } from "@refinedev/core";
import { FormControl, FormField, FormItem, FormLabel, FormMessage } from "@/components/ui/form";
import { Textarea } from "@/components/ui/textarea";
import examples from "./model-input-examples.json";
import { compatibleOptions } from "./model-input-validation";

type Parameter = { type: string; minimum?: number; maximum?: number; default?: number | boolean };
type OptionsSchema = { properties?: Record<string, { properties?: Record<string, Parameter> }> };
import { editableMapping, inputError, inputLayout, missingPolicies, normalizationFields, requiredOptimizer, taskOptions, type FeatureSchema } from "./model-input-validation";

export default function ModelInputConfigField() {
  const form = useFormContext();
  const [plugin, schemaId, raw, loss] = useWatch({ control: form.control, name: ["initialModelPlugin", "featureSchemaId", "modelInputConfig", "lossFunction"] });
  const layout = inputLayout(plugin);
  const [profile, algorithm, secure, mode] = useWatch({control: form.control, name: [
    "runtimeEnginePluginProfile", "aggregationAlgorithm", "secureAggregationRequired", "personalizationMode",
  ]});
  const allowed = compatibleOptions(plugin, secure, mode);
  const optimizer = useWatch({ control: form.control, name: "optimizer" });
  const expectedOptimizer = requiredOptimizer(plugin);
  const example = (examples as Record<string, unknown>)[plugin];
  const previous = useRef(plugin);
  useEffect(() => {
    if (previous.current && inputLayout(previous.current) !== inputLayout(plugin)) form.setValue("modelInputConfig", undefined);
    if (expectedOptimizer && (previous.current !== plugin || !optimizer)) {
      form.setValue("optimizer", expectedOptimizer, { shouldValidate: true });
    }
    previous.current = plugin;
  }, [plugin, form, optimizer, expectedOptimizer]);
  const { result, query } = useOne({
    resource: "feature_schema_catalog", dataProviderName: "federation-learning-platform", id: schemaId || "",
    meta: { aggregateRoute: "featureschema", queryRoute: "featureschemacatalog" },
    queryOptions: { enabled: !!layout?.rules.features && !!schemaId },
  });
  if (!example || !layout) return null;
  const schema = schemaId && layout.rules.features ? result as FeatureSchema | undefined : undefined;
  const options = taskOptions(plugin);
  const mapping = editableMapping(raw);
  const supportsBinaryOptions = Boolean((layout.schema as { properties?: { binaryOptions?: object } }).properties?.binaryOptions);
  const binary = (mapping?.binaryOptions ?? {}) as Record<string, string | number>;
  function updateOption(key:string, value:string | number | undefined) {
    const next = { ...binary };
    if (value === undefined) delete next[key];
    else next[key] = value;
    form.setValue("modelInputConfig", JSON.stringify({ ...mapping, binaryOptions: Object.keys(next).length ? next : undefined }, null, 2),
      {shouldDirty:true, shouldValidate:true});
  }
  const axes = normalizationFields(layout, mapping ?? {});
  const params = mapping?.preprocessing as { mean?: number[]; std?: number[]; missing?: string } | undefined;
  const task = typeof mapping?.taskType === "string" ? mapping.taskType : "";
  const issue = inputError(layout, raw ?? "", schema) ||
    (allowed && profile && !allowed.profile(profile) ? "Select a compatible runtime engine profile." : "") ||
    (allowed && algorithm && !allowed.algorithms.has(algorithm) ? "Select a compatible aggregation algorithm." : "") ||
    (expectedOptimizer && expectedOptimizer !== optimizer ? "Required optimizer: " + expectedOptimizer : "") ||
    (task && options[task] !== loss ? "Required loss function: " + options[task] : "");
  const message = issue || (raw?.trim() && layout.rules.features && schemaId && !schema
    ? query.isError ? "Feature schema unavailable." : "Loading feature schema..." : "");
  return <FormField control={form.control} name="modelInputConfig" render={({ field, fieldState }) => (
    <FormItem>
      <label className="grid gap-2 text-sm font-medium">
        Task Type
        <select className="h-9 rounded-md border border-input bg-background px-3"
          value={task} disabled={!mapping} onChange={event => {
            const selected = event.target.value;
            const config = raw?.trim() ? { ...mapping } : { ...(example as Record<string, unknown>) };
            if (selected) {
              config.taskType = selected;
              form.setValue("lossFunction", options[selected], { shouldDirty: true, shouldValidate: true });
            } else {
              delete config.taskType;
            }
            field.onChange(JSON.stringify(config, null, 2));
          }}>
          <option value="">Automatic</option>
          {Object.keys(options).map(code => <option key={code} value={code}>{code.replaceAll("_", " ")}</option>)}
        </select>
      </label>
      {mapping && raw?.trim() && ["modelArchitectureConfig", "trainingOptions"].map(group => {
        const fields = (layout.schema as OptionsSchema).properties?.[group]?.properties;
        if (!fields) return null;
        const values = (mapping[group] ?? {}) as Record<string, number | boolean>;
        function change(key: string, value?: number | boolean) {
          const next = { ...values, [key]: value };
          if (value === undefined) delete next[key];
          field.onChange(JSON.stringify({ ...mapping, [group]: Object.keys(next).length ? next : undefined }, null, 2));
        }
        return <fieldset key={group} className="grid gap-3 sm:grid-cols-3">
          <legend className="mb-2 text-sm font-medium">{group === "trainingOptions" ? "Training options" : "Model architecture"}</legend>
          {Object.entries(fields).map(([key, spec]) => <label key={key} className="grid gap-1 text-sm capitalize">
            {key.replace(/[A-Z]/g, s => " " + s.toLowerCase())}
            {spec.type === "boolean"
              ? <input type="checkbox" checked={Boolean(values[key] ?? spec.default)} onChange={e => change(key, e.target.checked)} />
              : <input type="number" className="h-9 min-w-0 rounded-md border border-input bg-background px-3"
                  min={spec.minimum} max={spec.maximum} step={spec.type === "integer" ? 1 : "any"}
                  placeholder={String(spec.default ?? "")} value={String(values[key] ?? "")}
                  onChange={e => change(key, e.target.value === "" ? undefined : e.target.valueAsNumber)} />}
          </label>)}
        </fieldset>;
      })}
      {layout.rules.normalizationAxes && mapping && <>
        <label className="grid gap-2 text-sm font-medium">
          Preprocessing
          <select className="h-9 rounded-md border border-input bg-background px-3"
            disabled={!axes.length && !params} value={params?.missing ?? ""} onChange={event => {
              const missing = event.target.value;
              const preprocessing = missing ? {
                method: "STANDARDIZE_V1", missing,
                mean: params?.mean ?? axes.map(() => 0), std: params?.std ?? axes.map(() => 1),
              } : undefined;
              field.onChange(JSON.stringify({ ...mapping, preprocessing }, null, 2));
            }}>
            <option value="">Default</option>
            {missingPolicies(layout).map(policy => <option key={policy} value={policy}>
              Standardize · {policy === "MASK" ? "Mask missing values" : policy === "MEAN" ? "Fill with mean" : "Reject missing values"}
            </option>)}
          </select>
        </label>
        {params && axes.length > 0 && <div className="grid max-h-64 grid-cols-[minmax(0,1fr)_6rem_6rem] gap-2 overflow-auto text-sm">
          <span>Input</span><span>Mean</span><span>Std. dev.</span>
          {axes.map((name, i) => <div className="contents" key={i}>
            <span className="self-center truncate" title={name}>{name}</span>
            {(["mean", "std"] as const).map(key => <input type="number" step="any" required
              className="min-w-0 rounded-md border border-input bg-background px-2 py-1"
              key={key} aria-label={name + " " + key} value={params[key]?.[i] ?? ""}
              onChange={event => {
                const values = axes.map((_, j) => j === i ? event.target.valueAsNumber : params[key]?.[j]);
                field.onChange(JSON.stringify({ ...mapping, preprocessing: { ...params, [key]: values } }, null, 2));
              }} />)}
          </div>)}
        </div>}
      </>}
      {supportsBinaryOptions && mapping && raw?.trim() && <fieldset className="grid gap-3 sm:grid-cols-2">
        <legend className="mb-2 text-sm font-medium">Binary classification</legend>
        <label className="grid gap-1 text-sm">Sampling
          <select className="h-9 rounded-md border bg-background px-2" value={binary.samplingStrategy ?? "SHUFFLE"}
            onChange={e=>updateOption("samplingStrategy",e.target.value)}>
            <option value="SHUFFLE">Shuffle</option>
            <option value="BALANCED">Balanced</option>
          </select>
        </label>
        {([["positiveWeight","Positive weight","1"],["decisionThreshold","Decision threshold","0.5"],
           ["randomSeed","Random seed","Default"]] as const).map(([key,label,hint])=>
          <label className="grid gap-1 text-sm" key={key}>{label}
            <input type="number" step={key==="randomSeed" ? 1 : "any"} min={0}
              className="h-9 w-full rounded-md border bg-background px-2" placeholder={hint}
              value={binary[key] ?? ""} onChange={e=>updateOption(key,e.target.value ? e.target.valueAsNumber : undefined)}/>
          </label>)}
      </fieldset>}
      <FormLabel>Model Input Config (JSON){layout.optional ? " (optional)" : " *"}</FormLabel>
      <div className="text-sm text-muted-foreground">{layout.datasetFormats.join(" / ")}</div>
      <FormControl><Textarea {...field} value={field.value ?? ""} rows={8} required={!layout.optional}
        ref={el => { field.ref(el); el?.setCustomValidity(message); }}
        className="max-h-80 font-mono" aria-invalid={!!message}
        placeholder={JSON.stringify(example, null, 2)} spellCheck={false} /></FormControl>
      {message && (raw || fieldState.isTouched || optimizer !== expectedOptimizer) && <p role="alert" className="text-sm text-destructive">{message}</p>}
      <button type="button" className="text-sm underline" disabled={!!field.value}
        onClick={() => {
          const task = (example as { taskType: string }).taskType;
          form.setValue("lossFunction", options[task], { shouldDirty: true, shouldValidate: true });
          field.onChange(JSON.stringify(example, null, 2));
        }}>Use example</button>
      {schema && <div className="text-sm text-muted-foreground">
        <div>Features: {schema.features?.filter(f => !f.isIdentifier).map(f => f.featureName + " (" + f.dataType + ")").join(", ")}</div>
        <div>Labels: {schema.labels?.map(l => l.labelName + " (" + l.cardinality + " classes)").join(", ")}</div>
      </div>}
      <FormMessage />
    </FormItem>
  )} />;
}
