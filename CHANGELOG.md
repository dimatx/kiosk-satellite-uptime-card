# Changelog

## 0.8.4

- README rewritten for clarity.

## 0.8.3

- Redrawn plugin icon.

## 0.8.2

- Docs and copy cleanup for consistency.

## 0.8.1

- The **Entities** setting lists every reading that counts as up (`on`, `up`, `online`, `ok`, `connected`, `home`), and the README's privacy note matches what the plugin reads since 0.7.0.

## 0.8.0

- When exactly one monitor is down, unknown or needs attention, wide cards say for how long, such as **NAS down for 2h**, updated each minute.

## 0.7.1

- The popup header names the card, **Uptime**, instead of **Details**, as the native popups name what they show.

## 0.7.0

- The card is current the moment the screen wakes. Since 0.4.0 the plugin ended its Home Assistant subscription a minute after no Uptime card was on screen, which on a wall panel meant every wake from the screensaver showed old data for several seconds while it reconnected. It now pauses only while none of the kiosk's dashboards holds an Uptime card (a plugin enabled fleet-wide), and stays subscribed while the card is merely out of sight; an idle subscription costs almost nothing.
- README screenshot shows the up, down and unknown states.

## 0.6.2

- Fix a wrong count (such as `28/29 up`) that could stay on the card after Checkmate reloads, which it does when a monitor is added: every status sensor flickers at once, Home Assistant renders for each change, and Kiosk Satellite drops the newest events of such a burst, including the final, complete one. Renders are now coalesced (only the latest after a one-second quiet period is published), and dropped events renew the subscription for a fresh render.

## 0.6.1

- The popup header names chosen entities as **Chosen entities**, matching the setting, instead of "Manual".

## 0.6.0

- Clearer plugin settings: **Status source** is now **Monitors**, with readable choices (**Automatic**, **Checkmate**, **Uptime Kuma**, **Chosen entities**), shorter descriptions and no **Home Assistant** heading. Plugin and card descriptions are tighter.
- The setting has a new key, so a source picked in an earlier release goes back to **Automatic** once; pick it again if you had chosen Uptime Kuma or entities. Your entity list is kept.

## 0.5.0

- New **All up** card setting, as on the Door card: **Green icon only** (the default) or **Entire card green**, using the Door card's greens. The existing **Down / unknown / attention** setting works as before.

## 0.4.1

- Fix updating from earlier releases: 0.4.0 renamed the status source options, and Kiosk Satellite refuses an update whose options no longer include the stored value. The options are `auto` (new, the default), `checkmate`, `uptime_kuma` and `manual` again, so the update installs and keeps your choice. Fresh 0.4.0 installs are unaffected.

## 0.4.0

- **Automatic status source**, the new default: Checkmate when it is set up in Home Assistant, otherwise Uptime Kuma. People who run both pick one in the plugin settings.
- The popup names the provider in use, such as `Checkmate · 92/92 up`.
- **Lighter on Home Assistant and the kiosk**: the subscription runs only while an Uptime card is on screen, ending a minute after the last one leaves (another view, the screensaver) and starting again when one shows. This needs the read-only `host.read` permission, so Kiosk Satellite asks you to trust the update.
- The discovery templates read only status sensors (plus the certificate expiry of an Uptime Kuma monitor that is not up). Response time and uptime sensors change on every poll and made Home Assistant re-render and the kiosk redraw several times a minute; the popup no longer shows them.
- Status sensors you hide in Home Assistant are left out.

## 0.3.0

- The card now follows the native tile pattern it sits beside: a heart-pulse icon in a tinted disc colored by state (green, red, amber or gray, the same colors as the native tiles), the card's name as the main line and a short status such as `92/92 up` or `9 unknown` underneath. The counts line is gone from the card; the full counts are at the top of the popup.
- **Colored icon only** is now the default for down, unknown and attention, as on the native tiles. Cards that already store **Entire card colored** keep it.
- Popup rows use the same tinted-disc icons, and the space above the counts is tighter.
- The status counts active monitors (`90/90 up · 2 paused`), so paused monitors no longer read as down.
- README screenshot.

## 0.2.0

Reliability:

- Fix the card staying on "Loading monitors" forever when Home Assistant was unreachable for about a minute while the plugin started: failed subscriptions are now retried with backoff (up to every 5 minutes) for as long as the plugin runs.
- Popup durations ("Down for 2h") are worked out live on the kiosk instead of frozen at the last Home Assistant update.
- Home Assistant template errors are now reported in the plugin's status instead of failing silently, and the rendered result is read directly from the event's `result` instead of searching the whole event.
- All plugin state runs on one worker thread, so a late answer for a replaced subscription can no longer revive it after a settings change.
- Manual entities are validated as entity IDs and de-duplicated.

Look and feel:

- New plugin icon in the style of the other dimatx Kiosk Satellite plugins.
- The popup groups monitors under **Down**, **Unknown**, **Needs attention** and **Paused** headers, with calmer rows: the color is in each row's status disc instead of filling every row.
- With no monitors found, the card is amber, like the Door and Leak cards' setup warnings. Home Assistant unreachable has its own icon.
- The title reads as a label, as on the other cards; the icon-only alert setting colors the icon's disc, as on the Door card; and the card shows the number of problems at 2 columns.
- Affected names now leave room for the counts line instead of overflowing a 2-row card, and "All up" no longer repeats the paused count shown just below it.

## 0.1.11

- Center the icon at 1-2 columns.

## 0.1.10

- Release attempt for the icon centering; superseded by 0.1.11.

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

## 0.1.4

- Debug build; superseded by 0.1.5.

## 0.1.3

- Keep the published card data within the 16-key limit (drop the unused source, updated time and up count from the payload). Larger payloads were silently not drawn by the card.

## 0.1.2

- Report the current counts in the plugin's status line (visible in Plugin Manager) and log subscription acceptance, to make card data easy to verify.

## 0.1.1

- Fix template subscription events not reaching the card on some Home Assistant versions: the rendered payload is now located by walking the event instead of assuming one nesting.

## 0.1.0

- Initial release. Discovers monitors from Checkmate, Uptime Kuma, or a manual entity list; summary card with counts and affected names, popup with attention rows (response time, uptime, certificate countdown where the provider supplies them) and a paused section.
