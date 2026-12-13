# SDK gaps

Gaps in the Kiosk Satellite plugin SDK found while building this plugin, kept here so they are not
rediscovered. Each is checked against the SDK documentation and, where noted, the Kiosk Satellite
source. Numbers are stable; add new gaps at the end and mark resolved ones rather than deleting
them. They include feature requests, documentation gaps and debugging improvements, not only
defects.

Last checked on 2026-12-13 against SDK `0244243` and Kiosk Satellite 2026.12.15: all gaps below
are open.

Most impact first: 7 (overflow drops the final render) and 6 (no labels or migration for select
settings) caused user-visible bugs; 3 and 5 cost the most debugging time.

## 1. Template cards cannot discover entities by integration (2026-12-12)

**Feature request.** A template card's expressions can read a named entity (`state(id)`,
`entity(id)`) and repeat over its settings, but cannot enumerate entities by integration, device,
label or area. A card whose membership is dynamic (this one watches every monitor of an
integration, easily 100+) therefore needs code: this plugin subscribes to a Home Assistant
`render_template` and publishes the result with `publishCardData`. A discovery expression, for
example one that selects entities by integration, would let template-only cards cover this use
case.

Recorder history is also unavailable to template expressions, but exposing historical queries is
a separate, larger feature request.

## 2. Template-card settings are not visible to plugin code (2026-12-12)

**Feature request.** `publishCardData` publishes named data keys shared by all of a plugin's
cards; it is not an instance-specific publication API. Template expressions read each card's own
settings as `config`, but plugin code has no way to receive them. A choice that changes what the
plugin fetches, such as which monitoring provider to read, therefore has to be a plugin setting,
shared by every card on the kiosk, and the card editor cannot show it.

Exposing template-card settings or arguments to plugin code, with an instance identity and
lifecycle, would allow per-card choices. Texture cards already pass arguments to their renderer,
so this is specifically a template-card limitation.

## 3. Template expression parse failures are silent (2026-12-12)

**Debugging gap; high priority.** An expression that does not parse, for example
`=data.uptime ?? {}` because the language has list literals but no map literals, evaluates to null
wherever it is used. A card built on that value stays in its fallback state without the app log or
the editor preview explaining why.

The parser already keeps an error message, but the template renderer evaluates the value without
exposing it. Showing the expression and error in the editor, or logging it once with the
plugin/card identity and template location, would make mistakes much easier to find. Runtime
failures should likewise be distinguishable from legitimate null data. Map literals or a
documented empty-object idiom would help separately; clear diagnostics matter more.

## 4. The render_template subscription event shape is not documented (2026-12-12)

**Documentation gap.** The Home Assistant guide says streaming commands such as `render_template`
belong in `haSubscribe` and documents the generic wrapper, but gives no concrete example of where
the rendered value is or how template failures arrive. Learned from Home Assistant and Kiosk
Satellite source and from live events:

- The rendered value is `payload.event.result`. Home Assistant parses a result that looks like a
  Python literal, so the same template arrives as text or as an already-parsed object depending
  on its content (JSON with `null` stays text).
- With `report_errors: true` in the message, a failing template arrives as
  `payload.event = {error, level}` instead of a result; without it, failures are only in Home
  Assistant's log.
- `payload.event.listeners` lists every entity the template read, which counts toward the 30 KB
  event limit (see `too_large`). A template over a large integration must narrow what it reads.

Add a complete `render_template` example with representative success and error payloads, and the
listener-size caveat.

## 5. Card-data limits and remote diagnostics need clarification (2026-12-12)

**Documentation and debugging gaps.** The docs say card data holds "at most 16 keys and 64 KB in
all", which reads as a limit on the map passed to `publishCardData`. The limits in
`PluginCardData.kt` are: 16 published data keys per plugin, up to 256 entries in each map, 64 KB
shared by all keys, nesting at most 8 deep, strings of up to 4096 characters, lists of up to 4096
items and at most 10 changes a second. Document them separately.

Published card data cannot be inspected through the remote `getPluginState`: the native
snapshot includes `cardData`, but the remote answer leaves it out (verified on 2026.12.15). An
opt-in, bounded diagnostic snapshot would help tell missing publication from a template binding
error. Published values may contain household data, so inspection should be explicit and should
not enable automatic full-payload logging.

