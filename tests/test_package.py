import hashlib
import json
import os
from pathlib import Path
import sys
import unittest
import zipfile


ROOT = Path(__file__).resolve().parents[1]
sdk = os.environ.get("KS_PLUGIN_SDK")
if not sdk:
    raise SystemExit("Set KS_PLUGIN_SDK to the Kiosk Satellite plugin SDK checkout")
sys.path.insert(0, str(Path(sdk) / "tools"))
from community_plugins import validate_manifest, validate_package


class PackageTest(unittest.TestCase):
    def test_built_package_matches_valid_manifest(self):
        manifest = json.loads((ROOT / "kiosk-satellite-plugin.json").read_text(encoding="utf-8"))
        path = ROOT / "dist" / f"{manifest['id']}-{manifest['version']}.zip"
        data = path.read_bytes()
        validate_manifest(manifest)
        validate_package(data, manifest)
        with zipfile.ZipFile(path) as archive:
            self.assertIsNone(archive.testzip())
            self.assertIn("plugin.jar", archive.namelist())
        expected = path.with_suffix(".zip.sha256").read_text(encoding="utf-8").split()[0]
        self.assertEqual(hashlib.sha256(data).hexdigest(), expected)

    def test_source_and_card_settings(self):
        manifest = json.loads((ROOT / "kiosk-satellite-plugin.json").read_text(encoding="utf-8"))
        self.assertEqual(manifest["capabilities"], ["dashboard.card", "ha", "host.read"])
        settings = {s["key"]: s for s in manifest["settings"]}
        self.assertEqual(settings["source"]["default"], "auto")
        self.assertEqual(settings["source"]["options"], ["auto", "checkmate", "uptime_kuma", "manual"])
        # Kiosk Satellite refuses an update whose options no longer include a stored value.
        for released in ("checkmate", "uptime_kuma", "manual"):
            self.assertIn(released, settings["source"]["options"])
        self.assertEqual(settings["manualEntities"]["type"], "list")
        self.assertEqual(settings["manualEntities"]["visibleWhen"], {"key": "source", "equals": "manual"})

        cards = {card["key"]: card for card in manifest["dashboard"]["cards"]}
        self.assertEqual(list(cards), ["uptime"])
        card = cards["uptime"]
        self.assertEqual(card["name"], "Uptime")
        self.assertEqual(card["popup"]["name"], "Details")
        card_settings = {s["key"]: s for s in card["settings"]}
        self.assertEqual(card_settings["title"]["default"], "")
        self.assertEqual(card_settings["alert_background"]["default"], "icon")
        self.assertEqual(card_settings["healthy_background"]["default"], "icon")
        self.assertEqual(card_settings["show_paused"]["default"], True)


if __name__ == "__main__":
    unittest.main()
