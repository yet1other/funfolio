import tempfile
import unittest
import re
import subprocess
from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
from pathlib import Path

from tools.store_screenshots.app_store_listing import (
    APP_STORE_LOCALES,
    AssetSummary,
    MetadataSummary,
    TITLE,
    app_store_locale,
    main,
    stage_all_app_store_assets,
    validate_metadata,
)
from tools.store_screenshots.play_listing import PLAY_STORE_LOCALES


EXPECTED_APP_STORE_LOCALES = {
    "ar": "ar-SA", "bn": "bn-BD", "da": "da", "de": "de-DE",
    "el": "el", "en": "en-US", "es": "es-ES", "fi": "fi",
    "fr": "fr-FR", "he": "he", "hi": "hi", "hu": "hu",
    "id": "id", "it": "it", "ja": "ja", "ko": "ko",
    "nb": "no", "nl": "nl-NL", "pl": "pl", "pt": "pt-BR",
    "ro": "ro", "ru": "ru", "sv": "sv", "th": "th",
    "tr": "tr", "uk": "uk", "vi": "vi", "zh": "zh-Hant",
}

METADATA_FILES = {
    "name.txt": TITLE,
    "subtitle.txt": "A growing puzzle collection",
    "description.txt": "A thoughtful collection of puzzle games.",
    "keywords.txt": "puzzle,blocks,numbers,merge,logic,offline,casual",
    "promotional_text.txt": "Choose a puzzle and find your flow.",
    "support_url.txt": "https://github.com/yet1other/funfolio#support-me",
    "privacy_url.txt": "https://github.com/yet1other/funfolio/blob/main/privacy_policy.md",
}


def create_complete_metadata(root: Path) -> Path:
    for locale in EXPECTED_APP_STORE_LOCALES.values():
        locale_root = root / locale
        locale_root.mkdir(parents=True)
        for filename, value in METADATA_FILES.items():
            (locale_root / filename).write_text(value + "\n", encoding="utf-8")
    return root


SCREENSHOT_FILENAMES = (
    "01-hero.png",
    "02-device-bottom.png",
    "03-device-bottom.png",
    "04-hero.png",
    "05-device-bottom.png",
    "06-device-bottom.png",
    "07-two-devices.png",
)

DUO_FILENAMES = (
    "01-hero.png",
    "02-device-bottom.png",
    "03-folded-open.png",
)

SCREENSHOT_DEVICE_SLOTS = (
    ("iphone", "1320x2868", SCREENSHOT_FILENAMES),
    ("ipad", "2064x2752", SCREENSHOT_FILENAMES),
    ("duo-outer", "1398x2034", DUO_FILENAMES),
    ("duo-inner-landscape", "2853x2007", DUO_FILENAMES),
)

CREATIVE_DEVICE_SLOTS = (
    ("store-header", "3840x1646", ("01-store-header.png",)),
    ("store-search", "3840x2560", ("01-search-results.png",)),
    ("store-search", "1920x1280", ("01-search-results.png",)),
)


def create_complete_artifacts(root: Path) -> Path:
    for locale in PLAY_STORE_LOCALES:
        artifact = root / f"store-screenshots-{locale}"
        for device, size, filenames in SCREENSHOT_DEVICE_SLOTS:
            device_root = artifact / device / size
            device_root.mkdir(parents=True)
            for filename in filenames:
                (device_root / filename).write_bytes(f"{locale}:{device}:{filename}".encode())
        for device, size, filenames in CREATIVE_DEVICE_SLOTS:
            device_root = artifact / device / size
            device_root.mkdir(parents=True)
            for filename in filenames:
                (device_root / filename).write_bytes(f"{locale}:{device}:{filename}".encode())
    return root


class AppStoreLocaleContractTest(unittest.TestCase):
    def test_app_store_locale_map_is_exact(self):
        self.assertEqual(APP_STORE_LOCALES, EXPECTED_APP_STORE_LOCALES)
        self.assertEqual(len(APP_STORE_LOCALES), 28)

    def test_rejects_locales_unsupported_by_app_store(self):
        for locale in ("az", "be", "hy", "ka", "kk", "ky", "tg", "tk", "uz"):
            with self.subTest(locale=locale):
                with self.assertRaisesRegex(ValueError, f"Unsupported App Store locale: {locale}"):
                    app_store_locale(locale)

    def test_bundled_fastlane_accepts_every_app_store_locale(self):
        result = subprocess.run(
            [
                "bundle",
                "exec",
                "ruby",
                "-rfastlane_core/languages",
                "-e",
                "puts FastlaneCore::Languages::ALL_LANGUAGES",
            ],
            check=True,
            capture_output=True,
            text=True,
        )
        supported = set(result.stdout.splitlines())
        self.assertEqual(set(APP_STORE_LOCALES.values()) - supported, set())


