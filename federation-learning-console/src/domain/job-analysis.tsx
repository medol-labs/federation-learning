import {
  CanAccess,
  useInfiniteList,
  useList,
  useResourceParams,
} from "@refinedev/core";
import { useEffect, useState, type ReactElement } from "react";
import { Link, useSearchParams } from "react-router";
import {
  ChartNoAxesColumn,
  Check,
  CircleMinus,
  List,
  Network,
  X,
} from "lucide-react";

const provider = "federation-learning-platform";
const eligibility = "training_participant_eligibility";
const jobResource = "training_job_dashboard";
const control =
  "inline-flex items-center gap-2 rounded-md border bg-background px-3 py-2 text-sm hover:bg-muted";
function useJobPage(page: number, job = "") {
  const { resource } = useResourceParams({ resource: jobResource });
  return useList({
    resource: jobResource,
    dataProviderName: provider,
    meta: resource?.meta,
    pagination: { currentPage: page, pageSize: job ? 1 : 12 },
    filters: job
      ? [{ field: "trainingJobId", operator: "eq", value: job }]
      : [],
    sorters: [{ field: "trainingJobId", order: "asc" }],
  });
}
function useAnalysisRows(name: string, job: string, sortField: string) {
  const { resource } = useResourceParams({ resource: name });
  const { query } = useInfiniteList({
    resource: name,
    dataProviderName: provider,
    meta: resource?.meta,
    pagination: { pageSize: 50 },
    filters: [{ field: "trainingJobId", operator: "eq", value: job }],
    sorters: [{ field: sortField, order: "asc" }],
    queryOptions: {
      getNextPageParam: (last, pages) =>
        pages.reduce((n, p) => n + p.data.length, 0) < (last.total ?? 0) &&
        last.data.length
          ? pages.length + 1
          : undefined,
    },
  });
  const { hasNextPage, isFetching, isError, fetchNextPage } = query;
  useEffect(() => {
    if (hasNextPage && !isFetching && !isError) void fetchNextPage();
  }, [hasNextPage, isFetching, isError, fetchNextPage]);
  return {
    rows: query.data?.pages.flatMap((p) => p.data) ?? [],
    loading: query.isLoading || hasNextPage,
    error: isError,
    retry: query.refetch,
  };
}
function Metric({ label, value }: { label: string; value: string | number }) {
  return (
    <div className="border-l-2 border-primary/50 pl-4">
      <dt className="text-sm text-muted-foreground">{label}</dt>
      <dd className="mt-1 text-2xl font-semibold tabular-nums">{value}</dd>
    </div>
  );
}
function Flag({ value }: { value: unknown }) {
  const Icon = value === true ? Check : value === false ? X : CircleMinus;
  const text = value === true ? "通过" : value === false ? "未通过" : "未记录";
  return (
    <span
      className={
        "inline-flex items-center gap-1 whitespace-nowrap text-xs " +
        (value === true
          ? "text-primary"
          : value === false
            ? "text-destructive"
            : "text-muted-foreground")
      }
    >
      <Icon size={14} />
      {text}
    </span>
  );
}
function JobPicker() {
  const [page, setPage] = useState(1);
  const { result, query } = useJobPage(page);
  return (
    <section>
      <h2 className="mb-3 font-semibold">选择训练作业</h2>
      {query.isError ? (
        <button className={control} onClick={() => query.refetch()}>
          读取失败，重试
        </button>
      ) : query.isLoading ? (
        "正在读取…"
      ) : !result.data.length ? (
        "暂无训练作业"
      ) : (
        result.data.map((r) => (
          <Link
            key={r.trainingJobId}
            to={"?job=" + encodeURIComponent(r.trainingJobId)}
            className="flex flex-wrap justify-between gap-2 border-b py-3 text-sm hover:bg-muted/40"
          >
            <span>
              {r.objective || r.trainingJobId}
              <small className="block text-muted-foreground">
                {r.trainingJobId}
              </small>
            </span>
            <span className="text-primary">{r.federationName} →</span>
          </Link>
        ))
      )}
      {(page > 1 || (result.total ?? 0) > 12) && (
        <div className="mt-3 flex gap-2">
          <button
            className={control}
            disabled={page === 1}
            onClick={() => setPage(page - 1)}
          >
            上一页
          </button>
          <button
            className={control}
            disabled={page * 12 >= (result.total ?? 0)}
            onClick={() => setPage(page + 1)}
          >
            下一页
          </button>
        </div>
      )}
    </section>
  );
}
const checks = [
  ["身份", "runtimeIdentityActive"],
  ["连接", "runtimeConnectionEstablished"],
  ["运行能力", "runtimeCapabilitySatisfied"],
  ["健康", "runtimeHealthy"],
  ["数据授权", "datasetApprovedForTraining"],
  ["特征", "schemaCompatible"],
  ["标签", "labelCompatible"],
] as const;
function Readiness({ job }: { job: string }) {
  const { rows, loading, error, retry } = useAnalysisRows(
    eligibility,
    job,
    "organizationId",
  );
  const [blocked, setBlocked] = useState(false);
  if (error)
    return (
      <button className={control} onClick={() => retry()}>
        资格记录读取失败，重试
      </button>
    );
  if (loading || !rows.length)
    return <p>{loading ? "正在读取资格记录…" : "该作业暂无参与资格记录。"}</p>;
  const counts = [...new Set(rows.map((r) => r.eligibleRuntimeCount))];
  const eligible =
    counts.length === 1 && Number.isInteger(counts[0])
      ? counts[0]
      : rows.every(
            (r) =>
              typeof r.eligible === "boolean" && (!r.eligible || r.runtimeId),
          )
        ? new Set(
            rows
              .filter((r) => r.eligible === true && r.runtimeId)
              .map((r) => r.runtimeId),
          ).size
        : null;
  const thresholds = [...new Set(rows.map((r) => r.minimumNodesPerRound))];
  const min =
    thresholds.length === 1 && Number.isInteger(thresholds[0])
      ? thresholds[0]
      : null;
  const candidates = rows.filter((r) => r.organizationId || r.runtimeId);
  const visible = blocked
    ? candidates.filter((r) => r.eligible === false)
    : candidates;
  return (
    <>
      <dl className="grid grid-cols-2 gap-5 border-y py-5 sm:grid-cols-3">
        <Metric label="可入选运行时" value={eligible ?? "未确定"} />
        <Metric label="每轮最低节点数" value={min ?? "未确定"} />
        <Metric
          label="节点缺口"
          value={
            min == null || eligible == null
              ? "未确定"
              : Math.max(0, min - eligible)
          }
        />
      </dl>
      <div className="flex items-center justify-between">
        <h2 className="font-semibold">参与资格核查</h2>
        <label className="flex items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={blocked}
            onChange={(e) => setBlocked(e.target.checked)}
          />
          仅看未就绪
        </label>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-y bg-muted/50">
            <tr>
              {[
                "机构 / 数据集",
                ...checks.map((c) => c[0]),
                "入选资格",
                "原因 / 下一步",
              ].map((t) => (
                <th key={t} className="whitespace-nowrap p-2">
                  {t}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visible.map((r) => (
              <tr
                key={[r.organizationId, r.runtimeId, r.datasetId].join(":")}
                className="border-b"
              >
                <td className="p-2">
                  <strong>{r.organizationName || r.organizationId}</strong>
                  <small className="block text-muted-foreground">
                    {r.datasetName || r.runtimeId || "未绑定"}
                  </small>
                </td>
                {checks.map(([, k]) => (
                  <td key={k} className="p-2">
                    <Flag value={r[k]} />
                  </td>
                ))}
                <td className="p-2">
                  <Flag value={r.eligible} />
                </td>
                <td className="min-w-36 p-2">
                  {r.ineligibleReasons?.join("；") ||
                    r.eligibilityReason ||
                    "—"}
                  <small className="block text-muted-foreground">
                    {r.nextRequiredAction}
                  </small>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {!visible.length && (
          <p className="py-4 text-muted-foreground">
            {candidates.length
              ? "没有明确标记为未就绪的记录。"
              : "该作业尚无机构级资格明细。"}
          </p>
        )}
      </div>
    </>
  );
}
export function EligibilityPage({ fallback }: { fallback: ReactElement }) {
  const [params] = useSearchParams();
  const job = params.get("job") || "";
  if (params.get("view") === "list")
    return (
      <>
        <Link className={control} to="?">
          <Network size={16} />
          参与方就绪分析
        </Link>
        {fallback}
      </>
    );
  return (
    <main className="mx-auto grid w-full min-w-0 max-w-screen-2xl gap-5 p-4 md:p-7">
      <header className="flex flex-wrap items-center justify-between gap-3 border-b pb-4">
        <h1 className="flex items-center gap-3 text-2xl font-semibold">
          <Network className="text-primary" />
          参与方就绪分析
        </h1>
        <Link className={control} to="?view=list">
          <List size={16} />
          明细与操作
        </Link>
      </header>
      {job ? (
        <>
          <div className="flex flex-wrap items-center gap-3 break-all text-sm">
            训练作业：{job}
            <Link className={control} to="?">
              切换作业
            </Link>
          </div>
          <Readiness key={job} job={job} />
        </>
      ) : (
        <CanAccess resource={jobResource} action="list">
          <JobPicker />
        </CanAccess>
      )}
    </main>
  );
}
function LiftChart({ job, globalOnly }: { job: string; globalOnly: boolean }) {
  const { rows, loading, error, retry } = useAnalysisRows(
    "personalized_model_catalog",
    job,
    "personalizedModelId",
  );
  const [roundChoice, setRound] = useState(""),
    [metricChoice, setMetric] = useState("");
  if (error)
    return (
      <button className={control} onClick={() => retry()}>
        模型记录读取失败，重试
      </button>
    );
  if (loading || !rows.length)
    return (
      <p className="py-5 text-muted-foreground">
        {loading
          ? "正在读取机构模型…"
          : globalOnly
            ? "本作业未启用个性化。"
            : "暂无机构个性化模型或评价记录。"}
      </p>
    );
  const rounds = [...new Set(rows.map((r) => r.roundNumber))].sort(
    (a, b) => b - a,
  );
  const round = rounds.find((r) => String(r) === roundChoice) ?? rounds[0];
  const inRound = rows.filter((r) => r.roundNumber === round),
    metrics = [
      ...new Set(
        inRound.map((r) => String(r.personalizationMetric || "未记录指标名称")),
      ),
    ];
  const metric = metrics.includes(metricChoice) ? metricChoice : metrics[0];
  const bars = inRound
    .filter(
      (r) => String(r.personalizationMetric || "未记录指标名称") === metric,
    )
    .map((r) => {
      const raw = r.personalizationLift;
      const n = raw != null && String(raw).trim() !== "" ? Number(raw) : NaN;
      return { r, n: Number.isFinite(n) ? n : null };
    })
    .sort((a, b) => (b.n ?? -Infinity) - (a.n ?? -Infinity));
  const scale = Math.max(0, ...bars.map((b) => Math.abs(b.n ?? 0)));
  return (
    <section className="grid gap-4">
      <div className="flex flex-wrap items-center gap-3">
        <h2 className="mr-auto flex items-center gap-2 font-semibold">
          <ChartNoAxesColumn size={18} className="text-primary" />
          机构个性化增益
        </h2>
        <select
          aria-label="训练轮次"
          className={control}
          value={String(round)}
          onChange={(e) => setRound(e.target.value)}
        >
          {rounds.map((n) => (
            <option key={n} value={n}>
              第 {n} 轮
            </option>
          ))}
        </select>
        <select
          aria-label="评价指标"
          className={control}
          value={metric}
          onChange={(e) => setMetric(e.target.value)}
        >
          {metrics.map((m) => (
            <option key={m}>{m}</option>
          ))}
        </select>
      </div>
      <p className="text-sm text-muted-foreground">
        {bars.length} 条模型记录 · {bars.filter((b) => b.n === null).length}{" "}
        条未记录增益
      </p>
      {bars.map(({ r, n }) => (
        <div
          key={r.personalizedModelId}
          className="grid items-center gap-3 border-b py-2 sm:grid-cols-[minmax(10rem,1fr)_2fr_6rem]"
        >
          <Link
            className="break-all text-sm hover:text-primary"
            to={
              "/personalized-model-catalog/show/" +
              encodeURIComponent(r.personalizedModelId)
            }
          >
            {r.runtimeId || r.personalizationTargetId}
          </Link>
          <div aria-hidden className="relative h-5 bg-muted/50">
            <i className="absolute left-1/2 h-full border-l border-muted-foreground" />
            {n !== null && n !== 0 && (
              <i
                className={
                  "absolute top-1 h-3 " +
                  (n > 0
                    ? "left-1/2 bg-primary"
                    : "right-1/2 bg-destructive/75")
                }
                style={{ width: (Math.abs(n) / scale) * 50 + "%" }}
              />
            )}
          </div>
          <span className="text-right text-sm tabular-nums">
            {n === null ? "未记录" : n > 0 ? "+" + n : n}
          </span>
        </div>
      ))}
    </section>
  );
}
export function PersonalizationAnalysis({ job }: { job: string }) {
  const { query, result } = useJobPage(1, job);
  if (query.isLoading) return <p>正在读取作业配置…</p>;
  if (query.isError || !result.data[0]) return <p>无法读取作业配置。</p>;
  return (
    <LiftChart
      key={job}
      job={job}
      globalOnly={result.data[0].personalizationMode === "GLOBAL_ONLY"}
    />
  );
}
