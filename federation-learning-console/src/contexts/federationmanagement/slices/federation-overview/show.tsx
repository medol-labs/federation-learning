// Generated from config.json by the refine generator.
import { useShow, useTranslate } from "@refinedev/core";

import { frontendComposition } from "@/app/composition/composition.resolved";
import { ShowView, ShowViewHeader } from "@/components/refine-ui/views/show-view";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { useDictionaryTranslation } from "@/lib/dictionary-i18n";
import { Separator } from "@/components/ui/separator";
import { renderFieldOverride } from "@/platform/composition";

const formatValue = (
  value: unknown,
  t: ReturnType<typeof useTranslate>,
  dictionaryLabel: ReturnType<typeof useDictionaryTranslation>["dictionaryLabel"],
  options?: Array<{ label: string; value: string }>,
  dictionaryCode?: string,
): string => {
  if (value === null || value === undefined || value === "") return "-";
  if (Array.isArray(value)) {
    const formatted: string[] = value.map((item) => formatValue(item, t, dictionaryLabel, options, dictionaryCode)).filter((item) => item !== "-");
    return formatted.length > 0 ? formatted.join(", ") : "-";
  }
  if (typeof value === "boolean") return value ? t("values.boolean.true", "True") : t("values.boolean.false", "False");
  if (typeof value === "object") return JSON.stringify(value);
  const stringValue = String(value);
  if (dictionaryCode) return dictionaryLabel(dictionaryCode, stringValue, t(`dictionaries.${dictionaryCode}.${stringValue}`, stringValue));
  return options?.find((option) => option.value === stringValue)?.label ?? stringValue;
};

export const FederationOverviewShow = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const { result: record } = useShow({
    dataProviderName: "federation-learning-platform",
    meta: {
      tableName: "federation_overview_read_model_entity",
      idField: "federationId",
      label: t("resources.federation_overview.label", "Federation Overview"),
      aggregateRoute: "federation",
      queryRoute: "federationoverview",
      dataProviderName: "federation-learning-platform",
    },
  });

  return (
    <ShowView>
      <ShowViewHeader />
      <div className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle>{record?.federationId ?? t("resources.federation_overview.label", "Federation Overview")}</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.federationId.label", "Federation Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:federationId", { value: record?.federationId, record, resource: "federation-overview", field: "federationId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.federationId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.federationName.label", "Federation Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:federationName", { value: record?.federationName, record, resource: "federation-overview", field: "federationName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.federationName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.state.label", "State")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:state", { value: record?.state, record, resource: "federation-overview", field: "state", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.state, t, dictionaryLabel, [
                { label: t("resources.federation_overview.fields.state.options.Draft", "Draft"), value: "Draft" },
                { label: t("resources.federation_overview.fields.state.options.Active", "Active"), value: "Active" },
                { label: t("resources.federation_overview.fields.state.options.Suspended", "Suspended"), value: "Suspended" },
              ])}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.minimumParticipantCount.label", "Minimum Participant Count")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:minimumParticipantCount", { value: record?.minimumParticipantCount, record, resource: "federation-overview", field: "minimumParticipantCount", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.minimumParticipantCount, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.activeMemberCount.label", "Active Member Count")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:activeMemberCount", { value: record?.activeMemberCount, record, resource: "federation-overview", field: "activeMemberCount", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.activeMemberCount, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.pendingInvitationCount.label", "Pending Invitation Count")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:pendingInvitationCount", { value: record?.pendingInvitationCount, record, resource: "federation-overview", field: "pendingInvitationCount", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.pendingInvitationCount, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.activeRuntimeCount.label", "Active Runtime Count")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:activeRuntimeCount", { value: record?.activeRuntimeCount, record, resource: "federation-overview", field: "activeRuntimeCount", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.activeRuntimeCount, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.federation_overview.fields.activeTrainingJobCount.label", "Active Training Job Count")}</h4>
              {renderFieldOverride(frontendComposition, "field:federation-overview:display:activeTrainingJobCount", { value: record?.activeTrainingJobCount, record, resource: "federation-overview", field: "activeTrainingJobCount", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.activeTrainingJobCount, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
          </CardContent>
        </Card>
      </div>
    </ShowView>
  );
};
