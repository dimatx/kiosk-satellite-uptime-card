// SPDX-License-Identifier: MIT
package dimatx.ksuptime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/**
 * Discovers monitors in Home Assistant and publishes their rollup as {@code data.uptime} for the
 * Uptime card. Discovery is one {@code render_template} subscription per source: Home Assistant
 * renders the provider template (see {@link Providers}) and sends the result on every change.
 *
 * <p>All state is confined to one worker thread: host callbacks, subscription events and timers
 * only enqueue work on it. Each subscription attempt carries a generation number, so a late
 * answer for a subscription that was already replaced is ignored. A failed subscription is retried
 * with backoff for as long as the plugin runs; discovery is refreshed every 15 minutes so monitors
 * added to the integration appear without a restart.
 *
 * <p>Renders are coalesced: an integration reload (Checkmate reloads when a monitor is added)
 * makes every status sensor flicker, and Home Assistant renders for each change. Only the latest
 * render after a one-second quiet period is published, so partial counts never reach the card.
 * When Kiosk Satellite drops events because of such a burst, the subscription is renewed so that
 * Home Assistant sends a fresh, complete render.
 *
 * <p>The subscription only runs while one of this kiosk's dashboards holds an Uptime card: a
 * minute after the last one is removed it ends, and it starts again when one is added. A kiosk
 * with the plugin on but no card (a fleet-wide plugin) costs Home Assistant nothing. It is not
 * paused merely while the card is out of sight: an idle subscription costs almost nothing (Home
 * Assistant renders only when a monitor's status changes), while renewing it on every wake from
 * the screensaver would show stale data for several seconds, just when people look.
 */
public final class UptimePlugin implements KioskPlugin {
    private static final String SUBSCRIPTION_KEY = "uptime";
    private static final String DATA_KEY = "uptime";
    private static final long REDISCOVERY_MINUTES = 15;
    private static final long[] RETRY_SECONDS = {5, 15, 30, 60, 120, 300};
    private static final long PAUSE_AFTER_SECONDS = 60;
    /** Renders arriving within this quiet period are coalesced; only the latest is published. */
    private static final long SETTLE_MILLIS = 1000;
    private static final String CARDS_EVENT = "dashboard.cards";
    private static final int MAX_MANUAL_ENTITIES = 32;
    private static final Pattern ENTITY_ID = Pattern.compile("^[a-z0-9_]+\\.[a-z0-9_]+$");

    private PluginHost host;
    private ScheduledExecutorService worker;
    private volatile boolean stopped;

    private String source = "auto";
    private List<String> manualIds = new ArrayList<>();
    private String activeTemplate;
    private int generation;
    private int failures;
    private boolean retryPending;
    private Map<String, Object> lastData;
    private String lastSignature;
    /** Whether a card is (or was a moment ago) placed on this kiosk, so the subscription should run. */
    private boolean wanted = true;
    private int pauseToken;
    private Object pendingEvent;
    private boolean settleScheduled;
    private boolean resyncScheduled;

