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
import { DownloadFileCommandSchema, type DownloadFileCommandInput } from "@/contexts/domain/schemas";
import { useFileDownload } from "@/components/download/file-download";
import { ResourceMultiSelect, ResourceSelect } from "@/components/refine-ui/form/resource-select";

export const UploadedFileCatalogDownloadFile = () => {
  const t = useTranslate();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { id } = useParsed();
  const { download } = useFileDownload();
  const defaultValues = {
    fileId: searchParams.get("fileId") ?? undefined,
  } as unknown as Partial<DownloadFileCommandInput>;

  const { refineCore: { onFinish }, ...form } = useCommandForm<DownloadFileCommandInput, DownloadFileCommandInput>({
    resource: "uploaded_file_catalog",
    command: "downloadFile",
    aggregateId: id?.toString(),
    redirect: "list",
    dataProviderName: "federation-learning-support",
    queryDataProviderName: "federation-learning-support",
    meta: {
      tableName: "uploaded_file_catalog_read_model_entity",
      idField: "fileId",
      label: t("resources.uploaded_file_catalog.label", "Uploaded File Catalog"),
      aggregateRoute: "uploadedfile",
      queryRoute: "uploadedfilecatalog",
      dataProviderName: "federation-learning-support",
    },
    queryMeta: {
      tableName: "uploaded_file_catalog_read_model_entity",
      idField: "fileId",
      label: t("resources.uploaded_file_catalog.label", "Uploaded File Catalog"),
      aggregateRoute: "uploadedfile",
      queryRoute: "uploadedfilecatalog",
      dataProviderName: "federation-learning-support",
    },
    formProps: {
      defaultValues,
      resolver: zodResolver(DownloadFileCommandSchema) as never,
    },
  });

  const downloadClientEffectOptions = {"uriField":"downloadUri","filenameField":"originalFileName","extensionFrom":"contentType"} as Record<string, string>;

  function readPath(value: unknown, path?: string): unknown {
    if (!path || !value || typeof value !== "object") return undefined;
    return path.split(".").reduce<unknown>((current, segment) => {
      if (!current || typeof current !== "object") return undefined;
      return (current as Record<string, unknown>)[segment];
    }, value);
  }

  function dataPath(path?: string): string | undefined {
    return path ? `data.${path}` : undefined;
  }

  function resolveDownloadUri(data: unknown) {
    const configured = readPath(data, downloadClientEffectOptions.uriField)
      ?? readPath(data, dataPath(downloadClientEffectOptions.uriField))
      ?? (downloadClientEffectOptions.uriField ? searchParams.get(downloadClientEffectOptions.uriField) : undefined);
    if (typeof configured === "string" && configured.trim()) return configured;

    const resultUri = findDownloadUri(data);
    if (resultUri) return resultUri;

    const searchKeys = Array.from(searchParams.keys());
    const uriKey = searchKeys.find((key) => {
      const normalized = key.toLowerCase();
      return normalized.endsWith("uri") || normalized.endsWith("url") || normalized.endsWith("location") || normalized.endsWith("path");
    });
    return uriKey ? searchParams.get(uriKey) : undefined;
  }

  function findDownloadUri(value: unknown): string | undefined {
    if (!value || typeof value !== "object") return undefined;
    const record = value as Record<string, unknown>;
    for (const [key, item] of Object.entries(record)) {
      const normalized = key.toLowerCase();
      if (
        typeof item === "string" &&
        item.trim().length > 0 &&
        (normalized.endsWith("uri") || normalized.endsWith("url") || normalized.endsWith("location") || normalized.endsWith("path"))
      ) {
        return item;
      }
    }
    return findDownloadUri(record.data);
  }

  function downloadFilename(values: DownloadFileCommandInput, result?: unknown) {
    const configured = readPath(result, downloadClientEffectOptions.filenameField)
      ?? readPath(result, dataPath(downloadClientEffectOptions.filenameField))
      ?? readPath(values, downloadClientEffectOptions.filenameField)
      ?? (downloadClientEffectOptions.filenameField ? searchParams.get(downloadClientEffectOptions.filenameField) : undefined);
    if (configured) {
      const configuredFormat = readPath(result, downloadClientEffectOptions.extensionFrom)
        ?? readPath(result, dataPath(downloadClientEffectOptions.extensionFrom))
        ?? readPath(values, downloadClientEffectOptions.extensionFrom)
        ?? (downloadClientEffectOptions.extensionFrom ? searchParams.get(downloadClientEffectOptions.extensionFrom) : undefined);
      const configuredName = safeFilenamePart(String(configured));
      const configuredExtension = extensionByFormat(String(configuredFormat ?? ""));
      return configuredExtension && !configuredName.endsWith(configuredExtension)
        ? `${configuredName}${configuredExtension}`
        : configuredName;
    }

    const format = searchParams.get("modelFormat") ?? searchParams.get("format");
    const extension = extensionByFormat(format);
    const name =
      searchParams.get("modelName") ??
      searchParams.get("name") ??
      String((values as Record<string, unknown>).modelName ?? (values as Record<string, unknown>).name ?? "uploaded-file-catalog");
    const version =
      searchParams.get("modelVersion") ??
      searchParams.get("version") ??
      String((values as Record<string, unknown>).modelVersion ?? (values as Record<string, unknown>).version ?? "");
    return [safeFilenamePart(name), safeFilenamePart(version)].filter(Boolean).join("-") + extension;
  }

  function extensionByFormat(format?: string | null) {
    const normalized = String(format ?? "").toUpperCase();
    if (normalized === "JSON") return ".json";
    if (normalized === "PYTORCH_STATE_DICT") return ".pt";
    if (normalized === "ONNX") return ".onnx";
    if (normalized === "CSV") return ".csv";
    return ".bin";
  }

  function safeFilenamePart(value: string) {
    return String(value || "download").replace(/[^A-Za-z0-9._-]+/gu, "-");
  }

  async function onSubmit(values: DownloadFileCommandInput) {
    const result = await runFormBehavior<DownloadFileCommandInput>(
      frontendComposition,
      "behavior:uploaded-file-catalog:downloadFile",
      {
      ...defaultValues,
      ...values,
      } as DownloadFileCommandInput,
      (payload) => onFinish(payload),
    );
    await download({
      uri: resolveDownloadUri(result),
      filename: downloadFilename(values, result),
    });
    navigate("/uploaded-file-catalog");
    return result;
  }

  return (
    <CreateView>
      <CreateViewHeader title={t("resources.uploaded_file_catalog.commands.downloadFile.label", "Download File")} />
      <Form {...form}>
        <form onSubmit={form.handleSubmit(onSubmit, (errors) => console.error("DownloadFile validation failed", errors))} className="space-y-8">
          {defaultValues.fileId !== undefined && defaultValues.fileId !== null && defaultValues.fileId !== "" ? (
            <input type="hidden" {...form.register("fileId" as never)} />
          ) : (
          <FormField
            control={form.control}
            name="fileId"
            rules={{ required: "File Id is required" }}
            render={({ field }) => (
              <FormItem>
                <FormLabel required>{t("resources.uploaded_file_catalog.commands.downloadFile.fields.fileId.label", "File Id")}</FormLabel>
                <ResourceSelect
                  withFormControl
                  resource="uploaded_file_catalog"
                  dataProviderName="federation-learning-support"
                  optionLabel="originalFileName"
                  optionValue="fileId"
                  value={field.value || ""}
                  onValueChange={(value) => {
                    field.onChange(value);
                  }}
                  placeholder={t("resources.uploaded_file_catalog.commands.downloadFile.fields.fileId.placeholder", t("form.placeholder.select", "Select"))}
                  filters={[{"field":"state","operator":"ne","value":"Discarded"},{"field":"state","operator":"ne","value":"Expired"},{"field":"state","operator":"in","value":["Available","Referenced"]}]}
                  meta={{
                    idField: "fileId",
                    label: t("resources.uploaded_file_catalog.commands.downloadFile.fields.fileId.label", "Uploaded File Catalog"),
                    aggregateRoute: "uploadedfile",
                    queryRoute: "uploadedfilecatalog",
                    queryFields: ["purpose","state"],
                  }}
                />
                <FormMessage />
              </FormItem>
            )}
          />
          )}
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
