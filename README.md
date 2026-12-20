# Uptime card for Kiosk Satellite

<p align="center">
  <img src="docs/uptime-readme-hero.png" width="800" alt="Uptime cards: all up in green, one down in red, nine unknown in amber.">
</p>

**Know every service is up before you ask.**

One card tells you whether your Checkmate or Uptime Kuma monitors are healthy, and names the ones that are not. You get the answer from across the room, with no dashboard to open. **Requires Kiosk Satellite 2026.12.10 or newer.**

## Highlights

- **Spot trouble from across the room.** Green means all up, red means something is down, amber means check it.
- **Find the culprit fast.** Wide cards name affected monitors and how long they have been down, such as `NAS down for 2h`.
- **Start with zero setup.** Monitors are found automatically, using Checkmate if set up, otherwise Uptime Kuma.
- **Trust the all-clear.** An empty monitor list shows amber, never green.

## Install

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-uptime-card)

Or add it manually: paste `https://github.com/dimatx/kiosk-satellite-uptime-card` into **Settings → Plugin Manager → Add plugin**, then choose **Preview** and **Trust and install**. Enable **Uptime card** on each kiosk.

## Set up

1. In the dashboard editor, choose **Add card → Uptime**.
2. Set a title and size if you like. Monitors are found automatically.
3. To choose a source, change **Monitors** in the plugin settings. See [how it works](docs/how-it-works.md).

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

Private by design: the card only reads, over the kiosk's existing Home Assistant connection (one `render_template` subscription) and a check for whether a dashboard holds an Uptime card (`host.read`). No credentials, no third parties, no changes to Home Assistant.

## Development

- **Test:** set `KS_PLUGIN_SDK` to a checkout of the [plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins), then run `python tests/test_package.py`, `python tests/test_templates.py`, `python tests/test_rollup.py` (needs a JDK) and `node --test tests/test_appearance.js`.
- **Build:** `python tools/build.py <path-to-this-repo>` from the SDK.
- **Release:** publish a `vX.Y.Z` release and the **Release** workflow attaches the assets. Never upload them by hand.
- **More:** [changelog](CHANGELOG.md) and [Issues](https://github.com/dimatx/kiosk-satellite-uptime-card/issues).

## More Kiosk Satellite plugins

- [Navigation bar](https://github.com/dimatx/kiosk-satellite-navbar) — navigation for pages, menus and camera views
- [Action bar](https://github.com/dimatx/kiosk-satellite-action-bar) — controls for lights, shades, locks and more
- [Live notifications](https://github.com/dimatx/kiosk-satellite-live-notifications) — rotating entity updates on dashboards and screensavers
- [Door card](https://github.com/dimatx/kiosk-satellite-door-card) — door and lock status at a glance
- [Leak card](https://github.com/dimatx/ks-leak-card) — leak and battery status at a glance
- [Vehicle card](https://github.com/dimatx/kiosk-satellite-vehicle-card) — battery, charging and controls for your car
- [Battery card](https://github.com/dimatx/kiosk-satellite-battery-card) — low and critical batteries at a glance
- [Days until card](https://github.com/dimatx/ks-days-until-card) — countdown to your next event

## License

MIT. See [LICENSE](LICENSE).