    @Override public void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        this.stopped = false;
        worker = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "ks-uptime-card");
            thread.setDaemon(true);
            return thread;
        });
        run(() -> {
            applySettings(settings);
            publish(Rollup.emptyData("connecting", false), true);
            subscribe();
            followCards();
        });
        worker.scheduleWithFixedDelay(() -> guarded(this::rediscover),
            REDISCOVERY_MINUTES, REDISCOVERY_MINUTES, TimeUnit.MINUTES);
    }

    @Override public void configure(Map<String, Object> settings) {
        run(() -> {
            String before = Providers.templateFor(source, manualIds);
            applySettings(settings);
            if (!before.equals(Providers.templateFor(source, manualIds))) {
                lastData = null;
                publish(Rollup.emptyData("connecting", false), true);
                failures = 0;
                if (wanted) restart();
            }
        });
    }

    @Override public void execute(String command, Map<String, Object> arguments) {}

    @Override public void onEvent(String event, Map<String, Object> payload) {
        if (payload == null) return;
        if (("ks." + CARDS_EVENT).equals(event)) {
            run(() -> follow(payload.get("placed")));
        } else if (("ks.ha.subscription." + SUBSCRIPTION_KEY).equals(event)) {
            run(() -> handle(payload));
        }
    }

    @Override public void stop() {
        stopped = true;
        if (worker != null) worker.shutdownNow();
    }

    private void handle(Map<String, Object> payload) throws Exception {
        String type = String.valueOf(payload.get("type"));
        switch (type) {
            case "event":
                pendingEvent = payload.get("event");
                if (!settleScheduled) {
                    settleScheduled = true;
                    worker.schedule(() -> guarded(() -> {
                        settleScheduled = false;
                        Object event = pendingEvent;
                        pendingEvent = null;
                        if (event != null) render(event);
                    }), SETTLE_MILLIS, TimeUnit.MILLISECONDS);
                }
                break;
            case "disconnected":
                if (lastData != null) {
                    Map<String, Object> stale = new HashMap<>(lastData);
                    stale.put("stale", true);
                    publish(stale, false);
                } else {
                    publish(Rollup.emptyData("connecting", true), false);
                }
                host.status("Uptime: Home Assistant disconnected; showing the last received status", false);
                break;
            case "resubscribed":
                host.log("Uptime: resubscribed after a reconnect");
                break;
            case "ended":
                host.log("Uptime: Home Assistant ended the subscription; retrying");
                activeTemplate = null;
                scheduleRetry();
                break;
            case "overflow":
                host.log("Uptime: template events dropped; renewing the subscription for a fresh render");
                resync();
                break;
            case "too_large":
                host.status("Uptime: the monitor list is larger than the host allows; "
                    + "showing the last received status", true);
                break;
            default:
                break;
        }
    }

    private void render(Object event) throws Exception {
        String error = TemplateEvents.error(event);
        if (error != null) {
            host.status("Uptime: template error: " + error, true);
            return;
        }
        String result = TemplateEvents.result(event);
        if (result == null) {
            host.log("Uptime: template event without a result");
            return;
        }
        Map<String, Object> data = Rollup.build(result);
        lastData = data;
        publish(data, false);
        host.status(statusLine(data), false);
    }

    /** Renews the subscription once the burst that overflowed the event queue has passed. */
    private void resync() {
        if (resyncScheduled || !wanted) return;
        resyncScheduled = true;
        worker.schedule(() -> guarded(() -> {
            resyncScheduled = false;
            if (wanted && !retryPending) restart();
        }), 2, TimeUnit.SECONDS);
    }

    private void applySettings(Map<String, Object> settings) {
        if (settings == null) return;
        source = Providers.sourceKey(settings.containsKey("monitors") ? settings.get("monitors") : settings.get("source"));
        List<String> ids = new ArrayList<>();
        Object entities = settings.get("manualEntities");
        if (entities instanceof List) {
            for (Object row : (List<?>) entities) {
                Object entity = row instanceof Map ? ((Map<?, ?>) row).get("entity") : row;
                if (!(entity instanceof String)) continue;
                String id = ((String) entity).trim();
                if (ENTITY_ID.matcher(id).matches() && !ids.contains(id)) ids.add(id);
                if (ids.size() == MAX_MANUAL_ENTITIES) break;
            }
        }
        manualIds = ids;
    }

    /**
     * Follows how many Uptime cards this kiosk's dashboards hold. Hosts that cannot say keep the
     * subscription running.
     */
    private void followCards() {
        try {
            host.subscribe(CARDS_EVENT);
            host.executeCommand("getCardState", new HashMap<>(), (ok, data, error) -> {
                if (ok && data instanceof Map) run(() -> follow(((Map<?, ?>) data).get("placed")));
            });
        } catch (Throwable unsupported) {
            host.log("Uptime: card visibility is unavailable; staying subscribed");
        }
    }

    private void follow(Object placedValue) {
        if (!(placedValue instanceof Number)) return;
        if (((Number) placedValue).intValue() > 0) {
            pauseToken++;
            if (!wanted) {
                wanted = true;
                failures = 0;
                host.log("Uptime: an Uptime card was added; resuming");
                restart();
            }
        } else if (wanted) {
            final int token = ++pauseToken;
            worker.schedule(() -> guarded(() -> {
                if (token != pauseToken || !wanted) return;
                wanted = false;
                generation++;
                activeTemplate = null;
                pendingEvent = null;
                host.haUnsubscribe(SUBSCRIPTION_KEY);
                host.status("Uptime: paused while no dashboard on this kiosk has an Uptime card", false);
            }), PAUSE_AFTER_SECONDS, TimeUnit.SECONDS);
        }
    }

    private void subscribe() {
        if (stopped || !wanted || activeTemplate != null) return;
        final int attempt = ++generation;
        final String template = Providers.templateFor(source, manualIds);
        Map<String, Object> message = new HashMap<>();
        message.put("type", "render_template");
        message.put("template", template);
        message.put("report_errors", true);
        host.haSubscribe(SUBSCRIPTION_KEY, message, (ok, data, error) -> run(() -> {
            if (attempt != generation) return;
            if (ok) {
                activeTemplate = template;
                failures = 0;
                host.log("Uptime: template subscription accepted");
            } else {
                host.status("Uptime: could not subscribe to Home Assistant: " + error, true);
                scheduleRetry();
            }
        }));
    }

    /** Ends the current subscription, if any, and subscribes again with the current settings. */
    private void restart() {
        generation++;
        activeTemplate = null;
        pendingEvent = null;
        host.haUnsubscribe(SUBSCRIPTION_KEY);
        subscribe();
    }

    private void rediscover() {
        if (retryPending || !wanted) return;
        restart();
    }

    private void scheduleRetry() {
        if (stopped || retryPending) return;
        long delay = RETRY_SECONDS[Math.min(failures, RETRY_SECONDS.length - 1)];
        failures++;
        retryPending = true;
        worker.schedule(() -> guarded(() -> {
            retryPending = false;
            if (wanted) restart();
        }), delay, TimeUnit.SECONDS);
    }

    private void publish(Map<String, Object> data, boolean force) {
        String signature = Rollup.signature(data);
        if (!force && signature.equals(lastSignature)) return;
        lastSignature = signature;
        host.publishCardData(DATA_KEY, data);
    }

    private static String statusLine(Map<String, Object> data) {
        String counts = String.valueOf(data.get("counts_text"));
        if (counts.isEmpty()) return "Uptime: no monitors found for this source";
        String provider = Rollup.providerName(String.valueOf(data.get("provider")));
        return provider.isEmpty() ? counts : provider + ": " + counts;
    }

    private interface Work {
        void run() throws Exception;
    }

    private void run(Work work) {
        if (stopped || worker == null) return;
        try {
            worker.execute(() -> guarded(work));
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            // Stopped while the work was being queued.
        }
    }

    private void guarded(Work work) {
        if (stopped || host == null) return;
        try {
            work.run();
        } catch (Throwable error) {
            try {
                host.status("Uptime: " + error, true);
            } catch (Throwable ignored) {
                // The host is already gone; nothing left to report to.
            }
        }
    }
}
