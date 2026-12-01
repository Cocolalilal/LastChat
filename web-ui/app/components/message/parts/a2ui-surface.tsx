import * as React from "react";
import { cn } from "~/lib/utils";

export interface A2uiComponentNode {
  id: string;
  type: string;
  props?: Record<string, unknown>;
  children?: string[];
  template?: { dataBinding: string; componentId: string } | null;
  weight?: number | null;
  visibleIf?: unknown;
}

export interface A2uiSurfaceState {
  surfaceId?: string;
  title?: string | null;
  subtitle?: string | null;
  catalogId?: string;
  rootId?: string;
  components: Record<string, A2uiComponentNode>;
  dataModel?: Record<string, unknown>;
  source?: { type?: string; serverId?: string; toolName?: string } | null;
}

function getAtPointer(root: Record<string, unknown>, pointer?: string, basePath?: string): unknown {
  if (!pointer) return undefined;
  const effective = pointer.startsWith("/")
    ? pointer
    : basePath
      ? `${basePath.replace(/\/$/, "")}/${pointer}`
      : `/${pointer}`;
  const tokens = effective.replace(/^\//, "").split("/").filter(Boolean);
  let cur: unknown = root;
  for (const token of tokens) {
    if (Array.isArray(cur)) {
      const idx = Number(token);
      if (Number.isNaN(idx)) return undefined;
      cur = cur[idx];
    } else if (cur && typeof cur === "object") {
      cur = (cur as Record<string, unknown>)[token];
    } else {
      return undefined;
    }
  }
  return cur;
}

function setAtPointer(
  root: Record<string, unknown>,
  pointer: string,
  value: unknown,
): Record<string, unknown> {
  const tokens = pointer.replace(/^\//, "").split("/").filter(Boolean);
  if (tokens.length === 0) return root;
  const clone: Record<string, unknown> = { ...root };
  let cur: Record<string, unknown> = clone;
  for (let i = 0; i < tokens.length - 1; i++) {
    const key = tokens[i];
    const next = cur[key];
    cur[key] = next && typeof next === "object" && !Array.isArray(next) ? { ...(next as Record<string, unknown>) } : {};
    cur = cur[key] as Record<string, unknown>;
  }
  cur[tokens[tokens.length - 1]] = value;
  return clone;
}

function resolveValue(
  raw: unknown,
  dataModel: Record<string, unknown>,
  basePath?: string,
  itemIndex?: number,
): unknown {
  if (raw == null) return undefined;
  if (typeof raw === "string") {
    if (raw === "@index" && itemIndex != null) return itemIndex;
    if (!raw.includes("${")) return raw;
    return raw.replace(/\$\{([^}]+)\}/g, (_, expr: string) => {
      const val = getAtPointer(dataModel, expr.trim(), basePath);
      return val == null ? "" : String(val);
    });
  }
  if (typeof raw === "object" && !Array.isArray(raw)) {
    const obj = raw as Record<string, unknown>;
    if (typeof obj.path === "string") {
      const bound = getAtPointer(dataModel, obj.path, basePath);
      if (bound !== undefined) return bound;
    }
    if (typeof obj.bind === "string") {
      const bound = getAtPointer(dataModel, obj.bind, basePath);
      if (bound !== undefined) return bound;
    }
    if ("literalString" in obj) return resolveValue(obj.literalString, dataModel, basePath, itemIndex);
    if ("literalNumber" in obj) return obj.literalNumber;
    if ("literalBoolean" in obj) return obj.literalBoolean;
  }
  return raw;
}

function resolveText(
  raw: unknown,
  dataModel: Record<string, unknown>,
  basePath?: string,
  itemIndex?: number,
  fallback = "",
): string {
  const v = resolveValue(raw, dataModel, basePath, itemIndex);
  if (v == null) return fallback;
  return typeof v === "string" || typeof v === "number" || typeof v === "boolean" ? String(v) : fallback;
}

export function extractA2uiSurfaceFromMetadata(metadata?: Record<string, unknown> | null): A2uiSurfaceState | null {
  if (!metadata || typeof metadata !== "object") return null;
  const raw = metadata["lastchat_a2ui_surface"];
  if (!raw || typeof raw !== "object") return null;
  const candidate = raw as Partial<A2uiSurfaceState>;
  if (!candidate.components || typeof candidate.components !== "object") return null;
  if (Object.keys(candidate.components).length === 0) return null;
  return candidate as A2uiSurfaceState;
}

export function A2uiSurfaceCard({
  surface,
  onSendMessage,
  className,
}: {
  surface: A2uiSurfaceState;
  onSendMessage?: (text: string) => void;
  className?: string;
}) {
  const [dataModel, setDataModel] = React.useState<Record<string, unknown>>(
    () => ({ ...(surface.dataModel ?? {}) }),
  );
  const rootId = surface.rootId && surface.components[surface.rootId]
    ? surface.rootId
    : surface.components["root"]
      ? "root"
      : Object.keys(surface.components)[0];

  const updateData = React.useCallback((path: string, value: unknown) => {
    setDataModel((prev) => setAtPointer(prev, path, value));
  }, []);

  const handleAction = React.useCallback(
    (action: unknown, basePath?: string, itemIndex?: number) => {
      if (!action) return;
      if (typeof action === "string") {
        onSendMessage?.(action);
        return;
      }
      if (typeof action !== "object") return;
      const obj = action as Record<string, unknown>;
      const type = String(obj.type ?? "").toLowerCase();
      if (type === "update_data" || type === "set_state") {
        const path = String(obj.path ?? obj.bind ?? "");
        if (path) updateData(path, resolveValue(obj.value, dataModel, basePath, itemIndex));
        return;
      }
      if (type === "copy") {
        const txt = resolveText(obj.value ?? obj.text, dataModel, basePath, itemIndex);
        if (txt && typeof navigator !== "undefined" && navigator.clipboard) {
          void navigator.clipboard.writeText(txt);
        }
        return;
      }
      if (type === "open_url") {
        const url = resolveText(obj.url, dataModel, basePath, itemIndex);
        if (/^https?:\/\//i.test(url) && typeof window !== "undefined") {
          window.open(url, "_blank", "noopener,noreferrer");
        }
        return;
      }
      const prompt = resolveText(obj.prompt ?? obj.message ?? obj.name, dataModel, basePath, itemIndex);
      if (prompt) onSendMessage?.(prompt);
    },
    [dataModel, onSendMessage, updateData],
  );

  if (!rootId) return null;

  const isMcp = surface.source?.type === "mcp_a2ui" || surface.source?.type === "mcp_app";

  return (
    <div
      className={cn(
        "w-full rounded-[24px] border border-border/60 bg-card/90 p-3 text-card-foreground shadow-none",
        className,
      )}
    >
      {(surface.title || isMcp) ? (
        <div className="mb-3 flex items-center justify-between gap-2.5">
          <div className="min-w-0 flex-1">
            <div className="truncate text-sm font-semibold">{surface.title || "Interactive UI"}</div>
            {surface.subtitle ? (
              <div className="truncate text-xs text-muted-foreground">{surface.subtitle}</div>
            ) : null}
          </div>
          {isMcp ? (
            <span className="rounded-xl bg-secondary px-2 py-0.5 text-[11px] font-semibold text-secondary-foreground">
              MCP
            </span>
          ) : null}
        </div>
      ) : null}

      <A2uiNode
        nodeId={rootId}
        components={surface.components}
        dataModel={dataModel}
        onUpdateData={updateData}
        onAction={handleAction}
        depth={0}
        visited={new Set()}
      />
    </div>
  );
}

function A2uiNode({
  nodeId,
  components,
  dataModel,
  onUpdateData,
  onAction,
  basePath,
  itemIndex,
  depth,
  visited,
}: {
  nodeId: string;
  components: Record<string, A2uiComponentNode>;
  dataModel: Record<string, unknown>;
  onUpdateData: (path: string, value: unknown) => void;
  onAction: (action: unknown, basePath?: string, itemIndex?: number) => void;
  basePath?: string;
  itemIndex?: number;
  depth: number;
  visited: Set<string>;
}) {
  if (depth > 16 || visited.has(nodeId)) return null;
  const node = components[nodeId];
  if (!node) return null;
  const props = node.props ?? {};
  const nextVisited = new Set(visited);
  nextVisited.add(nodeId);

  const renderChild = (childId: string, key?: string | number, nextBase?: string, nextIdx?: number) => (
    <A2uiNode
      key={key ?? childId}
      nodeId={childId}
      components={components}
      dataModel={dataModel}
      onUpdateData={onUpdateData}
      onAction={onAction}
      basePath={nextBase ?? basePath}
      itemIndex={nextIdx ?? itemIndex}
      depth={depth + 1}
      visited={nextVisited}
    />
  );

  switch (node.type) {
    case "Column":
    case "List": {
      const tpl = node.template;
      if (tpl) {
        const list = getAtPointer(dataModel, tpl.dataBinding, basePath);
        if (Array.isArray(list)) {
          return (
            <div className="flex flex-col gap-2.5">
              {list.map((_, i) => renderChild(tpl.componentId, i, `${tpl.dataBinding.replace(/\/$/, "")}/${i}`, i))}
            </div>
          );
        }
      }
      return (
        <div className="flex flex-col gap-2.5">
          {(node.children ?? []).map((cid) => renderChild(cid))}
        </div>
      );
    }

    case "Row":
      return (
        <div className={cn("flex items-center gap-2", props.wrap ? "flex-wrap" : "")}>
          {(node.children ?? []).map((cid) => (
            <div key={cid} className="min-w-0 flex-1">
              {renderChild(cid)}
            </div>
          ))}
        </div>
      );

    case "BentoGrid": {
      const cols = Math.min(3, Math.max(1, Number(props.columns ?? 2)));
      return (
        <div className={cn("grid gap-2", cols === 3 ? "grid-cols-3" : cols === 1 ? "grid-cols-1" : "grid-cols-2")}>
          {(node.children ?? []).map((cid) => {
            const span = Number(components[cid]?.props?.span ?? 1);
            return (
              <div key={cid} className={span >= 2 ? "col-span-2" : ""}>
                {renderChild(cid)}
              </div>
            );
          })}
        </div>
      );
    }

    case "Card": {
      const title = resolveText(props.title, dataModel, basePath, itemIndex);
      const subtitle = resolveText(props.subtitle, dataModel, basePath, itemIndex);
      return (
        <div
          onClick={props.action ? () => onAction(props.action, basePath, itemIndex) : undefined}
          className={cn(
            "rounded-[16px] border border-border/55 bg-muted/50 p-3",
            props.action ? "cursor-pointer transition-transform active:scale-[0.98]" : "",
          )}
        >
          {title ? <div className="mb-1 text-sm font-semibold">{title}</div> : null}
          {subtitle ? <div className="mb-2 text-xs text-muted-foreground">{subtitle}</div> : null}
          <div className="flex flex-col gap-2">
            {(node.children ?? []).map((cid) => renderChild(cid))}
          </div>
        </div>
      );
    }

    case "MetricCard": {
      const label = resolveText(props.label ?? props.title, dataModel, basePath, itemIndex);
      const value = resolveText(props.value, dataModel, basePath, itemIndex);
      const delta = resolveText(props.delta ?? props.trend, dataModel, basePath, itemIndex);
      const subtitle = resolveText(props.subtitle, dataModel, basePath, itemIndex);
      return (
        <div className="flex h-full flex-col justify-between gap-2 rounded-[16px] border border-border/55 bg-muted/50 p-3">
          <div className="flex items-center justify-between gap-2">
            <span className="truncate text-xs font-medium text-muted-foreground">{label}</span>
            {delta ? (
              <span className="rounded-full bg-primary/15 px-2 py-0.5 text-[11px] font-semibold text-primary">
                {delta}
              </span>
            ) : null}
          </div>
          <div>
            <div className="text-xl font-bold tracking-tight">{value}</div>
            {subtitle ? <div className="text-xs text-muted-foreground">{subtitle}</div> : null}
          </div>
        </div>
      );
    }

    case "Text":
    case "Markdown": {
      const text = resolveText(props.text ?? props.content ?? props.value, dataModel, basePath, itemIndex);
      const hint = String(props.usageHint ?? "body").toLowerCase();
      const cls = hint === "h1"
        ? "text-xl font-bold"
        : hint === "h2"
          ? "text-lg font-semibold"
          : hint === "h3" || hint === "h4"
            ? "text-sm font-semibold"
            : hint === "caption" || hint === "label"
              ? "text-xs text-muted-foreground"
              : "text-sm";
      return <div className={cn("whitespace-pre-wrap", cls)}>{text}</div>;
    }

    case "Badge": {
      const label = resolveText(props.label ?? props.text, dataModel, basePath, itemIndex);
      return (
        <span className="inline-flex items-center rounded-full border border-primary/35 bg-primary/15 px-2.5 py-0.5 text-xs font-semibold text-primary">
          {label}
        </span>
      );
    }

    case "Divider":
      return <hr className="my-1 border-border/50" />;

    case "ProgressBar": {
      const val = Number(resolveValue(props.value, dataModel, basePath, itemIndex) ?? 0);
      const max = Math.max(0.001, Number(resolveValue(props.max, dataModel, basePath, itemIndex) ?? 100));
      const pct = Math.min(100, Math.max(0, Math.round((val / max) * 100)));
      const label = resolveText(props.label, dataModel, basePath, itemIndex);
      return (
        <div className="flex flex-col gap-1.5">
          <div className="flex justify-between text-xs">
            <span>{label}</span>
            <span className="font-semibold text-primary">{pct}%</span>
          </div>
          <div className="h-2 w-full overflow-hidden rounded-full bg-muted">
            <div className="h-full rounded-full bg-primary transition-all" style={{ width: `${pct}%` }} />
          </div>
        </div>
      );
    }

    case "ProgressRing": {
      const val = Number(resolveValue(props.value, dataModel, basePath, itemIndex) ?? 0);
      const max = Math.max(0.001, Number(resolveValue(props.max, dataModel, basePath, itemIndex) ?? 100));
      const pct = Math.min(100, Math.max(0, Math.round((val / max) * 100)));
      const label = resolveText(props.label ?? props.title, dataModel, basePath, itemIndex);
      const subtitle = resolveText(props.subtitle, dataModel, basePath, itemIndex);
      const center = resolveText(props.centerText, dataModel, basePath, itemIndex, `${pct}%`);
      const r = 28;
      const c = 2 * Math.PI * r;
      return (
        <div className="flex items-center gap-3 rounded-[16px] border border-border/55 bg-muted/50 p-3">
          <div className="relative flex h-16 w-16 shrink-0 items-center justify-center">
            <svg className="h-16 w-16 -rotate-90" viewBox="0 0 72 72">
              <circle cx="36" cy="36" r={r} fill="none" stroke="currentColor" strokeWidth="7" className="text-muted" />
              <circle
                cx="36"
                cy="36"
                r={r}
                fill="none"
                stroke="currentColor"
                strokeWidth="7"
                strokeLinecap="round"
                strokeDasharray={c}
                strokeDashoffset={c * (1 - pct / 100)}
                className="text-primary transition-all"
              />
            </svg>
            <span className="absolute text-xs font-bold">{center}</span>
          </div>
          <div className="min-w-0 flex-1">
            {label ? <div className="text-sm font-semibold">{label}</div> : null}
            {subtitle ? <div className="text-xs text-muted-foreground">{subtitle}</div> : null}
          </div>
        </div>
      );
    }

    case "Chart": {
      const data = Array.isArray(props.data) ? (props.data as Array<Record<string, unknown>>) : [];
      const title = resolveText(props.title, dataModel, basePath, itemIndex);
      const maxVal = Math.max(1, ...data.map((d) => Number(d.value ?? 0)));
      return (
        <div className="rounded-[16px] border border-border/55 bg-muted/50 p-3">
          {title ? <div className="mb-2 text-sm font-semibold">{title}</div> : null}
          <div className="flex h-36 items-end gap-2 rounded-[10px] bg-background/60 p-2.5">
            {data.map((d, idx) => {
              const v = Number(d.value ?? 0);
              const pct = Math.max(4, Math.round((v / maxVal) * 100));
              return (
                <div key={idx} className="flex h-full flex-1 flex-col items-center justify-end gap-1">
                  <div className="w-full rounded-t-md bg-primary/85 transition-all" style={{ height: `${pct}%` }} title={`${d.label}: ${v}`} />
                  <span className="max-w-full truncate text-[10px] text-muted-foreground">{String(d.label ?? "")}</span>
                </div>
              );
            })}
          </div>
        </div>
      );
    }

    case "Button": {
      const label = resolveText(props.label ?? props.text, dataModel, basePath, itemIndex, "Action");
      const variant = String(props.variant ?? "tonal").toLowerCase();
      return (
        <button
          type="button"
          onClick={() => onAction(props.action, basePath, itemIndex)}
          className={cn(
            "inline-flex items-center justify-center rounded-[20px] px-4 py-2 text-xs font-semibold transition-transform active:scale-95",
            variant === "primary" || variant === "filled"
              ? "bg-primary text-primary-foreground"
              : variant === "outlined"
                ? "border border-border bg-transparent text-foreground"
                : "bg-secondary text-secondary-foreground",
          )}
        >
          {label}
        </button>
      );
    }

    case "Slider": {
      const label = resolveText(props.label, dataModel, basePath, itemIndex, "Value");
      const bind = String(props.bind ?? (props.value as { path?: string } | undefined)?.path ?? `/slider_${node.id}`);
      const min = Number(props.min ?? 0);
      const max = Number(props.max ?? 100);
      const step = Number(props.step ?? 1);
      const val = Number(resolveValue(props.value ?? { path: bind }, dataModel, basePath, itemIndex) ?? min);
      const unit = String(props.unit ?? "");
      return (
        <div className="rounded-[16px] border border-border/55 bg-muted/50 px-3.5 py-2.5">
          <div className="mb-1.5 flex items-center justify-between text-xs">
            <span className="font-medium">{label}</span>
            <span className="rounded-full bg-primary/15 px-2 py-0.5 font-semibold text-primary">
              {val}{unit ? ` ${unit}` : ""}
            </span>
          </div>
          <input
            type="range"
            min={min}
            max={max}
            step={step}
            value={val}
            onChange={(e) => onUpdateData(bind, Number(e.target.value))}
            className="w-full accent-primary"
          />
        </div>
      );
    }

    case "SegmentedToggle": {
      const bind = String(props.bind ?? `/seg_${node.id}`);
      const options = Array.isArray(props.options) ? props.options : [];
      const current = resolveText(props.value ?? { path: bind }, dataModel, basePath, itemIndex);
      return (
        <div className="flex rounded-full border border-border/55 bg-muted/50 p-1">
          {options.map((opt, idx) => {
            const val = typeof opt === "string" ? opt : String((opt as Record<string, unknown>).value ?? (opt as Record<string, unknown>).label ?? "");
            const lbl = typeof opt === "string" ? opt : String((opt as Record<string, unknown>).label ?? val);
            const active = (current || (typeof options[0] === "string" ? options[0] : String((options[0] as Record<string, unknown>)?.value ?? ""))) === val;
            return (
              <button
                key={idx}
                type="button"
                onClick={() => onUpdateData(bind, val)}
                className={cn(
                  "flex-1 rounded-full px-3 py-1.5 text-xs font-medium transition-colors",
                  active ? "bg-primary text-primary-foreground" : "text-muted-foreground hover:text-foreground",
                )}
              >
                {lbl}
              </button>
            );
          })}
        </div>
      );
    }

    case "Callout": {
      const title = resolveText(props.title, dataModel, basePath, itemIndex);
      const body = resolveText(props.body ?? props.text, dataModel, basePath, itemIndex);
      return (
        <div className="rounded-[16px] border border-primary/30 bg-primary/10 p-3">
          {title ? <div className="text-sm font-semibold text-primary">{title}</div> : null}
          {body ? <div className="mt-0.5 text-xs text-foreground/85">{body}</div> : null}
        </div>
      );
    }

    case "DataTable": {
      const cols = Array.isArray(props.columns) ? (props.columns as Array<Record<string, unknown>>) : [];
      const rows = Array.isArray(props.rows) ? (props.rows as Array<Record<string, unknown>>) : [];
      return (
        <div className="overflow-x-auto rounded-[16px] border border-border/60 bg-muted/40">
          <table className="w-full border-collapse text-xs">
            <thead className="bg-muted">
              <tr>
                {cols.map((c, i) => (
                  <th key={i} className="px-3 py-2 text-left font-semibold">{String(c.label ?? c.key ?? "")}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((r, ri) => (
                <tr key={ri} className="border-t border-border/50">
                  {cols.map((c, ci) => (
                    <td key={ci} className="px-3 py-2">{resolveText(r[String(c.key ?? "")], dataModel, basePath, itemIndex)}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      );
    }

    case "WebCanvas":
    case "McpApp": {
      const html = resolveText(props.html, dataModel, basePath, itemIndex);
      const title = resolveText(props.title, dataModel, basePath, itemIndex, node.type === "McpApp" ? "MCP App" : "Interactive Canvas");
      const height = Math.min(540, Math.max(140, Number(props.height ?? 280)));
      if (!html) return null;
      return (
        <div className="overflow-hidden rounded-[16px] border border-border/55 bg-muted/40">
          <div className="border-b border-border/40 bg-muted/70 px-3 py-1.5 text-xs font-medium text-muted-foreground">
            {title}
          </div>
          <iframe
            title={title}
            srcDoc={html}
            sandbox="allow-scripts"
            className="w-full border-0 bg-transparent"
            style={{ height }}
          />
        </div>
      );
    }

    default:
      if ((node.children ?? []).length > 0) {
        return (
          <div className="flex flex-col gap-2">
            {(node.children ?? []).map((cid) => renderChild(cid))}
          </div>
        );
      }
      return null;
  }
}
