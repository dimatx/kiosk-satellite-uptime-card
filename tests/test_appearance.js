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

function card(uptime, { columns = 12, rows = 2, alert_background } = {}) {
  const config = { grid_options: { columns, rows }, alert_background };
  return lets(summary, { ...helpers, data: { uptime }, config, size, skin });
}

const up = { state: "up", stale: false, down: 0, unknown: 0, attention: 0, paused: 2, counts_text: "90/92 up · 2 paused" };
const down = { state: "down", stale: false, down: 2, unknown: 1, attention: 0, paused: 0,
  counts_text: "7/10 up · 2 down · 1 unknown", down_names: ["NAS", "Router"], unknown_names: ["Printer"] };

test("healthy card is neutral with a green check and no repeated paused count", () => {
  const c = card(up);
  assert.equal(c.on_fill, false);
  assert.equal(c.disc_fill, "#174C35");
  assert.equal(c.icon_name, "mdi:check");
  assert.equal(c.status_text, "All up");
  assert.equal(c.show_counts, true);
  assert.equal(c.label_color, "muted");
});

test("paused count moves into the status when the counts line is hidden", () => {
  assert.equal(card(up, { columns: 12, rows: 1 }).status_text, "All up · 2 paused");
});

test("down fills the card red and lists the down monitors", () => {
  const c = card(down);
  assert.equal(c.on_fill, true);
  assert.equal(evaluate(summary.fill, c), "#842029");
  assert.deepEqual(c.names, ["NAS", "Router"]);
  assert.equal(c.status_text, "NAS, Router");
  assert.equal(c.label_color, "#FFFFFF");
});

test("icon-only alert keeps the card neutral and colors the disc", () => {
  const c = card(down, { alert_background: "icon" });
  assert.equal(c.on_fill, false);
  assert.equal(c.disc_fill, "#842029");
  assert.equal(c.icon_color, "#FFFFFF");
  assert.equal(c.text_color, "text");
});

test("no monitors is an amber setup problem, never all-clear", () => {
  const c = card({ state: "empty", stale: false, counts_text: "" });
  assert.equal(c.on_fill, true);
  assert.equal(evaluate(summary.fill, c), "#624410");
  assert.equal(c.status_text, "No monitors found");
});

test("unreachable is neutral, keeps counts and says so", () => {
  const c = card({ ...down, stale: true });
  assert.equal(c.on_fill, false);
  assert.equal(c.icon_name, "mdi:cloud-off-outline");
  assert.deepEqual(c.names, []);
  assert.equal(c.status_text, "Home Assistant unreachable");
  assert.equal(c.show_counts, true);
  assert.equal(card({ ...down, stale: true }, { columns: 6, rows: 1 }).status_text, "HA unreachable");
});

test("compact one-row card shows a short verdict", () => {
  assert.equal(card(down, { columns: 6, rows: 1 }).status_text, "2 down");
  assert.equal(card({ ...down, state: "attention", down: 0, unknown: 0, attention: 3 }, { columns: 6, rows: 1 }).status_text,
    "3 need attention");
});

test("the counts line takes room from the names instead of overflowing", () => {
  const withCounts = card(down, { columns: 12, rows: 2 });
  const without = card({ ...down, counts_text: "" }, { columns: 12, rows: 2 });
  assert.ok(withCounts.status_lines < without.status_lines, `${withCounts.status_lines} < ${without.status_lines}`);
  const lineHeight = size.name * 1.15;
  const used = 20 + size.state * 1.1 + 4 + withCounts.status_lines * lineHeight + 4 + size.state * 1.1;
  assert.ok(used <= 2 * size.row + size.gap, `${used} fits ${2 * size.row + size.gap}`);
});

test("layouts by size", () => {
  assert.equal(card(up, { columns: 4, rows: 3 }).vertical, true);
  assert.equal(card(up, { columns: 2, rows: 2 }).tiny, true);
  assert.equal(card(up, { columns: 6, rows: 2 }).show_counts, false);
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
