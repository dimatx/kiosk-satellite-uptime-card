const assert = require("node:assert/strict");
const { readFileSync } = require("node:fs");
const { join } = require("node:path");
const { test } = require("node:test");

const root = join(__dirname, "..");
const summary = JSON.parse(readFileSync(join(root, "assets", "cards", "uptime.json")));
const popup = JSON.parse(readFileSync(join(root, "assets", "cards", "uptime-details.json")));

const helpers = {
  str: (v) => String(v),
  num: (v) => (v == null || Number.isNaN(Number(v)) ? null : Number(v)),
  len: (v) => (v == null ? 0 : v.length),
  join: (list, sep) => list.join(sep),
  clamp: (x, lo, hi) => Math.min(hi, Math.max(lo, x)),
  floor: Math.floor,
  max: Math.max,
  alpha: (c, v) => `alpha(${c},${v})`,
  lower: (v) => String(v).toLowerCase(),
  minutes_until: () => -125,
};

// The template expressions are a subset of JavaScript expressions, so evaluate them as such.
function evaluate(expression, scope) {
  if (typeof expression !== "string" || !expression.startsWith("=")) return expression;
  const names = Object.keys(scope);
  return Function(...names, `return (${expression.slice(1)});`)(...names.map((n) => scope[n]));
}

function lets(block, scope) {
  const out = { ...scope };
  for (const [name, expression] of Object.entries(block.let)) out[name] = evaluate(expression, out);
  return out;
}

const size = { row: 48, gap: 8, name: 16, state: 13, radius: 12 };
const skin = { text: "text", muted: "muted", box: "box" };

function card(uptime, { columns = 12, rows = 2, alert_background, healthy_background } = {}) {
  const config = { grid_options: { columns, rows }, alert_background, healthy_background };
  return lets(summary, { ...helpers, data: { uptime }, config, size, skin, now: { minute: 1 } });
}

const up = { state: "up", stale: false, total: 92, down: 0, unknown: 0, attention: 0, paused: 2, counts_text: "90/92 up · 2 paused" };
const down = { state: "down", stale: false, total: 10, down: 2, unknown: 1, attention: 0, paused: 0,
  counts_text: "7/10 up · 2 down · 1 unknown", down_names: ["NAS", "Router"], unknown_names: ["Printer"] };

test("reads like a native tile: name first, short status second, heart-pulse icon", () => {
  const c = card(up);
  assert.equal(c.title_text, "Uptime");
  assert.equal(c.status_text, "90/90 up · 2 paused");
  const row = summary.child.children[0].children;
  assert.equal(evaluate(row[1].children[0].text, c), "Uptime");
  assert.equal(row[1].children[0].weight, "semibold");
  assert.equal(row[0].child.icon, "mdi:heart-pulse");
  assert.equal(summary.child.children[1].children[0].child.icon, "mdi:heart-pulse");
});

test("healthy uses the native tiles' green in a tinted disc, no card fill", () => {
  const c = card(up);
  assert.equal(c.icon_color, "#4caf50");
  assert.equal(c.disc_fill, "alpha(#4caf50,0.18)");
  assert.equal(evaluate(summary.fill, c), null);
  assert.equal(card(up, { columns: 4, rows: 3 }).status_text, "90/90 up");
});

test("down is red on the icon by default and lists names when wide", () => {
  const c = card(down);
  assert.equal(c.icon_color, "#ef5350");
  assert.equal(evaluate(summary.fill, c), null);
  assert.deepEqual(c.names, ["NAS", "Router"]);
  assert.equal(c.status_text, "NAS, Router");
  assert.equal(card(down, { columns: 6, rows: 2 }).status_text, "2 down");
});

test("the full-card option fills the card and whitens the content", () => {
  const c = card(down, { alert_background: "full" });
  assert.equal(evaluate(summary.fill, c), "#842029");
  assert.equal(c.icon_color, "#FFFFFF");
  assert.equal(c.primary_color, "#FFFFFF");
});

test("no monitors is amber, never all-clear", () => {
  const c = card({ state: "empty", stale: false, total: 0 });
  assert.equal(c.icon_color, "#ffb300");
  assert.equal(c.status_text, "No monitors found");
});

test("unreachable is gray and says so", () => {
  const c = card({ ...down, stale: true });
  assert.equal(c.icon_color, "#9e9e9e");
  assert.deepEqual(c.names, []);
  assert.equal(c.status_text, "Home Assistant unreachable");
  assert.equal(card({ ...down, stale: true }, { columns: 4, rows: 3 }).status_text, "Unreachable");
});

