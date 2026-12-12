# Uptime card for Kiosk Satellite

A read-only card for **Kiosk Satellite 2026.12.10 or newer**. See whether every monitored service is up without opening another dashboard. The card discovers its monitors from Home Assistant on its own — no entity lists to maintain for the Checkmate and Uptime Kuma sources.

## Installation

### Community Plugins (Recommended)

Uptime card is listed in [Community Plugins](https://kiosksatellite.com/plugins/). Use the button below to open it in your Kiosk Satellite and install it.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-uptime-card)

Or search for `Uptime card` in **Settings > Plugin Manager > Browse plugins**.

### Manual

1. Open **Settings > Plugin Manager** in Kiosk Satellite and turn on **Enable Plugins**.
2. Choose **Add plugin**, paste `https://github.com/dimatx/kiosk-satellite-uptime-card` and choose **Preview**.
3. Review the plugin and choose **Trust and install**.

## Set up

1. Enable **Uptime card** on each kiosk that will show the card. Under the plugin's **Status source** setting, pick where monitors come from: **Checkmate** (the default), **Uptime Kuma**, or **Manual** entities you list yourself. Checkmate and Uptime Kuma need no further setup — every monitor of the integration is discovered automatically.
2. In the native dashboard editor, choose **Add card → Uptime**. Set the card title if you want one other than "Uptime", and adjust the card under **Size**.

The card shows the provider's word as reported: it does not judge how fresh a reading is, and an empty discovery never reads as all-clear.

## What the card shows

| Provider state | Card |
| --- | --- |
| Any monitor `down` | Red: the down monitors' names, then a count. A down monitor wins over every other state. |
| Any monitor unknown or unavailable | Amber: the unknown monitors' names, distinct from down. |
| Any monitor pending, initializing, in maintenance, or breached | Amber attention: their names, after down and unknown. |
| Every monitor up | Neutral background with a green check: **All up**. Paused monitors are counted, not colored. |
| No monitors discovered | **No monitors found** — the source integration may not be set up. |
| Home Assistant unreachable | Gray **Home Assistant unreachable**, showing the last received counts. |

The counts line reads like `9/10 up · 1 down · 1 paused` — paused monitors are listed on their own in the popup (unless you turn that off in the card settings) and never make the card look broken.

Tap the card to see the monitors that need attention, worst first: down, then unknown, then attention, longest-running first within each group. Each row shows how long the monitor has been in its state, its response time and uptime percentage when the provider supplies them, and a certificate countdown for Uptime Kuma monitors. Tap a row for the monitor's Home Assistant details. The popup shows up to 50 rows at a time and counts the rest.

## Sources

| Source | How monitors are found |
| --- | --- |
| Checkmate | Every monitor device of the Checkmate integration: its status sensor and connectivity, response time and uptime siblings on the same device. |
| Uptime Kuma | Every monitor device of the core Uptime Kuma integration: its status sensor, plain response time, 1-day uptime and certificate expiry on the same device. Unavailable monitors count as unknown. |
| Manual | The entities you list in the plugin settings. Readings `on`, `up`, `online`, `ok`, `connected` and `home` count as up (so a connectivity binary sensor works as expected); anything else is reported as down or unknown as-is. |

One source per plugin instance: every Uptime card on a kiosk shows the same source, though each card keeps its own title and appearance. New monitors appear within about 15 minutes (discovery refreshes on a timer) or at the next state change.

## Layout options

Use **Size** in the dashboard editor. At **1 row** the card compacts to the icon plus a short verdict (`All up`, `1 down`, `2 unknown`, …); at 2 rows it shows the title and the counts line. Under **Down / unknown / attention**, choose whether alert states color the entire card (the default) or only the icon.

## Privacy

The card uses the kiosk's existing Home Assistant connection, read-only: one `render_template` subscription renders the provider's monitors in Home Assistant, and no credentials are handled by the plugin. It sends no data to third parties and never changes anything in Home Assistant.

## Building and releasing

For a local developer ZIP, run `python tools/build.py <path-to-kiosk-satellite-uptime-card>` from a checkout of the [Kiosk Satellite plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins). Set `KS_PLUGIN_SDK` to that SDK checkout and run `python tests/test_package.py` and `python tests/test_templates.py` from this repository.

For repository installs, publish a stable GitHub release tagged `vX.Y.Z`. The **Release** workflow builds the tagged source and attaches the manifest, ZIP, and SHA-256 checksum. Do not upload the assets by hand.

Once the workflow succeeds, run the SDK's [Community Plugins check](https://github.com/jxlarrea/kiosk-satellite-plugins#submit-your-plugin) against the public repository before submitting it to the directory.

See the [changelog](/dimatx/kiosk-satellite-uptime-card/blob/main/CHANGELOG.md) for release history. For help or bug reports, use [GitHub Issues](https://github.com/dimatx/kiosk-satellite-uptime-card/issues).

## More Kiosk Satellite plugins

- [Navigation bar](https://github.com/dimatx/kiosk-satellite-navbar) — navigation for pages, menus and camera views.
- [Action bar](https://github.com/dimatx/kiosk-satellite-action-bar) — controls for lights, shades, locks and more.
- [Leak card](https://github.com/dimatx/ks-leak-card) — leak and battery status at a glance.
- [Door card](https://github.com/dimatx/kiosk-satellite-door-card) — door and lock status at a glance.

## License

MIT. See [LICENSE](/dimatx/kiosk-satellite-uptime-card/blob/main/LICENSE).
