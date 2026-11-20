# Funfolio app icon source (2.5.0)

The icon is "the game F": an F made of six Pressed Paper tiles on NearBlack.
Five tiles are Ivory, and each one carries a game mark cut out of the paper
(pawn, pips, folded backgammon point, a 2 × 2 block set). The corner tile is
plain and carries the folio notch. The sixth tile is the Terracotta piece,
holding an Ivory checker with a ring.

Every file is a vector on a 1024 × 1024 artboard. The art is drawn at 0.9
scale about the centre, so it stays inside the Android safe zone (the centre
66 of 108 dp; the furthest tile corner is about 32 dp from the centre).

## Layers

| File | Content | Colour |
|---|---|---|
| `background.svg` | Full-bleed background | NearBlack `#141413` |
| `foreground.svg` | Tiles with marks cut out, the piece tile and the checker | Ivory `#FAF9F5`, Terracotta `#C96442` |
| `monochrome.svg` | Every tile as one glyph, marks cut out, the checker as a ring | One colour (black on transparent) |
| `layers/01-tiles.svg` | Icon Composer layer 1: Ivory tiles | Ivory |
| `layers/02-piece.svg` | Icon Composer layer 2: Terracotta tile | Terracotta |
| `layers/03-checker.svg` | Icon Composer layer 3: checker | Ivory |

The marks are holes (even-odd fill), so the background shows through them.
That keeps each layer one flat colour, which the Icon Composer tints and the
Android monochrome layer need.

## How each platform asset is made

`tools/generate.py <repo root>` writes every SVG above and the Android
VectorDrawables from one geometry. `tools/rasters.mjs` renders the PNGs with
sharp; run it from `store-assets/screenshot-editor` after `bun install`
(`node ../../app/icon-source/tools/rasters.mjs`).

- **iOS** (`app/iosApp/iosApp/AppIcon.icon`): an Icon Composer document. The
  three `layers/` files are its layers in one group, scaled 1.35 on the
  canvas; its background fill is NearBlack. The dark appearance turns the
  Ivory layers WarmSand `#E8E6DC`; tinted and clear are rendered by the system
  from the same layers. Xcode builds the icon for iOS 26 and later from this
  file, and generates the flat icon images for iOS 16 to 25 from it at build
  time. Preview with `ictool AppIcon.icon --export-image ...` (in Icon
  Composer's `Contents/Executables`).
- **Android adaptive** (`res/mipmap-anydpi-v26/ic_launcher*.xml`): background
  `drawable/ic_launcher_background.xml`, foreground
  `drawable/ic_launcher_foreground.xml` and monochrome
  `drawable/ic_launcher_monochrome.xml`, all 108 dp vectors converted from the
  SVGs (plain paths, no clip paths, masks or text).
- **Android legacy** (API 24 and 25): `mipmap-*dpi/ic_launcher.png` (rounded
  square) and `ic_launcher_round.png` (circle), 48 to 192 px, rendered from the
  visible 72 of 108 dp of the background plus foreground.
- **Google Play**: `store-assets/app-store-cover/play/play-app-icon-512.png`,
  512 × 512, opaque RGBA, full square (Play applies the mask).
- **Copies**: `picture/app_icon.png` (README, rounded with transparent corners)
  and `store-assets/screenshot-editor/public/app-icon.png` (full square, no
  alpha; the feature graphic rounds it).
