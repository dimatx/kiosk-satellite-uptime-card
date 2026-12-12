// SPDX-License-Identifier: MIT
package dimatx.ksuptime;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Turns one provider payload ({@code {"total":N,"issues":[...]}}) into the card data the Uptime
 * card templates read as {@code data.uptime}.
 *
 * <p>The provider's word is trusted: its state is shown as reported, mapped onto the card's
 * categories (down, unknown, attention, paused) without inventing freshness or staleness rules.
 * Precedence, most serious first: down, then unknown, then attention. Paused monitors are listed
 * on their own and never color the card. An empty discovery is its own state, never an all-clear.
 * The published map stays within the card-data limit of 16 keys.
 */
final class Rollup {
    private Rollup() {}

    /** How many issue and paused rows the popup can draw at once. */
    static final int MAX_ROWS = 50;

    private static final class Monitor {
        String id = "";
        String name = "";
        String category = "unknown";
        String label = "Unknown";
        long sinceMs;
        Double responseMs;
        Double uptimePct;
        Double certDays;
    }

    /** The data published before the first provider answer arrives. */
    static Map<String, Object> emptyData(String source, String state, boolean stale) {
        Map<String, Object> data = base(state, stale);
        data.put("total", 0);
        data.put("down", 0);
        data.put("unknown", 0);
        data.put("attention", 0);
        data.put("paused", 0);
        data.put("counts_text", "");
        data.put("down_names", new ArrayList<>());
        data.put("unknown_names", new ArrayList<>());
        data.put("attention_names", new ArrayList<>());
        data.put("issues", new ArrayList<>());
        data.put("issues_overflow", 0);
        data.put("paused_list", new ArrayList<>());
        data.put("paused_overflow", 0);
        return data;
    }

    static Map<String, Object> build(String source, String payloadJson) throws Exception {
        JSONObject root = new JSONObject(payloadJson);
        int total = Math.max(0, root.optInt("total", 0));
        JSONArray issues = root.optJSONArray("issues");
        List<Monitor> attention = new ArrayList<>();
        List<Monitor> down = new ArrayList<>();
        List<Monitor> paused = new ArrayList<>();
        List<Monitor> unknown = new ArrayList<>();
        if (issues != null) {
            for (int i = 0; i < issues.length(); i++) {
                Monitor monitor = parse(issues.optJSONObject(i));
                if (monitor == null) continue;
                switch (monitor.category) {
                    case "down": down.add(monitor); break;
                    case "paused": paused.add(monitor); break;
                    case "attention": attention.add(monitor); break;
                    case "up": break;
                    default: unknown.add(monitor); break;
                }
            }
        }
        Comparator<Monitor> longestFirst = Comparator
            .comparingLong((Monitor m) -> m.sinceMs == 0 ? Long.MAX_VALUE : m.sinceMs)
            .thenComparing(m -> m.name, String.CASE_INSENSITIVE_ORDER);
        down.sort(longestFirst);
        unknown.sort(longestFirst);
        attention.sort(longestFirst);
        paused.sort(Comparator.comparing(m -> m.name, String.CASE_INSENSITIVE_ORDER));

        int accounted = down.size() + unknown.size() + attention.size() + paused.size();
        int up = Math.max(0, total - accounted);
        String state = total == 0 ? "empty"
            : !down.isEmpty() ? "down"
            : !unknown.isEmpty() ? "unknown"
            : !attention.isEmpty() ? "attention" : "up";

        Map<String, Object> data = base(state, false);
        data.put("total", total);
        data.put("down", down.size());
        data.put("unknown", unknown.size());
        data.put("attention", attention.size());
        data.put("paused", paused.size());
        data.put("counts_text", countsText(up, total, down.size(), unknown.size(), attention.size(), paused.size()));
        data.put("down_names", names(down));
        data.put("unknown_names", names(unknown));
        data.put("attention_names", names(attention));

        List<Monitor> ordered = new ArrayList<>();
        ordered.addAll(down);
        ordered.addAll(unknown);
        ordered.addAll(attention);
        List<Object> issueRows = new ArrayList<>();
        for (Monitor monitor : ordered.subList(0, Math.min(MAX_ROWS, ordered.size()))) {
            issueRows.add(row(monitor));
        }
        data.put("issues", issueRows);
        data.put("issues_overflow", Math.max(0, ordered.size() - issueRows.size()));

        List<Object> pausedRows = new ArrayList<>();
        for (Monitor monitor : paused.subList(0, Math.min(MAX_ROWS, paused.size()))) {
            pausedRows.add(row(monitor));
        }
        data.put("paused_list", pausedRows);
        data.put("paused_overflow", Math.max(0, paused.size() - pausedRows.size()));
        return data;
    }