class AppStoreMetadataValidationTest(unittest.TestCase):
    def test_accepts_complete_metadata(self):
        with tempfile.TemporaryDirectory() as temp:
            summary = validate_metadata(create_complete_metadata(Path(temp)))
            self.assertEqual(summary, MetadataSummary(28, 28, 28, 28, 28, 28, 28, 28))

    def test_rejects_missing_and_extra_locales(self):
        with tempfile.TemporaryDirectory() as temp:
            root = create_complete_metadata(Path(temp))
            for file in (root / "ar-SA").iterdir():
                file.unlink()
            (root / "ar-SA").rmdir()
            (root / "xx-XX").mkdir()
            with self.assertRaisesRegex(ValueError, "missing=.*ar-SA.*extra=.*xx-XX"):
                validate_metadata(root)

    def test_rejects_invalid_name_and_utf8(self):
        with tempfile.TemporaryDirectory() as temp:
            root = create_complete_metadata(Path(temp))
            (root / "de-DE/name.txt").write_text("Funfolio", encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "Invalid name for de-DE"):
                validate_metadata(root)

        with tempfile.TemporaryDirectory() as temp:
            root = create_complete_metadata(Path(temp))
            (root / "ja/description.txt").write_bytes(b"\xff")
            with self.assertRaisesRegex(ValueError, "Invalid UTF-8 in description.txt for ja"):
                validate_metadata(root)

    def test_rejects_missing_empty_and_over_limit_fields(self):
        cases = (
            ("subtitle.txt", "", "Invalid subtitle for en-US"),
            ("subtitle.txt", "x" * 31, "Invalid subtitle for en-US"),
            ("keywords.txt", "x" * 101, "Invalid keywords for en-US"),
            ("promotional_text.txt", "x" * 171, "Invalid promotional text for en-US"),
            ("description.txt", "x" * 4001, "Invalid description for en-US"),
        )
        for filename, value, message in cases:
            with self.subTest(filename=filename, length=len(value)), tempfile.TemporaryDirectory() as temp:
                root = create_complete_metadata(Path(temp))
                (root / "en-US" / filename).write_text(value, encoding="utf-8")
                with self.assertRaisesRegex(ValueError, message):
                    validate_metadata(root)

        with tempfile.TemporaryDirectory() as temp:
            root = create_complete_metadata(Path(temp))
            (root / "en-US/subtitle.txt").unlink()
            with self.assertRaisesRegex(ValueError, "Missing subtitle.txt for en-US"):
                validate_metadata(root)

    def test_rejects_non_https_urls(self):
        for filename in ("support_url.txt", "privacy_url.txt"):
            with self.subTest(filename=filename), tempfile.TemporaryDirectory() as temp:
                root = create_complete_metadata(Path(temp))
                (root / "en-US" / filename).write_text("http://example.com", encoding="utf-8")
                with self.assertRaisesRegex(ValueError, f"Invalid .* URL for en-US"):
                    validate_metadata(root)


