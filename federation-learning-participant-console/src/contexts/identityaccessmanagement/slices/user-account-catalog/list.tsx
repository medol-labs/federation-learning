// Generated from config.json by the refine generator.
import { useTable } from "@refinedev/react-table";
import { useNotification, useTranslate, type CrudFilter, type CrudSorting } from "@refinedev/core";
import { createColumnHelper } from "@tanstack/react-table";
import { Download } from "lucide-react";
import React from "react";

import { frontendComposition } from "@/app/composition/composition.resolved";
import { DataTableColumnHeader } from "@/components/data-table/data-table-column-header";
import { CommandButton } from "@/components/refine-ui/buttons/command";
import { ShowButton } from "@/components/refine-ui/buttons/show";
import { RefineDataTable } from "@/components/refine-ui/data-table/refine-data-table";
import { RowActionMenu } from "@/components/refine-ui/row-action-menu";
import {
  ListToolbar,
  ListView,
  ListViewHeader
} from "@/components/refine-ui/views/list-view";
import { Checkbox } from "@/components/ui/checkbox";
import { Button } from "@/components/ui/button";
import { requestDataExport, type DataExportColumn } from "@/lib/data-export";
import { useDictionaryTranslation } from "@/lib/dictionary-i18n";
import { renderFieldOverride, renderSlotExtensions } from "@/platform/composition";

type UserAccountCatalogRecord = {
  userAccountId: string;
  username: string;
  displayName?: string;
  contactEmail?: string;
  providerSubject?: string;
  userSource?: string;
  passwordHash?: string;
  active: boolean;
  state: "Active" | "Deactivated";
};

const normalizeWorkflowState = (value: unknown) =>
  String(value ?? "").replace(/[^A-Za-z0-9]/g, "").toLowerCase();

const isCommandVisible = (
  record: UserAccountCatalogRecord,
  enabledField?: string,
  stateField?: string,
  allowedStates: string[] = [],
) => {
  const row = record as Record<string, unknown>;
  if (enabledField && row[enabledField] === false) return false;
  if (allowedStates.length === 0) return true;
  if (!stateField) return false;
  const currentState = normalizeWorkflowState(row[stateField]);
  return allowedStates.map(normalizeWorkflowState).includes(currentState);
};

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

