# How it works

## Sources

**Monitors** is a plugin setting, so every Uptime card on a kiosk uses the same source. Each card keeps its own title and appearance. The popup names the provider in use.

| Source | How monitors are found |
| --- | --- |
| Automatic (default) | Checkmate if set up in Home Assistant, otherwise Uptime Kuma. If you run both, pick one. |
| Checkmate | Every monitor of the Checkmate integration, by its status sensor. |
| Uptime Kuma | Every monitor of the core Uptime Kuma integration, by its status sensor. Shows certificate expiry for a monitor that is not up. |
| Chosen entities | Up to 32 entities you list. `on`, `up`, `online`, `ok`, `connected` and `home` count as up; anything else is down or unknown. |

- New monitors appear at their next state change or within 15 minutes.
- Status sensors are found by their `_status` entity ID suffix. A renamed sensor is not found, and one hidden in Home Assistant is left out.
- The card shows each provider's state as reported. It does not judge how fresh a reading is.

## Lightweight by design

- **One subscription, only where needed.** Home Assistant computes the rollup and sends it only when a monitor's status changes. The plugin subscribes only while a kiosk dashboard holds an Uptime card, and keeps the subscription while the card is out of sight (such as under the screensaver), so the card is current when the screen wakes.
- **Status sensors only.** Response-time and uptime sensors change on every poll, so the card ignores them.
- **Bursts settle first.** When many monitors change at once (such as a Checkmate reload), the card waits for one second of quiet and shows the final result.
- **Small payloads.** Only monitors that are not up are sent, at most 50 rows. The card redraws only when what it shows changes. Popup durations tick once a minute.

## Popup

Shows the provider and counts (such as `Uptime Kuma · 106/116 up · 9 unknown · 1 attention`), then monitors grouped as **Down**, **Unknown** and **Needs attention**, longest-running first, each with its time in that state and, for Uptime Kuma, a certificate countdown. Paused monitors are listed last (optional). The popup lists up to 50 monitors and counts the rest.

## SDK gaps

Gaps found in the plugin SDK are in [sdk-gaps.md](sdk-gaps.md).
