#!/usr/bin/env python3
"""Check every moko-resources locale against its base strings and plurals.

On iOS moko does not fall back to ``base`` for a key missing from a translated
locale: the raw key is shown. This check therefore requires every module under
``game/``, ``composeApp/`` and ``core/`` to ship every app locale with exactly
the base keys, the same placeholders, and an ``other`` item in every plural.

The app locales are the translated folders of ``composeApp``.

Usage::

    python3 tools/l10n/check_moko_locales.py [--root .] [--module game/chess]

Exit code 0 when everything matches, 1 otherwise.
"""

from __future__ import annotations

import argparse
import re
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path

SEARCH_ROOTS = ("game", "composeApp", "core")
APP_MODULE = "composeApp"
RESOURCE_DIR = Path("src/commonMain/moko-resources")
NON_LOCALE_DIRS = {"base", "images", "files", "fonts", "colors", "assets"}
PLURAL_CATEGORIES = {"zero", "one", "two", "few", "many", "other"}

# Printf-style placeholders as Android and moko format them. ``%%`` is a
# literal percent sign and is not a placeholder.
PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z%])")


def placeholders(text: str) -> Counter[str]:
    """Placeholders with explicit positions: ``%d`` counts as ``%1$d``."""
    found: Counter[str] = Counter()
    implicit = 0
    for match in PLACEHOLDER.finditer(text):
        position, conversion = match.groups()
        if conversion == "%":
            continue
        if position is None:
            implicit += 1
            position = str(implicit)
        found[f"%{position}${conversion}"] += 1
    return found


def show(counter: Counter[str]) -> str:
    return ", ".join(sorted(counter.elements())) or "none"


@dataclass
class Resources:
    strings: dict[str, str] = field(default_factory=dict)
    plurals: dict[str, dict[str, str]] = field(default_factory=dict)
    problems: list[str] = field(default_factory=list)


def item_text(element: ET.Element) -> str:
    return "".join(element.itertext())


def read_locale(directory: Path) -> Resources:
    resources = Resources()
    strings = directory / "strings.xml"
    plurals = directory / "plurals.xml"
    for path in (strings, plurals):
        if not path.exists():
            continue
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError as error:
            resources.problems.append(f"{path.name}: XML error: {error}")
            continue
        for element in root:
            name = element.get("name")
            if element.tag == "string" and name:
                if name in resources.strings:
                    resources.problems.append(f"duplicate string {name}")
                resources.strings[name] = item_text(element)
            elif element.tag == "plural" and name:
                if name in resources.plurals:
                    resources.problems.append(f"duplicate plural {name}")
                items: dict[str, str] = {}
                for item in element.findall("item"):
                    quantity = item.get("quantity", "")
                    if quantity not in PLURAL_CATEGORIES:
                        resources.problems.append(f"plural {name}: unknown quantity '{quantity}'")
                    items[quantity] = item_text(item)
                resources.plurals[name] = items
    return resources


def locale_dirs(resource_root: Path) -> list[Path]:
    return sorted(
        path for path in resource_root.iterdir()
        if path.is_dir() and path.name not in NON_LOCALE_DIRS
        and ((path / "strings.xml").exists() or (path / "plurals.xml").exists())
    )


