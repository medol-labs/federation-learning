import { useFormContext } from "react-hook-form";
import { compatibleOptions } from "./model-input-validation";

export default function useResourceOptionFilter(resource: string, prefix?: string) {
  const form = useFormContext();
  if (!form || (resource !== "runtime_engine_profile_catalog" && prefix !== "dictionaries.AGGREGATION_ALGORITHM.")) return;
  const allowed = compatibleOptions(form.watch("initialModelPlugin"), form.watch("secureAggregationRequired"),
    form.watch("personalizationMode"));
  if (!allowed) return;
  return (record: Record<string, unknown>) => resource === "runtime_engine_profile_catalog"
    ? allowed.profile(String(record.pluginProfile))
    : allowed.algorithms.has(String(record.valueCode));
}
