# SDK gaps

Gaps found while building this plugin, kept here so they are not rediscovered. Numbers are stable;
add new gaps at the end. These include feature requests, documentation gaps and debugging
improvements, not only defects. Expression diagnostics and remote data inspection would provide
the most immediate debugging benefit.

## 1. Template cards cannot discover entities by integration (2026-12-12, Kiosk Satellite 2026.12.13)

**Feature request.** A template card's expressions can read a named entity (`state(id)`,
`entity(id)`) and repeat over its settings, but cannot enumerate entities by integration, device,
label or area. A card whose membership is dynamic (this one watches every monitor of an
integration, easily 100+) therefore needs code: this plugin subscribes to a Home Assistant
`render_template` and publishes the result with `publishCardData`. A discovery expression, for
example one that selects entities by integration, would let template-only cards cover this use
case.

Recorder history is also unavailable directly to template expressions, but exposing historical
queries is a separate, larger feature request rather than part of entity discovery.

## 2. Template-card settings are not visible to plugin code (2026-12-12, Kiosk Satellite 2026.12.13)

**Feature request.** `publishCardData` publishes named data keys shared across the plugin's
cards; it is not an instance-specific publication API. Template expressions can read each card's
own settings as `config`, but plugin code has no corresponding way to receive those settings.
Every Uptime card on a kiosk therefore uses the same plugin-configured status source; cards
differ only in title and appearance.

Exposing template-card settings or arguments to plugin code, with an instance identity and
lifecycle, would allow independent sources side by side. Instance-specific publication could
complement that. Texture cards already support arguments passed to their renderer, so this is
specifically a template-card limitation, not a limitation of every card implementation.

## 3. Template expression parse failures are silent (2026-12-12, Kiosk Satellite 2026.12.15)

**Debugging gap; high priority.** An expression that does not parse, for example
`=data.uptime ?? {}` because the language supports list literals but not map literals, evaluates
to null wherever it is used. A card built on that value can remain in its fallback state without
the app log or editor preview explaining why.

The parser already retains an error message, but the template renderer evaluates the value
without exposing that diagnostic. Showing the expression and error in the editor, or logging it
once with the plugin/card identity and template location, would make mistakes much easier to
find. Runtime expression failures should likewise be distinguishable from legitimate null data.
Map literals or a documented empty-object idiom would be useful separately; clear diagnostics
matter more than adding syntax.

## 4. The render_template subscription event shape is not documented (2026-12-12, Kiosk Satellite 2026.12.15)

**Documentation gap.** The Home Assistant guide says streaming commands such as `render_template`
belong in `haSubscribe` and documents the generic wrapper, but provides no concrete example of
the rendered value's location inside a template event or of template failure handling.

Add a complete `render_template` subscription example with representative success and error
payloads, distinguishing subscription rejection from errors after acceptance. This plugin reads
`event.result`, accepting it as text or as an already-parsed object (Home Assistant parses a
result that looks like a Python literal, so the type depends on the content), and sets
`report_errors` to receive template errors as `{error, level}`. Both were learned from Home
Assistant and Kiosk Satellite source, not from the plugin docs.

## 5. Card-data limits and remote diagnostics need clarification (2026-12-12, Kiosk Satellite 2026.12.15)

**Documentation and debugging gaps.** The docs say card data holds "at most 16 keys and 64 KB in
all", which can be read as a limit on the map passed to `publishCardData`. The actual limits are
16 published data keys per plugin, up to 256 entries in each map, and a shared 64 KB budget.
Document these separately, alongside the existing depth, string, list and update-rate limits.

Published card data also cannot be inspected through remote `getPluginState`: it is included in
the native snapshot, then removed while the host prepares the remote-facing state. An opt-in,
bounded diagnostic snapshot would help distinguish missing publication from a template binding
error. Published values may contain household or other sensitive data, so inspection should be
explicit and should not enable automatic full-payload logging.
