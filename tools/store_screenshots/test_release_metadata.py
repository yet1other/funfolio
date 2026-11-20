from __future__ import annotations

import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from release_metadata import IOS_LOCALES, PLAY_LOCALES, generate  # noqa: E402


class ReleaseMetadataTest(unittest.TestCase):
    def test_every_play_locale_gets_numbered_and_default_changelog(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            notes = {locale: f"Notes {locale}" for locale in IOS_LOCALES}
            notes_path = root / "notes.json"
            notes_path.write_text(json.dumps(notes), encoding="utf-8")
            for locale in IOS_LOCALES:
                (root / "fastlane/metadata/ios" / locale).mkdir(parents=True)

            generate(root, "17", notes_path)

            for locale in PLAY_LOCALES:
                changelogs = root / "fastlane/metadata/android" / locale / "changelogs"
                numbered = (changelogs / "17.txt").read_text(encoding="utf-8")
                # CI uses the run number as the version code, so supply needs
                # default.txt to find the notes.
                self.assertEqual((changelogs / "default.txt").read_text(encoding="utf-8"), numbered)
                self.assertTrue(numbered.strip())
            self.assertEqual(
                (root / "fastlane/metadata/android/ru-RU/changelogs/default.txt").read_text(encoding="utf-8"),
                "Notes ru\n",
            )


class RepositoryChangelogTest(unittest.TestCase):
    def test_checked_in_default_changelog_matches_current_version_code(self):
        root = Path(__file__).resolve().parents[2]
        properties = (root / "gradle.properties").read_text(encoding="utf-8")
        code = next(
            line.split("=", 1)[1].strip()
            for line in properties.splitlines()
            if line.startswith("appVersionCode=")
        )
        for locale in PLAY_LOCALES:
            changelogs = root / "fastlane/metadata/android" / locale / "changelogs"
            self.assertEqual(
                (changelogs / "default.txt").read_text(encoding="utf-8"),
                (changelogs / f"{code}.txt").read_text(encoding="utf-8"),
                f"{locale}: default.txt is not the notes of version code {code}",
            )


if __name__ == "__main__":
    unittest.main()
