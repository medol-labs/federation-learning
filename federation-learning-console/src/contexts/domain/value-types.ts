// Generated domain value types. Do not edit manually.
export type OrganizationType = "HOSPITAL" | "RESEARCH_INSTITUTE" | "PUBLIC_HEALTH_AGENCY" | "LABORATORY" | "REHABILITATION_CENTER";
export type FeatureDefinition = {
  featureName: string;
  dataType: string;
  required: boolean;
  nullable: boolean;
  description?: string;
  validationRules: string[];
  defaultValue?: string;
  isIdentifier: boolean;
  isSensitive: boolean;
  encodingStrategy?: string;
  featureTags: string[];
};
export type LabelDefinition = {
  labelName: string;
  dataType: string;
  cardinality: number;
  classLabels?: string[];
  isMultilabel: boolean;
  description?: string;
  validationRules: string[];
  defaultValue?: string;
};
export type TrainingRoundParticipant = {
  organizationId: string;
  runtimeId: string;
  datasetId: string;
  personalizationTargetType?: string;
  personalizationTargetId?: string;
  personalizationCohortId?: string;
  personalizationProfileId?: string;
};
export type ModelUpdateReceipt = {
  roundExecutionId: string;
  runtimeId: string;
  updateArtifactId: string;
  artifactDigest: string;
};
export type RoundSubmissionLedger = {
  receipts: ModelUpdateReceipt[];
};
export type GlobalEvaluationMetric = {
  metricCode: string;
  metricValue?: string;
};
export type GlobalEvaluationMetrics = {
  observations: GlobalEvaluationMetric[];
};
export type NotificationCategory = "SYSTEM" | "DATA_EXCHANGE" | "SECURITY";
export type NotificationSeverity = "INFO" | "SUCCESS" | "WARNING" | "ERROR";
export type NotificationToastPolicy = "NONE" | "DEFAULT" | "IMPORTANT";
export type DictionaryCode = string;
export type DictionaryValueCode = string;
export type LocaleCode = string;
export type DisplayOrder = number;
