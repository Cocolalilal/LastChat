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
  badge?: string | null;
  badgeTone?: string | null;
  footnote?: string | null;
  chrome?: string | null;
  expandable?: boolean;
  catalogId?: string;
  rootId?: string;
  components: Record<string, A2uiComponentNode>;
  dataModel?: Record<string, unknown>;
  source?: { type?: string; serverId?: string; toolName?: string } | null;
}

const AUTO_BORDERLESS_ROOTS = new Set([
  "PhotoCollage",
  "ShowcaseCard",
  "Carousel",
  "Image",
  "DataTable",
  "WebCanvas",
  "McpApp",
]);

const EDITORIAL_PASSIVE_TYPES = new Set([
  "PhotoCollage",
  "ShowcaseCard",
  "Carousel",
  "Image",
  "DataTable",
  "Divider",
  "Text",
  "Markdown",
  "Badge",
  "Row",
  "Column",
  "BentoGrid",
  "List",
]);

const EDITORIAL_VISUAL_ANCHORS = new Set([
  "PhotoCollage",
  "ShowcaseCard",
  "Carousel",
  "Image",
  "DataTable",
]);

function isEditorialBorderlessTree(surface: A2uiSurfaceState, rootId: string): boolean {
  const root = surface.components[rootId];
  if (!root) return false;
  if (AUTO_BORDERLESS_ROOTS.has(root.type)) return true;
  if (!["Row", "Column", "BentoGrid", "List"].includes(root.type)) return false;
  let hasVisual = false;
  const queue = [rootId];
  const seen = new Set<string>();
  while (queue.length > 0) {
    const id = queue.shift()!;
    if (seen.has(id)) continue;
    seen.add(id);
    const node = surface.components[id];
    if (!node) continue;
    if (!EDITORIAL_PASSIVE_TYPES.has(node.type)) return false;
    if (EDITORIAL_VISUAL_ANCHORS.has(node.type)) hasVisual = true;
    for (const c of node.children ?? []) queue.push(c);
    if (node.template?.componentId) queue.push(node.template.componentId);
  }
  return hasVisual;
}

const RESERVED_KEYS = new Set([
  "id",
  "type",
  "component",
  "children",
  "child",
  "props",
  "template",
  "weight",
  "visibleIf",
  "visible_if",
]);

export function isInlineA2uiFenceLanguage(lang?: string | null): boolean {
  const normalized = (lang ?? "").trim().toLowerCase();
  return (
    normalized === "lastchat-ui" ||
    normalized === "lastchat_ui" ||
    normalized === "a2ui" ||
    normalized === "genui"
  );
}

function normalizeComponentType(raw: string): string {
  const lower = raw.trim().toLowerCase().replace(/[\s_-]+/g, "");
  const map: Record<string, string> = {
    column: "Column",
    row: "Row",
    list: "List",
    card: "Card",
    tabs: "Tabs",
    divider: "Divider",
    text: "Text",
    image: "Image",
    button: "Button",
    textfield: "TextField",
    checkbox: "CheckBox",
    switch: "Switch",
    choicepicker: "ChoicePicker",
    slider: "Slider",
    bentogrid: "BentoGrid",
    metriccard: "MetricCard",
    statcard: "MetricCard",
    chart: "Chart",
    progressring: "ProgressRing",
    progressbar: "ProgressBar",
    timeline: "Timeline",
    badge: "Badge",
    chipgroup: "ChipGroup",
    accordion: "Accordion",
    datatable: "DataTable",
    markdown: "Markdown",
    carousel: "Carousel",
    callout: "Callout",
    segmentedtoggle: "SegmentedToggle",
    rating: "Rating",
    stepper: "Stepper",
    checklist: "Checklist",
    tasklist: "Checklist",
    todolist: "Checklist",
    photocollage: "PhotoCollage",
    imagegrid: "PhotoCollage",
    showcasecard: "ShowcaseCard",
    productcard: "ShowcaseCard",
    webcanvas: "WebCanvas",
    mcpapp: "McpApp",
  };
  return map[lower] ?? raw;
}

const DROP_IF_UNCLOSED_KEYS = new Set([
  "url", "src", "image", "imageurl", "image_url", "type", "component",
  "charttype", "chart_type", "layout", "chrome", "tone", "badgetone", "badge_tone",
  "deltatone", "bind", "path",
]);

