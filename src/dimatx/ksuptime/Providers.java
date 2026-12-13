// SPDX-License-Identifier: MIT
package dimatx.ksuptime;

import java.util.List;

/**
 * Home Assistant template (Jinja) builders, one per status source.
 *
 * <p>Each template runs in Home Assistant through a {@code render_template} subscription and
 * renders one JSON object: the provider, the total monitor count and one record per monitor that
 * is not up. Home Assistant renders it again whenever an entity it read changes, so the templates
 * read only status sensors (and, for an Uptime Kuma monitor that is not up, its certificate
 * expiry, which changes daily). Response time and uptime sensors change on every poll and are
 * deliberately not read.
 *
 * <p>Candidates are pre-filtered by entity ID before any state is read: a render_template event
 * carries every entity the template touched in its listener list, and the host drops events over
 * 30 KB, so touching every sensor of a large integration loses the result. The device class and
 * options checks still decide membership; the pattern only narrows the read set. A status sensor
 * renamed away from a {@code _status} ID is missed, and hidden status sensors are left out.
 */
final class Providers {
    private Providers() {}

    private static final String STATUS_ID = "'^sensor\\\\..*_status(_[0-9]+)?$'";

    private static String candidates(String integration) {
        return "integration_entities('" + integration + "') | select('match', " + STATUS_ID
            + ") | reject('is_hidden_entity') | list";
    }

    /** Checkmate: enum status sensors whose options include initializing and breached. */
    private static String checkmateLoop(String ids) {
        return "{% for id in " + ids + " %}"
            + "{% set did = device_id(id) %}"
            + "{% set opts = state_attr(id,'options') or [] %}"
            + "{% if did and state_attr(id,'device_class')=='enum' and 'initializing' in opts and 'breached' in opts %}"
            + "{% set ns.total = ns.total + 1 %}"
            + "{% set st = states(id) %}"
            + "{% if st != 'up' %}"
            + "{% set ns.issues = ns.issues + [dict(id=id, name=(state_attr(id,'friendly_name') or id).removesuffix(' Status'), state=st, since_ms=((as_timestamp(states[id].last_changed, 0) * 1000) | int), cert_days=none)] %}"
            + "{% endif %}{% endif %}{% endfor %}";
    }

    /** Uptime Kuma (core integration): enum status sensors whose options include pending. */
    private static String kumaLoop(String ids) {
        return "{% for id in " + ids + " %}"
            + "{% set did = device_id(id) %}"
            + "{% if did and state_attr(id,'device_class')=='enum' and 'pending' in (state_attr(id,'options') or []) %}"
            + "{% set ns.total = ns.total + 1 %}"
            + "{% set st = states(id) %}"
            + "{% if st != 'up' %}"
            + "{% set ex = namespace(cert=none) %}"
            + "{% for sib in device_entities(did) if sib.endswith('_certificate_expiry') and sib.startswith('sensor.') %}{% set ex.cert = states(sib) %}{% endfor %}"
            + "{% set ns.issues = ns.issues + [dict(id=id, name=(device_attr(did,'name') or (state_attr(id,'friendly_name') or id).removesuffix(' Status')), state=st, since_ms=((as_timestamp(states[id].last_changed, 0) * 1000) | int), cert_days=ex.cert)] %}"
            + "{% endif %}{% endif %}{% endfor %}";
    }

    private static final String START = "{% set ns = namespace(total=0, issues=[]) %}";

    private static String end(String provider) {
        return "{{ dict(provider=" + provider + ", total=ns.total, issues=ns.issues) | to_json }}";
    }

    static final String CHECKMATE = START + checkmateLoop(candidates("checkmate")) + end("'checkmate'");

    static final String UPTIME_KUMA = START + kumaLoop(candidates("uptime_kuma")) + end("'uptime_kuma'");

    /**
     * Automatic: Checkmate when it has status sensors, else Uptime Kuma. Only the chosen
     * integration's entities are read, so an absent provider costs nothing after detection.
     */
    static final String AUTO = START
        + "{% set cm = " + candidates("checkmate") + " %}"
        + "{% if cm | count > 0 %}" + checkmateLoop("cm") + "{% set provider = 'checkmate' %}"
        + "{% else %}" + kumaLoop(candidates("uptime_kuma"))
        + "{% set provider = 'uptime_kuma' if ns.total > 0 else '' %}{% endif %}"
        + end("provider");

    /** Readings that count as up for chosen entities. Everything else is reported as-is. */
    private static final String MANUAL_UP = "['on','up','online','ok','connected','home']";

    /** Chosen entities: the entities the user picked, each its own monitor. */
    static String manual(List<String> ids) {
        StringBuilder list = new StringBuilder("[");
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) list.append(',');
            list.append('\'').append(ids.get(i).replace("'", "")).append('\'');
        }
        list.append(']');
        return "{% set ids = " + list + " %}"
            + "{% set up = " + MANUAL_UP + " %}"
            + "{% set ns = namespace(issues=[]) %}"
            + "{% for id in ids %}"
            + "{% if states(id) not in up %}"
            + "{% set ns.issues = ns.issues + [dict(id=id, name=(state_attr(id,'friendly_name') or id), state=states(id), since_ms=((as_timestamp(states[id].last_changed, 0) * 1000) | int), cert_days=none)] %}"
            + "{% endif %}{% endfor %}"
            + "{{ dict(provider='manual', total=ids | count, issues=ns.issues) | to_json }}";
    }

    /** The source key for the Monitors setting value; also reads the keys of the old source setting. */
    static String sourceKey(Object value) {
        String text = value instanceof String ? ((String) value).trim().toLowerCase(java.util.Locale.US) : "";
        switch (text) {
            case "checkmate": return "checkmate";
            case "uptime kuma":
            case "uptime_kuma": return "uptime_kuma";
            case "manual":
            case "chosen entities": return "manual";
            default: return "auto";
        }
    }

    static String templateFor(String source, List<String> manualIds) {
        if ("checkmate".equals(source)) return CHECKMATE;
        if ("uptime_kuma".equals(source)) return UPTIME_KUMA;
        if ("manual".equals(source)) return manual(manualIds);
        return AUTO;
    }
}
