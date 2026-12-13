import json
from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[1]


class TemplatesTest(unittest.TestCase):
    def load(self, name):
        return json.loads((ROOT / "assets" / "cards" / name).read_text(encoding="utf-8"))

    def test_templates_read_the_published_rollup(self):
        summary = self.load("uptime.json")
        popup = self.load("uptime-details.json")
        for template in (summary, popup):
            text = json.dumps(template)
            self.assertIn("data.uptime", text)
            # The expression language has no map literals; a `?? {}` default fails to parse.
            self.assertNotIn("?? {}", text)
            self.assertNotIn("anim.", text)
            self.assertNotIn("ShyMoose", text)
            self.assertNotIn("shymoose", text)

        lets = summary["let"]
        for key in ("state", "stale", "down", "unknown", "attention", "paused", "names",
                    "counts_text", "healthy", "problem", "on_fill", "disc_fill", "icon_name",
                    "status_text", "status_lines", "compact", "vertical"):
            self.assertIn(key, lets)

        popup_text = json.dumps(popup)
        self.assertIn("data.uptime", popup_text)
        self.assertIn('"items": "=issues"', popup_text)
        self.assertIn('"items": "=show_paused == true ? paused_list : []"', popup_text)
        self.assertIn("more-info", popup_text)
        # An empty discovery is never presented as all-clear.
        self.assertIn("No monitors found", popup_text)
        self.assertIn("No monitors found", json.dumps(summary))


if __name__ == "__main__":
    unittest.main()