function repairPartialJson(raw: string): string | null {
  const startIdx = raw.search(/[{\[]/);
  if (startIdx < 0) return null;
  const input = raw.slice(startIdx);

  let out = "";
  const containerStack: string[] = [];
  const entryStartStack: number[] = [];
  const expectKeyStack: boolean[] = [];
  const currentKeyStack: (string | null)[] = [];
  const arrayParentKeyStack: (string | null)[] = [];

  let inString = false;
  let escaped = false;
  let capturingKey = false;
  let keyBuf = "";

  for (let i = 0; i < input.length; i++) {
    const ch = input[i];
    if (inString) {
      out += ch;
      if (escaped) {
        if (capturingKey) keyBuf += ch;
        escaped = false;
      } else if (ch === "\\") {
        escaped = true;
      } else if (ch === '"') {
        inString = false;
        if (capturingKey && currentKeyStack.length > 0) {
          currentKeyStack[currentKeyStack.length - 1] = keyBuf;
        }
        capturingKey = false;
        keyBuf = "";
      } else if (capturingKey) {
        keyBuf += ch;
      }
      continue;
    }

    if (ch === '"') {
      inString = true;
      escaped = false;
      if (containerStack[containerStack.length - 1] === "{" && expectKeyStack[expectKeyStack.length - 1]) {
        capturingKey = true;
        keyBuf = "";
      } else {
        capturingKey = false;
      }
      out += ch;
    } else if (ch === "{") {
      out += ch;
      containerStack.push("{");
      entryStartStack.push(out.length);
      expectKeyStack.push(true);
      currentKeyStack.push(null);
      arrayParentKeyStack.push(null);
    } else if (ch === "[") {
      const parentKey = containerStack[containerStack.length - 1] === "{"
        ? currentKeyStack[currentKeyStack.length - 1]
        : null;
      out += ch;
      containerStack.push("[");
      entryStartStack.push(out.length);
      expectKeyStack.push(false);
      currentKeyStack.push(null);
      arrayParentKeyStack.push(parentKey);
    } else if (ch === "}" || ch === "]") {
      const expected = ch === "}" ? "{" : "[";
      if (containerStack[containerStack.length - 1] !== expected) return null;
      out += ch;
      containerStack.pop();
      entryStartStack.pop();
      expectKeyStack.pop();
      currentKeyStack.pop();
      arrayParentKeyStack.pop();
      if (containerStack.length === 0) return out;
    } else if (ch === ":") {
      out += ch;
      if (containerStack[containerStack.length - 1] === "{" && expectKeyStack.length > 0) {
        expectKeyStack[expectKeyStack.length - 1] = false;
      }
    } else if (ch === ",") {
      const commaPos = out.length;
      out += ch;
      if (entryStartStack.length > 0) entryStartStack[entryStartStack.length - 1] = commaPos;
      if (containerStack[containerStack.length - 1] === "{") {
        expectKeyStack[expectKeyStack.length - 1] = true;
        currentKeyStack[currentKeyStack.length - 1] = null;
      }
    } else {
      out += ch;
    }
  }

  if (containerStack.length === 0) return out;

  if (inString) {
    const top = containerStack[containerStack.length - 1];
    const topKey = currentKeyStack[currentKeyStack.length - 1]?.toLowerCase() ?? null;
    const parentArrKey = arrayParentKeyStack[arrayParentKeyStack.length - 1]?.toLowerCase() ?? null;
    const shouldDrop =
      (top === "{" && expectKeyStack[expectKeyStack.length - 1]) ||
      (topKey !== null && DROP_IF_UNCLOSED_KEYS.has(topKey)) ||
      (top === "[" && parentArrKey === "images");
    if (shouldDrop) {
      out = out.slice(0, entryStartStack[entryStartStack.length - 1]);
    } else {
      out = out.replace(/\\(?:u[0-9a-fA-F]{0,3})?$/, "");
      out += '"';
    }
  }

  out = out.trimEnd();
  if (out.length > 0 && containerStack.length > 0) {
    const last = out[out.length - 1];
    const entryStart = entryStartStack[entryStartStack.length - 1];
    if (last === ",") {
      out = out.slice(0, -1);
    } else if (last === ":") {
      out = out.slice(0, entryStart);
    } else if (!"{}[]\"".includes(last)) {
      const m = /[^\{\}\[\],:\s]+$/.exec(out);
      const token = m?.[0] ?? "";
      const valid = token === "true" || token === "false" || token === "null" ||
        /^-?(?:0|[1-9]\d*)(?:\.\d+)?(?:[eE][+-]?\d+)?$/.test(token);
      if (!valid) {
        out = out.slice(0, entryStart);
      }
    }
  }

  out = out.replace(/[\s,]+$/, "");
  for (let i = containerStack.length - 1; i >= 0; i--) {
    out += containerStack[i] === "{" ? "}" : "]";
  }
  return out;
}

export function parseStreamingInlineA2uiPayload(raw: string): A2uiSurfaceState | null {
  const direct = parseInlineA2uiPayload(raw);
  const candidate = direct ?? (() => {
    const repaired = repairPartialJson(raw);
    return repaired ? parseInlineA2uiPayload(repaired) : null;
  })();
  if (!candidate) return null;
  const nodes = Object.values(candidate.components);
  if (nodes.length === 0) return null;
  if (nodes.every((n) => (n.type === "WebCanvas" || n.type === "McpApp") && !String(n.props?.html ?? "").trim())) {
    return null;
  }
  return candidate;
}

export function parseInlineA2uiPayload(raw: string): A2uiSurfaceState | null {
  try {
    const parsed = JSON.parse(raw.trim());
    if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)) return null;
    const obj = parsed as Record<string, unknown>;
    const components: Record<string, A2uiComponentNode> = {};
    let autoIdx = 0;

    const registerNested = (nodeObj: Record<string, unknown>, suggestedId?: string): string => {
      const id = typeof nodeObj.id === "string" && nodeObj.id.trim()
        ? nodeObj.id.trim()
        : suggestedId ?? `n_${autoIdx++}`;
      const rawType = typeof nodeObj.type === "string"
        ? nodeObj.type
        : typeof nodeObj.component === "string"
          ? nodeObj.component
          : "Column";
      const type = normalizeComponentType(rawType);
      const props: Record<string, unknown> =
        nodeObj.props && typeof nodeObj.props === "object" && !Array.isArray(nodeObj.props)
          ? { ...(nodeObj.props as Record<string, unknown>) }
          : {};
      for (const [k, v] of Object.entries(nodeObj)) {
        if (!RESERVED_KEYS.has(k) && !(k in props)) {
          props[k] = v;
        }
      }
      const children: string[] = [];
      const rawChildren = Array.isArray(nodeObj.children)
        ? nodeObj.children
        : nodeObj.child
          ? [nodeObj.child]
          : [];
      for (const ch of rawChildren) {
        if (typeof ch === "string") {
          children.push(ch);
        } else if (ch && typeof ch === "object" && !Array.isArray(ch)) {
          children.push(registerNested(ch as Record<string, unknown>));
        }
      }
      components[id] = {
        id,
        type,
        props,
        children,
        template: (nodeObj.template as A2uiComponentNode["template"]) ?? null,
        weight: typeof nodeObj.weight === "number" ? nodeObj.weight : null,
        visibleIf: nodeObj.visibleIf ?? nodeObj.visible_if,
      };
      return id;
    };

    let rootId = typeof obj.rootId === "string" ? obj.rootId : "root";

    if (typeof obj.html === "string" && obj.html.trim()) {
      components["root"] = {
        id: "root",
        type: "WebCanvas",
        props: {
          html: obj.html,
          title: obj.title,
          height: obj.height,
        },
        children: [],
      };
      rootId = "root";
    } else if (obj.root && typeof obj.root === "object" && !Array.isArray(obj.root)) {
      rootId = registerNested(obj.root as Record<string, unknown>, "root");
    } else if (Array.isArray(obj.components)) {
      for (const item of obj.components) {
        if (item && typeof item === "object" && !Array.isArray(item)) {
          registerNested(item as Record<string, unknown>);
        }
      }
      if (!components[rootId]) {
        rootId = Object.keys(components)[0] ?? "root";
      }
    } else if (obj.components && typeof obj.components === "object" && !Array.isArray(obj.components)) {
      Object.assign(components, obj.components as Record<string, A2uiComponentNode>);
    } else if (typeof obj.type === "string") {
      rootId = registerNested(obj, "root");
    }

    if (Object.keys(components).length === 0) return null;

    return {
      surfaceId: typeof obj.surfaceId === "string" ? obj.surfaceId : "surface_inline",
      title: typeof obj.title === "string" ? obj.title : null,
      subtitle: typeof obj.subtitle === "string" ? obj.subtitle : null,
      badge: typeof obj.badge === "string" ? obj.badge : null,
      badgeTone: typeof obj.badgeTone === "string" ? obj.badgeTone : null,
      footnote: typeof obj.footnote === "string" ? obj.footnote : null,
      chrome: typeof obj.chrome === "string" ? obj.chrome : null,
      expandable: Boolean(obj.expandable),
      rootId,
      components,
      dataModel:
        obj.dataModel && typeof obj.dataModel === "object" && !Array.isArray(obj.dataModel)
          ? (obj.dataModel as Record<string, unknown>)
          : {},
    };
  } catch {
    return null;
  }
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

function formatAmount(amount: number, currency: string): string {
  const isWhole = Number.isInteger(amount);
  const numStr = amount.toLocaleString("en-US", {
    minimumFractionDigits: isWhole ? 0 : 2,
    maximumFractionDigits: 2,
  });
  const cur = currency.trim();
  switch (cur.toUpperCase()) {
    case "":
      return numStr;
    case "USD":
    case "$":
      return `$${numStr}`;
    case "EUR":
    case "€":
      return `€${numStr}`;
    case "GBP":
    case "£":
      return `£${numStr}`;
    default:
      return `${numStr} ${cur}`;
  }
}

function toneBadgeClass(tone?: string | null): string {
  switch ((tone ?? "").toLowerCase()) {
    case "success":
    case "positive":
    case "green":
      return "bg-emerald-500/15 text-emerald-400 border-emerald-500/30";
    case "warning":
    case "orange":
    case "amber":
      return "bg-amber-500/15 text-amber-400 border-amber-500/30";
    case "error":
    case "danger":
    case "red":
      return "bg-rose-500/15 text-rose-400 border-rose-500/30";
    case "info":
    case "blue":
      return "bg-sky-500/15 text-sky-400 border-sky-500/30";
    default:
      return "bg-primary/15 text-primary border-primary/30";
  }
}

function toneValueClass(tone?: string | null): string {
  switch ((tone ?? "").toLowerCase()) {
    case "success":
    case "positive":
    case "green":
      return "text-emerald-400";
    case "warning":
    case "orange":
    case "amber":
      return "text-amber-400";
    case "error":
    case "danger":
    case "red":
      return "text-rose-400";
    case "info":
    case "blue":
      return "text-sky-400";
    case "primary":
      return "text-primary";
    default:
      return "text-foreground";
  }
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

export function A2uiStreamingBadge({ label }: { label?: string | null }) {
  if (label) {
    return (
      <div className="my-2 flex w-full items-center gap-2.5 rounded-[16px] border border-border/40 bg-transparent px-3.5 py-2.5 text-xs text-muted-foreground">
        <span className="h-2 w-2 animate-pulse rounded-full bg-primary" />
        <span className="truncate font-medium">{label}</span>
      </div>
    );
  }
  return (
    <div className="my-2 flex w-full flex-col gap-2 rounded-[16px] border border-border/30 bg-transparent px-3.5 py-3">
      <div className="h-2.5 w-2/5 animate-pulse rounded-full bg-muted-foreground/20" />
      <div className="h-2.5 w-3/4 animate-pulse rounded-full bg-muted-foreground/15" />
    </div>
  );
}

export function A2uiSurfaceCard({
  surface,
  onSendMessage,
  isStreaming = false,
  className,
}: {
  surface: A2uiSurfaceState;
  onSendMessage?: (text: string) => void;
  isStreaming?: boolean;
  className?: string;
}) {
  const [dataModel, setDataModel] = React.useState<Record<string, unknown>>(
    () => ({ ...(surface.dataModel ?? {}) }),
  );
  React.useEffect(() => {
    if (isStreaming) {
      setDataModel({ ...(surface.dataModel ?? {}) });
    }
  }, [surface.dataModel, isStreaming]);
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
      const prompt = resolveText(obj.prompt ?? obj.message ?? obj.name, dataModel, basePath, itemIndex).trim();
      const formatCtxVal = (val: unknown): string => {
        if (val == null) return "";
        if (typeof val === "string" || typeof val === "number" || typeof val === "boolean") return String(val);
        if (Array.isArray(val)) {
          if (val.length === 0) return "[]";
          if (val.every((el) => el == null || typeof el !== "object")) {
            return val.filter((el) => el != null && String(el).trim()).map(String).join(", ");
          }
          const knownKeys = new Set(["id", "label", "title", "subtitle", "description", "checked", "amount", "price", "badge"]);
          const isChecklist = val.every((el) => {
            if (!el || typeof el !== "object" || Array.isArray(el)) return false;
            const o = el as Record<string, unknown>;
            const hasLabel = typeof o.label === "string" || typeof o.title === "string";
            const hasChecked = typeof o.checked === "boolean";
            const onlyKnown = Object.keys(o).every((k) => knownKeys.has(k));
            return hasLabel && hasChecked && onlyKnown;
          });
          if (isChecklist) {
            return val
              .map((el) => {
                const o = el as Record<string, unknown>;
                const mark = o.checked ? "[x]" : "[ ]";
                const lbl = String(o.label ?? o.title ?? "");
                const amt = typeof o.amount === "number" ? o.amount : typeof o.price === "number" ? o.price : null;
                return `- ${mark} ${lbl}${amt !== null ? ` (${amt})` : ""}`;
              })
              .join("\n");
          }
          return JSON.stringify(val);
        }
        return JSON.stringify(val);
      };

      const ctxLines: string[] = [];
      const rawCtx = obj.context;
      if (rawCtx && typeof rawCtx === "object" && !Array.isArray(rawCtx)) {
        for (const [k, v] of Object.entries(rawCtx as Record<string, unknown>)) {
          const formatted = formatCtxVal(resolveValue(v, dataModel, basePath, itemIndex));
          if (formatted) {
            ctxLines.push(
              formatted.includes("\n")
                ? `- ${k}:\n${formatted.split("\n").map((l) => `  ${l}`).join("\n")}`
                : `- ${k}: ${formatted}`,
            );
          }
        }
      } else if (Array.isArray(rawCtx)) {
        for (const item of rawCtx) {
          if (!item || typeof item !== "object") continue;
          const o = item as Record<string, unknown>;
          const k = typeof o.key === "string" ? o.key : "";
          if (!k) continue;
          const formatted = formatCtxVal(resolveValue(o.value, dataModel, basePath, itemIndex));
          if (formatted) {
            ctxLines.push(
              formatted.includes("\n")
                ? `- ${k}:\n${formatted.split("\n").map((l) => `  ${l}`).join("\n")}`
                : `- ${k}: ${formatted}`,
            );
          }
        }
      }

      const outgoing = [prompt, ...ctxLines].filter(Boolean).join("\n").trim();
      if (outgoing) onSendMessage?.(outgoing);
    },
    [dataModel, onSendMessage, updateData],
  );

  if (!rootId) return null;

  const rootType = surface.components[rootId]?.type;
  const isWebRoot = rootType === "WebCanvas" || rootType === "McpApp";
  const chromeMode = (surface.chrome ?? "").trim().toLowerCase();
  const isBorderless =
    chromeMode === "borderless" ||
    ((!chromeMode || chromeMode === "auto") && isEditorialBorderlessTree(surface, rootId));
  const isMcp = surface.source?.type === "mcp_a2ui" || surface.source?.type === "mcp_app";
  const badgeText = surface.badge || (isMcp ? "MCP" : null);
  const showHeader = !isWebRoot && Boolean(surface.title || surface.subtitle || badgeText);

  return (
    <div
      className={cn(
        "w-full text-card-foreground",
        isBorderless
          ? "bg-transparent"
          : chromeMode === "card"
            ? "rounded-[24px] border border-border/45 bg-card/85 p-4"
            : "rounded-[24px] border border-border/40 bg-transparent p-4",
        className,
      )}
    >
      {showHeader ? (
        <div className="mb-3 flex items-center justify-between gap-2.5">
          <div className="min-w-0 flex-1">
            {surface.title ? (
              <div className="truncate text-[15px] font-semibold tracking-tight">{surface.title}</div>
            ) : null}
            {surface.subtitle ? (
              <div className="truncate text-xs text-muted-foreground">{surface.subtitle}</div>
            ) : null}
          </div>
          {badgeText ? (
            <span
              className={cn(
                "shrink-0 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold",
                toneBadgeClass(surface.badgeTone),
              )}
            >
              {badgeText}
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
        isStreaming={isStreaming}
        depth={0}
        visited={new Set()}
      />

      {surface.footnote ? (
        <div className="mt-3 text-xs text-muted-foreground">{surface.footnote}</div>
      ) : null}
    </div>
  );
}

function A2uiChecklist({
  node,
  dataModel,
  onUpdateData,
  basePath,
  itemIndex,
}: {
  node: A2uiComponentNode;
  dataModel: Record<string, unknown>;
  onUpdateData: (path: string, value: unknown) => void;
  basePath?: string;
  itemIndex?: number;
}) {
  const props = node.props ?? {};
  const bindPath = String(props.bind ?? `/checklist_${node.id}`);
  const bound = getAtPointer(dataModel, bindPath, basePath);
  const items = Array.isArray(bound)
    ? (bound as Array<Record<string, unknown>>)
    : Array.isArray(props.items)
      ? (props.items as Array<Record<string, unknown>>)
      : [];
  const strikeChecked = props.strikeChecked !== false;
  const allowAdd = Boolean(props.allowAdd);
  const allowDelete = Boolean(props.allowDelete);
  const showRemaining = Boolean(props.showRemaining);
  const hasAnyAmount = items.some((it) => typeof it.amount === "number" || typeof it.price === "number");
  const showTotal = props.showTotal !== undefined ? Boolean(props.showTotal) : hasAnyAmount;
  const currency = String(props.currency ?? "");
  const totalLabel = String(props.totalLabel ?? "Total");
  const addPlaceholder = String(props.addPlaceholder ?? "Add a task...");
  const [draft, setDraft] = React.useState("");

  const checkedCount = items.filter((it) => Boolean(it.checked)).length;
  const remaining = Math.max(0, items.length - checkedCount);
  const total = items.reduce(
    (acc, it) => (it.checked ? acc + Number(it.amount ?? it.price ?? 0) : acc),
    0,
  );

  const toggle = (idx: number) => {
    const next = items.map((it, i) => (i === idx ? { ...it, checked: !it.checked } : it));
    onUpdateData(bindPath, next);
  };

  const remove = (idx: number) => {
    const next = items.filter((_, i) => i !== idx);
    onUpdateData(bindPath, next);
  };

  const add = () => {
    const label = draft.trim();
    if (!label) return;
    onUpdateData(bindPath, [...items, { id: `item_${Date.now()}`, label, checked: false }]);
    setDraft("");
  };

  return (
    <div className="flex flex-col gap-2">
      {showRemaining ? (
        <div className="flex justify-end">
          <span
            className={cn(
              "rounded-full border px-2.5 py-0.5 text-[11px] font-semibold",
              toneBadgeClass(remaining === 0 && items.length > 0 ? "success" : "primary"),
            )}
          >
            {remaining === 0 && items.length > 0 ? "All done" : `${remaining} remaining`}
          </span>
        </div>
      ) : null}

      <div className="divide-y divide-border/25">
        {items.map((item, idx) => {
          const checked = Boolean(item.checked);
          const label = resolveText(item.label ?? item.title, dataModel, basePath, itemIndex);
          const subtitle = resolveText(item.subtitle ?? item.description, dataModel, basePath, itemIndex);
          const amt = typeof item.amount === "number" ? item.amount : typeof item.price === "number" ? item.price : null;
          return (
            <div
              key={String(item.id ?? idx)}
              onClick={() => toggle(idx)}
              className="flex cursor-pointer items-center gap-3 py-2.5 transition-opacity"
            >
              <span
                className={cn(
                  "flex h-5 w-5 shrink-0 items-center justify-center rounded-full border transition-colors",
                  checked ? "border-primary bg-primary text-primary-foreground" : "border-muted-foreground/50",
                )}
              >
                {checked ? "✓" : null}
              </span>
              <div className="min-w-0 flex-1">
                <div
                  className={cn(
                    "text-sm font-medium",
                    checked && strikeChecked ? "text-muted-foreground line-through" : "text-foreground",
                  )}
                >
                  {label}
                </div>
                {subtitle ? <div className="text-xs text-muted-foreground">{subtitle}</div> : null}
              </div>
              {amt !== null ? (
                <span className={cn("text-sm font-semibold", checked ? "text-foreground" : "text-muted-foreground/60")}>
                  {formatAmount(amt, currency)}
                </span>
              ) : null}
              {allowDelete ? (
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    remove(idx);
                  }}
                  className="rounded-full px-1.5 py-0.5 text-xs text-muted-foreground hover:text-foreground"
                  aria-label="Delete"
                >
                  ✕
                </button>
              ) : null}
            </div>
          );
        })}
      </div>

      {showTotal && items.length > 0 ? (
        <div className="flex items-center justify-between border-t border-border/35 pt-3">
          <div>
            <div className="text-sm font-semibold">{totalLabel}</div>
            <div className="text-xs text-muted-foreground">
              {checkedCount} of {items.length} selected
            </div>
          </div>
          <div className="text-lg font-bold">{formatAmount(total, currency)}</div>
        </div>
      ) : null}

      {allowAdd ? (
        <div className="mt-1 flex flex-col gap-2">
          <input
            type="text"
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") add();
            }}
            placeholder={addPlaceholder}
            className="w-full rounded-[16px] border border-border/50 bg-transparent px-3.5 py-2 text-sm outline-none focus:border-primary"
          />
          <button
            type="button"
            disabled={!draft.trim()}
            onClick={add}
            className="w-full rounded-full bg-primary px-4 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-40"
          >
            + Add
          </button>
        </div>
      ) : null}
    </div>
  );
}

