// Generated from config.json by the refine generator.
import { useParsed } from "@refinedev/core";
import { useTranslate } from "@refinedev/core";
import { useNavigate, useSearchParams } from "react-router";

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
import { ReactivateUserAccountCommandSchema, type ReactivateUserAccountCommandInput } from "@/contexts/domain/schemas";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const UserAccountCatalogReactivateUserAccount = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const defaultValues = {
    userAccountId: searchParams.get("userAccountId") ?? undefined,
    reason: searchParams.get("reason") ?? undefined,
  } as unknown as Partial<ReactivateUserAccountCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<ReactivateUserAccountCommandInput, ReactivateUserAccountCommandInput>({
    resource: "user_account_catalog",
    command: "reactivateUserAccount",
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
      resolver: zodResolver(ReactivateUserAccountCommandSchema) as never,
    },
  });

  async function onSubmit(values: ReactivateUserAccountCommandInput) {
    const result = await runFormBehavior<ReactivateUserAccountCommandInput>(
      frontendComposition,
      "behavior:user-account-catalog:reactivateUserAccount",
      {
      ...defaultValues,
      ...values,
      } as ReactivateUserAccountCommandInput,
      (payload) => onFinish(payload),
    );
    navigate("/user-account-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.user_account_catalog.commands.reactivateUserAccount.label", "Reactivate User Account")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("ReactivateUserAccount validation failed", errors))} className="space-y-8">
          {defaultValues.userAccountId !== undefined && defaultValues.userAccountId !== null && defaultValues.userAccountId !== "" ? (
            <input type="hidden" {...form.register("userAccountId" as never)} />
          ) : (
          <FormField
            control={form.control}
            name="userAccountId"
            rules={{ required: "User Account Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.user_account_catalog.commands.reactivateUserAccount.fields.userAccountId.label", "User Account Id")}</FormLabel>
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
                  placeholder={t("resources.user_account_catalog.commands.reactivateUserAccount.fields.userAccountId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"eq","value":"Deactivated"}]}
                  meta={{
                    idField: "userAccountId",
                    label: t("resources.user_account_catalog.commands.reactivateUserAccount.fields.userAccountId.label", "User Account Catalog"),
                    aggregateRoute: "useraccount",
                    queryRoute: "useraccountcatalog",
                    queryFields: ["state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          )}
          <FormField
            control={form.control}
            name="reason"
            rules={{ required: "Reason is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.user_account_catalog.commands.reactivateUserAccount.fields.reason.label", "Reason")}</FormLabel>
                <FormControl>
                  <Input
                    {...field}
                    value={field.value || ""}
                    placeholder={t("resources.user_account_catalog.commands.reactivateUserAccount.fields.reason.placeholder", "")}
                  />
                </FormControl>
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
