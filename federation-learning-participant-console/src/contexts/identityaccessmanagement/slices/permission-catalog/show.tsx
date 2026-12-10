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

export const PermissionCatalogShow = () => {
  const t = useTranslate();
  const { dictionaryLabel } = useDictionaryTranslation();
  const { result: record } = useShow({
    dataProviderName: "federation-learning-runtime-agent",
    meta: {
      tableName: "permission_catalog_read_model_entity",
      idField: "permissionId",
      label: t("resources.permission_catalog.label", "Permission Catalog"),
      aggregateRoute: "permission",
      queryRoute: "permissioncatalog",
      dataProviderName: "federation-learning-runtime-agent",
    },
  });

  return (
    <ShowView>
      <ShowViewHeader />
      <div className="space-y-6">
        <Card>
          <CardHeader>
            <CardTitle>{record?.permissionId ?? t("resources.permission_catalog.label", "Permission Catalog")}</CardTitle>
          </CardHeader>
          <CardContent className="space-y-4">
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.permission_catalog.fields.permissionId.label", "Permission Id")}</h4>
              {renderFieldOverride(frontendComposition, "field:permission-catalog:display:permissionId", { value: record?.permissionId, record, resource: "permission-catalog", field: "permissionId", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.permissionId, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.permission_catalog.fields.permissionCode.label", "Permission Code")}</h4>
              {renderFieldOverride(frontendComposition, "field:permission-catalog:display:permissionCode", { value: record?.permissionCode, record, resource: "permission-catalog", field: "permissionCode", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.permissionCode, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.permission_catalog.fields.permissionName.label", "Permission Name")}</h4>
              {renderFieldOverride(frontendComposition, "field:permission-catalog:display:permissionName", { value: record?.permissionName, record, resource: "permission-catalog", field: "permissionName", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.permissionName, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
            <div>
              <h4 className="mb-2 text-sm font-medium">{t("resources.permission_catalog.fields.description.label", "Description")}</h4>
              {renderFieldOverride(frontendComposition, "field:permission-catalog:display:description", { value: record?.description, record, resource: "permission-catalog", field: "description", view: "display" }) ?? <p className="text-sm text-muted-foreground">{formatValue(record?.description, t, dictionaryLabel, undefined)}</p>}
            </div>
            <Separator />
          </CardContent>
        </Card>
      </div>
    </ShowView>
  );
};