test("attention verdicts", () => {
  const one = { ...down, state: "attention", down: 0, unknown: 0, attention: 1 };
  assert.equal(card(one, { columns: 6, rows: 1 }).status_text, "1 needs attention");
  assert.equal(card({ ...one, attention: 3 }, { columns: 6, rows: 1 }).status_text, "3 need attention");
});

test("status lines: one on narrow tiles, up to two on wide ones that fit", () => {
  assert.equal(card(down, { columns: 6, rows: 2 }).status_lines, 1);
  assert.equal(card(down, { columns: 12, rows: 1 }).status_lines, 1);
  const c = card(down, { columns: 12, rows: 2 });
  assert.equal(c.status_lines, 2);
  const used = 20 + size.name * 1.15 + 2 + c.status_lines * size.state * 1.2;
  assert.ok(used <= 2 * size.row + size.gap, `${used} fits ${2 * size.row + size.gap}`);
});

test("layouts by size", () => {
  assert.equal(card(up, { columns: 4, rows: 3 }).vertical, true);
  assert.equal(card(up, { columns: 2, rows: 2 }).tiny, true);
  assert.equal(card(up, { columns: 2, rows: 3 }).vertical, false);
});

test("popup rows group by status and show a live duration", () => {
  const issues = [
    { id: "sensor.a", name: "A", status: "down", status_label: "Down", since_ms: 1, detail: "120 ms" },
    { id: "sensor.b", name: "B", status: "unknown", status_label: "Unknown", since_ms: 0, detail: "" },
  ];
  const scope = lets(popup, {
    ...helpers, data: { uptime: { ...down, issues } }, config: {}, size, skin, now: { minute: 5 },
  });
  const row = popup.child.children.find((child) => child.type === "repeat" && child.as === "issue").template;
  const minutesAgo = (m) => () => -m;
  const first = lets(row, { ...scope, issue: issues[0], index: 0, minutes_until: minutesAgo(125) });
  assert.equal(first.first, true);
  assert.equal(first.detail, "Down for 2h · 120 ms");
  assert.equal(evaluate(row.children[0].text, first), "Down · 2");
  const second = lets(row, { ...scope, issue: issues[1], index: 1, minutes_until: minutesAgo(0) });
  assert.equal(second.first, true);
  assert.equal(second.detail, "Unknown");
  assert.equal(evaluate(row.children[0].text, second), "Unknown · 1");
});

test("popup header names the provider", () => {
  const header = popup.child.children.find((child) => child.let && child.let.header);
  const scope = lets(popup, { ...helpers, data: { uptime: { ...up, provider: "checkmate" } }, config: {}, size, skin, now: { minute: 1 } });
  assert.equal(evaluate(header.text, lets(header, scope)), "Checkmate · 90/92 up · 2 paused");
  const manual = lets(popup, { ...helpers, data: { uptime: { ...up, provider: "" } }, config: {}, size, skin, now: { minute: 1 } });
  assert.equal(evaluate(header.text, lets(header, manual)), "90/92 up · 2 paused");
});

test("the all-up option turns the entire card green, like the Door card", () => {
  const c = card(up, { healthy_background: "full" });
  assert.equal(evaluate(summary.fill, c), "#174C35");
  assert.equal(c.disc_fill, "#256843");
  assert.equal(c.icon_color, "#A5E9C2");
  assert.equal(c.primary_color, "#FFFFFF");
  assert.equal(evaluate(summary.fill, card({ ...up, stale: true }, { healthy_background: "full" })), null);
  assert.equal(evaluate(summary.fill, card(down, { healthy_background: "full" })), null);
});

test("one affected monitor shows how long, on wide cards", () => {
  const one = { ...down, down: 1, unknown: 0, down_names: ["NAS"],
    issues: [{ id: "sensor.nas_status", name: "NAS", status: "down", status_label: "Down", since_ms: 1 }] };
  const c = card(one);
  assert.equal(c.status_text, "NAS down for 2h");
  assert.equal(evaluate(summary.child.children[0].children[1].children[1].items, c).length, 0);
  assert.equal(card(one, { columns: 6, rows: 2 }).status_text, "1 down");
  assert.equal(card({ ...one, stale: true }).status_text, "Home Assistant unreachable");
  assert.equal(card(down).status_text, "NAS, Router");
});
