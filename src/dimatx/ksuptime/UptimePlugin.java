// SPDX-License-Identifier: MIT
package dimatx.ksuptime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/**
 * Discovers monitors in Home Assistant and publishes their rollup as {@code data.uptime} for the
 * Uptime card. Discovery is one {@code render_template} subscription per source: Home Assistant
 * renders the provider template (see {@link Providers}) and sends the JSON result on every change.
 * The subscription is refreshed every 15 minutes so monitors added to the integration appear
 * without a restart, and a disconnect republishes the last data flagged stale.
 */
public final class UptimePlugin implements KioskPlugin {
    private static final String SUBSCRIPTION_KEY = "uptime";
    private static final String DATA_KEY = "uptime";
    private static final long REDISCOVERY_MINUTES = 15;

    private PluginHost host;
    private String source = "checkmate";
    private List<String> manualIds = new ArrayList<>();
    private String subscribedTemplate;
    private Map<String, Object> lastData;
    private String lastSignature;
    private ScheduledExecutorService timer;
    private volatile boolean stopped;
    private int subscribeRetries;

    @Override public void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        this.stopped = false;
        try {
            applySettings(settings);
            publish(Rollup.emptyData(source, "connecting", false), true);
            ensureSubscription();
            timer = Executors.newSingleThreadScheduledExecutor();
            timer.scheduleAtFixedRate(this::rediscover, REDISCOVERY_MINUTES, REDISCOVERY_MINUTES, TimeUnit.MINUTES);
        } catch (Throwable error) {
            report(error);
        }
    }

    @Override public void configure(Map<String, Object> settings) {
        if (host == null || stopped) return;
        try {
            applySettings(settings);
            String template = Providers.templateFor(source, manualIds);
            if (!template.equals(subscribedTemplate)) {
                lastSignature = null;
                publish(Rollup.emptyData(source, "connecting", false), true);
                resubscribe();
            }
        } catch (Throwable error) {
            report(error);
        }
    }

    @Override public void execute(String command, Map<String, Object> arguments) {}

    @Override public void onEvent(String event, Map<String, Object> payload) {
        if (stopped || host == null || !("ks.ha.subscription." + SUBSCRIPTION_KEY).equals(event)) return;
        try {
            String type = String.valueOf(payload.get("type"));
            switch (type) {
                case "event": {
                    String result = extractResult(payload);
                    if (result == null) {
                        host.log("Uptime: template event without a result");
                        return;
                    }
                    Map<String, Object> data = Rollup.build(source, result);
                    lastData = data;
                    publish(data, false);
                    break;
                }
                case "disconnected": {
                    if (lastData != null) {
                        Map<String, Object> stale = new HashMap<>(lastData);
                        stale.put("stale", true);
                        publish(stale, true);
                    } else {
                        publish(Rollup.emptyData(source, "connecting", true), true);
                    }
                    break;
                }
                case "ended":
                    host.log("Uptime: template subscription ended; resubscribing");
                    subscribedTemplate = null;
                    scheduleResubscribe(5);
                    break;
                case "overflow":
                    host.log("Uptime: template events dropped; the next change refreshes the card");
                    break;
                default:
                    break;
            }
        } catch (Throwable error) {
            report(error);
        }
    }

    @Override public void stop() {
        stopped = true;
        if (timer != null) timer.shutdownNow();
    }

    private void applySettings(Map<String, Object> settings) {
        if (settings == null) return;
        Object value = settings.get("source");
        if ("uptime_kuma".equals(value) || "manual".equals(value) || "checkmate".equals(value)) {
            source = (String) value;
        }
        Object entities = settings.get("manualEntities");
        List<String> ids = new ArrayList<>();
        if (entities instanceof List) {
            for (Object row : (List<?>) entities) {
                if (row instanceof Map) {
                    Object entity = ((Map<?, ?>) row).get("entity");
                    if (entity instanceof String && !((String) entity).trim().isEmpty()) {
                        ids.add(((String) entity).trim());
                    }
                } else if (row instanceof String && !((String) row).trim().isEmpty()) {
                    ids.add(((String) row).trim());
                }
            }
        }
        manualIds = new ArrayList<>(ids.subList(0, Math.min(32, ids.size())));
    }

    private void ensureSubscription() {
        if (subscribedTemplate != null) return;
        String template = Providers.templateFor(source, manualIds);
        Map<String, Object> message = new HashMap<>();
        message.put("type", "render_template");
        message.put("template", template);
        host.haSubscribe(SUBSCRIPTION_KEY, message, (ok, data, error) -> {
            if (stopped) return;
            if (ok) {
                subscribedTemplate = template;
                subscribeRetries = 0;
            } else {
                host.status("Uptime: " + error, true);
                scheduleResubscribe(15);
            }
        });
    }

    private void resubscribe() {
        subscribedTemplate = null;
        host.haUnsubscribe(SUBSCRIPTION_KEY);
        scheduleResubscribe(2);
    }

    private void rediscover() {
        if (stopped || host == null) return;
        try {
            resubscribe();
            host.log("Uptime: refreshed monitor discovery");
        } catch (Throwable error) {
            report(error);
        }
    }

    private void scheduleResubscribe(long delaySeconds) {
        if (timer == null || stopped) return;
        if (++subscribeRetries > 4) {
            host.log("Uptime: subscription retries paused until the next discovery refresh");
            return;
        }
        timer.schedule(() -> {
            if (!stopped && host != null) {
                try {
                    ensureSubscription();
                } catch (Throwable error) {
                    report(error);
                }
            }
        }, delaySeconds, TimeUnit.SECONDS);
    }

    private void publish(Map<String, Object> data, boolean force) {
        String signature = Rollup.signature(data);
        if (!force && signature.equals(lastSignature)) return;
        lastSignature = signature;
        host.publishCardData(DATA_KEY, data);
    }

    private static String extractResult(Map<String, Object> payload) {
        Object event = payload.get("event");
        if (event instanceof Map) {
            Object result = ((Map<?, ?>) event).get("result");
            if (result instanceof String) return (String) result;
        }
        if (event instanceof String) return (String) event;
        Object result = payload.get("result");
        return result instanceof String ? (String) result : null;
    }

    private void report(Throwable error) {
        if (host == null) return;
        try {
            host.status("Uptime: " + String.valueOf(error.getMessage()), true);
        } catch (Throwable ignored) {
            // The host is already gone; nothing left to report to.
        }
    }
}