    /** A comparable signature of everything the card shows, for publish-only-on-change. */
    static String signature(Map<String, Object> data) {
        return data.get("state") + "|" + data.get("counts_text") + "|" + data.get("stale")
            + "|" + data.get("issues") + "|" + data.get("paused_list");
    }

    // Card data is limited to 16 keys in all, so the published map carries only what the
    // templates read (15 keys). Counts that are derivable (like "up") stay out.
    private static Map<String, Object> base(String state, boolean stale) {
        Map<String, Object> data = new HashMap<>();
        data.put("state", state);
        data.put("stale", stale);
        return data;
    }

    private static Monitor parse(JSONObject record) {
        if (record == null) return null;
        Monitor monitor = new Monitor();
        monitor.id = record.optString("id", "");
        monitor.name = record.optString("name", "");
        if (monitor.name.isEmpty()) monitor.name = monitor.id;
        String raw = record.optString("state", "").trim().toLowerCase(Locale.US);
        monitor.sinceMs = record.optLong("since_ms", 0L);
        monitor.responseMs = numberOrNull(record, "response_ms");
        monitor.uptimePct = numberOrNull(record, "uptime_pct");
        monitor.certDays = numberOrNull(record, "cert_days");
        switch (raw) {
            case "up":
            case "on":
            case "online":
            case "ok":
            case "connected":
            case "home":
                monitor.category = "up";
                monitor.label = "Up";
                break;
            case "down":
            case "off":
            case "offline":
            case "error":
            case "problem":
                monitor.category = "down";
                monitor.label = "Down";
                break;
            case "paused":
                monitor.category = "paused";
                monitor.label = "Paused";
                break;
            case "pending":
            case "initializing":
            case "maintenance":
            case "breached":
                monitor.category = "attention";
                monitor.label = title(raw);
                break;
            default:
                monitor.category = "unknown";
                monitor.label = "Unknown";
                break;
        }
        return monitor;
    }

    private static Map<String, Object> row(Monitor monitor) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", monitor.id);
        row.put("name", monitor.name);
        row.put("status", monitor.category);
        row.put("status_label", monitor.label);
        row.put("since_ms", monitor.sinceMs);
        List<String> parts = new ArrayList<>();
        parts.add(monitor.label + duration(monitor.sinceMs));
        if (monitor.responseMs != null) parts.add(responseText(monitor.responseMs));
        if (monitor.uptimePct != null) parts.add(trimNumber(monitor.uptimePct, 1) + "% up");
        if (monitor.certDays != null) {
            parts.add(monitor.certDays < 0 ? "cert expired" : Math.round(monitor.certDays) + "d cert");
        }
        row.put("detail", String.join(" · ", parts));
        return row;
    }

    private static String duration(long sinceMs) {
        if (sinceMs <= 0) return "";
        long seconds = Math.max(0, (System.currentTimeMillis() - sinceMs) / 1000);
        if (seconds < 60) return " " + seconds + "s";
        long minutes = seconds / 60;
        if (minutes < 60) return " " + minutes + "m";
        long hours = minutes / 60;
        if (hours < 48) return " " + hours + "h";
        return " " + (hours / 24) + "d";
    }

    private static String responseText(double ms) {
        if (ms >= 1000) return trimNumber(ms / 1000.0, 1) + " s";
        return Math.round(ms) + " ms";
    }

    private static String trimNumber(double value, int digits) {
        String text = String.format(Locale.US, "%." + digits + "f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    private static String countsText(int up, int total, int down, int unknown, int attention, int paused) {
        if (total == 0) return "";
        StringBuilder text = new StringBuilder();
        text.append(up).append('/').append(total).append(" up");
        if (down > 0) text.append(" · ").append(down).append(" down");
        if (unknown > 0) text.append(" · ").append(unknown).append(" unknown");
        if (attention > 0) text.append(" · ").append(attention).append(" attention");
        if (paused > 0) text.append(" · ").append(paused).append(" paused");
        return text.toString();
    }

    private static List<String> names(List<Monitor> monitors) {
        List<String> names = new ArrayList<>(monitors.size());
        for (Monitor monitor : monitors) names.add(monitor.name);
        return names;
    }

    private static Double numberOrNull(JSONObject record, String key) {
        if (!record.has(key) || record.isNull(key)) return null;
        Object value = record.opt(key);
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof String) {
            try {
                return Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static String title(String raw) {
        return raw.isEmpty() ? raw : Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }
}
