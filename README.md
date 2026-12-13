# Uptime card for Kiosk Satellite

<p align="center">
  <img src="docs/uptime-readme-hero.png" width="800" alt="Uptime cards in horizontal and vertical sizes: all monitors up in green, one down in red, and nine unknown in amber, each with one card using the entire-card color option.">
</p>

A read-only card for **Kiosk Satellite 2026.12.10 or newer**. See whether every monitored service is up without opening another dashboard. The card discovers its monitors from Home Assistant on its own: there is no entity list to maintain for the Checkmate and Uptime Kuma sources.

## Install and set up

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-uptime-card)

1. Install using the button above, or paste `https://github.com/dimatx/kiosk-satellite-uptime-card` into **Settings → Plugin Manager → Add plugin**, choose **Preview**, then **Trust and install**. Enable **Uptime card** on each kiosk that will show the card.
2. In the native dashboard editor, choose **Add card → Uptime**. Optionally set a title, and adjust the card under **Size**. The card finds your Checkmate or Uptime Kuma monitors on its own; there is nothing else to set up.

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

When exactly one monitor is affected, wide cards also say for how long, such as **NAS down for 2h**. The card shows each provider's state as reported; it does not judge how fresh a reading is. Two card settings choose how much of the card is colored, as on the Door card: **All up** (**Green icon only**, the default, or **Entire card green**) and **Down / unknown / attention** (**Colored icon only**, the default, or **Entire card colored**). The defaults match the native tiles.

Tap the card for the details: the provider and counts (such as `Uptime Kuma · 106/116 up · 9 unknown · 1 attention`), then monitors grouped as **Down**, **Unknown** and **Needs attention**, longest-running first, each with how long it has been in that state and, for Uptime Kuma, its certificate countdown. Paused monitors are listed last (turn this off in the card settings). Tap a row for the monitor's Home Assistant details. The popup lists up to 50 monitors and counts the rest.

## Sources

The plugin's **Monitors** setting is **Automatic** by default: Checkmate if it's set up in Home Assistant, otherwise Uptime Kuma. If you run both, pick one. **Chosen entities** watches entities you list instead. The popup names the provider in use.

| Source | How monitors are found |
| --- | --- |
| Checkmate | Every monitor of the Checkmate integration, by its status sensor. |
| Uptime Kuma | Every monitor of the core Uptime Kuma integration, by its status sensor, with the certificate expiry of a monitor that is not up. |
| Chosen entities | Up to 32 entities you list. Readings `on`, `up`, `online`, `ok`, `connected` and `home` count as up, so a connectivity binary sensor works as expected; anything else is reported as down or unknown. |

**Monitors** is a plugin setting, so every Uptime card on a kiosk uses the same source; each card keeps its own title and appearance. New monitors appear at their next state change or within 15 minutes. Status sensors are found by their `_status` entity ID suffix: one renamed to another ID is not found, and one you hide in Home Assistant is left out.

## Lightweight by design

- **One subscription, only where it is needed.** Home Assistant works out the rollup itself and sends it only when a monitor's status changes. The plugin keeps that subscription only while one of the kiosk's dashboards holds an Uptime card, so a kiosk with the plugin on but no card costs Home Assistant nothing. It stays on while the card is out of sight, such as under the screensaver: idle, it costs almost nothing, and the card is current the moment the screen wakes.
- **Status sensors only.** Response time and uptime sensors change on every poll, so the card does not read them: a busy monitor never makes the kiosk redraw.
- **Bursts settle first.** When many monitors change at once, such as when Checkmate reloads, the card waits for a one-second quiet period and shows only the final result.
- **Small, unchanged data is not resent.** Only monitors that are not up are sent, at most 50 rows, and the card redraws only when what it shows changes. Durations in the popup tick once a minute on the kiosk.

## Layout options

| Size | Shows |
| --- | --- |
| 1–2 columns | The icon only. |
| Up to 6 columns | Icon, name and a one-line status. With 3 or more rows, the tile stacks vertically, centered. |
| 7–12 columns | Icon, name and a status that lists affected monitors, two lines at 2 rows. |

On Kiosk Satellite 2026.12.11 or newer, wide cards show as many names as fit followed by a count, such as **NAS, Router +2**.

## Privacy

The card uses the kiosk's existing Home Assistant connection, read-only: one `render_template` subscription lets Home Assistant find the monitors. The plugin also reads whether the kiosk's dashboards hold an Uptime card (the `host.read` permission). It handles no credentials, sends no data to third parties and never changes anything in Home Assistant.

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
