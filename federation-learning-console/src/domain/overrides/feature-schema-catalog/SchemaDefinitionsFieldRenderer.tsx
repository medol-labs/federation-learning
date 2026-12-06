import type { FieldRendererProps } from "@/platform/composition";

export function SchemaDefinitionsFieldRenderer({ value, field, compact }: FieldRendererProps) {
  if (!Array.isArray(value) || !value.length) return <span>-</span>;
  const nameKey = field === "features" ? "featureName" : "labelName";
  const entries = value.map((item: unknown) => {
    const definition = item && typeof item === "object" ? item as Record<string, unknown> : {};
    return {
      name: String(definition[nameKey] ?? "-"),
      type: typeof definition.dataType === "string" ? definition.dataType : "",
      description: typeof definition.description === "string" ? definition.description : "",
    };
  });
  if (compact) {
    const names = entries.map(entry => entry.name);
    return <span title={names.join(", ")}>{names.slice(0, 3).join(", ")}{names.length > 3 && ` (+${names.length - 3})`}</span>;
  }
  return (
    <ul className="divide-y text-sm">
      {entries.map(({ name, type, description }, index) => (
        <li className="break-words py-1" key={index}>
          <strong>{name}</strong>{type && <span className="ml-2 text-muted-foreground">{type}</span>}
          {description && <p className="text-muted-foreground">{description}</p>}
        </li>
      ))}
    </ul>
  );
}