class AppStoreMetadataCliTest(unittest.TestCase):
    def test_stage_command_prints_complete_asset_summary(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            metadata = create_complete_metadata(root / "metadata")
            artifacts = create_complete_artifacts(root / "artifacts")
            output = StringIO()
            with redirect_stdout(output):
                result = main([
                    "stage",
                    "--artifacts-root", str(artifacts),
                    "--metadata-root", str(metadata),
                    "--screenshots-root", str(root / "screenshots"),
                    "--creatives-root", str(root / "creatives"),
                ])
            self.assertEqual(result, 0)
            self.assertEqual(
                output.getvalue(),
                "Staged 28 App Store locales: 196 iPhone screenshots, "
                "196 iPad screenshots, 168 iPhone Duo screenshots, "
                "84 creative assets, 560 total screenshots.\n",
            )

    def test_stage_requires_an_explicit_creatives_root(self):
        # A default path wrote (and first deleted) fastlane/apple-creatives in the repo.
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            metadata = create_complete_metadata(root / "metadata")
            artifacts = create_complete_artifacts(root / "artifacts")
            with redirect_stdout(StringIO()), redirect_stderr(StringIO()):
                with self.assertRaises(SystemExit):
                    main([
                        "stage",
                        "--artifacts-root", str(artifacts),
                        "--metadata-root", str(metadata),
                        "--screenshots-root", str(root / "screenshots"),
                    ])
            self.assertFalse(Path("fastlane/apple-creatives").exists())

    def test_removed_commands_are_not_accepted(self):
        with tempfile.TemporaryDirectory() as temp:
            root = create_complete_metadata(Path(temp))
            for command in ("report", "validate-metadata"):
                with self.subTest(command=command), redirect_stdout(StringIO()), redirect_stderr(StringIO()):
                    with self.assertRaises(SystemExit):
                        main([command, "--metadata-root", str(root)])


class AppStoreAssetStagingTest(unittest.TestCase):
    def test_stages_all_supported_apple_locales(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            metadata = create_complete_metadata(root / "metadata")
            artifacts = create_complete_artifacts(root / "artifacts")

            summary = stage_all_app_store_assets(
                artifacts, metadata, root / "screenshots", root / "creatives"
            )

            self.assertEqual(summary, AssetSummary(28, 196, 196, 560, 168, 84))
            self.assertEqual(len(list((root / "screenshots/en-US").glob("*.png"))), 20)
            self.assertEqual(
                len(list((root / "creatives/en-US/store-header").rglob("*.png"))), 1
            )
            self.assertEqual(
                len(list((root / "creatives/en-US/store-search").rglob("*.png"))), 2
            )
            self.assertFalse((root / "creatives/en-US/duo-outer").exists())
            self.assertEqual(
                sorted(p.name for p in (root / "screenshots/en-US").glob("*-duo-*.png")),
                [
                    "01-duo-1398x2034-hero.png",
                    "02-duo-1398x2034-device-bottom.png",
                    "03-duo-1398x2034-folded-open.png",
                    "04-duo-2853x2007-hero.png",
                    "05-duo-2853x2007-device-bottom.png",
                    "06-duo-2853x2007-folded-open.png",
                ],
            )
            self.assertEqual(
                (root / "screenshots/en-US/04-duo-2853x2007-hero.png").read_bytes(),
                b"en:duo-inner-landscape:01-hero.png",
            )
            self.assertEqual(
                (root / "screenshots/en-US/01-iphone-1320x2868-hero.png").read_bytes(),
                b"en:iphone:01-hero.png",
            )
            self.assertEqual(
                (root / "screenshots/en-US/01-ipad-2064x2752-hero.png").read_bytes(),
                b"en:ipad:2064x2752-hero.png" if False else b"en:ipad:01-hero.png",
            )
            self.assertEqual(
                (root / "creatives/en-US/store-header/3840x1646/en-US-store-header.png").read_bytes(),
                b"en:store-header:01-store-header.png",
            )
            self.assertFalse((root / "screenshots/ka").exists())

    def test_rejects_missing_artifact_before_touching_destination(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            metadata = create_complete_metadata(root / "metadata")
            artifacts = create_complete_artifacts(root / "artifacts")
            missing = artifacts / "store-screenshots-fr"
            for file in sorted(missing.rglob("*"), reverse=True):
                if file.is_file():
                    file.unlink()
                else:
                    file.rmdir()
            missing.rmdir()
            marker = root / "screenshots/en-US/marker.txt"
            marker.parent.mkdir(parents=True)
            marker.write_text("keep", encoding="utf-8")

            with self.assertRaisesRegex(ValueError, "Missing artifact for fr"):
                stage_all_app_store_assets(artifacts, metadata, root / "screenshots", root / "creatives")
            self.assertEqual(marker.read_text(encoding="utf-8"), "keep")

    def test_rejects_incomplete_deck_before_touching_destination(self):
        for device, size in (("iphone", "1320x2868"), ("ipad", "2064x2752")):
            with self.subTest(device=device), tempfile.TemporaryDirectory() as temp:
                root = Path(temp)
                metadata = create_complete_metadata(root / "metadata")
                artifacts = create_complete_artifacts(root / "artifacts")
                (artifacts / f"store-screenshots-de/{device}/{size}/07-two-devices.png").unlink()
                marker = root / "screenshots/en-US/marker.txt"
                marker.parent.mkdir(parents=True)
                marker.write_text("keep", encoding="utf-8")

                with self.assertRaisesRegex(ValueError, f"Expected 7 {device} screenshots for de"):
                    stage_all_app_store_assets(artifacts, metadata, root / "screenshots", root / "creatives")
                self.assertEqual(marker.read_text(encoding="utf-8"), "keep")

    def test_rejects_unexpected_screenshot_name(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            metadata = create_complete_metadata(root / "metadata")
            artifacts = create_complete_artifacts(root / "artifacts")
            deck = artifacts / "store-screenshots-en/iphone/1320x2868"
            (deck / "07-two-devices.png").rename(deck / "99-wrong.png")

            with self.assertRaisesRegex(ValueError, "Unexpected iphone screenshot names for en"):
                stage_all_app_store_assets(artifacts, metadata, root / "screenshots", root / "creatives")


class AppStoreFastfileTest(unittest.TestCase):
    def test_draft_lane_uploads_metadata_and_screenshots_without_review(self):
        fastfile = Path("fastlane/Fastfile").read_text(encoding="utf-8")
        match = re.search(
            r"lane :publish_app_store_listing_draft do(?P<body>.*?)\n  end",
            fastfile,
            re.DOTALL,
        )
        self.assertIsNotNone(match)
        body = match.group("body")
        for variable in (
            "APP_STORE_CONNECT_KEY_ID",
            "APP_STORE_CONNECT_ISSUER_ID",
            "APP_STORE_CONNECT_KEY_CONTENT",
        ):
            self.assertIn(variable, body)
        for setting in (
            "app_store_connect_api_key(",
            "is_key_content_base64: true",
            'app_identifier: "ge.yet3.blokblast.BlockBlast"',
            'metadata_path: "fastlane/metadata/ios"',
            'screenshots_path: "fastlane/screenshots"',
            "skip_binary_upload: true",
            "skip_metadata: false",
            "skip_screenshots: false",
            "submit_for_review: false",
            "automatic_release: false",
            "overwrite_screenshots: true",
            "force: true",
        ):
            self.assertIn(setting, body)
        self.assertNotIn("submit_for_review: true", body)
        self.assertNotIn("automatic_release: true", body)

if __name__ == "__main__":
    unittest.main()
