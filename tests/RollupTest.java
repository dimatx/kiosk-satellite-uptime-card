// SPDX-License-Identifier: MIT
package dimatx.ksuptime;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Plain-JVM checks of the rollup and template event parsing; run by tests/test_rollup.py. */
public final class RollupTest {
    private static int failures;

    public static void main(String[] args) throws Exception {
        precedenceAndCounts();
        pausedNeverColorsTheCard();
        emptyDiscoveryIsNotAllClear();
        rowsAreOrderedAndCapped();
        signatureIsStableForTheSameRollup();
        publishedDataStaysWithinTheKeyLimit();
        templateEventsAreRead();
        manualTemplateQuotesOnlyEntityIds();
        providerAndSources();
        templatesReadOnlyStatusSensors();
        if (failures > 0) {
            System.err.println(failures + " check(s) failed");
            System.exit(1);
        }
        System.out.println("RollupTest passed");
    }

    private static String payload(int total, String... issues) {
        return "{\"total\":" + total + ",\"issues\":[" + String.join(",", issues) + "]}";
    }

    private static String issue(String name, String state, long since) {
        return "{\"id\":\"sensor." + name + "_status\",\"name\":\"" + name + "\",\"state\":\"" + state
            + "\",\"since_ms\":" + since + ",\"cert_days\":\"12\"}";
    }

    private static void precedenceAndCounts() throws Exception {
        Map<String, Object> data = Rollup.build(payload(10,
            issue("a", "pending", 1), issue("b", "unavailable", 2), issue("c", "down", 3), issue("d", "paused", 4)));
        check("down wins", "down", data.get("state"));
        check("counts", "6/10 up · 1 down · 1 unknown · 1 attention · 1 paused", data.get("counts_text"));
        check("down names", Arrays.asList("c"), data.get("down_names"));

        data = Rollup.build(payload(3, issue("a", "maintenance", 1), issue("b", "weird", 2)));
        check("unknown before attention", "unknown", data.get("state"));
        data = Rollup.build(payload(3, issue("a", "breached", 1)));
        check("attention", "attention", data.get("state"));
    }

    private static void pausedNeverColorsTheCard() throws Exception {
        Map<String, Object> data = Rollup.build(payload(4, issue("a", "paused", 1)));
        check("paused is up state", "up", data.get("state"));
        check("paused counted", 1, data.get("paused"));
        check("paused counts", "3/4 up · 1 paused", data.get("counts_text"));
    }

    private static void emptyDiscoveryIsNotAllClear() throws Exception {
        check("empty", "empty", Rollup.build(payload(0)).get("state"));
        check("connecting", "connecting", Rollup.emptyData("connecting", false).get("state"));
    }

    @SuppressWarnings("unchecked")
    private static void rowsAreOrderedAndCapped() throws Exception {
        String[] many = new String[60];
        for (int i = 0; i < many.length; i++) many[i] = issue("m" + i, "down", 1000 - i);
        Map<String, Object> data = Rollup.build(payload(70, many));
        List<Map<String, Object>> rows = (List<Map<String, Object>>) data.get("issues");
        check("capped", Rollup.MAX_ROWS, rows.size());
        check("overflow", 10, data.get("issues_overflow"));
        check("longest first", "m59", rows.get(0).get("name"));

        data = Rollup.build(payload(5, issue("late", "pending", 5), issue("early", "down", 9)));
        rows = (List<Map<String, Object>>) data.get("issues");
        check("severity before age", "early", rows.get(0).get("name"));
        check("detail has the certificate, no frozen duration", "12d cert", rows.get(0).get("detail"));
        check("since is published", 9L, rows.get(0).get("since_ms"));
    }

    private static void signatureIsStableForTheSameRollup() throws Exception {
        String json = payload(5, issue("a", "down", 1), issue("b", "pending", 2));
        check("stable signature", Rollup.signature(Rollup.build(json)), Rollup.signature(Rollup.build(json)));
        Map<String, Object> stale = new HashMap<>(Rollup.build(json));
        stale.put("stale", true);
        if (Rollup.signature(stale).equals(Rollup.signature(Rollup.build(json)))) fail("stale changes the signature");
    }