Two remote commands were essential for testing this card and deserve a mention in the plugin docs:
`dashboardPreview {id, view, width, height, dark, ratio}` draws a native view off-screen as a PNG
with live card data, and `openNativeDashboard {path}` shows a native dashboard (`loadDashboard`
and `loadUrl` do not, under compass navigation).

## 6. Plugin select settings have no labels and no migration path (2026-12-13)

**Feature request; caused a broken release.** A plugin-level `select` takes plain strings that are
shown verbatim, so readable choices (`Uptime Kuma`) must also be the stored values; card settings
already have `{"value", "label"}` options. And on update, Kiosk Satellite refuses the new version
(`Unknown selection option`) when a stored value is no longer among the options
(`PluginManifest.kt`), with no hook for the plugin to migrate it. Kiosk Satellite keeps only stored
values whose keys the new manifest still declares (`kept`).

This plugin's 0.4.0 renamed its options in place and could not be installed over earlier
releases. The workaround is to rename the setting key, which drops the old value and applies the
new default, so users who had made a choice lose it.

Requested: `{"value", "label"}` options for plugin selects (as card settings have), and on update
either keep an unknown stored value out of the validation (falling back to the default) or let the
manifest map old values to new ones. At minimum, document that option values are permanent.

## 7. Subscription overflow drops the newest events (2026-12-13)

**Behavior gap; caused a visible bug.** When a plugin falls behind, Kiosk Satellite keeps 64
subscription events and drops the newest, then reports `overflow`. For snapshot streams such as
`render_template`, where each event replaces the last, the newest event is the only one that
matters. A Checkmate reload (as when a monitor is added) flickers every status sensor within about
200 ms; Home Assistant renders for each change, the burst overflows the queue, and the final,
complete render is the one dropped. The card was left showing a partial count (`28/29 up` of 93)
until the next change.

The plugin now coalesces renders and renews the subscription on `overflow`. Requested: for
`render_template` (and other replace-the-last streams), keep the latest event instead of
dropping it, or let a subscription ask for coalescing. At minimum, document that the latest event
can be the one lost.

## 8. Pausing a Home Assistant subscription while cards are hidden shows stale data on wake (2026-12-13)

**Documentation gap.** "Know when the cards show" suggests pausing work while `shown` is 0 and
publishing fresh data when it rises. For polling that is right. For a Home Assistant subscription
it is not: the shared Home Assistant connection closes a minute after the last subscription ends,
so on every wake from the screensaver the plugin waits several seconds for a reconnect and a fresh
render, and the card shows old data meanwhile, just when people look at a wall panel. An idle
`render_template` subscription costs almost nothing, since Home Assistant renders only when an
entity it read changes.

This plugin pauses only while `placed` is 0 (no card on any of the kiosk's dashboards). The docs
should say which signal fits which kind of work: `shown` for polling and animation, `placed` for
push subscriptions.

## 9. The SDK build compiles plugin sources with the platform encoding (2026-12-13)

**Tooling defect.** `tools/build.py` runs `javac` without `-encoding UTF-8`. On Windows a UTF-8
source with non-ASCII literals (such as `·`) compiles without warning into mojibake (`Â·`), while
the same source builds correctly on Linux CI. Pass `-encoding UTF-8` to both `javac` calls. This
plugin keeps its Java sources ASCII (`\u00b7`) as a workaround.

## 10. The native more-info dialog shows no history (2026-12-13)

**Feature request.** Tapping an entity on a native dashboard opens Kiosk Satellite's more-info
dialog (`more_info.dart`), which shows the state and controls but, unlike Home Assistant's own
dialog, no history. For this card that means a monitor that is down cannot show when it went
down, how often it flapped or how much of the day it was up. Native history exists only in the
Mini graph card, which draws numeric sensors as lines, and template expressions cannot read
history at all (see gap 1).

Requested: a history section in the native more-info dialog, a numeric graph or, for text states
such as `up`/`down` or `on`/`off`, a state timeline as Home Assistant draws it, fetched only while
the dialog is open. Every card that opens more-info would benefit without code of its own.

This plugin deliberately does not work around it (for example by fetching one monitor's history
when its popup row is tapped and drawing a status bar in the template), to avoid duplicating what
belongs in core.
