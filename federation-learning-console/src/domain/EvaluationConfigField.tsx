import { useState } from "react";
import { useFormContext } from "react-hook-form";
import { FormControl, FormField, FormItem, FormLabel, FormMessage } from "@/components/ui/form";
import { Textarea } from "@/components/ui/textarea";

const central = "CENTRAL_VALIDATION";
const federated = "FEDERATED_VALIDATION";
const template = JSON.stringify({
  mode: federated,
  validationDatasetVersion: "v1",
  validationDatasets: { "<runtimeId>": { version: "v1", sha256: "<sha256>" } },
}, null, 2);

function modeOf(value?: string) {
  if (!value?.trim()) return central;
  try {
    return JSON.parse(value).mode === central ? central : federated;
  } catch {
    return federated;
  }
}

type Pin = { id?: string; version?: string; sha256?: string };
function pinError(plan: {validationDataset?: Pin; testDataset?: Pin}) {
  const {validationDataset: validation, testDataset: test} = plan;
  if (test && !validation) return "Pin a validation dataset first.";
  for (const pin of [validation, test]) {
    if (pin !== undefined && (!/^[A-Za-z0-9_-]{1,128}$/.test(pin.id ?? "") ||
        !pin.version?.trim() || !/^[a-f0-9]{64}$/.test(pin.sha256 ?? ""))) return "Enter dataset ID, version and SHA-256.";
  }
  return test && validation && (test.id === validation.id || test.sha256 === validation.sha256)
    ? "Test and validation datasets must differ." : "";
}

function HoldoutFields({raw, change}: {raw?: string; change: (value: string) => void}) {
  let plan;
  try { plan = JSON.parse(raw?.trim() || '{"mode":"CENTRAL_VALIDATION"}'); } catch { return null; }
  if (plan?.mode !== central) return null;
  return <>
    {(["validationDataset", "testDataset"] as const).map(key => {
      const pin = plan[key];
      const set = (value?: Pin) => change(JSON.stringify({ ...plan, [key]: value }, null, 2));
      return <fieldset key={key} className="grid gap-2 sm:grid-cols-2">
        <label className="col-span-full flex items-center gap-2 text-sm font-medium">
          <input type="checkbox" checked={!!pin} disabled={!pin && key === "testDataset" && !plan.validationDataset}
            onChange={e => set(e.target.checked ? {} : undefined)} />
          {key === "testDataset" ? "Independent test dataset" : "Pinned validation dataset"}
        </label>
        {pin && ["id", "version", "sha256"].map(field => <label key={field}
          className={field === "sha256" ? "col-span-full grid gap-1 text-sm" : "grid gap-1 text-sm"}>
          {field === "sha256" ? "SHA-256" : field === "id" ? "Dataset ID" : "Version"}
          <input required className="h-9 min-w-0 rounded-md border border-input bg-background px-3"
            value={pin[field] ?? ""} onChange={e => set({...pin, [field]: e.target.value})} />
        </label>)}
      </fieldset>;
    })}
    {pinError(plan) && <p className="text-sm text-destructive">{pinError(plan)}</p>}
  </>;
}

export default function EvaluationConfigField() {
  const { control } = useFormContext();
  const [selected, select] = useState<string>();
  return <FormField control={control} name="evaluationConfig" render={({ field }) => (
    <FormItem>
      <label className="grid gap-2 text-sm font-medium">
        Validation Mode
        <select className="h-9 rounded-md border border-input bg-background px-3"
          value={selected ?? modeOf(field.value)}
          onChange={event => {
            select(event.target.value);
            const next = event.target.value === central ? { mode: central } : JSON.parse(template);
            try { next.qualityGate = JSON.parse(field.value || "{}").qualityGate; } catch { /* Invalid previous JSON. */ }
            field.onChange(JSON.stringify(next, null, 2));
          }}>
          <option value={central}>Central validation</option>
          <option value={federated}>Federated validation</option>
        </select>
      </label>
      <HoldoutFields raw={field.value} change={field.onChange} />
      <>
        <FormLabel>Validation &amp; quality gate (JSON)</FormLabel>
        <FormControl><Textarea {...field} value={field.value ?? ""} rows={6} className="font-mono" spellCheck={false}
          placeholder={'{"mode":"CENTRAL_VALIDATION","qualityGate":{"minimumMetrics":{"ACCURACY":0.8}}}'}
          ref={element => {
            field.ref(element);
            if (!element) return;
            try {
              const config = JSON.parse(field.value?.trim() || '{"mode":"CENTRAL_VALIDATION"}');
              const valid = config.mode === (selected ?? modeOf(field.value)) && (config.mode === central ||
                (config.validationDatasetVersion?.trim() && Object.keys(config.validationDatasets).length));
              const limits = config.qualityGate?.minimumMetrics;
              const gateValid = !("qualityGate" in config) || (limits && Object.keys(limits).length &&
                Object.values(limits).every(v => typeof v === "number" && v >= 0 && v <= 1));
              element.setCustomValidity(!valid ? "Invalid validation configuration." :
                !gateValid ? "Expected minimumMetrics values between 0 and 1." : pinError(config));
            } catch {
              element.setCustomValidity("Enter a valid validation configuration.");
            }
          }} /></FormControl>
      </>
      <FormMessage />
    </FormItem>
  )} />;
}
