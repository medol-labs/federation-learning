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
  const { metrics, independentTest, ...rest } = data;
  const testStatus = independentTest?.status;
  const testAccuracy = typeof independentTest?.globalAccuracy === "number"
    ? (independentTest.globalAccuracy * 100).toFixed(2) + "%" : null;
  const entries = Object.entries({ ...metrics, ...rest }).filter(([, item]) => item != null);
  if (compact) {
    const summary = field === "trainingSnapshot"
      ? [data.aggregationAlgorithm, data.optimizer, data.localEpochs && data.localEpochs + " epochs"]
      : field === "modelInputConfig"
        ? [data.taskType, data.features?.length && data.features.length + " features", data.label]
        : entries.slice(0, 2).map(([key, item]) => key + ": " + display(item));
    if (testStatus) summary.unshift("Test: " + (testAccuracy ?? testStatus));
    const label = summary.filter(Boolean).map(display).join(" · ") || entries.map(([key]) => key).join(", ");
    return <span className="block max-w-64 truncate text-sm tabular-nums" title={label}>{label || "-"}</span>;
  }
  return <div className="min-w-0 space-y-2 text-sm">
    {testStatus && <h4 className="font-medium">Validation</h4>}
    <dl className="divide-y">
      {entries.map(([key, item]) => (
        <div key={key} className="grid gap-1 py-1.5 sm:grid-cols-[minmax(0,1fr)_minmax(0,2fr)]">
          <dt className="break-words text-muted-foreground">{key.replace(/([a-z])([A-Z])/g, "$1 $2")}</dt>
          <dd className="max-h-36 overflow-auto break-words tabular-nums">{display(item)}</dd>
        </div>
      ))}
    </dl>
    {testStatus && <section className="border-t pt-3">
      <h4 className="font-medium">Independent test</h4>
      <dl className="divide-y">
        {Object.entries({
          Status: testStatus, Dataset: independentTest.testDatasetId, Version: independentTest.testDatasetVersion,
          Attempts: independentTest.attempts, Samples: independentTest.evaluatedSampleCount,
          ...independentTest.metrics, ACCURACY: testAccuracy,
        }).filter(([, item]) => item != null).map(([key, item]) => (
          <div key={key} className="flex flex-wrap justify-between gap-2 py-1.5">
            <dt className="text-muted-foreground">{key}</dt>
            <dd className="break-all tabular-nums">{display(item)}</dd>
          </div>
        ))}
      </dl>
    </section>}
    <details>
      <summary className="cursor-pointer text-muted-foreground">JSON</summary>
      <CopyableText value={JSON.stringify(data, null, 2)} className="mt-2" />
    </details>
  </div>;
}
