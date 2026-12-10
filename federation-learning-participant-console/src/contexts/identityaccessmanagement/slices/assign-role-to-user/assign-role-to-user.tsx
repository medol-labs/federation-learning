// Generated from config.json by the refine generator.
import { useParsed, useList } from "@refinedev/core";
import { useTranslate } from "@refinedev/core";
import { useEffect, useRef } from "react";
import { useNavigate, useSearchParams } from "react-router";
import type { Control } from "react-hook-form";
import { useFieldArray } from "react-hook-form";
import { Plus, Trash2 } from "lucide-react";

import {
  CreateView,
  CreateViewHeader,
} from "@/components/refine-ui/views/create-view";
import { frontendComposition } from "@/app/composition/composition.resolved";
import { Button } from "@/components/ui/button";
import {
  Form,
  FormControl,
  FormField,
  FormItem,
  FormLabel,
  FormMessage,
} from "@/components/ui/form";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { useCommandForm } from "@/hooks/command/useCommandForm";
import { runFormBehavior } from "@/platform/composition";
import { zodResolver } from "@hookform/resolvers/zod";
import { AssignRoleToUserCommandSchema, type AssignRoleToUserCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";
type ScalarArrayFieldProps = {
  control: Control<any>;
  name: string;
  label: string;
  required?: boolean;
  inputType?: string | null;
  itemDefaultValue: string | number | boolean;
  options?: Array<{ value: string; label: string }>;
};

function ScalarArrayField({
  control,
  name,
  label,
  required,
  inputType,
  itemDefaultValue,
  options,
}: ScalarArrayFieldProps) {
  const t = useTranslate();
  const optionItems = options ?? [];

  return (
    <FormField
      control={control}
      name={name as never}
      render={({ field }) => {
        const values = (Array.isArray(field.value) ? field.value : []) as Array<string | number | boolean>;

        return (
          <FormItem>
            <div className="flex items-center justify-between gap-2">
              <FormLabel required={required}>{label}</FormLabel>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => field.onChange([...values, itemDefaultValue])}
              >
                <Plus className="size-4" />
              </Button>
            </div>
            <div className="space-y-2">
              {values.map((value, index) => (
                <div key={index} className="flex items-center gap-2">
                  {optionItems.length > 0 ? (
                    <Select
                      value={value === undefined || value === null ? undefined : String(value)}
                      onValueChange={(nextValue) => {
                        const next = [...values];
                        next[index] = nextValue;
                        field.onChange(next);
                      }}
                    >
                      <SelectTrigger>
                        <SelectValue placeholder={t("form.placeholder.select", "Select")} />
                      </SelectTrigger>
                      <SelectContent>
                        {optionItems.map((option) => (
                          <SelectItem key={option.value} value={option.value}>
                            {option.label}
                          </SelectItem>
                        ))}
                      </SelectContent>
                    </Select>
                  ) : (
                  <Input
                    type={inputType ?? undefined}
                    value={typeof value === "boolean" ? String(value) : value ?? ""}
                    onChange={(event) => {
                      const next = [...values];
                      next[index] = inputType === "number"
                        ? Number(event.target.value)
                        : event.target.value;
                      field.onChange(next);
                    }}
                  />
                  )}
                  <Button
                    type="button"
                    variant="ghost"
                    size="icon"
                    onClick={() => field.onChange(values.filter((_, itemIndex) => itemIndex !== index))}
                  >
                    <Trash2 className="size-4" />
                  </Button>
                </div>
              ))}
            </div>
            <FormMessage />
          </FormItem>
        );
      }}
    />
  );
}

