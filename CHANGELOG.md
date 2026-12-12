# Changelog

## 0.1.1

- Fix template subscription events not reaching the card on some Home Assistant versions: the rendered payload is now located by walking the event instead of assuming one nesting.

## 0.1.0

- Initial release. Discovers monitors from Checkmate, Uptime Kuma, or a manual entity list; summary card with counts and affected names, popup with attention rows (response time, uptime, certificate countdown where the provider supplies them) and a paused section.
