import Ajv from "ajv";
import contracts from "./model-input-contracts.json" with { type: "json" };

export type FeatureSchema = {
  features?: { featureName: string; dataType: string; isIdentifier?: boolean }[];
  labels?: { labelName: string; cardinality: number }[];
};

type Rules = {
  normalizationAxes?: string[];
  distinct?: string[];
  equalLengths?: string[];
  exactKeys?: Record<string, string[]>;
  subsetKeys?: Record<string, string[]>;
  grid?: { window: string; width: string; maxBins: number };
  features?: Record<string, string[]>;
  labels?: Record<string, number | string>;
};

type Layout = { optional?: boolean; schema: object; datasetFormats: string[]; rules: Rules };
const layouts = new Map<string, Layout>(Object.entries(contracts.layouts));
const plugins = new Map(Object.entries(contracts.plugins));
const losses = new Map<string, Record<string, string>>(Object.entries(contracts.losses));
const optimizers = new Map(Object.entries(contracts.optimizers));

export function compatibleOptions(plugin: string, secure: boolean, mode?: string) {
  const model = contracts.models.find(m => m.code === plugin || (m.aliases as string[]).includes(plugin));
  if (!model) return;
  const algorithms = new Set(contracts.algorithms.filter(a =>
    a.formats.some(f => model.formats.includes(f)) &&
    a.requires.every(r => r !== "phasedTraining" && (model.provides as string[]).includes(r)) &&
    (!secure || (a.code === "FED_AVG_PYTORCH_STATE_DICT" && (!mode || mode === "GLOBAL_ONLY"))) &&
    (!mode || mode === "GLOBAL_ONLY" || (mode === "LOCAL_ADAPTATION" && model.localAdaptation)) &&
    (!a.participantCheckpoints || !mode || mode === "GLOBAL_ONLY")
  ).flatMap(a => [a.code, ...a.aliases]));
  return { algorithms, profile(value: string) {
    const key = value.trim().toLowerCase();
    return model.profiles.includes((contracts.profileAliases as Record<string, string>)[key] ?? key);
  }};
}

export function requiredOptimizer(plugin: string) {
  return optimizers.get(plugin);
}

export function taskOptions(plugin: string) {
  return losses.get(plugin) ?? {};
}

export function editableMapping(raw: string): Record<string, unknown> | undefined {
  if (!raw?.trim()) return {};
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" && !Array.isArray(parsed) ? parsed : undefined;
  } catch {
    return undefined;
  }
}
const ajv = new Ajv({ strict: false });

export function inputLayout(plugin: string) {
  return layouts.get(plugins.get(plugin) ?? "");
}

export function normalizationFields(layout: Layout, config: Record<string, unknown>) {
  return (layout.rules.normalizationAxes ?? []).flatMap(key => {
    const fields = config[key];
    return Array.isArray(fields) ? fields.map(field => Array.isArray(field) ? field.join(", ") : String(field)) : [];
  });
}

export function missingPolicies(layout: Layout): string[] {
  const schema = layout.schema as { properties: { preprocessing?: { properties: { missing: { enum: string[] } } } } };
  return schema.properties.preprocessing?.properties.missing.enum ?? [];
}

export function inputError(layout: Layout, raw: string, schema?: FeatureSchema): string {
  if (!raw.trim()) return layout.optional ? "" : "Model input configuration is required.";
  let config;
  try {
    config = JSON.parse(raw);
  } catch {
    return "Invalid JSON.";
  }
  const validate = ajv.compile<Record<string, unknown>>(layout.schema);
  if (!validate(config)) {
    const issue = validate.errors![0];
    const path = issue.instancePath || "Config";
    if (issue.keyword === "additionalProperties") return path + ": unknown property " + issue.params.additionalProperty;
    return path + " " + issue.message;
  }

  const rules = layout.rules;
  if (config.preprocessing) {
    const count = normalizationFields(layout, config).length;
    const params = config.preprocessing as { mean: number[]; std: number[] };
    for (const key of ["mean", "std"] as const) {
      if (params[key].length !== count || !params[key].every(Number.isFinite)) {
        return "preprocessing." + key + " requires " + count + " finite values.";
      }
    }
  }
  const names = (keys: string[]): string[] => keys.map(key => config[key]).flat(Infinity).map(String);
  const fields = names(rules.distinct ?? []);
  const duplicate = fields.find((name, index) => fields.indexOf(name) !== index);
  if (duplicate) return "Repeated field: " + duplicate;
  for (const key of rules.equalLengths ?? []) {
    const rows = config[key] as string[][];
    if (rows.some(row => row.length !== rows[0].length)) {
      return key + " must have equal lengths.";
    }
  }
  for (const [key, keys] of Object.entries({ ...rules.subsetKeys, ...rules.exactKeys })) {
    const allowed = new Set(names(keys));
    const actual = Object.keys(config[key] ?? {});
    const unexpected = actual.find(name => !allowed.has(name));
    if (unexpected !== undefined) return key + ": unknown field " + unexpected;
    if (rules.exactKeys?.[key] && actual.length !== allowed.size) return key + " must cover all fields.";
  }
  const grid = rules.grid;
  if (grid && (Number(config[grid.window]) % Number(config[grid.width]) || Number(config[grid.window]) / Number(config[grid.width]) > grid.maxBins)) {
    return grid.window + " must divide evenly into at most " + grid.maxBins + " bins.";
  }
  if (!schema) return "";
  const features = new Map(schema.features?.filter(f => !f.isIdentifier).map(f => [f.featureName, f.dataType]));
  for (const [key, types] of Object.entries(rules.features ?? {})) {
    for (const name of names([key])) {
      if (!types.includes(features.get(name) ?? "")) return key + ": expected " + name + " (" + types.join(" or ") + ").";
    }
  }
  for (const [key, count] of Object.entries(rules.labels ?? {})) {
    const expected = typeof count === "string" ? config[count] : count;
    if (!schema.labels?.some(l => l.labelName === config[key] && l.cardinality === expected)) {
      return "Expected label " + config[key] + " with " + expected + " classes.";
    }
  }
  return "";
}