export const UserAccountCatalogAssignRoleToUser = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    userAccountId: searchParams.get("userAccountId") ?? undefined,
    roleCodes: [],
  } as unknown as Partial<AssignRoleToUserCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<AssignRoleToUserCommandInput, AssignRoleToUserCommandInput>({
    resource: "user_account_catalog",
    command: "assignRoleToUser",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-runtime-agent",
    queryDataProviderName: "federation-learning-runtime-agent",
    meta: {
      tableName: "user_account_catalog_read_model_entity",
      idField: "userAccountId",
      label: t("resources.user_account_catalog.label", "User Account Catalog"),
      aggregateRoute: "useraccount",
      queryRoute: "useraccountcatalog",
      dataProviderName: "federation-learning-runtime-agent",
    },
    queryMeta: {
      tableName: "user_account_catalog_read_model_entity",
      idField: "userAccountId",
      label: t("resources.user_account_catalog.label", "User Account Catalog"),
      aggregateRoute: "useraccount",
      queryRoute: "useraccountcatalog",
      dataProviderName: "federation-learning-runtime-agent",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(AssignRoleToUserCommandSchema) as never,
    },
  });
  const roleCodesTarget = form.watch("userAccountId" as never) as unknown;
  const roleCodesPreviousTarget = useRef(roleCodesTarget);
  const roleCodesHistory = useList<Record<string, unknown>>({
    resource: "user_role_assignment_catalog",
    dataProviderName: "federation-learning-runtime-agent",
    pagination: { mode: "off" },
    sorters: [{ field: "roleCode", order: "asc" }],
    filters: roleCodesTarget
      ? [{ field: "userAccountId", operator: "eq", value: roleCodesTarget }]
      : [],
    meta: {
      tableName: "user_role_assignment_catalog_read_model_entity",
      idField: "userAccountId",
      label: "User Role Assignment Catalog",
      aggregateRoute: "userroleassignment",
      queryRoute: "userroleassignmentcatalog",
      queryFields: ["userAccountId","roleCode"],
    },
    queryOptions: {
      enabled: Boolean(roleCodesTarget),
      placeholderData: () => undefined,
    },
  });

  useEffect(() => {
    const name = "roleCodes" as never;
    if (roleCodesPreviousTarget.current !== roleCodesTarget) {
      roleCodesPreviousTarget.current = roleCodesTarget;
      form.resetField(name, { defaultValue: [] as never });
    }
    if (!roleCodesTarget || form.getFieldState(name).isDirty) return;

    const current = form.getValues(name) as unknown;
    if (Array.isArray(current) && current.length > 0) return;

    const values = (roleCodesHistory.result.data ?? [])
      .filter((item) => String(item.userAccountId) === String(roleCodesTarget))
      .map((item) => item.roleCode)
      .filter((value): value is string => typeof value === "string" && value.trim().length > 0);
    if (values.length > 0) {
      form.resetField(name, { defaultValue: Array.from(new Set(values)) as never });
    }
  }, [roleCodesTarget, roleCodesHistory.result.data, form]);

  async function onSubmit(values: AssignRoleToUserCommandInput) {
    const result = await runFormBehavior<AssignRoleToUserCommandInput>(
      frontendComposition,
      "behavior:user-account-catalog:assignRoleToUser",
      {
      ...defaultValues,
      ...values,
      } as AssignRoleToUserCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/user-account-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.user_account_catalog.commands.assignRoleToUser.label", "Assign Role To User")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("AssignRoleToUser validation failed", errors))} className="space-y-8">
          <FormField
            control={form.control}
            name="userAccountId"
            rules={{ required: "User Account Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.user_account_catalog.commands.assignRoleToUser.fields.userAccountId.label", "User Account Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="user_account_catalog"
                  dataProviderName="federation-learning-runtime-agent"
                  optionLabel="username"
                  optionValue="userAccountId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.user_account_catalog.commands.assignRoleToUser.fields.userAccountId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Active"}]}
                  meta={{
                    idField: "userAccountId",
                    label: t("resources.user_account_catalog.commands.assignRoleToUser.fields.userAccountId.label", "User Account Catalog"),
                    aggregateRoute: "useraccount",
                    queryRoute: "useraccountcatalog",
                    queryFields: ["state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <FormField
            control={form.control}
            name="roleCodes"
            rules={{ required: "Role Codes is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.user_account_catalog.commands.assignRoleToUser.fields.roleCodes.label", "Role Codes")}</FormLabel>
                <ResourceMultiSelect
                  withFormControl
                  resource="role_catalog"
                  dataProviderName="federation-learning-runtime-agent"
                  optionLabel="roleName"
                  optionValue="roleCode"
                  value={Array.isArray(field.value) ? field.value : []}
                  onValueChange={field.onChange}
                  placeholder={t("resources.user_account_catalog.commands.assignRoleToUser.fields.roleCodes.placeholder", t("form.placeholder.select", "Select"))}
                  searchPlaceholder={t("resources.user_account_catalog.commands.assignRoleToUser.fields.roleCodes.placeholder.search", t("form.placeholder.search", "Search…"))}
                  meta={{
                    idField: "roleId",
                    label: t("resources.user_account_catalog.commands.assignRoleToUser.fields.roleCodes.label", "Role Catalog"),
                    aggregateRoute: "role",
                    queryRoute: "rolecatalog",
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          <div className="flex gap-2">
            <Button
              type="submit"
              disabled={form.formState.isSubmitting}
            >
              {form.formState.isSubmitting ? t("buttons.submitting", "Submitting...") : t("buttons.submit", "Submit")}
            </Button>
            <Button
              type="button"
              variant="outline"
              onClick={() => navigate(-1)}
            >
              {t("buttons.cancel", "Cancel")}
            </Button>
          </div>
        </form>
      </Form>
    </CreateView>
  );
};
