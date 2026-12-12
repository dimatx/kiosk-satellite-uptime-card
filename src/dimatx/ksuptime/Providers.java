// SPDX-License-Identifier: MIT
package dimatx.ksuptime;

import java.util.List;

/**
 * Home Assistant template (Jinja) builders, one per status source.
 *
 * <p>Each template runs in Home Assistant through a {@code render_template} subscription and
 * renders one JSON object: the total monitor count and one record per monitor that is not up.
 * Discovery is by integration, never by entity-id patterns: a monitor's status sensor is paired
 * with its sibling sensors (response time, uptime, certificate) through their shared device.
 * Adding a source means adding a template here; the rollup only sees the shared record shape.
 */
final class Providers {
    private Providers() {}

    /**
     * Checkmate: status sensors are enum sensors whose options include initializing and breached.
     * Candidates are pre-filtered by id pattern before any state is read: a render_template event
     * carries every entity the template touched in its listener list, and the host drops events
     * over 30 KB, so touching every sensor of a large integration loses the result. The enum and
     * options check still decides membership; the pattern only narrows the read set. A status
     * sensor renamed away from a {@code _status} id is missed by the pre-filter.
     */
    static final String CHECKMATE =
        "{% set ns = namespace(total=0, issues=[]) %}"
        + "{% for id in integration_entities('checkmate') if id is match('^sensor\\..*_status(_[0-9]+)?$') %}"
        + "{% set did = device_id(id) %}"
        + "{% if did and state_attr(id,'device_class')=='enum' and 'initializing' in (state_attr(id,'options') or []) and 'breached' in (state_attr(id,'options') or []) %}"
        + "{% set ns.total = ns.total + 1 %}"
        + "{% set st = states(id) %}"
        + "{% if st != 'up' %}"
        + "{% set ex = namespace(resp=none, up=none) %}"
        + "{% for sib in device_entities(did) if sib.startswith('sensor.') and sib != id %}"
        + "{% if state_attr(sib,'unit_of_measurement') == 'ms' and ex.resp == none %}{% set ex.resp = states(sib) %}"
        + "{% elif state_attr(sib,'unit_of_measurement') == '%' and ex.up == none %}{% set ex.up = states(sib) %}{% endif %}"
        + "{% endfor %}"
        + "{% set ns.issues = ns.issues + [dict(id=id, name=(state_attr(id,'friendly_name') or id).removesuffix(' Status'), state=st, since_ms=((as_timestamp(states[id].last_changed, 0) * 1000) | int), response_ms=ex.resp, uptime_pct=ex.up, cert_days=none)] %}"
        + "{% endif %}{% endif %}{% endfor %}"
        + "{{ dict(total=ns.total, issues=ns.issues) | to_json }}";

    /**
     * Uptime Kuma (core integration): status sensors are enum sensors whose options include
     * pending. Kuma devices carry several windowed sibling sensors, so siblings are picked by
     * their stable suffixes: the plain response time, the 1-day uptime and the certificate expiry.
     */
    static final String UPTIME_KUMA =
        "{% set ns = namespace(total=0, issues=[]) %}"
        + "{% for id in integration_entities('uptime_kuma') if id is match('^sensor\\..*_status(_[0-9]+)?$') %}"
        + "{% set did = device_id(id) %}"
        + "{% if did and state_attr(id,'device_class')=='enum' and 'pending' in (state_attr(id,'options') or []) %}"
        + "{% set ns.total = ns.total + 1 %}"
        + "{% set st = states(id) %}"
        + "{% if st != 'up' %}"
        + "{% set ex = namespace(resp=none, up=none, cert=none) %}"
        + "{% for sib in device_entities(did) if sib.startswith('sensor.') and sib != id %}"
        + "{% if sib.endswith('_response_time') and ex.resp == none %}{% set ex.resp = states(sib) %}"
        + "{% elif sib.endswith('_uptime_1_day') and ex.up == none %}{% set ex.up = states(sib) %}"
        + "{% elif sib.endswith('_certificate_expiry') and ex.cert == none %}{% set ex.cert = states(sib) %}{% endif %}"
        + "{% endfor %}"
        + "{% set ns.issues = ns.issues + [dict(id=id, name=(device_attr(did,'name') or (state_attr(id,'friendly_name') or id).removesuffix(' Status')), state=st, since_ms=((as_timestamp(states[id].last_changed, 0) * 1000) | int), response_ms=ex.resp, uptime_pct=ex.up, cert_days=ex.cert)] %}"
        + "{% endif %}{% endif %}{% endfor %}"
        + "{{ dict(total=ns.total, issues=ns.issues) | to_json }}";

    /** Readings that count as up for the manual source. Everything else is reported as-is. */
    private static final String MANUAL_UP = "['on','up','online','ok','connected','home']";

    /** Manual: the entities the user picked, each its own monitor. */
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
            + "{% set ns.issues = ns.issues + [dict(id=id, name=(state_attr(id,'friendly_name') or id), state=states(id), since_ms=((as_timestamp(states[id].last_changed, 0) * 1000) | int), response_ms=none, uptime_pct=none, cert_days=none)] %}"
            + "{% endif %}{% endfor %}"
            + "{{ dict(total=ids | count, issues=ns.issues) | to_json }}";
    }

    static String templateFor(String source, List<String> manualIds) {
        if ("uptime_kuma".equals(source)) return UPTIME_KUMA;
        if ("manual".equals(source)) return manual(manualIds);
        return CHECKMATE;
    }
}
