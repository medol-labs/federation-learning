import { CanAccess, useCreate, useList, useResourceParams } from "@refinedev/core";
import { PersonalizationAnalysis } from "./job-analysis";
import { Link, useSearchParams } from "react-router";
import {
  Activity,
  Boxes,
  ChevronLeft,
  ChevronRight,
  Layers3,
  List,
  Network,
  RefreshCw,
} from "lucide-react";
import { useState } from "react";
import { Bar, BarChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";

const jobs = "training-job-dashboard";
const rounds = "training-round-progress";
const models = "personalized-model-catalog";
const monitorPath = "/analytics/round-monitor";
const eligibilityPath = "/analytics/participant-readiness";
const overviewPaths = {
  [jobs]: "/analytics/training",
  [rounds]: "/analytics/rounds",
  [models]: "/analytics/models",
} as const;
export { eligibilityPath, monitorPath, overviewPaths };
const boards = {
  [jobs]: {
    title: "训练任务总览",
    tab: "训练任务",
    unit: "项任务",
    states: ["Running", "Paused", "Completed"],
  },
  [rounds]: {
    title: "轮次执行监控",
    tab: "训练轮次",
    unit: "个轮次",
    states: ["CollectingUpdates", "Completed", "Failed"],
  },
  [models]: { title: "模型与训练结果", tab: "模型结果", unit: "条个性化模型记录", states: [] },
};
type Board = keyof typeof boards;
const labels: Record<string, string> = {
  Running: "运行中",
  Paused: "已暂停",
  Completed: "已完成",
  Failed: "失败",
  CollectingUpdates: "收集更新",
  Submitted: "已提交",
  Draft: "草稿",
  Canceled: "已取消",
  ParticipantsSelected: "已选点",
  Aggregating: "聚合中",
  EvaluatingGlobalModel: "全局评估中",
};
const columns: Record<Board, [string, string][]> = {
  [jobs]: [
    ["objective", "任务目标"],
    ["federationName", "联邦"],
    ["state", "状态"],
    ["currentRoundNumber", "当前轮次"],
    ["aggregationAlgorithm", "聚合算法"],
    ["blockedReason", "阻塞原因"],
  ],
  [rounds]: [
    ["trainingJobObjective", "任务目标"],
    ["roundNumber", "轮次"],
    ["state", "状态"],
    ["selectedRuntimeCount", "入选节点"],
    ["submittedModelUpdateCount", "提交更新"],
    ["acceptedModelUpdateCount", "接受更新"],
    ["rejectedUpdateCount", "拒绝更新"],
  ],
  [models]: [
    ["trainingJobId", "训练作业"],
    ["roundNumber", "轮次"],
    ["runtimeId", "归属节点"],
    ["personalizationMode", "个性化模式"],
    ["personalizedAccuracy", "个性化准确率"],
    ["personalizationLift", "个性化增益"],
  ],
};
const button =
  "inline-flex items-center gap-2 rounded border px-3 py-2 text-sm hover:bg-muted disabled:opacity-40";
function useRows(
  board: Board,
  page: number,
  size: number,
  state: string,
  job: string,
) {
  const resource = board.replaceAll("-", "_");
  const { resource: definition } = useResourceParams({ resource });
  return useList({
    queryOptions: { refetchInterval: 60000 },
    resource,
    meta: definition?.meta,
    dataProviderName: "federation-learning-platform",
    pagination: { currentPage: page, pageSize: size },
    filters: [
      ...(state
        ? [{ field: "state", operator: "eq" as const, value: state }]
        : []),
      ...(job
        ? [{ field: "trainingJobId", operator: "eq" as const, value: job }]
        : []),
    ],
    sorters: [
      {
        field: board === jobs ? "trainingJobId" : "roundNumber",
        order: board === jobs ? "asc" : "desc",
      },
      ...(board === jobs
        ? []
        : [
            {
              field: board === rounds ? "roundId" : "personalizedModelId",
              order: "asc" as const,
            },
          ]),
    ],
  });
}
function Count({
  board,
  state,
  job,
  active,
  onClick,
}: {
  board: Board;
  state: string;
  job: string;
  active: boolean;
  onClick: () => void;
}) {
  const { query, result } = useRows(board, 1, 1, state, job);
  return (
    <button
      aria-pressed={active}
      onClick={onClick}
      className={
        "rounded-lg border px-4 py-4 text-left transition-colors hover:bg-muted " +
        (active ? "border-primary/60 bg-primary/10" : "border-border bg-card")
      }
    >
      <span className="block text-sm text-muted-foreground">
        {labels[state] || "全部"}
      </span>
      <strong
        className="text-2xl tabular-nums"
        title={query.isError ? "统计读取失败" : undefined}
      >
        {query.isSuccess ? result.total : "—"}
      </strong>
    </button>
  );
}
export function RoundMonitor() {
  const [params, set] = useSearchParams();
  const job = params.get("job") || "";
  const page = Math.max(1, parseInt(params.get("page") || "1") || 1);
  const pick = useRows(jobs, job ? 1 : page, job ? 1 : 12, "", job);
  const selection = pick.result.data[0];
  function navigate(nextJob: string, nextPage = 1) {
    set({...(nextJob ? {job: nextJob} : {}), page: String(nextPage)});
  }
  return <main className="mx-auto grid w-full max-w-screen-xl gap-5 p-6">
    <header className="flex flex-wrap items-center justify-between gap-3 border-b pb-4">
      <div><p className="text-xs text-muted-foreground">联邦学习平台 · 训练编排</p><h1 className="text-2xl font-semibold">跨机构训练监控</h1></div>
      <Link className={button} to={overviewPaths[rounds]+(job ? "?job="+encodeURIComponent(job) : "")}><List size={16}/>轮次统计</Link>
    </header>
    {!job ? <section><h2 className="mb-2 font-semibold">选择训练作业</h2>
      {pick.result.data.map(r => <button key={r.trainingJobId} className="block w-full border-b py-3 text-left hover:bg-muted" onClick={()=>navigate(r.trainingJobId)}>{r.objective || r.trainingJobId}<small className="block text-muted-foreground">{r.trainingJobId}</small></button>)}
      {pick.query.isError ? "作业读取失败" : pick.query.isLoading ? "正在读取…" : !pick.result.total ? "暂无作业" : ""}
      <Pager page={page} total={pick.result.total ?? 0} move={p=>navigate("",p)}/>
    </section> : <>
      <div><button className={button} onClick={()=>navigate("")}>切换作业</button><h2 className="mt-3 font-semibold">{selection?.objective || "训练作业"}</h2><small className="break-all text-muted-foreground">{job}</small></div>
      <RoundChart job={job} page={page} move={p=>navigate(job,p)}/>
    </>}
  </main>;
}
function Pager({page,total,move}:{page:number;total:number;move:(p:number)=>void}) {
  return <nav className="flex items-center gap-3 text-sm"><button className={button} aria-label="上一页" disabled={page<=1} onClick={()=>move(page-1)}><ChevronLeft size={16}/></button>{page} / {Math.max(1,Math.ceil(total/12))}<button className={button} aria-label="下一页" disabled={page*12>=total} onClick={()=>move(page+1)}><ChevronRight size={16}/></button></nav>;
}
function RoundChart({job,page,move}:{job:string;page:number;move:(p:number)=>void}) {
  const {result,query}=useRows(rounds,page,12,"",job);
  const series=[["selectedRuntimeCount","入选节点","#496486"],["submittedModelUpdateCount","已提交","#50a69b"],["acceptedModelUpdateCount","已接受","#176b55"],["rejectedUpdateCount","已拒绝","#b45c3a"]];
  if(query.isError) return <button className={button} onClick={()=>query.refetch()}>轮次读取失败，重试</button>;
  if(query.isLoading || !result.data.length) return <p>{query.isLoading?"正在读取…":"此作业暂无轮次记录"}</p>;
  return <section className="grid min-w-0 gap-4 border-t pt-4"><h2 className="font-semibold">各轮参与规模与更新接收</h2>
    <div className="h-64"><ResponsiveContainer><BarChart data={[...result.data].sort((a,b)=>a.roundNumber-b.roundNumber)}><CartesianGrid vertical={false} strokeDasharray="3 4"/><XAxis dataKey="roundNumber" tickFormatter={v=>"第 "+v+" 轮"}/><YAxis allowDecimals={false}/><Tooltip/><Legend/>{series.map(([key,name,color])=><Bar key={key} dataKey={key} name={name} fill={color} maxBarSize={36} isAnimationActive={false}/>)}</BarChart></ResponsiveContainer></div>
    <div className="overflow-x-auto"><table className="w-full text-left text-sm"><thead className="bg-muted"><tr>{["轮次","状态",...series.map(s=>s[1])].map(h=><th key={h} className="p-2">{h}</th>)}</tr></thead><tbody>{result.data.map(r=><tr key={r.roundNumber} className="border-b">{[r.roundNumber,labels[r.state]??r.state,...series.map(([k])=>r[k])].map((v,i)=><td className="p-2" key={i}>{v??"—"}</td>)}</tr>)}</tbody></table></div>
    <AccuracyChart rows={result.data}/>
    <EvaluationTable rows={result.data} refresh={() => query.refetch()} />
    <Pager page={page} total={result.total??0} move={move}/></section>;
}
function EvaluationTable({rows, refresh}:{rows:Record<string,any>[]; refresh:()=>void}) {
  const { mutate, mutation } = useCreate();
  return <div className="overflow-x-auto">
    <table className="w-full text-left text-sm">
      <caption className="py-2 text-left font-semibold">模型评估与选优</caption>
      <thead><tr>{["轮次","验证样本","指标","最佳轮次","评估结果"].map(h=><th className="p-2" key={h}>{h}</th>)}</tr></thead>
      <tbody>{rows.map(row => {
        let metrics = row.evaluationMetrics;
        if (typeof metrics === "string") {
          try { metrics = JSON.parse(metrics); } catch { metrics = null; }
        }
        const observations: { metricCode:string; metricValue:number|null }[] = metrics?.observations ?? [];
        return <tr className="border-t align-top" key={row.roundId}>
          <td className="p-2">{row.roundNumber}</td>
          <td className="p-2">{row.evaluatedSampleCount ?? "-"}</td>
          <td className="p-2"><div className="flex flex-wrap gap-x-3 tabular-nums">
            {observations.filter(m=>m.metricCode!=="NON_DEGENERATE").map(m=>
              <span key={m.metricCode}>{m.metricCode}: {m.metricValue == null ? "-" : Number(m.metricValue).toFixed(3)}</span>)}
          </div></td>
          <td className="p-2">{row.bestIteration ?? "-"}</td>
          <td className="max-w-xs break-words p-2">
            {row.failureReason || row.stopReason || labels[row.state] || row.state}
            {row.nextAction === "RetryGlobalModelEvaluation" &&
              <CanAccess resource="retry_global_model_evaluation" action="execute">
                <button className={button} disabled={mutation.isPending} onClick={()=>mutate({
                  resource:"training_round_progress", dataProviderName:"federation-learning-platform",
                  meta:{aggregateRoute:"traininground",command:"retryGlobalModelEvaluation"},
                  values:{trainingJobId:row.trainingJobId, roundId:row.roundId},
                }, {onSuccess:()=>{refresh(); window.setTimeout(refresh, 2000)}})}>
                  <RefreshCw size={14}/>重试评估
                </button>
              </CanAccess>}
          </td>
        </tr>;
      })}</tbody>
    </table>
  </div>;
}
function AccuracyChart({rows}:{rows:Record<string,any>[]}) {
  const data=rows.map(row=>{
    const raw=row.globalAccuracy;
    const n=typeof raw==="number" || (typeof raw==="string" && raw.trim()!=="") ? Number(raw) : NaN;
    return {round:Number(row.roundNumber),accuracy:Number.isFinite(n) && n>=0 && n<=1 ? n*100 : null};
  }).sort((a,b)=>a.round-b.round);
  return <section className="min-w-0 border-t pt-4">
    <h2 className="font-semibold">全局模型验证准确率</h2>
    <p className="mt-1 text-sm text-muted-foreground">第 {data[0].round} 至 {data[data.length-1].round} 轮</p>
    {data.some(r=>r.accuracy!==null) ? <div className="mt-3 h-56"><ResponsiveContainer>
      <LineChart data={data} margin={{top:12,right:24,left:0,bottom:0}}>
        <CartesianGrid vertical={false} strokeDasharray="3 4"/><XAxis dataKey="round" tickFormatter={v=>"第 "+v+" 轮"}/>
        <YAxis domain={[0,100]} unit="%"/><Tooltip labelFormatter={v=>"第 "+v+" 轮"} formatter={v=>Number(v).toFixed(2)+"%"}/>
        <Line dataKey="accuracy" name="全局模型验证准确率" stroke="#176b55" strokeWidth={2} dot={{r:4}} label={{position:"top",formatter:(v:unknown)=>typeof v==="number"?Number(v.toFixed(2))+"%":""}} connectNulls={false} isAnimationActive={false}/>
      </LineChart></ResponsiveContainer></div> : <p className="py-6 text-sm text-muted-foreground">当前轮次尚无验证准确率记录。</p>}
  </section>;
}
function ResultSummary({ job }: { job: string }) {
  const { result, query } = useRows(jobs, 1, 1, "", job);
  const row = result.data[0];
  return (
    <section className="border-y py-4">
      <h2 className="mb-3 font-semibold">作业结果 · {row?.objective ?? job}</h2>
      {query.isSuccess && row ? (
        <dl className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[
            ["最终模型", "finalModelId"],
            ["全局准确率", "globalAccuracy"],
            ["个性化模型数", "personalizedModelCount"],
            ["平均个性化增益", "meanPersonalizationLift"],
          ].map(([l, k]) => (
            <div key={k}>
              <dt className="text-xs text-muted-foreground">{l}</dt>
              <dd className="mt-1 break-all font-medium">
                {row[k] ?? "未记录"}
              </dd>
            </div>
          ))}
        </dl>
      ) : (
        <p>{query.isLoading ? "读取中…" : "暂无可用作业结果"}</p>
      )}
    </section>
  );
}
function RoundMetrics({ job }: { job: string }) {
  const [page, setPage] = useState(1);
  const { query, result } = useRows(rounds, page, 8, "", job);
  return (
    <section className="border-b pb-4">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="font-semibold">各轮全局评估</h2>
        {(page > 1 || (result.total ?? 0) > 8) && (
          <div className="flex items-center gap-2">
            <button
              className={button}
              aria-label="上一组轮次"
              disabled={page <= 1}
              onClick={() => setPage(page - 1)}
            >
              <ChevronLeft size={16} />
            </button>
            {page}
            <button
              className={button}
              aria-label="下一组轮次"
              disabled={page * 8 >= (result.total ?? 0)}
              onClick={() => setPage(page + 1)}
            >
              <ChevronRight size={16} />
            </button>
          </div>
        )}
      </div>
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
        {query.isSuccess &&
          result.data.map((r) => (
            <div key={r.roundId} className="border-l-2 border-primary/50 pl-3">
              <p className="text-xs text-muted-foreground">
                第 {r.roundNumber} 轮 · 全局准确率
              </p>
              <strong className="tabular-nums">
                {r.globalAccuracy ?? "未记录"}
              </strong>
            </div>
          ))}
      </div>
      {!result.data.length && (
        <p className="text-sm text-muted-foreground">
          {query.isLoading
            ? "读取中…"
            : query.isError
              ? "读取失败"
              : "暂无轮次记录"}
        </p>
      )}
    </section>
  );
}
function CompletedJobs() {
  const [page, setPage] = useState(1);
  const { query, result } = useRows(jobs, page, 5, "Completed", "");
  return (
    <section className="border-y py-4">
      <h2 className="mb-3 font-semibold">已完成作业与模型产出</h2>
      {query.isSuccess
        ? result.data.map((r) => (
            <Link
              key={r.trainingJobId}
              to={"?job=" + encodeURIComponent(r.trainingJobId)}
              className="grid gap-2 border-b py-3 text-sm hover:bg-muted/40 sm:grid-cols-3"
            >
              <strong>{r.objective || r.trainingJobId}</strong>
              <span>全局准确率：{r.globalAccuracy ?? "未记录"}</span>
              <span className="text-primary">
                个性化模型：{r.personalizedModelCount ?? "未记录"} →
              </span>
            </Link>
          ))
        : null}
      {!result.data.length && (
        <p className="text-sm text-muted-foreground">
          {query.isLoading
            ? "读取中…"
            : query.isError
              ? "读取失败"
              : "暂无已完成作业"}
        </p>
      )}
      {(page > 1 || (result.total ?? 0) > 5) && (
        <div className="mt-2 flex items-center justify-end gap-2">
          <button
            className={button}
            aria-label="上一组作业"
            disabled={page <= 1}
            onClick={() => setPage(page - 1)}
          >
            <ChevronLeft size={16} />
          </button>
          {page}
          <button
            className={button}
            aria-label="下一组作业"
            disabled={page * 5 >= (result.total ?? 0)}
            onClick={() => setPage(page + 1)}
          >
            <ChevronRight size={16} />
          </button>
        </div>
      )}
    </section>
  );
}
function Cell({ field, row }: { field: string; row: Record<string, any> }) {
  if (field === "state")
    return (
      <span
        className={
          "inline-flex items-center gap-1.5 whitespace-nowrap rounded px-2 py-1 text-xs font-medium " +
          (row.state === "Failed"
            ? "bg-destructive/10 text-destructive"
            : "bg-primary/10 text-primary")
        }
      >
        <span className="size-1.5 rounded-full bg-current" />
        {labels[row.state] ?? row.state}
      </span>
    );
  if (field === "currentRoundNumber")
    return (
      <div className="min-w-16">
        <span className="tabular-nums">
          {row.currentRoundNumber ?? "—"} / {row.maxRounds ?? "—"}
        </span>
        {row.maxRounds > 0 && row.currentRoundNumber != null && (
          <div className="mt-1 h-1 rounded bg-muted">
            <div
              className="h-full rounded bg-primary"
              style={{
                width:
                  Math.min(
                    100,
                    (100 * row.currentRoundNumber) / row.maxRounds,
                  ) + "%",
              }}
            />
          </div>
        )}
      </div>
    );
  return row[field] ?? "—";
}
export function Overview({ board }: { board: Board }) {
  const [params, setParams] = useSearchParams();
  const job = params.get("job") || "",
    state = params.get("state") || "";
  const page = Math.max(1, Number.parseInt(params.get("page") || "1", 10) || 1);
  const { result, query } = useRows(board, page, 12, state, job);
  const info = boards[board];
  function change(key: string, value: string) {
    const next = new URLSearchParams(params);
    next.delete("page");
    if (value) next.set(key, value);
    else next.delete(key);
    setParams(next);
  }
  const Icon = board === jobs ? Activity : board === rounds ? Network : Layers3;
  return (
    <main className="mx-auto grid w-full min-w-0 max-w-screen-2xl gap-5 p-4 md:p-7">
      <header className="flex flex-wrap items-center justify-between gap-4 border-b pb-5">
        <div className="flex items-center gap-3">
          <span className="rounded-lg bg-primary p-3 text-primary-foreground">
            <Icon size={23} />
          </span>
          <div>
            <p className="text-xs font-medium text-muted-foreground">
              联邦学习平台
            </p>
            <h1 className="text-2xl font-semibold">{info.title}</h1>
          </div>
        </div>
        <div className="flex gap-2">
          <CanAccess resource="training_round_progress" action="list">
            <CanAccess resource="training_job_dashboard" action="list">
              <Link className={button} to={monitorPath+(job?"?job="+encodeURIComponent(job):"")}><Activity size={16}/>跨机构监控</Link>
            </CanAccess>
          </CanAccess>
          <button
            className={button}
            onClick={() => query.refetch()}
            title="刷新明细"
          >
            <RefreshCw size={16} />
          </button>
          <Link className={button} to={"/" + board}>
            <List size={16} />
            明细与操作
          </Link>
        </div>
      </header>
      <nav aria-label="仪表盘统计视图" className="flex flex-wrap gap-5 border-b">
        {(Object.keys(boards) as Board[]).map((k) => (
          <CanAccess key={k} resource={k.replaceAll("-", "_")} action="list">
          <Link
            aria-current={board === k ? "page" : undefined}
            className={
              "pb-2 " +
              (board === k
                ? "border-b-2 border-primary font-semibold"
                : "text-muted-foreground")
            }
            to={overviewPaths[k] + (job ? "?job=" + encodeURIComponent(job) : "")}
          >
            {boards[k].tab}
          </Link>
          </CanAccess>
        ))}
      </nav>
      {job && (
        <div className="flex flex-wrap items-center gap-3 break-all text-sm">
          训练作业：{job}
          <button className={button} onClick={() => change("job", "")}>
            查看全部
          </button>
        </div>
      )}
      {board === models && job && (
        <nav aria-label="作业结果分析" className="flex gap-4 border-b">
          {[
            ["", "训练结果"],
            ["effects", "个性化效果分析"],
          ].map(([id, label]) => (
            <button
              key={id}
              className={
                (params.get("analysis") || "") === id
                  ? "border-b-2 border-primary pb-2 font-semibold text-primary"
                  : "pb-2 text-muted-foreground"
              }
              onClick={() => change("analysis", id)}
            >
              {label}
            </button>
          ))}
        </nav>
      )}
      {board === models && job && params.get("analysis") === "effects" ? (
        <CanAccess resource="training_job_dashboard" action="list">
          <PersonalizationAnalysis key={job} job={job} />
        </CanAccess>
      ) : (
        <>
          {board === models && job && (
            <CanAccess resource="training_job_dashboard" action="list">
              <ResultSummary job={job} />
            </CanAccess>
          )}
          {board === models && job && (
            <CanAccess resource="training_round_progress" action="list">
              <RoundMetrics key={job} job={job} />
            </CanAccess>
          )}
          {board === models && !job && (
            <CanAccess resource="training_job_dashboard" action="list">
              <CompletedJobs />
            </CanAccess>
          )}
          <section className="grid grid-cols-2 gap-3 md:grid-cols-4">
            {["", ...info.states].map((s) => (
              <Count
                key={s}
                board={board}
                state={s}
                job={job}
                active={state === s}
                onClick={() => change("state", s)}
              />
            ))}
          </section>
          <h2 className="flex items-center gap-2 font-semibold">
            <Icon size={17} className="text-primary" />
            {board === jobs
              ? "作业队列"
              : board === models
                ? "个性化模型记录"
                : "轮次与更新"}
          </h2>
          <section className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-y bg-muted/50">
                <tr>
                  {columns[board].map(([k, l]) => (
                    <th className="whitespace-nowrap p-3" key={k}>
                      {l}
                    </th>
                  ))}
                  <th className="p-3">查看</th>
                </tr>
              </thead>
              <tbody>
                {query.isSuccess &&
                  result.data.map((row) => (
                    <tr
                      className="border-b hover:bg-muted/40"
                      key={String(
                        row[
                          board === jobs
                            ? "trainingJobId"
                            : board === rounds
                              ? "roundId"
                              : "personalizedModelId"
                        ],
                      )}
                    >
                      {columns[board].map(([k]) => (
                        <td className="max-w-64 break-words p-3" key={k}>
                          <Cell field={k} row={row} />
                        </td>
                      ))}
                      <td className="p-3">
                        {board === jobs ? (
                          <div className="flex gap-3 whitespace-nowrap text-primary">
                            <CanAccess
                              resource="training_participant_eligibility"
                              action="list"
                            >
                              <Link
                                to={
                                  eligibilityPath + "?job=" +
                                  encodeURIComponent(row.trainingJobId)
                                }
                              >
                                就绪分析
                              </Link>
                            </CanAccess>
                            {([rounds, models] as const).map((k, i) => (
                              <Link
                                key={k}
                                to={
                                  overviewPaths[k] +
                                  "?job=" +
                                  encodeURIComponent(row.trainingJobId)
                                }
                              >
                                {i ? "模型" : "轮次"}
                              </Link>
                            ))}
                          </div>
                        ) : board === rounds ? (
                          <details>
                            <summary className="cursor-pointer whitespace-nowrap text-primary">
                              执行情况
                            </summary>
                            <dl className="mt-2 grid min-w-36 gap-1">
                              {[
                                ["已下发", "executionPlanDispatchedCount"],
                                ["已启动", "roundExecutionStartedCount"],
                                ["已失败", "failedRoundExecutionCount"],
                                ["失败原因", "failureReason"],
                              ].map(([label, key]) => (
                                <div key={key}>
                                  <dt className="inline text-muted-foreground">
                                    {label}：
                                  </dt>
                                  <dd className="inline">{row[key] ?? "—"}</dd>
                                </div>
                              ))}
                            </dl>
                          </details>
                        ) : (
                          <Link
                            className="text-primary"
                            to={
                              "/" +
                              board +
                              "/show/" +
                              encodeURIComponent(row.personalizedModelId)
                            }
                          >
                            详情
                          </Link>
                        )}
                      </td>
                    </tr>
                  ))}
              </tbody>
            </table>
            {(!query.isSuccess || !result.data.length) && (
              <p className="p-8 text-center text-muted-foreground">
                {query.isError
                  ? "读取失败，请检查访问权限或刷新重试"
                  : query.isLoading
                    ? "正在读取…"
                    : "没有符合条件的记录"}
              </p>
            )}
          </section>
          {query.isSuccess && (
            <footer className="flex items-center justify-between text-sm">
              <span className="flex items-center gap-2">
                <Boxes size={16} />
                {result.total} {info.unit}
              </span>
              <div className="flex items-center gap-3">
                <button
                  aria-label="上一页"
                  className={button}
                  disabled={page <= 1}
                  onClick={() => change("page", String(page - 1))}
                >
                  <ChevronLeft size={16} />
                </button>
                {page} / {Math.max(1, Math.ceil((result.total ?? 0) / 12))}
                <button
                  aria-label="下一页"
                  className={button}
                  disabled={page * 12 >= (result.total ?? 0)}
                  onClick={() => change("page", String(page + 1))}
                >
                  <ChevronRight size={16} />
                </button>
              </div>
            </footer>
          )}
        </>
      )}
    </main>
  );
}
