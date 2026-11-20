# Store screenshot design: release 2.5.0

Replaces the story in `2026-07-29-store-screenshot-design.md`. That story sold
one block puzzle in a dark "Quiet Editorial" frame. Funfolio is now eight
offline games in the Pressed Paper design, so the story, the frame and the
creative assets change. The pipeline does not change: the editor in
`store-assets/screenshot-editor`, `bun run export:ci`, and the listing tools in
`tools/store_screenshots`.

## What we kept

- Seven phone slots per locale, in the same layout order (`hero`,
  `device-bottom`, `device-top`, `hero`, `device-bottom`, `three-devices`,
  `hero`), so the listing tools stage the same file names.
- One set of English UI captures for every locale.
- A small uppercase label above a two-line headline that shrinks for long
  translations.
- The camera-free Android phone frame and the measured iPhone Duo bezels.

## The story

| Slot | Label | Headline (English) | Capture |
|---|---|---|---|
| 1 | FUNFOLIO | Eight calm games. / One app, offline. | Catalog with all eight games |
| 2 | Chess | Chess and more. / Five AI levels. | Chess mid-game with the last-move tint |
| 3 | Two players | Play a friend / on one device. | Two-player Checkers, a capture to make |
| 4 | Backgammon | Backgammon, / folded from paper. | Backgammon with dice |
| 5 | Dominoes | Dominoes, / end to end. | A long Dominoes line with the tally rail |
| 6 | BLOCK BLAST · 2048 · FRUIT MERGE | The puzzles / you know. | Block Blast, 2048 and Fruit Merge |
| 7 | MADE OF PAPER | Light or dark. / Always paper. | 2048 in dark mode on a true-black slot |

The label "EIGHT OFFLINE GAMES" opens nothing on the phone; it is the
`choose` field used by future decks. Slot 1's "offline" claim holds because
every game plays without a network; only ads need one.

Store rules: at most about six words per headline, no prices, "free",
discounts, URLs, awards, other platforms or unprovable claims; 4+ content.

## The look

- Theme `pressed-paper`: Parchment `#F5F4ED` paper, NearBlack `#141413` ink,
  one Terracotta `#C96442` accent, Ivory `#FAF9F5` ink on the true-black
  (`#000000`) dark slot. These are the `:core:uikit` tokens.
- Headlines in Noto Serif (the app's serif on Android) at weight 500; the last
  line is Terracotta. Labels in Noto Sans at 600. `app/layout.tsx` loads both
  through `next/font`, so the Linux CI render matches a local render; scripts
  Noto does not cover there (Georgian, Armenian, Arabic, Hebrew, Indic, Thai,
  CJK) use the runner's system faces.
- Flat paper. No blur, gradient, glow or heavy shadow; the old blurred accent
  blobs are gone. `verify:visual` enforces this.
- Phone frames take 64% of the canvas height so two-line headlines stay clear.
  Landscape canvases set headlines 28% smaller in a 40%-wide column, and their
  devices stay inside the screen so nothing crosses into the next connected
  screen.

## Device sets

| Set | Canvas | Captures from | Slides |
|---|---|---|---|
| iPhone | 1320 × 2868 (+ 1284, 1206, 1125) | iOS simulator, iPhone 17 Pro Max class | 7 |
| iPad | 2064 × 2752 (+ 2048 × 2732) | iOS simulator, iPad Pro 13-inch | 7 |
| Android phone | 1080 × 1920 | Resizable emulator, phone mode | 7 |
| iPhone Duo outer | 1398 × 2034 | iPhone Duo simulator, closed | 3 |
| iPhone Duo inner | 2853 × 2007 (`duo-inner-landscape`) | iPhone Duo simulator, open | 3 |
| Android foldable | 2400 × 1800 (`android-fold`, 4:3) | Resizable emulator, foldable mode | 3 |

The open iPhone Duo presents its inner display in landscape, with the board on
one side and the panel on the other, so the inner deck moved from the portrait
`duo-inner` canvas to `duo-inner-landscape`. Both decks end with the
folded-open pair (closed outer display beside open inner display).

Google Play now lists foldables as their own screenshot type. Games need at
least one 4:3 or 3:4 inner-display shot and one 16:10 or 10:16 outer-display
shot, 960 to 3840 px per side. The foldable deck covers the inner display: book
posture (2048 in two panes), tabletop posture (half-open, rotated, Block Blast
board on top), and two-player Backgammon in the landscape table layout. The
resizable emulator has no outer display, so the outer-display shot is still
open. Play's large-screen tablet slots ask for 16:9 or 9:16; the editor's
7-inch and 10-inch canvases are 5:8 and stay empty.

The foldable frame (`FoldableOpen`, `FoldableTabletop` in `device-frames.tsx`)
is an original flat NearBlack bezel around the emulator's 2208 × 1840 inner
display, so there is no licence question.

## App Store creative assets and the feature graphic

Apple overlays its own title and text on featured art, so the creatives carry
no text and no screenshots. The key art (`key-art.tsx`) is drawn from the
app's own material: a domino tile, a folded backgammon point, a chess pawn and
three marked paper tiles. It sits inside Apple's safe area; outside it there
are only margin rulers, as in Block Blast. `inverted` selects the dark
proposal (true black, Ivory ink).

| Asset | Size | Safe area |
|---|---|---|
| Product page header | 3840 × 1646 (21:9) | 1646 × 661 at 1097, 493 |
| Universal (`store-universal`) | 5244 × 2950 (16:9) | Apple lists 1402 × 962 at 1921, 660; the art uses 1402 × 628 at 1921, 994, the overlap with the centred reading |
| Search results | 3840 × 2560 and 1920 × 1280 (3:2) | 2168 × 1030 at 836, 765, scaled |
| Play feature graphic | 1024 × 500 | Icon and name in the left third, art in the right third, the centre clear for a play button |

Check the universal safe-area offset against App Store Connect before you
upload: the listed y of 660 is not centred.

The listing tools stage the header and search assets; the universal asset and
the foldable deck are exported for manual upload.

## Localization

Captions for all 34 store locales live in `scripts/marketing-copy.mjs`. Game
names follow `docs/design/release-2.5.0/glossary.md`; Block Blast, 2048, Fruit
Merge and Funfolio stay in English, and zh uses the Taiwan names for the
zh-Hant listing. The iPhone Duo lines keep their reviewed 2.1 translations.
Arabic and Hebrew render right to left. Some Georgian, Belarusian and
Armenian headlines wrap to three lines but stay clear of the frames.

Localized UI captures are possible because the app ships every string, but
cost about 34 locales × 3 capture sessions; they are not part of 2.5.0.

## Verification

```bash
cd store-assets/screenshot-editor
bun run build
bun run verify:project
bun run verify:localizations
bun run verify:visual
bun run test:export-contract
bun start -- -H 127.0.0.1 -p 3100
bun run export:ci -- --locale en --output ../../store-assets/ci-exports
```
