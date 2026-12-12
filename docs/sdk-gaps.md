# SDK gaps

Gaps found while building this plugin, kept here so they are not rediscovered. Numbers are stable;
add new gaps at the end.

## 1. Template cards cannot discover entities by integration (2026-12-12, Kiosk Satellite 2026.12.13)

A template card's expressions can read a named entity (`state(id)`, `entity(id)`) and repeat over
its settings, but cannot enumerate entities by integration, device, label or area, and cannot read
recorder history. A card whose membership is dynamic (this one watches every monitor of an
integration, easily 100+) therefore needs code: this plugin subscribes to a Home Assistant
`render_template` and publishes the result with `publishCardData`. A host expression in the style
of `entities(integration=...)` would let template-only cards do the same job.

## 2. Card data is plugin-wide and card settings are not visible to plugin code (2026-12-12, Kiosk Satellite 2026.12.13)

`publishCardData` publishes under one key for the whole plugin, and plugin code cannot read the
settings of the cards placed on dashboards. Every Uptime card on a kiosk therefore shows the same
status source, which is a plugin setting; cards differ only in title and appearance. Publishing
data per card instance, or exposing card settings to code, would allow several sources side by side.

## 3. Template expression parse failures are silent (2026-12-12, Kiosk Satellite 2026.12.15)

An expression that does not parse — for example `=data.uptime ?? {}`, since the expression
language has list literals but no map literals — quietly evaluates to null wherever it is used.
A card built on such a value shows its fallback state forever, with nothing in the app log or the
editor preview saying why; this cost a full release cycle to find. Surfacing parse errors where
the card is drawn or edited (or at least in the log) would make template mistakes obvious. Map
literals, or a documented idiom for an empty-object default, would also help.

## 4. The render_template subscription event shape is not documented (2026-12-12, Kiosk Satellite 2026.12.15)

The Home Assistant guide says streaming commands such as `render_template` belong in
`haSubscribe` and describes the wrapper payload types, but not where the rendered string sits
inside the event. This plugin walks the payload looking for its JSON object instead of reading a
documented path. Documenting the event's `result` location for `render_template` (and what a
template error looks like) would save every plugin author the same guesswork.

## 5. Card-data limits are easy to misread, and published data cannot be inspected remotely (2026-12-12, Kiosk Satellite 2026.12.15)

The docs say card data holds "at most 16 keys and 64 KB in all", which reads as a limit on the
published map; the host actually allows 16 published keys per plugin, maps of up to 256 entries,
and 64 KB total. Clarifying that — and including a plugin's own card-data snapshot in the remote
`getPluginState` answer (it is assembled for the snapshot, then removed before the answer is
sent) — would make a card that stays on its fallback state debuggable in minutes instead of
release cycles.