    private static void publishedDataStaysWithinTheKeyLimit() throws Exception {
        if (Rollup.build(payload(1)).size() > 16) fail("card data has more than 16 keys");
        if (Rollup.emptyData("connecting", true).size() > 16) fail("empty data has more than 16 keys");
    }

    private static void templateEventsAreRead() {
        String json = "{\"total\":1,\"issues\":[]}";
        Map<String, Object> asText = new HashMap<>();
        asText.put("result", json);
        asText.put("listeners", new HashMap<>());
        check("text result", json, TemplateEvents.result(asText));

        Map<String, Object> parsed = new HashMap<>();
        parsed.put("total", 1);
        parsed.put("issues", Arrays.asList());
        Map<String, Object> asObject = new HashMap<>();
        asObject.put("result", parsed);
        check("object result", 1, new org.json.JSONObject(TemplateEvents.result(asObject)).getInt("total"));

        Map<String, Object> error = new HashMap<>();
        error.put("error", "UndefinedError: x");
        error.put("level", "ERROR");
        check("error", "UndefinedError: x", TemplateEvents.error(error));
        check("no result in error", null, TemplateEvents.result(error));
        error.put("level", "WARNING");
        check("warning is not an error", null, TemplateEvents.error(error));
        check("result is not an error", null, TemplateEvents.error(asText));
    }

    private static void manualTemplateQuotesOnlyEntityIds() {
        String template = Providers.manual(Arrays.asList("binary_sensor.nas", "sensor.router"));
        if (!template.contains("['binary_sensor.nas','sensor.router']")) fail("manual ids: " + template);
    }

    private static void providerAndSources() throws Exception {
        Map<String, Object> data = Rollup.build("{\"provider\":\"uptime_kuma\",\"total\":3,\"issues\":[]}");
        check("provider", "uptime_kuma", data.get("provider"));
        check("provider name", "Uptime Kuma", Rollup.providerName("uptime_kuma"));
        check("no provider", "", Rollup.emptyData("connecting", false).get("provider"));
        check("default source", "auto", Providers.sourceKey(null));
        check("displayed auto", "auto", Providers.sourceKey("Automatic"));
        check("displayed kuma", "uptime_kuma", Providers.sourceKey("Uptime Kuma"));
        check("legacy kuma", "uptime_kuma", Providers.sourceKey("uptime_kuma"));
        check("legacy checkmate", "checkmate", Providers.sourceKey("checkmate"));
        check("manual", "manual", Providers.sourceKey("Manual"));
        check("chosen entities", "manual", Providers.sourceKey("Chosen entities"));
        check("auto template", Providers.AUTO, Providers.templateFor("auto", Arrays.asList()));
    }

    private static void templatesReadOnlyStatusSensors() {
        for (String template : Arrays.asList(Providers.AUTO, Providers.CHECKMATE, Providers.UPTIME_KUMA)) {
            if (template.contains("_response_time") || template.contains("unit_of_measurement")
                    || template.contains("_uptime_1_day")) {
                fail("a template reads per-poll sensors");
            }
            if (!template.contains("reject('is_hidden_entity')")) fail("hidden status sensors are not skipped");
        }
        if (!Providers.AUTO.contains("integration_entities('checkmate')")
                || !Providers.AUTO.contains("integration_entities('uptime_kuma')")) {
            fail("auto does not consider both providers");
        }
    }

    private static void check(String name, Object expected, Object actual) {
        boolean same = expected == null ? actual == null
            : expected instanceof Number && actual instanceof Number
                ? ((Number) expected).doubleValue() == ((Number) actual).doubleValue()
                : expected.equals(actual);
        if (!same) fail(name + ": expected <" + expected + "> but was <" + actual + ">");
    }

    private static void fail(String message) {
        failures++;
        System.err.println("FAIL " + message);
    }
}
