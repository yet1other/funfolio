#!/usr/bin/env python3
"""Validate and stage the complete localized App Store listing."""

from __future__ import annotations

import argparse
import shutil
from dataclasses import dataclass
from pathlib import Path
from typing import Sequence
from urllib.parse import urlparse


TITLE = "Funfolio: Offline Games"

APP_STORE_LOCALES: dict[str, str] = {
    "ar": "ar-SA", "bn": "bn-BD", "da": "da", "de": "de-DE",
    "el": "el", "en": "en-US", "es": "es-ES", "fi": "fi",
    "fr": "fr-FR", "he": "he", "hi": "hi", "hu": "hu",
    "id": "id", "it": "it", "ja": "ja", "ko": "ko",
    "nb": "no", "nl": "nl-NL", "pl": "pl", "pt": "pt-BR",
    "ro": "ro", "ru": "ru", "sv": "sv", "th": "th",
    "tr": "tr", "uk": "uk", "vi": "vi", "zh": "zh-Hant",
}

METADATA_FILENAMES = (
    "name.txt",
    "subtitle.txt",
    "description.txt",
    "keywords.txt",
    "promotional_text.txt",
    "support_url.txt",
    "privacy_url.txt",
)


@dataclass(frozen=True)
class MetadataSummary:
    locales: int
    names: int
    subtitles: int
    descriptions: int
    keywords: int
    promotional_texts: int
    support_urls: int
    privacy_urls: int


@dataclass(frozen=True)
class AssetSummary:
    locales: int
    iphone_screenshots: int
    ipad_screenshots: int
    screenshots: int
    duo_screenshots: int
    creative_assets: int


SCREENSHOT_FILENAMES = (
    "01-hero.png",
    "02-device-bottom.png",
    "03-device-bottom.png",
    "04-hero.png",
    "05-device-bottom.png",
    "06-device-bottom.png",
    "07-two-devices.png",
)

# iPhone Duo exports: three per display. The closed outer display is portrait;
# the open inner display presents landscape, so its deck is 2853 x 2007.
DUO_DEVICE_DIRS: dict[str, int] = {
    "duo-outer": 1398,
    "duo-inner-landscape": 2853,
}

DUO_DEVICE_HEIGHTS: dict[str, int] = {
    "duo-outer": 2034,
    "duo-inner-landscape": 2007,
}

DUO_FILENAMES = (
    "01-hero.png",
    "02-device-bottom.png",
    "03-folded-open.png",
)

# App Store creative assets (product page header + search results). These are
# staged outside `fastlane/screenshots`; deliver does not yet consume them, and
# the draft listing lane must stay untouched.
CREATIVE_DEVICE_DIRS = (
    ("store-header", 3840, "1646", ("01-store-header.png",)),
    ("store-search", 3840, "2560", ("01-search-results.png",)),
    ("store-search", 1920, "1280", ("01-search-results.png",)),
)


def app_store_locale(locale: str) -> str:
    try:
        return APP_STORE_LOCALES[locale]
    except KeyError as error:
        raise ValueError(f"Unsupported App Store locale: {locale}") from error


def _read_metadata_file(locale_root: Path, filename: str) -> str:
    path = locale_root / filename
    if not path.is_file():
        raise ValueError(f"Missing {filename} for {locale_root.name}")
    try:
        return path.read_text(encoding="utf-8", errors="strict").strip()
    except UnicodeDecodeError as error:
        raise ValueError(f"Invalid UTF-8 in {filename} for {locale_root.name}") from error


def _is_https_url(value: str) -> bool:
    parsed = urlparse(value)
    return parsed.scheme == "https" and bool(parsed.netloc)


def validate_metadata(metadata_root: Path) -> MetadataSummary:
    expected = set(APP_STORE_LOCALES.values())
    actual = {path.name for path in metadata_root.iterdir() if path.is_dir()}
    if actual != expected:
        raise ValueError(
            f"Metadata locales differ: missing={sorted(expected - actual)}, "
            f"extra={sorted(actual - expected)}"
        )

    for locale in sorted(expected):
        values = {
            filename: _read_metadata_file(metadata_root / locale, filename)
            for filename in METADATA_FILENAMES
        }
        if values["name.txt"] != TITLE or not 2 <= len(values["name.txt"]) <= 30:
            raise ValueError(f"Invalid name for {locale}")
        if not 1 <= len(values["subtitle.txt"]) <= 30:
            raise ValueError(f"Invalid subtitle for {locale}")
        if not 1 <= len(values["description.txt"]) <= 4000:
            raise ValueError(f"Invalid description for {locale}")
        if not 1 <= len(values["keywords.txt"]) <= 100:
            raise ValueError(f"Invalid keywords for {locale}")
        if not 1 <= len(values["promotional_text.txt"]) <= 170:
            raise ValueError(f"Invalid promotional text for {locale}")
        if not _is_https_url(values["support_url.txt"]):
            raise ValueError(f"Invalid support URL for {locale}")
        if not _is_https_url(values["privacy_url.txt"]):
            raise ValueError(f"Invalid privacy URL for {locale}")

    count = len(expected)
    return MetadataSummary(count, count, count, count, count, count, count, count)


