import type { ReactElement } from "react";
import { ExecutionHome } from "./execution-workbench";

export type PageOverrideKey = `${string}:${string}`;

export const pageOverrides: Partial<Record<PageOverrideKey, ReactElement>> = {};

export function resolvePageOverride(
  resourceRoute: string,
  view: string,
  fallback: ReactElement,
) {
  return pageOverrides[`${resourceRoute}:${view}`] ??
    (resourceRoute === "dashboard" && view === "list" ? <ExecutionHome fallback={fallback}/> : fallback);
}