export const UserAccountCatalogList = () => {
  const t = useTranslate();
  const { open } = useNotification();
  const [isExporting, setIsExporting] = React.useState(false);
  const { dictionaryLabel } = useDictionaryTranslation();
  const columns = React.useMemo(() => {
    const columnHelper = createColumnHelper<UserAccountCatalogRecord>();
    return [
      columnHelper.display({
        id: "select",
        header: ({ table }) => (
          <Checkbox
            checked={table.getIsAllPageRowsSelected() || (table.getIsSomePageRowsSelected() && "indeterminate")}
            onCheckedChange={(value) => table.toggleAllPageRowsSelected(!!value)}
            aria-label={t("table.selectAll", "Select all")}
          />
        ),
        cell: ({ row }) => (
          <Checkbox
            checked={row.getIsSelected()}
            onCheckedChange={(value) => row.toggleSelected(!!value)}
            aria-label={t("table.selectRow", "Select row")}
          />
        ),
        size: 32,
        enableSorting: false,
        enableHiding: false,
      }),
      columnHelper.accessor("userAccountId", {
        id: "userAccountId",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.userAccountId.label", "User Account Id")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.userAccountId.label", "User Account Id"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:userAccountId",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "userAccountId",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("username", {
        id: "username",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.username.label", "Username")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.username.label", "Username"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:username",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "username",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("displayName", {
        id: "displayName",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.displayName.label", "Display Name")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.displayName.label", "Display Name"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:displayName",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "displayName",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("contactEmail", {
        id: "contactEmail",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.contactEmail.label", "Contact Email")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.contactEmail.label", "Contact Email"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:contactEmail",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "contactEmail",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("providerSubject", {
        id: "providerSubject",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.providerSubject.label", "Provider Subject")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.providerSubject.label", "Provider Subject"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:providerSubject",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "providerSubject",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("userSource", {
        id: "userSource",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.userSource.label", "User Source")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.userSource.label", "User Source"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:userSource",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "userSource",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("passwordHash", {
        id: "passwordHash",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.passwordHash.label", "Password Hash")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.passwordHash.label", "Password Hash"),
          variant: "text",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:passwordHash",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "passwordHash",
              view: "display",
              compact: true,
            },
          ) ?? String(getValue() ?? "-"),
      }),
      columnHelper.accessor("active", {
        id: "active",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.active.label", "Active")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.active.label", "Active"),
          variant: "boolean",
          filterOperator: "eq",
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:active",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "active",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel),
      }),
      columnHelper.accessor("state", {
        id: "state",
        header: ({ column }) => (
          <DataTableColumnHeader column={column} label={t("resources.user_account_catalog.fields.state.label", "State")} />
        ),
        enableSorting: true,
        enableColumnFilter: true,
        meta: {
          label: t("resources.user_account_catalog.fields.state.label", "State"),
          variant: "multiSelect",
          filterOperator: "inArray",
          options: [
            { label: t("resources.user_account_catalog.fields.state.options.Active", "Active"), value: "Active" },
            { label: t("resources.user_account_catalog.fields.state.options.Deactivated", "Deactivated"), value: "Deactivated" },
          ],
        },
        cell: ({ getValue, row }) =>
          renderFieldOverride<UserAccountCatalogRecord>(
            frontendComposition,
            "field:user-account-catalog:display:state",
            {
              value: getValue(),
              record: row.original,
              resource: "user-account-catalog",
              field: "state",
              view: "display",
              compact: true,
            },
          ) ?? formatValue(getValue(), t, dictionaryLabel, [
            { label: t("resources.user_account_catalog.fields.state.options.Active", "Active"), value: "Active" },
            { label: t("resources.user_account_catalog.fields.state.options.Deactivated", "Deactivated"), value: "Deactivated" },
          ]),
      }),
      columnHelper.display({
        id: "actions",
        header: t("table.actions", "Actions"),
        cell: ({ row }) => (
          <div className="flex gap-2">
            <RowActionMenu>
              {renderSlotExtensions<UserAccountCatalogRecord>(
                frontendComposition,
                "row-actions:user-account-catalog:list",
                "rowActions.before",
                { resource: "user-account-catalog", record: row.original },
              )}
                {isCommandVisible(row.original, "", "state", ["Active"]) && (
                  <CommandButton
                    variant="ghost"
                    command="generateUserAccountLoginPassword"
                    recordItemId={row.original.userAccountId}
                    size="sm"
                    query={{
                      userAccountId: row.original.userAccountId,
                    }}
                  />
                )}
                {isCommandVisible(row.original, "", "state", ["Deactivated"]) && (
                  <CommandButton
                    variant="ghost"
                    command="reactivateUserAccount"
                    recordItemId={row.original.userAccountId}
                    size="sm"
                    query={{
                      userAccountId: row.original.userAccountId,
                    }}
                  />
                )}
                {isCommandVisible(row.original, "", "state", ["Active"]) && (
                  <CommandButton
                    variant="ghost"
                    command="deactivateUserAccount"
                    recordItemId={row.original.userAccountId}
                    size="sm"
                    query={{
                      userAccountId: row.original.userAccountId,
                    }}
                  />
                )}
                {isCommandVisible(row.original, "", "state", ["Active"]) && (
                  <CommandButton
                    variant="ghost"
                    command="assignRoleToUser"
                    recordItemId={row.original.userAccountId}
                    size="sm"
                    query={{
                      userAccountId: row.original.userAccountId,
                    }}
                  />
                )}
              <ShowButton variant="ghost" recordItemId={row.original.userAccountId} size="sm" />
              {renderSlotExtensions<UserAccountCatalogRecord>(
                frontendComposition,
                "row-actions:user-account-catalog:list",
                "rowActions.after",
                { resource: "user-account-catalog", record: row.original },
              )}
            </RowActionMenu>
          </div>
        ),
        enableSorting: false,
        size: 32,
      }),
    ];
  }, [dictionaryLabel, t]);

  const table = useTable({
    columns,
    initialState: {
      columnPinning: { right: ["actions"], left: ["select"] },
    },
    getRowId: (row) => String(row.userAccountId),
    refineCoreProps: {
      dataProviderName: "federation-learning-runtime-agent",
      syncWithLocation: false,
      meta: {
        tableName: "user_account_catalog_read_model_entity",
        idField: "userAccountId",
        idFields: ["userAccountId"],
        queryFields: ["userAccountId","username","displayName","contactEmail","providerSubject","userSource","passwordHash","active","state"],
        label: t("resources.user_account_catalog.label", "User Account Catalog"),
        aggregateRoute: "useraccount",
        queryRoute: "useraccountcatalog",
        dataProviderName: "federation-learning-runtime-agent",
      },
    },
  });

  const handleExport = React.useCallback(async () => {
    setIsExporting(true);
    try {
      const tableState = table.reactTable.getState();
      const filters: CrudFilter[] = tableState.columnFilters.flatMap((filter) => {
        const currentFilter = filter as { id: string; operator?: string; value?: unknown };
        if (!currentFilter.operator) {
          return [];
        }
        return [{
          field: currentFilter.id,
          operator: currentFilter.operator,
          value: currentFilter.value,
        } as CrudFilter];
      });
      const sorters: CrudSorting = tableState.sorting.map((sort) => ({
        field: sort.id,
        order: sort.desc ? "desc" : "asc",
      }));
      const selectedIds = Object.entries(tableState.rowSelection)
        .filter(([, selected]) => selected)
        .map(([id]) => id);
      const exportFilters: CrudFilter[] = selectedIds.length > 0
        ? [...filters, { field: "userAccountId", operator: "in", value: selectedIds } as CrudFilter]
        : filters;
      const columns: DataExportColumn[] = table.reactTable
        .getAllLeafColumns()
        .filter((column) => column.getIsVisible())
        .filter((column) => !["select", "actions"].includes(column.id))
        .map((column) => ({
          field: column.id,
          label: String(column.columnDef.meta?.label ?? column.id),
          dictionaryCode: typeof column.columnDef.meta?.dictionaryCode === "string"
            ? column.columnDef.meta.dictionaryCode
            : undefined,
        }));
      const result = await requestDataExport({
        aggregateRoute: "useraccount",
        queryRoute: "useraccountcatalog",
        dataProviderName: "federation-learning-runtime-agent",
        filters: exportFilters,
        sorters,
        columns,
      });
      open?.({
        type: "success",
        message: result.kind === "job"
          ? t("dataExport.jobCreated", "Export job created")
          : t("dataExport.downloadStarted", "Export download started"),
        description: result.kind === "job" ? result.jobId : result.filename,
      });
    } catch (error) {
      open?.({
        type: "error",
        message: t("dataExport.failed", "Export failed"),
        description: error instanceof Error ? error.message : undefined,
      });
    } finally {
      setIsExporting(false);
    }
  }, [open, table, t]);


  return (
    <ListView>
      <ListViewHeader canCreate={false}>
        {renderSlotExtensions(frontendComposition, "toolbar:user-account-catalog:list", "toolbar.before", { resource: "user-account-catalog", table })}
        <CommandButton variant="default" command="registerUserAccount" />
        {renderSlotExtensions(frontendComposition, "toolbar:user-account-catalog:list", "toolbar.actions", { resource: "user-account-catalog", table })}
      </ListViewHeader>
      <RefineDataTable table={table} actionBar={
        null
      }>
        <ListToolbar
          table={table.reactTable}
          isQuerying={table.refineCore.tableQuery.isFetching}
          onQuery={() => table.refineCore.tableQuery.refetch()}
          leadingActions={
            <>
              <Button type="button" variant="outline" size="sm" onClick={handleExport} disabled={isExporting}>
                <Download className="size-4" />
                {isExporting
                  ? t("dataExport.exporting", "Exporting")
                  : Object.values(table.reactTable.getState().rowSelection).some(Boolean)
                    ? t("dataExport.exportSelected", "Export selected")
                    : t("dataExport.export", "Export")}
              </Button>
            </>
          }
        >
        </ListToolbar>
        {renderSlotExtensions(frontendComposition, "toolbar:user-account-catalog:list", "toolbar.after", { resource: "user-account-catalog", table })}
      </RefineDataTable>
    </ListView>
  );
};
