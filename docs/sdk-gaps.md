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
