import { CanAccess, useList, useResourceParams } from "@refinedev/core";
import {
  Activity,
  ArrowUpRight,
  Boxes,
  CheckCheck,
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  ClipboardList,
  Radio,
} from "lucide-react";
import { Link, useSearchParams } from "react-router";
import type { ReactElement } from "react";

const resource = "round_execution_catalog";
const names: Record<string, string> = {
  PlanReceived: "计划已接收",
  PlanAccepted: "计划已接受",
  PlanRejected: "计划被拒绝",
  Running: "执行中",
  StartFailed: "启动失败",
  Retried: "已重试",
  Completed: "训练完成",
  Failed: "执行失败",
  UpdateSubmitted: "更新已提交",
  RuntimeEngineReleased: "引擎已释放",
  RuntimeEngineReleaseHandled: "释放已处理",
};
const filters = [
  ["", "全部执行", ClipboardList],
  ["Running", "执行中", Activity],
  ["Failed", "执行失败", CircleAlert],
  ["StartFailed", "启动失败", CircleAlert],
] as const;
const control =
  "inline-flex items-center gap-2 rounded-md border px-3 py-2 text-sm hover:bg-muted disabled:opacity-40";
function useExecutions(state: string, page: number, size: number) {
  const { resource: definition } = useResourceParams({ resource });
  return useList({
    resource,
    meta: definition?.meta,
    dataProviderName: "federation-learning-runtime-agent",
    filters: state ? [{ field: "state", operator: "eq", value: state }] : [],
    pagination: { currentPage: page, pageSize: size },
    sorters: [
      { field: "receivedAt", order: "desc" },
      { field: "roundExecutionId", order: "asc" },
    ],
    queryOptions: { refetchInterval: 60000 },
  });
}
function Metric({
  item,
  active,
  choose,
}: {
  item: (typeof filters)[number];
  active: boolean;
  choose: () => void;
}) {
  const [state, title, Icon] = item;
  const { query, result } = useExecutions(state, 1, 1);
  return (
    <button
      aria-pressed={active}
      onClick={choose}
      className={
        "rounded-lg border p-4 text-left hover:bg-muted " +
        (active ? "border-primary/60 bg-primary/10" : "bg-card")
      }
    >
      <span className="flex items-center justify-between text-sm text-muted-foreground">
        {title}
        <Icon size={16} />
      </span>
      <strong className="mt-2 block text-2xl tabular-nums">
        {query.isSuccess ? result.total : "—"}
      </strong>
    </button>
  );
}
function Workbench() {
  const [params, set] = useSearchParams();
  const state = params.get("state") ?? "",
    page = Math.max(1, parseInt(params.get("page") ?? "1") || 1);
  const { query, result } = useExecutions(state, page, 10);
  return (
    <main className="mx-auto grid w-full min-w-0 max-w-screen-2xl gap-5 p-4 md:p-7">
      <header className="flex flex-wrap items-center justify-between gap-4 border-b pb-5">
        <div className="flex items-center gap-3">
          <span className="rounded-lg bg-primary p-3 text-primary-foreground">
            <Radio />
          </span>
          <div>
            <p className="text-xs text-muted-foreground">运行时代理控制台</p>
            <h1 className="text-2xl font-semibold">本地执行工作台</h1>
          </div>
        </div>
        <div className="flex flex-wrap gap-2"><Link className={control} to="?view=journal"><ClipboardList size={16}/>执行日志</Link><Link className={control} to="?view=resources">
          <Boxes size={16} />
          资源目录
        </Link></div>
      </header>
      <section className="grid grid-cols-2 gap-3 md:grid-cols-4">
        {filters.map((item) => (
          <Metric
            key={item[0]}
            item={item}
            active={state === item[0]}
            choose={() => set(item[0] ? { state: item[0] } : {})}
          />
        ))}
      </section>
      <div className="flex items-center justify-between">
        <h2 className="flex items-center gap-2 font-semibold">
          <CheckCheck size={18} className="text-primary" />
          机构执行记录
        </h2>
        <Link className="text-sm text-primary" to="/round-execution-catalog">
          明细与操作 →
        </Link>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-y bg-muted/50">
            <tr>
              {[
                "训练作业 / 轮次",
                "执行状态",
                "数据访问校验",
                "更新提交时间",
                "失败原因",
                "详情",
              ].map((t) => (
                <th key={t} className="whitespace-nowrap p-3">
                  {t}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {query.isSuccess &&
              result.data.map((r) => (
                <tr
                  className="border-b hover:bg-muted/40"
                  key={r.roundExecutionId}
                >
                  <td className="p-3">
                    <strong>第 {r.roundNumber ?? "—"} 轮</strong>
                    <small
                      className="block text-muted-foreground"
                      title={r.trainingJobId}
                    >
                      {r.trainingJobId}
                    </small>
                  </td>
                  <td className="p-3">
                    <span className="inline-block whitespace-nowrap rounded bg-muted px-2 py-1">
                      {names[r.state] ?? r.state}
                    </span>
                  </td>
                  <td className="p-3">
                    {r.datasetAccessValidated === true
                      ? "已通过"
                      : r.datasetAccessValidated === false
                        ? "未通过"
                        : "未记录"}
                  </td>
                  <td className="p-3">
                    {r.submittedAt?.replace("T", " ") ?? "未记录"}
                  </td>
                  <td className="max-w-56 break-words p-3">
                    {r.failureReason || r.rejectionReasons?.join("；") || "—"}
                  </td>
                  <td className="p-3">
                    <Link
                      aria-label="查看执行记录"
                      className="text-primary"
                      to={
                        "/round-execution-catalog/show/" +
                        encodeURIComponent(r.roundExecutionId)
                      }
                    >
                      <ArrowUpRight size={18} />
                    </Link>
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
      {query.isError ? (
        <button className={control} onClick={() => query.refetch()}>
          读取失败，重新查询
        </button>
      ) : query.isLoading ? (
        <p>正在读取…</p>
      ) : !result.data.length ? (
        <p className="py-6 text-center text-muted-foreground">
          当前没有符合条件的执行记录
        </p>
      ) : null}
      {query.isSuccess && (
        <footer className="flex items-center justify-between text-sm">
          <span>共 {result.total} 条执行记录</span>
          <div className="flex items-center gap-2">
            <button
              className={control}
              disabled={page <= 1}
              aria-label="上一页"
              onClick={() => set({ state, page: String(page - 1) })}
            >
              <ChevronLeft size={16} />
            </button>
            {page} / {Math.max(1, Math.ceil((result.total ?? 0) / 10))}
            <button
              className={control}
              disabled={page * 10 >= (result.total ?? 0)}
              aria-label="下一页"
              onClick={() => set({ state, page: String(page + 1) })}
            >
              <ChevronRight size={16} />
            </button>
          </div>
        </footer>
      )}
    </main>
  );
}
function ExecutionJournal() {
  const [params,set] = useSearchParams();
  const page=Math.max(1,parseInt(params.get("page") || "1")||1);
  const {result,query}=useExecutions("",page,8);
  const rows=result.data, row=rows.find(r=>r.roundExecutionId===params.get("execution")) ?? rows[0];
  const stages=[["receivedAt","收到执行计划"],["acceptedAt","接受计划"],["rejectedAt","拒绝计划"],["startedAt","启动本地训练"],["completedAt","完成本地训练"],["failedAt","执行失败"],["submittedAt","提交模型更新"]];
  return <main className="mx-auto grid w-full max-w-screen-xl gap-5 p-6">
    <header className="flex flex-wrap items-center justify-between gap-3 border-b pb-4"><div><p className="text-xs text-muted-foreground">运行时代理控制台 · 机构侧</p><h1 className="text-2xl font-semibold">本地执行日志</h1></div><Link className={control} to="/dashboard"><Radio size={16}/>执行工作台</Link></header>
    {query.isError ? <button onClick={()=>query.refetch()}>读取失败，重试</button> : !row ? <p>{query.isLoading?"正在读取…":"暂无本地执行记录"}</p> :
    <div className="grid gap-6 md:grid-cols-[minmax(12rem,1fr)_2fr]"><section><h2 className="mb-3 font-semibold">执行记录</h2>{rows.map(r=><button key={r.roundExecutionId} aria-pressed={r===row} className={"block w-full border-b p-2 text-left text-sm "+(r===row?"border-l-2 border-l-primary bg-muted":"")} onClick={()=>set({view:"journal",page:String(page),execution:r.roundExecutionId})}><strong>第 {r.roundNumber??"—"} 轮</strong> · {names[r.state]??r.state}<small className="block break-all text-muted-foreground">{r.trainingJobId}</small></button>)}
    <nav className="mt-3 flex items-center gap-3"><button className={control} aria-label="上一页" disabled={page<=1} onClick={()=>set({view:"journal",page:String(page-1)})}><ChevronLeft size={16}/></button>{page}<button className={control} aria-label="下一页" disabled={page*8>=(result.total??0)} onClick={()=>set({view:"journal",page:String(page+1)})}><ChevronRight size={16}/></button></nav></section>
    <section><h2 className="font-semibold">第 {row.roundNumber??"—"} 轮 · 执行时间线</h2><p className="mb-4 break-all text-sm text-muted-foreground">训练作业：{row.trainingJobId}</p>
    <ol>{stages.filter(([k])=>row[k]).sort(([a],[b])=>String(row[a]).localeCompare(String(row[b]))).map(([k,label])=><li key={k} className="relative ml-2 border-l pb-4 pl-5"><span className="absolute -left-1 top-2 size-2 rounded-full bg-primary"/><strong className="text-sm">{label}</strong><time className="block font-mono text-xs text-muted-foreground">{String(row[k]).replace("T"," ")}</time></li>)}</ol>
    {!stages.some(([k])=>row[k]) && <p>未记录阶段时间</p>}{row.failureReason && <p className="text-destructive">{row.failureReason}</p>}</section></div>}
  </main>;
}
export function ExecutionHome({ fallback }: { fallback: ReactElement }) {
  const [params] = useSearchParams();
  if (params.get("view") === "resources")
    return (
      <>
        <Link className={control} to="/dashboard">
          <Radio size={16} />
          返回执行工作台
        </Link>
        {fallback}
      </>
    );
  return (
    <CanAccess resource={resource} action="list" fallback={fallback}>
      {params.get("view")==="journal" ? <ExecutionJournal/> : <Workbench />}
    </CanAccess>
  );
}