def stage_all_app_store_assets(
    artifacts_root: Path,
    metadata_root: Path,
    screenshots_root: Path,
    creatives_root: Path,
) -> AssetSummary:
    validate_metadata(metadata_root)
    sources: dict[str, dict[str, list[Path]]] = {}
    for locale, apple_locale in APP_STORE_LOCALES.items():
        artifact = artifacts_root / f"store-screenshots-{locale}"
        if not artifact.is_dir():
            raise ValueError(f"Missing artifact for {locale}")
        decks: dict[str, list[Path]] = {}
        for device, size in (
            ("iphone", "1320x2868"),
            ("ipad", "2064x2752"),
            *(
                (device, f"{DUO_DEVICE_DIRS[device]}x{DUO_DEVICE_HEIGHTS[device]}")
                for device in DUO_DEVICE_DIRS
            ),
        ):
            files = sorted((artifact / device / size).glob("*.png"))
            if len(files) != 7 and device in ("iphone", "ipad"):
                raise ValueError(
                    f"Expected 7 {device} screenshots for {locale}, found {len(files)}"
                )
            if len(files) != 3 and device in DUO_DEVICE_DIRS:
                raise ValueError(
                    f"Expected 3 {device} screenshots for {locale}, found {len(files)}"
                )
            if tuple(path.name for path in files) != SCREENSHOT_FILENAMES and device in ("iphone", "ipad"):
                raise ValueError(f"Unexpected {device} screenshot names for {locale}")
            if tuple(path.name for path in files) != DUO_FILENAMES and device in DUO_DEVICE_DIRS:
                raise ValueError(f"Unexpected {device} screenshot names for {locale}")
            decks[device] = files
        creatives: dict[str, list[Path]] = {}
        for device, width, height, filenames in CREATIVE_DEVICE_DIRS:
            size = f"{width}x{height}"
            found = sorted((artifact / device / size).glob("*.png"))
            if not found or found[0].name != filenames[0]:
                raise ValueError(f"Expected creative {device}/{size} for {locale}")
            creatives[f"{device}/{size}"] = found
        sources[apple_locale] = (decks, creatives)

    if screenshots_root.exists():
        shutil.rmtree(screenshots_root)
    screenshots_root.mkdir(parents=True)
    iphone_count = 0
    ipad_count = 0
    duo_count = 0
    creative_count = 0
    for apple_locale, (decks, creatives) in sources.items():
        destination = screenshots_root / apple_locale
        destination.mkdir()
        for device, size in (("iphone", "1320x2868"), ("ipad", "2064x2752")):
            for source in decks[device]:
                slide, rest = source.name.split("-", 1)
                shutil.copy2(source, destination / f"{slide}-{device}-{size}-{rest}")
                if device == "iphone":
                    iphone_count += 1
                else:
                    ipad_count += 1
        # deliver (fastlane >= 2.242) puts both Duo sizes in one APP_IPHONE_DUO
        # set and orders it by file name: the outer display first (01-03), then
        # the open inner display (04-06).
        slide = 0
        for device in DUO_DEVICE_DIRS:
            size = f"{DUO_DEVICE_DIRS[device]}x{DUO_DEVICE_HEIGHTS[device]}"
            for source in decks[device]:
                slide += 1
                rest = source.name.split("-", 1)[1]
                shutil.copy2(source, destination / f"{slide:02d}-duo-{size}-{rest}")
                duo_count += 1

    if creatives_root.exists():
        shutil.rmtree(creatives_root)
    creatives_root.mkdir(parents=True)
    for apple_locale, (decks, creatives) in sources.items():
        destination = creatives_root / apple_locale
        destination.mkdir()
        for slot, files in creatives.items():
            slot_root = destination / slot
            slot_root.mkdir(parents=True)
            for source in files:
                rest = source.name.split("-", 1)[1]
                shutil.copy2(source, slot_root / f"{apple_locale}-{rest}")
                creative_count += 1

    return AssetSummary(
        locales=len(sources),
        iphone_screenshots=iphone_count,
        ipad_screenshots=ipad_count,
        screenshots=iphone_count + ipad_count + duo_count,
        duo_screenshots=duo_count,
        creative_assets=creative_count,
    )


def main(argv: Sequence[str] | None = None) -> int:
    parser = argparse.ArgumentParser()
    subparsers = parser.add_subparsers(required=True)
    stage_parser = subparsers.add_parser("stage")
    stage_parser.add_argument("--artifacts-root", type=Path, required=True)
    stage_parser.add_argument("--metadata-root", type=Path, required=True)
    stage_parser.add_argument("--screenshots-root", type=Path, required=True)
    # Required, like --screenshots-root: a default path would make any caller
    # that omits it write (and first delete) staging files inside the repo.
    stage_parser.add_argument("--creatives-root", type=Path, required=True)
    args = parser.parse_args(argv)

    summary = stage_all_app_store_assets(
        args.artifacts_root,
        args.metadata_root,
        args.screenshots_root,
        args.creatives_root,
    )
    print(
        f"Staged {summary.locales} App Store locales: "
        f"{summary.iphone_screenshots} iPhone screenshots, "
        f"{summary.ipad_screenshots} iPad screenshots, "
        f"{summary.duo_screenshots} iPhone Duo screenshots, "
        f"{summary.creative_assets} creative assets, "
        f"{summary.screenshots} total screenshots."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
