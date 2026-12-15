# Uptime card for Kiosk Satellite

<p align="center">
  <img src="docs/uptime-readme-hero.png" width="800" alt="Uptime cards in horizontal and vertical sizes: all monitors up in green, one down in red, and nine unknown in amber, each with one card using the entire-card color option.">
</p>

Monitor status at a glance for Checkmate and Uptime Kuma. **Requires Kiosk Satellite 2026.12.10 or newer.**

## Install

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-uptime-card)

Or paste `https://github.com/dimatx/kiosk-satellite-uptime-card` into **Settings → Plugin Manager → Add plugin**, then **Preview** and **Trust and install**. Enable **Uptime card** on each kiosk.

## Set up

1. In the dashboard editor, choose **Add card → Uptime**.
2. Optionally set a title and size. Monitors are found automatically.
3. To pick a source, change **Monitors** in the plugin settings. See [how it works](docs/how-it-works.md).

## What it shows

| Monitors | Icon | Status |
| --- | --- | --- |
| All up | Green | `92/92 up`, plus `· 2 paused` on wide cards. Paused never colors the card. |
| Any `down` | Red | Names on wide cards, otherwise `2 down`. Down wins over other states. |
| Any unknown or unavailable | Amber | Names, or `9 unknown`. |
| Any pending, initializing, in maintenance or breached | Amber | Names, or `1 needs attention`. |
| None found | Amber | `No monitors found`. Never shown as all-clear. |
| Home Assistant unreachable | Gray | `Home Assistant unreachable`. |

With one affected monitor, wide cards add how long, such as **NAS down for 2h**.

Card settings: **All up** (**Green icon only** by default, or **Entire card green**) and **Down / unknown / attention** (**Colored icon only** by default, or **Entire card colored**).

Tap the card for details: affected monitors by state, with durations, and paused monitors (optional). Tap a row for the monitor in Home Assistant.

## Layout

| Size | Shows |
| --- | --- |
| 1–2 columns | Icon only. |
| Up to 6 columns | Icon, name and one-line status. At 3+ rows, stacked and centered. |
| 7–12 columns | Icon, name and status listing affected monitors. |

On Kiosk Satellite 2026.12.11 or newer, wide cards show as many names as fit plus a count, such as **NAS, Router +2**.

## Privacy

Read-only, over the kiosk's existing Home Assistant connection (one `render_template` subscription) and a check for whether a dashboard holds an Uptime card (`host.read`). No credentials, no third parties, no changes to Home Assistant.

## Development

Set `KS_PLUGIN_SDK` to a checkout of the [plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins), then run:

```sh
python tests/test_package.py
python tests/test_templates.py
python tests/test_rollup.py      # needs a JDK; downloads org.json once
node --test tests/test_appearance.js
```

Release by publishing a GitHub release tagged `vX.Y.Z`; the **Release** workflow attaches the assets. Never upload them by hand. See the [changelog](CHANGELOG.md) and [Issues](https://github.com/dimatx/kiosk-satellite-uptime-card/issues).

## More Kiosk Satellite plugins

- [Navigation bar](https://github.com/dimatx/kiosk-satellite-navbar) — navigation for pages, menus and camera views
- [Action bar](https://github.com/dimatx/kiosk-satellite-action-bar) — controls for lights, shades, locks and more
- [Live notifications](https://github.com/dimatx/kiosk-satellite-live-notifications) — rotating entity updates on dashboards and screensavers
- [Leak card](https://github.com/dimatx/ks-leak-card) — leak and battery status at a glance
- [Door card](https://github.com/dimatx/kiosk-satellite-door-card) — door and lock status at a glance

## License

MIT. See [LICENSE](LICENSE).
