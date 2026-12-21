<div align="center">

<img src="assets/icon.png" width="96" alt="Uptime card">

# Uptime card for Kiosk Satellite

### Know every service is up before you ask.

<p>
<a href="https://github.com/jxlarrea/kiosk-satellite"><img src="https://img.shields.io/badge/Kiosk%20Satellite-2026.12.10%2B-41BDF5.svg" alt="Kiosk Satellite 2026.12.10 or newer"></a>
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card/releases/latest"><img src="https://img.shields.io/github/v/release/dimatx/kiosk-satellite-uptime-card?label=Release&color=e2702f" alt="The latest release"></a>
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-MIT-green.svg" alt="MIT license"></a>
</p>

A [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) dashboard card that shows whether your Checkmate or Uptime Kuma monitors are healthy, and names the ones that are not.

<p>
<a href="https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-uptime-card"><img src="https://kiosksatellite.com/img/badges/plugin-add.svg" alt="Install in Kiosk Satellite"></a>
</p>

<p>
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card#get-started">Get started</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card#what-it-shows">What it shows</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card#layout">Layout</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card/blob/main/CHANGELOG.md">Changelog</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-uptime-card#contributing">Contributing</a>
</p>

<p>
<img src="docs/uptime-readme-hero.png" width="800" alt="Uptime cards: all up in green, one down in red, nine unknown in amber">
</p>

</div>

## Features

- **Spot trouble from across the room.** Green means all up, red means something is down, amber means check it.
- **Find the culprit fast.** Wide cards name affected monitors and how long they have been down, such as `NAS down for 2h`.
- **Start with zero setup.** Monitors are found automatically, using Checkmate if set up, otherwise Uptime Kuma.
- **Trust the all-clear.** An empty monitor list shows amber, never green.

Also built in:

- 👆 **Tap for details.** Affected monitors by state with durations, and paused monitors if you want them.
- 🎨 **Your colors.** Color just the icon or the entire card, separately for all-clear and trouble.
- 📐 **Fits any size.** From an icon-only tile to a wide card that lists affected monitors.
- 🏠 **Opens Home Assistant.** Tap a monitor row to jump to it.

<details>
<summary><b>Every feature in detail</b></summary>

- **Clear states.** Green for all up, red when any monitor is `down` (down wins over other states), amber for unknown, unavailable, pending, initializing, in maintenance or breached, and gray when Home Assistant is unreachable.
- **Paused never colors the card.** Wide cards add `· 2 paused` to the all-up count.
- **No false all-clear.** With no monitors found, the card shows amber `No monitors found`.
- **How long.** With one affected monitor, wide cards add the duration, such as **NAS down for 2h**.
- **Automatic monitor discovery.** Checkmate first, otherwise Uptime Kuma. Change **Monitors** in the plugin settings to pick a source. See [how it works](docs/how-it-works.md).
- **Names that fit.** On Kiosk Satellite 2026.12.11 or newer, wide cards show as many names as fit plus a count, such as **NAS, Router +2**.
- **Details on tap.** Affected monitors grouped by state with durations, plus paused monitors (optional). Tap a row for the monitor in Home Assistant.
- **Read only.** The card never changes anything in Home Assistant.

</details>

## Get started

You need Kiosk Satellite **2026.12.10** or newer, with Checkmate or Uptime Kuma monitors available in Home Assistant.

1. **Install it** with the badge above, or paste `https://github.com/dimatx/kiosk-satellite-uptime-card` into **Settings → Plugin Manager → Add plugin**, then choose **Preview** and **Trust and install**.
2. **Enable it** by turning on **Uptime card** on each kiosk.
3. **Add the card.** In the dashboard editor, choose **Add card → Uptime**. Set a title and size if you like. Monitors are found automatically.
4. **Choose a source** (optional) by changing **Monitors** in the plugin settings. See [how it works](docs/how-it-works.md).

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

## Where data goes

The card only reads, over the kiosk's existing Home Assistant connection (one `render_template` subscription), plus a check for whether a dashboard holds an Uptime card (`host.read`). It sends nothing to third parties, needs no credentials and changes nothing in Home Assistant.

## Contributing

- **Test:** set `KS_PLUGIN_SDK` to a checkout of the [plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins), then run `python tests/test_package.py`, `python tests/test_templates.py`, `python tests/test_rollup.py` (needs a JDK) and `node --test tests/test_appearance.js`.
- **Build:** `python tools/build.py <path-to-this-repo>` from the SDK.
- **Release:** publish a `vX.Y.Z` release and the **Release** workflow attaches the assets. Never upload them by hand.
- **More:** [changelog](CHANGELOG.md), [how it works](docs/how-it-works.md) and [Issues](https://github.com/dimatx/kiosk-satellite-uptime-card/issues).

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
