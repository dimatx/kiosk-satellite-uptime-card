# Uptime card for Kiosk Satellite

<p align="center">
  <img src="docs/uptime-readme-hero.png" width="800" alt="Uptime cards in horizontal and vertical sizes: all monitors up in green, and 9 unknown in amber, with one card using the full-card color option.">
</p>

A read-only card for **Kiosk Satellite 2026.12.10 or newer**. See whether every monitored service is up without opening another dashboard. The card discovers its monitors from Home Assistant on its own: there is no entity list to maintain for the Checkmate and Uptime Kuma sources.

## Install and set up

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-uptime-card)

1. Install using the button above, or paste `https://github.com/dimatx/kiosk-satellite-uptime-card` into **Settings → Plugin Manager → Add plugin**, choose **Preview**, then **Trust and install**. Enable **Uptime card** on each kiosk that will show the card.
2. In the plugin's settings, pick the **Status source**: **Checkmate** (the default), **Uptime Kuma**, or **Manual** entities you list yourself. Checkmate and Uptime Kuma need no further setup.
3. In the native dashboard editor, choose **Add card → Uptime**. Optionally set a title, and adjust the card under **Size**.

## What the card shows

The card looks like the native tiles beside it: a heart-pulse icon in a tinted disc, the card's name, and a short status underneath.

| Monitors | Icon | Status |
| --- | --- | --- |
| Every monitor is up | Green | `92/92 up`, plus `· 2 paused` on wide cards. Paused monitors never color the card. |
| Any monitor is `down` | Red | The down monitors' names on wide cards, otherwise `2 down`. Down wins over every other state. |
| Any monitor is unknown or unavailable | Amber | Their names, or `9 unknown`. |
| Any monitor is pending, initializing, in maintenance or breached | Amber | Their names, or `1 needs attention`, after down and unknown. |
| No monitors were discovered | Amber | `No monitors found`: the source's integration may not be set up. Never shown as all-clear. |
| Home Assistant is unreachable | Gray | `Home Assistant unreachable`. |

The card shows each provider's state as reported; it does not judge how fresh a reading is. Under **Down / unknown / attention**, keep **Colored icon only** (the default, like the native tiles) or choose **Entire card colored**.

Tap the card for the details: the counts (such as `106/116 up · 9 unknown · 1 attention`), then monitors grouped as **Down**, **Unknown** and **Needs attention**, longest-running first, each with how long it has been in that state, and its response time, uptime and certificate countdown when the provider supplies them. Paused monitors are listed last (turn this off in the card settings). Tap a row for the monitor's Home Assistant details. The popup lists up to 50 monitors and counts the rest.

## Sources

| Source | How monitors are found |
| --- | --- |
| Checkmate | Every monitor of the Checkmate integration: its status sensor, with response time and uptime from the same device. |
| Uptime Kuma | Every monitor of the core Uptime Kuma integration: its status sensor, with response time, 1-day uptime and certificate expiry from the same device. |
| Manual | Up to 32 entities you list. Readings `on`, `up`, `online`, `ok`, `connected` and `home` count as up, so a connectivity binary sensor works as expected; anything else is reported as down or unknown. |

The source is a plugin setting, so every Uptime card on a kiosk shows the same source; each card keeps its own title and appearance. New monitors appear at their next state change or within 15 minutes. Discovery finds status sensors by their `_status` entity ID suffix; a status sensor renamed to another ID is not found.

## Layout options

| Size | Shows |
| --- | --- |
| 1–2 columns | The icon only. |
| Up to 6 columns | Icon, name and a one-line status. With 3 or more rows, the tile stacks vertically, centered. |
| 7–12 columns | Icon, name and a status that lists affected monitors, two lines at 2 rows. |

On Kiosk Satellite 2026.12.11 or newer, wide cards show as many names as fit followed by a count, such as **NAS, Router +2**.

## Privacy

The card uses the kiosk's existing Home Assistant connection, read-only: one `render_template` subscription lets Home Assistant find the monitors. The plugin handles no credentials, sends no data to third parties and never changes anything in Home Assistant.

## Building and releasing

For a local developer ZIP, run `python tools/build.py <path-to-this-repository>` from a checkout of the [Kiosk Satellite plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins). With `KS_PLUGIN_SDK` set to that checkout, run the tests from this repository:

```sh
python tests/test_package.py
python tests/test_templates.py
python tests/test_rollup.py      # needs a JDK; downloads org.json once
node --test tests/test_appearance.js
```

For repository installs, publish a stable GitHub release tagged `vX.Y.Z`. The **Release** workflow builds the tagged source, runs the tests and attaches the manifest, ZIP and SHA-256 checksum. Do not upload the assets by hand. Gaps found in the plugin SDK while building this card are in [docs/sdk-gaps.md](https://github.com/dimatx/kiosk-satellite-uptime-card/blob/main/docs/sdk-gaps.md).

See the [changelog](https://github.com/dimatx/kiosk-satellite-uptime-card/blob/main/CHANGELOG.md) for release history. For help or bug reports, use [GitHub Issues](https://github.com/dimatx/kiosk-satellite-uptime-card/issues).

## More Kiosk Satellite plugins

- [Navigation bar](https://github.com/dimatx/kiosk-satellite-navbar): navigation for pages, menus and camera views.
- [Action bar](https://github.com/dimatx/kiosk-satellite-action-bar): controls for lights, shades, locks and more.
- [Leak card](https://github.com/dimatx/ks-leak-card): leak and battery status at a glance.
- [Door card](https://github.com/dimatx/kiosk-satellite-door-card): door and lock status at a glance.

## License

MIT. See [LICENSE](https://github.com/dimatx/kiosk-satellite-uptime-card/blob/main/LICENSE).
