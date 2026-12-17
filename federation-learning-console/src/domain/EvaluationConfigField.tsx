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
                !gateValid ? "Expected minimumMetrics values between 0 and 1." : "");
            } catch {
              element.setCustomValidity("Enter a valid validation configuration.");
            }
          }} /></FormControl>
      </>
      <FormMessage />
    </FormItem>
  )} />;
}
