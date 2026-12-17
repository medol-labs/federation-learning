import type { FieldRendererProps } from "@/platform/composition";

export function EvaluationMetricsFieldRenderer({ value, compact }: FieldRendererProps) {
  const metrics = (value as { observations?: { metricCode: string; metricValue: number | null }[] } | null)?.observations;
  if (!Array.isArray(metrics) || !metrics.length) return <span>-</span>;
  const lines = metrics.map(({ metricCode, metricValue }) =>
    metricCode.replaceAll("_", " ") + ": " + (metricValue == null ? "-" : Number(metricValue).toFixed(4)));
  if (compact) {
    return <span title={lines.join("\n")}>{lines.slice(0, 2).join(", ")}{lines.length > 2 && ` (+${lines.length - 2})`}</span>;
  }
  return <ul className="text-sm tabular-nums">{lines.map(line => <li key={line}>{line}</li>)}</ul>;
}
