import { CopyableText } from "@/components/refine-ui/fields/copyable-text";
import type { FieldRendererProps } from "@/platform/composition";

function display(value: unknown): string {
  if (Array.isArray(value)) return value.map(display).join(", ");
  if (value && typeof value === "object") return JSON.stringify(value);
  return value == null ? "-" : String(value);
}

export function ArtifactMetadataFieldRenderer({ field, value, compact }: FieldRendererProps) {
  if (!value || typeof value !== "string") return <span>-</span>;
  let data;
  try {
    data = JSON.parse(value);
  } catch {
    return <CopyableText value={value} compact={compact} />;
  }
  if (!data || Array.isArray(data) || typeof data !== "object") {
    return <CopyableText value={value} compact={compact} />;
  }
  const { metrics, ...rest } = data;
  const entries = Object.entries({ ...metrics, ...rest }).filter(([, item]) => item != null);
  if (compact) {
    const summary = field === "trainingSnapshot"
      ? [data.aggregationAlgorithm, data.optimizer, data.localEpochs && data.localEpochs + " epochs"]
      : field === "modelInputConfig"
        ? [data.taskType, data.features?.length && data.features.length + " features", data.label]
        : entries.slice(0, 2).map(([key, item]) => key + ": " + display(item));
    const label = summary.filter(Boolean).map(display).join(" · ") || entries.map(([key]) => key).join(", ");
    return <span className="block max-w-64 truncate text-sm tabular-nums" title={label}>{label || "-"}</span>;
  }
  return <div className="min-w-0 space-y-2 text-sm">
    <dl className="divide-y">
      {entries.map(([key, item]) => (
        <div key={key} className="grid gap-1 py-1.5 sm:grid-cols-[minmax(0,1fr)_minmax(0,2fr)]">
          <dt className="break-words text-muted-foreground">{key.replace(/([a-z])([A-Z])/g, "$1 $2")}</dt>
          <dd className="max-h-36 overflow-auto break-words tabular-nums">{display(item)}</dd>
        </div>
      ))}
    </dl>
    <details>
      <summary className="cursor-pointer text-muted-foreground">JSON</summary>
      <CopyableText value={JSON.stringify(data, null, 2)} className="mt-2" />
    </details>
  </div>;
}