def compare(base: Resources, locale: Resources) -> list[str]:
    problems = list(locale.problems)
    for key in sorted(base.strings.keys() - locale.strings.keys()):
        problems.append(f"missing string {key}")
    for key in sorted(locale.strings.keys() - base.strings.keys()):
        problems.append(f"extra string {key}")
    for key in sorted(base.strings.keys() & locale.strings.keys()):
        expected = placeholders(base.strings[key])
        actual = placeholders(locale.strings[key])
        if expected != actual:
            problems.append(f"string {key}: placeholders {show(actual)}, base has {show(expected)}")
        if not locale.strings[key].strip():
            problems.append(f"string {key}: empty")

    for key in sorted(base.plurals.keys() - locale.plurals.keys()):
        problems.append(f"missing plural {key}")
    for key in sorted(locale.plurals.keys() - base.plurals.keys()):
        problems.append(f"extra plural {key}")
    for key in sorted(base.plurals.keys() & locale.plurals.keys()):
        items = locale.plurals[key]
        if "other" not in items:
            problems.append(f"plural {key}: no 'other' item")
        base_items = base.plurals[key]
        expected = placeholders(base_items.get("other", next(iter(base_items.values()), "")))
        for quantity, text in sorted(items.items()):
            actual = placeholders(text)
            if actual != expected:
                problems.append(
                    f"plural {key}[{quantity}]: placeholders {show(actual)}, base has {show(expected)}"
                )
            if not text.strip():
                problems.append(f"plural {key}[{quantity}]: empty")
    return problems


def find_modules(root: Path, only: list[str]) -> list[Path]:
    modules: list[Path] = []
    for search in SEARCH_ROOTS:
        start = root / search
        if not start.is_dir():
            continue
        for resource_root in sorted(start.rglob(str(RESOURCE_DIR))):
            if "build" in resource_root.relative_to(root).parts:
                continue
            if not (resource_root / "base").is_dir():
                continue
            module = resource_root.parent.parent.parent
            relative = module.relative_to(root).as_posix()
            if only and relative not in only:
                continue
            modules.append(module)
    return modules


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--module", action="append", default=[], help="limit to a module path, e.g. game/chess")
    args = parser.parse_args()
    root = args.root.resolve()

    app_locales = [path.name for path in locale_dirs(root / APP_MODULE / RESOURCE_DIR)]
    modules = find_modules(root, args.module)
    if not modules:
        print("No moko-resources modules found.", file=sys.stderr)
        return 1

    failures: list[str] = []
    rows: list[tuple[str, int, list[tuple[str, str]]]] = []
    for module in modules:
        name = module.relative_to(root).as_posix()
        resource_root = module / RESOURCE_DIR
        base = read_locale(resource_root / "base")
        for problem in base.problems:
            failures.append(f"{name}/base: {problem}")
        base_count = len(base.strings) + len(base.plurals)
        present = {path.name: path for path in locale_dirs(resource_root)}
        cells: list[tuple[str, str]] = []
        for locale in sorted(set(app_locales) | present.keys()):
            if locale not in present:
                failures.append(f"{name}/{locale}: locale missing ({base_count} base keys)")
                cells.append((locale, "MISSING"))
                continue
            if locale not in app_locales:
                failures.append(f"{name}/{locale}: locale is not an app locale")
            translated = read_locale(present[locale])
            problems = compare(base, translated)
            failures.extend(f"{name}/{locale}: {problem}" for problem in problems)
            count = len(translated.strings) + len(translated.plurals)
            cells.append((locale, f"{count}" if not problems else f"{count}!"))
        rows.append((name, base_count, cells))

    locales = sorted({locale for _, _, cells in rows for locale, _ in cells})
    width = max(len(name) for name, _, _ in rows)
    print(f"Key counts (strings + plurals) per locale; '!' marks a locale with problems.")
    header = f"{'module'.ljust(width)}  base  " + " ".join(locale.rjust(4) for locale in locales)
    print(header)
    print("-" * len(header))
    for name, base_count, cells in rows:
        by_locale = dict(cells)
        values = " ".join(
            ("-" if by_locale.get(locale) == "MISSING" else by_locale.get(locale, "")).rjust(4)
            for locale in locales
        )
        print(f"{name.ljust(width)}  {str(base_count).rjust(4)}  {values}")

    if failures:
        print(f"\n{len(failures)} problem(s):")
        for failure in failures:
            print(f"  {failure}")
        return 1
    print(f"\nOK: {len(rows)} module(s), {len(app_locales)} app locales, every key and placeholder matches base.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
