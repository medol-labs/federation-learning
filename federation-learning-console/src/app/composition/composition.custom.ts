import { EvaluationMetricsFieldRenderer } from "@/domain/overrides/training-round-progress/EvaluationMetricsFieldRenderer";
import type { FrontendCompositionCustom } from "@/platform/composition";

import { DictionaryCodeFieldRenderer } from "@/domain/overrides/dictionary-catalog/DictionaryCodeFieldRenderer";
import { SchemaDefinitionsFieldRenderer } from "@/domain/overrides/feature-schema-catalog/SchemaDefinitionsFieldRenderer";
import { ModelArtifactUriFieldRenderer } from "@/domain/overrides/model-artifact-catalog/ModelArtifactUriFieldRenderer";
import { ArtifactMetadataFieldRenderer } from "@/domain/overrides/model-artifact-catalog/ArtifactMetadataFieldRenderer";

export const frontendCompositionCustom: FrontendCompositionCustom = {
  blueprints: [],
  extensions: [],
  overrides: [
    ...["trainingSnapshot", "modelInputConfig", "evaluationSummary"].map(field => ({
      target: `field:model-artifact-catalog:display:${field}` as const,
      type: "component" as const,
      implementation: ArtifactMetadataFieldRenderer,
    })),
    {
      target: "field:training-round-progress:display:evaluationMetrics",
      type: "component",
      implementation: EvaluationMetricsFieldRenderer,
    },
    {
      target: "field:feature-schema-catalog:display:features",
      type: "component",
      implementation: SchemaDefinitionsFieldRenderer,
    },
    {
      target: "field:feature-schema-catalog:display:labels",
      type: "component",
      implementation: SchemaDefinitionsFieldRenderer,
    },
    {
      target: "field:dictionary-catalog:display:dictionaryCode",
      type: "component",
      implementation: DictionaryCodeFieldRenderer,
    },
    {
      target: "field:model-artifact-catalog:display:modelArtifactUri",
      type: "component",
      implementation: ModelArtifactUriFieldRenderer,
    },
  ],
};
