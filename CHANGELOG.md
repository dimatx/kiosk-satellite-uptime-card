# Changelog

## 0.1.11

- Center the icon at 1-2 columns.

## 0.1.10

- Center the icon at 1-2 columns (the hidden text column no longer claims flex space).

## 0.1.9

- Vertical layout now reads icon, title, counts — like the native tiles beside it. The status line only appears when there is something to announce (down, unknown, attention, unreachable); when everything is up the counts line says it alone.

## 0.1.8

- Fix the vertical layout drawing nothing: a block's `type` is not an expression, so the two layouts are now siblings in a stack, toggled with `visible`.

## 0.1.7

- At narrow, tall sizes the card now stacks vertically (icon on top, centered text) like the native tiles it sits beside; wide and one-row sizes keep the horizontal layout. The counts line only shows where it fits, and at 1-2 columns the card is icon-only.

## 0.1.6

- Fix large integrations (Uptime Kuma) never reaching the card: a template event carries every entity it touched, and the host drops events over 30 KB. Discovery now pre-filters status candidates by entity id before reading state, keeping the event well under the limit. A status sensor renamed away from a `_status` id is missed by the pre-filter.

## 0.1.5

- Fix the card templates: the expression language has no map literals, so the `data.uptime ?? {}` default failed to parse and the card never saw published data. The full payload (names, issue and paused rows) is published again.

## 0.1.3

- Keep the published card data within the 16-key limit (drop the unused source, updated time and up count from the payload). Larger payloads were silently not drawn by the card.

## 0.1.2

- Report the current counts in the plugin's status line (visible in Plugin Manager) and log subscription acceptance, to make card data easy to verify.

## 0.1.1

- Fix template subscription events not reaching the card on some Home Assistant versions: the rendered payload is now located by walking the event instead of assuming one nesting.

## 0.1.0

- Initial release. Discovers monitors from Checkmate, Uptime Kuma, or a manual entity list; summary card with counts and affected names, popup with attention rows (response time, uptime, certificate countdown where the provider supplies them) and a paused section.