function A2uiNode({
  nodeId,
  components,
  dataModel,
  onUpdateData,
  onAction,
  isStreaming = false,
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
  isStreaming?: boolean;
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
      isStreaming={isStreaming}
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
        <div className={cn("grid gap-2.5", cols === 3 ? "grid-cols-3" : cols === 1 ? "grid-cols-1" : "grid-cols-2")}>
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
            "rounded-[16px] border border-border/30 bg-muted/35 p-3.5",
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
      const tone = typeof props.tone === "string" ? props.tone : null;
      const sliderObj =
        props.slider && typeof props.slider === "object" && !Array.isArray(props.slider)
          ? (props.slider as Record<string, unknown>)
          : null;
      const sliderBind = sliderObj ? String(sliderObj.bind ?? `/metric_${node.id}`) : "";
      const sliderVal = sliderObj
        ? Number(resolveValue(sliderObj.value ?? { path: sliderBind }, dataModel, basePath, itemIndex) ?? Number(sliderObj.min ?? 0))
        : 0;

      const valueSizeClass =
        value.length > 18
          ? "text-base leading-snug"
          : value.length > 11
            ? "text-lg leading-tight"
            : "text-2xl leading-tight";

      return (
        <div className="flex h-full flex-col justify-between gap-2 rounded-[16px] border border-border/25 bg-muted/35 p-3.5">
          {label ? (
            <div className="line-clamp-2 text-xs font-medium text-muted-foreground">{label}</div>
          ) : null}
          <div>
            <div className={cn("break-words font-bold tracking-tight", valueSizeClass, toneValueClass(tone))}>{value}</div>
            {delta ? (
              delta.length <= 18 ? (
                <span className="mt-1 inline-block rounded-[10px] bg-primary/15 px-2 py-0.5 text-[11px] font-semibold text-primary">
                  {delta}
                </span>
              ) : (
                <div className="mt-1 text-xs font-medium text-muted-foreground">{delta}</div>
              )
            ) : null}
            {subtitle ? <div className="mt-0.5 text-xs text-muted-foreground">{subtitle}</div> : null}
          </div>
          {sliderObj ? (
            <input
              type="range"
              min={Number(sliderObj.min ?? 0)}
              max={Number(sliderObj.max ?? 100)}
              step={Number(sliderObj.step ?? 1)}
              value={sliderVal}
              onChange={(e) => onUpdateData(sliderBind, Number(e.target.value))}
              className="mt-1 w-full accent-primary"
            />
          ) : null}
        </div>
      );
    }

    case "Checklist":
      return (
        <A2uiChecklist
          node={node}
          dataModel={dataModel}
          onUpdateData={onUpdateData}
          basePath={basePath}
          itemIndex={itemIndex}
        />
      );

    case "PhotoCollage": {
      const rawImgs = Array.isArray(props.images) ? props.images : [];
      const imgs = rawImgs
        .map((it) => {
          if (typeof it === "string") return { url: it, badge: "" };
          if (it && typeof it === "object") {
            const o = it as Record<string, unknown>;
            return {
              url: resolveText(o.url ?? o.src, dataModel, basePath, itemIndex),
              badge: resolveText(o.badge ?? o.source, dataModel, basePath, itemIndex),
            };
          }
          return null;
        })
        .filter((x): x is { url: string; badge: string } => Boolean(x && /^https?:|^data:image\//i.test(x.url)));

      if (imgs.length === 0) return null;
      const hideOnErr = (e: React.SyntheticEvent<HTMLImageElement>) => {
        const el = e.currentTarget;
        el.style.display = "none";
        const parent = el.parentElement;
        if (parent && parent.querySelectorAll("img:not([style*='display: none'])").length === 0) {
          parent.style.display = "none";
        }
      };
      if (imgs.length === 1) {
        return (
          <div className="relative overflow-hidden rounded-[20px]">
            <img src={imgs[0].url} alt="" onError={hideOnErr} className="aspect-[16/10] w-full object-cover object-top" />
          </div>
        );
      }
      if (imgs.length === 2) {
        return (
          <div className="grid grid-cols-2 gap-1 overflow-hidden rounded-[20px]">
            {imgs.map((img, i) => (
              <img key={i} src={img.url} alt="" onError={hideOnErr} className="h-44 w-full object-cover object-top" />
            ))}
          </div>
        );
      }
      const overflow = Math.max(0, imgs.length - 3);
      return (
        <div className="grid h-52 grid-cols-5 gap-1 overflow-hidden rounded-[20px]">
          <img src={imgs[0].url} alt="" onError={hideOnErr} className="col-span-3 h-full w-full object-cover object-top" />
          <div className="col-span-2 grid grid-rows-2 gap-1">
            <img src={imgs[1].url} alt="" onError={hideOnErr} className="h-full w-full object-cover object-top" />
            <div className="relative h-full w-full">
              <img src={imgs[2].url} alt="" onError={hideOnErr} className="h-full w-full object-cover object-top" />
              {overflow > 0 ? (
                <span className="absolute bottom-2 right-2 rounded-full bg-black/70 px-2.5 py-0.5 text-xs font-semibold text-white">
                  +{overflow}
                </span>
              ) : null}
            </div>
          </div>
        </div>
      );
    }

    case "ShowcaseCard": {
      const layout = String(props.layout ?? "vertical").toLowerCase();
      const img = resolveText(props.image ?? props.imageUrl, dataModel, basePath, itemIndex);
      const imageBadge = resolveText(props.imageBadge ?? props.source, dataModel, basePath, itemIndex);
      const title = resolveText(props.title, dataModel, basePath, itemIndex);
      const subtitle = resolveText(props.subtitle, dataModel, basePath, itemIndex);
      const badge = resolveText(props.badge, dataModel, basePath, itemIndex);
      const description = resolveText(props.description, dataModel, basePath, itemIndex);
      const effectiveDescription = description || (layout === "horizontal" ? subtitle : "");
      const bulletsTitle = resolveText(props.bulletsTitle ?? props.bullets_title, dataModel, basePath, itemIndex);
      const bullets = Array.isArray(props.bullets) ? props.bullets.map((b) => String(b)).slice(0, 6) : [];
      const price = resolveText(props.price, dataModel, basePath, itemIndex);
      const priceSubtitle = resolveText(props.priceSubtitle, dataModel, basePath, itemIndex);
      const validImg = /^https?:|^data:image\//i.test(img) ? img : "";
      const hideWrapperOnErr = (e: React.SyntheticEvent<HTMLImageElement>) => {
        if (e.currentTarget.parentElement) {
          e.currentTarget.parentElement.style.display = "none";
        }
      };

      if (layout === "horizontal") {
        return (
          <div
            onClick={props.action ? () => onAction(props.action, basePath, itemIndex) : undefined}
            className={cn("flex gap-3", props.action ? "cursor-pointer" : "")}
          >
            {validImg ? (
              <div className="flex h-24 w-20 shrink-0 items-center justify-center overflow-hidden rounded-[16px] bg-muted/40 p-1">
                <img src={validImg} alt={title} onError={hideWrapperOnErr} className="h-full w-full object-contain" />
              </div>
            ) : null}
            <div className="min-w-0 flex-1 space-y-1">
              {badge ? (
                <span className={cn("inline-block rounded-full border px-2 py-0.5 text-[11px] font-semibold", toneBadgeClass(String(props.badgeTone ?? "")))}>
                  {badge}
                </span>
              ) : null}
              {title ? <div className="text-sm font-semibold">{title}</div> : null}
              {effectiveDescription ? <div className="text-xs leading-relaxed text-muted-foreground">{effectiveDescription}</div> : null}
              {bulletsTitle ? <div className="text-xs font-semibold">{bulletsTitle}</div> : null}
              {bullets.length > 0 ? (
                <ul className="space-y-0.5 text-xs text-muted-foreground">
                  {bullets.map((b, i) => (
                    <li key={i}>• {b}</li>
                  ))}
                </ul>
              ) : null}
              {price ? (
                <div className="flex items-baseline gap-1.5">
                  <span className="text-sm font-bold">{price}</span>
                  {priceSubtitle ? <span className="text-xs text-muted-foreground">{priceSubtitle}</span> : null}
                </div>
              ) : null}
            </div>
          </div>
        );
      }

      return (
        <div
          onClick={props.action ? () => onAction(props.action, basePath, itemIndex) : undefined}
          className={cn("flex flex-col gap-2", props.action ? "cursor-pointer" : "")}
        >
          {validImg ? (
            <div className="relative overflow-hidden rounded-[18px]">
              <img src={validImg} alt={title} onError={hideWrapperOnErr} className="aspect-[16/9] w-full object-cover" />
              {imageBadge ? (
                <span className="absolute bottom-2.5 left-2.5 rounded-full bg-black/65 px-2.5 py-0.5 text-[11px] font-medium text-white">
                  {imageBadge}
                </span>
              ) : null}
            </div>
          ) : null}
          {title ? <div className="text-[15px] font-semibold leading-snug">{title}</div> : null}
          {badge || subtitle ? (
            <div className="flex flex-wrap items-center gap-2">
              {badge ? (
                <span className={cn("shrink-0 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold", toneBadgeClass(String(props.badgeTone ?? "")))}>
                  {badge}
                </span>
              ) : null}
              {subtitle ? <span className="text-xs text-muted-foreground">{subtitle}</span> : null}
            </div>
          ) : null}
          {description ? <div className="text-xs leading-relaxed text-muted-foreground">{description}</div> : null}
          {bulletsTitle ? <div className="text-xs font-semibold">{bulletsTitle}</div> : null}
          {bullets.length > 0 ? (
            <ul className="space-y-0.5 text-xs text-muted-foreground">
              {bullets.map((b, i) => (
                <li key={i}>• {b}</li>
              ))}
            </ul>
          ) : null}
          {price ? (
            <div className="flex items-baseline gap-2">
              <span className="text-base font-bold">{price}</span>
              {priceSubtitle ? <span className="text-xs text-muted-foreground">{priceSubtitle}</span> : null}
            </div>
          ) : null}
        </div>
      );
    }

    case "ChoicePicker": {
      const label = resolveText(props.label, dataModel, basePath, itemIndex);
      const bind = String(props.bind ?? `/choice_${node.id}`);
      const current = resolveText(props.value ?? { path: bind }, dataModel, basePath, itemIndex);
      const options = Array.isArray(props.options) ? props.options : [];
      return (
        <div className="flex flex-col gap-1.5">
          {label ? <div className="text-xs font-semibold text-muted-foreground">{label}</div> : null}
          <div className="divide-y divide-border/25">
            {options.map((opt, i) => {
              const val = typeof opt === "string" ? opt : String((opt as Record<string, unknown>).value ?? (opt as Record<string, unknown>).label ?? "");
              const lbl = typeof opt === "string" ? opt : String((opt as Record<string, unknown>).label ?? val);
              const desc = typeof opt === "object" && opt ? String((opt as Record<string, unknown>).description ?? "") : "";
              const selected = current === val;
              return (
                <button
                  key={i}
                  type="button"
                  onClick={() => onUpdateData(bind, val)}
                  className="flex w-full items-center gap-3 py-2.5 text-left"
                >
                  <span
                    className={cn(
                      "flex h-5 w-5 shrink-0 items-center justify-center rounded-full border",
                      selected ? "border-primary bg-primary" : "border-muted-foreground/50",
                    )}
                  >
                    {selected ? <span className="h-2 w-2 rounded-full bg-primary-foreground" /> : null}
                  </span>
                  <div className="min-w-0 flex-1">
                    <div className={cn("text-sm", selected ? "font-semibold" : "font-normal")}>{lbl}</div>
                    {desc ? <div className="text-xs text-muted-foreground">{desc}</div> : null}
                  </div>
                </button>
              );
            })}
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
        <span className={cn("inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-semibold", toneBadgeClass(String(props.tone ?? "")))}>
          {label}
        </span>
      );
    }

    case "Divider":
      return <hr className="my-1 border-border/35" />;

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
        <div className="flex items-center gap-3 rounded-[16px] border border-border/25 bg-muted/35 p-3">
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
      const prefix = String(props.prefix ?? "");
      const unit = String(props.unit ?? "");
      const maxVal = Math.max(1, ...data.map((d) => Number(d.value ?? 0)));
      return (
        <div className="flex flex-col gap-2">
          {title ? <div className="text-sm font-semibold">{title}</div> : null}
          <div className="flex h-40 items-end gap-2.5 pt-4">
            {data.map((d, idx) => {
              const v = Number(d.value ?? 0);
              const pct = Math.max(4, Math.round((v / maxVal) * 100));
              return (
                <div key={idx} className="flex h-full flex-1 flex-col items-center justify-end gap-1.5">
                  <span className="text-[11px] font-semibold text-muted-foreground">
                    {prefix}{v}{unit ? ` ${unit}` : ""}
                  </span>
                  <div className="w-full max-w-[44px] rounded-t-md bg-primary/90 transition-all" style={{ height: `${pct}%` }} />
                  <span className="max-w-full truncate text-[11px] text-muted-foreground">{String(d.label ?? "")}</span>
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
      const fullWidth = Boolean(props.fullWidth ?? props.full_width);
      return (
        <button
          type="button"
          onClick={() => onAction(props.action, basePath, itemIndex)}
          className={cn(
            "inline-flex items-center justify-center rounded-full px-4 py-2.5 text-xs font-semibold transition-transform active:scale-[0.98]",
            fullWidth ? "w-full" : "",
            variant === "primary" || variant === "filled"
              ? "bg-primary text-primary-foreground"
              : variant === "outlined"
                ? "border border-border/50 bg-transparent text-foreground"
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
        <div className="rounded-[16px] border border-border/25 bg-muted/35 px-3.5 py-2.5">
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
        <div className="flex rounded-full border border-border/25 bg-muted/35 p-1">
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
        <div className="overflow-x-auto">
          <table className="w-full min-w-[320px] border-collapse text-sm">
            <thead>
              <tr className="border-b border-border/40">
                {cols.map((c, i) => (
                  <th key={i} className="px-2 py-2.5 text-left text-xs font-semibold text-foreground">
                    {String(c.label ?? c.key ?? "")}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.map((r, ri) => (
                <tr key={ri} className="border-b border-border/20 last:border-b-0">
                  {cols.map((c, ci) => {
                    const txt = resolveText(r[String(c.key ?? "")], dataModel, basePath, itemIndex);
                    const norm = txt.trim().toLowerCase();
                    const isYes = ci > 0 && (norm === "yes" || norm === "✓" || norm === "free" || norm === "included");
                    const isNo = ci > 0 && (norm === "no" || norm === "✗" || norm === "none" || norm === "n/a");
                    return (
                      <td
                        key={ci}
                        className={cn(
                          "px-2 py-2.5 align-top text-xs",
                          ci === 0 ? "font-medium text-foreground" : isNo ? "text-muted-foreground" : "text-foreground/90",
                        )}
                      >
                        {isYes ? (
                          <span className="inline-block rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-400">
                            {txt.trim()}
                          </span>
                        ) : (
                          txt
                        )}
                      </td>
                    );
                  })}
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
      const title = resolveText(props.title, dataModel, basePath, itemIndex, node.type === "McpApp" ? "MCP App" : "");
      const height = Math.min(540, Math.max(140, Number(props.height ?? 300)));
      if (!html) return null;
      return (
        <LiveWebCanvas
          html={html}
          title={title}
          requestedHeight={height}
          isStreaming={isStreaming}
        />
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

function analyzeStreamingWebHtml(rawHtml: string) {
  const styles: string[] = [];
  const scripts: string[] = [];
  let working = rawHtml;

  working = working.replace(/<style\b[^>]*>([\s\S]*?)<\/style>/gi, (_m, css: string) => {
    const t = css.trim();
    if (t) styles.push(t);
    return "";
  });
  const hasUnclosedStyle = /<style\b[^>]*>[\s\S]*$/i.test(working);
  if (hasUnclosedStyle) {
    working = working.replace(/<style\b[^>]*>[\s\S]*$/i, "");
  }

  working = working.replace(/<script\b[^>]*>([\s\S]*?)<\/script>/gi, (_m, js: string) => {
    const t = js.trim();
    if (t) scripts.push(t);
    return "";
  });
  const hasUnclosedScript = /<script\b[^>]*>[\s\S]*$/i.test(working);
  if (hasUnclosedScript) {
    working = working.replace(/<script\b[^>]*>[\s\S]*$/i, "");
  }

  const bodyAttrs = working.match(/<body\b([^>]*)>/i)?.[1] ?? "";
  const bodyClassMatch = bodyAttrs.match(/\bclass\s*=\s*(?:"([^"]*)"|'([^']*)')/i);
  const bodyClass = (bodyClassMatch?.[1] || bodyClassMatch?.[2] || "").trim();
  const bodyStyleMatch = bodyAttrs.match(/\bstyle\s*=\s*(?:"([^"]*)"|'([^']*)')/i);
  const bodyStyle = (bodyStyleMatch?.[1] || bodyStyleMatch?.[2] || "").trim();

  working = working
    .replace(/<!doctype[^>]*>/gi, "")
    .replace(/<head\b[^>]*>[\s\S]*?<\/head>/gi, "")
    .replace(/<head\b[^>]*>[\s\S]*$/gi, "")
    .replace(/<\/?(?:html|body)\b[^>]*>/gi, "");

  const lastComment = working.lastIndexOf("<!--");
  if (lastComment >= 0 && working.indexOf("-->", lastComment + 4) < 0) {
    working = working.slice(0, lastComment);
  }
  const lastLt = working.lastIndexOf("<");
  const lastGt = working.lastIndexOf(">");
  if (lastLt > lastGt) {
    working = working.slice(0, lastLt);
  }

  const bodyHtml = working.trim();
  const withoutComments = bodyHtml.replace(/<!--[\s\S]*?-->/g, "");
  const plainText = withoutComments.replace(/<[^>]+>/g, " ").replace(/\s+/g, " ").trim();
  const hasVisibleDom =
    plainText.length >= 2 ||
    /<(?:svg|path|rect|circle|ellipse|polygon|polyline|line|button|input|select|textarea|table|img|h[1-6]|li|label|meter|progress)\b/i.test(
      withoutComments,
    );

  return {
    stylesCss: styles.join("\n"),
    bodyHtml,
    bodyClass,
    bodyStyle,
    scripts,
    readyToRevealLive: hasVisibleDom && !hasUnclosedStyle,
  };
}

function buildWebUiStreamingShellHtml(frameId: string): string {
  return `<!doctype html>
<html>
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1" />
<style id="lc-stream-core">
  *, *::before, *::after { box-sizing: border-box; }
  html, body {
    margin: 0; padding: 0; background: transparent; color: inherit;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, system-ui, sans-serif;
    font-size: 14px; line-height: 1.45; overflow-x: hidden;
  }
  body.lc-streaming { pointer-events: none; user-select: none; }
  @keyframes lcReveal { from { opacity: 0; transform: translateY(6px) scale(0.975); } to { opacity: 1; transform: none; } }
  @keyframes lcSvgReveal { from { opacity: 0; } to { opacity: 1; } }
  .lc-enter { animation: lcReveal 260ms cubic-bezier(0.22, 1, 0.36, 1) both; }
  .lc-enter-svg { animation: lcSvgReveal 220ms ease-out both; }
  @keyframes lcShimmer { 0% { background-position: 200% 0; } 100% { background-position: -200% 0; } }
  body.lc-streaming canvas {
    background: linear-gradient(110deg, rgba(128,128,128,.08) 28%, rgba(128,128,128,.18) 50%, rgba(128,128,128,.08) 72%);
    background-size: 220% 100%; animation: lcShimmer 1.6s ease-in-out infinite; border-radius: 12px;
  }
  @media (prefers-reduced-motion: reduce) {
    .lc-enter, .lc-enter-svg, body.lc-streaming canvas { animation: none !important; }
  }
</style>
<style id="lc-stream-user"></style>
<script>
(function() {
  var frameId = ${JSON.stringify(frameId)};
  var lastCss = "";
  var finalized = false;
  function reportHeight() {
    if (!document.body) return;
    var bodyScroll = document.body.scrollHeight || 0;
    var bodyRect = document.body.getBoundingClientRect ? document.body.getBoundingClientRect().height : 0;
    var h = Math.ceil(Math.max(bodyScroll, bodyRect)) + 6;
    if (h > 40 && window.parent) window.parent.postMessage({ type: "lc-height", frameId: frameId, height: h }, "*");
  }
  function applyBodyMeta(bodyClass, bodyStyle, streaming) {
    if (!document.body) return;
    var cls = (bodyClass || "").trim();
    if (streaming) cls = cls ? cls + " lc-streaming" : "lc-streaming";
    document.body.className = cls;
    var st = (bodyStyle || "").trim();
    if (st) document.body.setAttribute("style", st);
    else document.body.removeAttribute("style");
  }
  function syncAttrs(target, source) {
    for (var i = target.attributes.length - 1; i >= 0; i--) {
      var n = target.attributes[i].name;
      if (n !== "class" && !source.hasAttribute(n)) target.removeAttribute(n);
    }
    for (var j = 0; j < source.attributes.length; j++) {
      var a = source.attributes[j];
      if (a.name !== "class" && target.getAttribute(a.name) !== a.value) target.setAttribute(a.name, a.value);
    }
    var anim = target.classList && target.classList.contains("lc-enter") ? "lc-enter"
      : (target.classList && target.classList.contains("lc-enter-svg") ? "lc-enter-svg" : "");
    var nextCls = source.getAttribute("class") || "";
    var curCls = (target.getAttribute("class") || "").replace(/\\blc-enter(?:-svg)?\\b/g, "").trim();
    if (curCls !== nextCls.trim()) {
      target.setAttribute("class", anim ? (nextCls ? nextCls + " " + anim : anim) : nextCls);
    }
  }
  function attachReveal(node) {
    if (!node || node.nodeType !== 1 || !node.classList) return;
    var tag = node.nodeName.toLowerCase();
    if (tag === "br" || tag === "style" || tag === "script" || tag === "defs") return;
    var cls = (node.namespaceURI === "http://www.w3.org/2000/svg" && tag !== "svg") ? "lc-enter-svg" : "lc-enter";
    node.classList.add(cls);
    var done = function() { if (node.classList) node.classList.remove(cls); };
    node.addEventListener("animationend", done, { once: true });
    setTimeout(done, 340);
  }
  function morphChildren(targetParent, sourceParent, animateNew) {
    var nextNodes = Array.prototype.slice.call(sourceParent.childNodes);
    var curIdx = 0;
    for (var i = 0; i < nextNodes.length; i++) {
      var nextNode = nextNodes[i];
      var existing = targetParent.childNodes[curIdx];
      if (!existing) {
        var added = targetParent.appendChild(nextNode);
        if (animateNew) attachReveal(added);
        curIdx++; continue;
      }
      if (existing.nodeType === nextNode.nodeType && existing.nodeName === nextNode.nodeName && existing.namespaceURI === nextNode.namespaceURI) {
        if (existing.nodeType === 3) {
          if (existing.nodeValue !== nextNode.nodeValue) existing.nodeValue = nextNode.nodeValue;
        } else if (existing.nodeType === 1) {
          syncAttrs(existing, nextNode);
          morphChildren(existing, nextNode, animateNew);
        }
        curIdx++;
      } else {
        var ins = targetParent.insertBefore(nextNode, existing);
        if (animateNew) attachReveal(ins);
        curIdx++;
      }
    }
    while (targetParent.childNodes.length > curIdx) targetParent.removeChild(targetParent.lastChild);
  }
  function applyCss(css) {
    var next = css || "";
    if (next !== lastCss) {
      var el = document.getElementById("lc-stream-user");
      if (el) el.textContent = next;
      lastCss = next;
    }
  }
  window.addEventListener("message", function(ev) {
    var d = ev && ev.data;
    if (!d || d.frameId !== frameId) return;
    if (d.type === "lc-patch" && !finalized) {
      applyCss(d.css);
      if (document.body) {
        applyBodyMeta(d.bodyClass, d.bodyStyle, true);
        var tpl = document.createElement("template");
        tpl.innerHTML = d.bodyHtml || "";
        morphChildren(document.body, tpl.content, true);
      }
      requestAnimationFrame(reportHeight);
    } else if (d.type === "lc-finalize" && !finalized) {
      finalized = true;
      applyCss(d.css);
      if (document.body) {
        applyBodyMeta(d.bodyClass, d.bodyStyle, false);
        var tpl2 = document.createElement("template");
        tpl2.innerHTML = d.bodyHtml || "";
        morphChildren(document.body, tpl2.content, false);
        var animNodes = document.body.querySelectorAll(".lc-enter, .lc-enter-svg");
        for (var k = 0; k < animNodes.length; k++) {
          animNodes[k].classList.remove("lc-enter", "lc-enter-svg");
        }
      }
      var scripts = Array.isArray(d.scripts) ? d.scripts : [];
      for (var i = 0; i < scripts.length; i++) {
        try {
          var s = document.createElement("script");
          s.textContent = scripts[i];
          (document.body || document.head).appendChild(s);
        } catch (e) {}
      }
      try {
        document.dispatchEvent(new Event("DOMContentLoaded"));
        window.dispatchEvent(new Event("load"));
      } catch (e) {}
      reportHeight();
      setTimeout(reportHeight, 90);
      setTimeout(reportHeight, 320);
    }
  });
  window.addEventListener("load", function() {
    if (typeof ResizeObserver !== "undefined" && document.body) {
      new ResizeObserver(reportHeight).observe(document.body);
    }
    if (typeof MutationObserver !== "undefined" && document.body) {
      new MutationObserver(function() { requestAnimationFrame(reportHeight); }).observe(document.body, { childList: true, subtree: true });
    }
    if (window.parent) window.parent.postMessage({ type: "lc-ready", frameId: frameId }, "*");
  });
})();
</script>
</head>
<body class="lc-streaming"></body>
</html>`;
}

function LiveWebCanvas({
  html,
  title,
  requestedHeight,
  isStreaming,
}: {
  html: string;
  title: string;
  requestedHeight: number;
  isStreaming: boolean;
}) {
  const startedStreamingRef = React.useRef(isStreaming);
  const startedStreaming = startedStreamingRef.current;
  const frameId = React.useId();
  const iframeRef = React.useRef<HTMLIFrameElement | null>(null);
  const [shellReady, setShellReady] = React.useState(!startedStreaming);
  const [height, setHeight] = React.useState(startedStreaming && isStreaming ? Math.min(180, requestedHeight) : requestedHeight);
  const [reloadFallback, setReloadFallback] = React.useState(false);
  const lastFinalizedHtmlRef = React.useRef<string | null>(null);
  const lastPushRef = React.useRef(0);

  const shellSrcDoc = React.useMemo(
    () => (startedStreaming && !reloadFallback ? buildWebUiStreamingShellHtml(frameId) : html),
    [startedStreaming, reloadFallback, frameId, startedStreaming && !reloadFallback ? "" : html],
  );
  const snapshot = React.useMemo(
    () => (startedStreaming && !reloadFallback ? analyzeStreamingWebHtml(html) : null),
    [startedStreaming, reloadFallback, html],
  );

  React.useEffect(() => {
    if (!startedStreaming || reloadFallback) return;
    const onMsg = (ev: MessageEvent) => {
      const d = ev.data;
      if (!d || d.frameId !== frameId) return;
      if (d.type === "lc-ready") setShellReady(true);
      if (d.type === "lc-height" && typeof d.height === "number") {
        setHeight(Math.max(100, Math.min(760, d.height)));
      }
    };
    window.addEventListener("message", onMsg);
    return () => window.removeEventListener("message", onMsg);
  }, [startedStreaming, reloadFallback, frameId]);

  React.useEffect(() => {
    if (!startedStreaming || reloadFallback || !shellReady || !snapshot) return;
    const win = iframeRef.current?.contentWindow;
    if (!win) return;

    if (isStreaming) {
      if (!snapshot.readyToRevealLive) return;
      const now = Date.now();
      const wait = 90 - (now - lastPushRef.current);
      const send = () => {
        lastPushRef.current = Date.now();
        win.postMessage(
          {
            type: "lc-patch",
            frameId,
            css: snapshot.stylesCss,
            bodyHtml: snapshot.bodyHtml,
            bodyClass: snapshot.bodyClass,
            bodyStyle: snapshot.bodyStyle,
          },
          "*",
        );
      };
      if (wait > 0) {
        const t = window.setTimeout(send, wait);
        return () => window.clearTimeout(t);
      }
      send();
    } else if (lastFinalizedHtmlRef.current == null) {
      lastFinalizedHtmlRef.current = html;
      win.postMessage(
        {
          type: "lc-finalize",
          frameId,
          css: snapshot.stylesCss,
          bodyHtml: snapshot.bodyHtml,
          bodyClass: snapshot.bodyClass,
          bodyStyle: snapshot.bodyStyle,
          scripts: snapshot.scripts,
        },
        "*",
      );
    } else if (lastFinalizedHtmlRef.current !== html) {
      lastFinalizedHtmlRef.current = html;
      setReloadFallback(true);
    }
  }, [startedStreaming, reloadFallback, shellReady, isStreaming, html, snapshot, frameId]);

  const showShimmer = startedStreaming && !reloadFallback && isStreaming && (!shellReady || !snapshot?.readyToRevealLive);

  return (
    <div
      className="relative overflow-hidden rounded-[20px] transition-[height] duration-300 ease-out"
      style={{ height }}
    >
      <iframe
        ref={iframeRef}
        title={title || "Interactive View"}
        srcDoc={shellSrcDoc}
        sandbox="allow-scripts"
        className="h-full w-full border-0 bg-transparent"
      />
      {showShimmer ? (
        <div className="absolute inset-0 flex flex-col gap-3 rounded-[20px] border border-border/30 bg-muted/40 p-4 backdrop-blur-sm">
          {title ? (
            <div className="flex items-center gap-2 text-xs font-semibold text-foreground/85">
              <span className="h-2 w-2 animate-pulse rounded-full bg-primary" />
              <span className="truncate">{title}</span>
            </div>
          ) : (
            <div className="h-2.5 w-2/5 animate-pulse rounded-full bg-muted-foreground/25" />
          )}
          <div className="h-16 w-full animate-pulse rounded-[14px] bg-muted-foreground/15" />
          <div className="h-2 w-3/5 animate-pulse rounded-full bg-muted-foreground/15" />
        </div>
      ) : null}
    </div>
  );
}
