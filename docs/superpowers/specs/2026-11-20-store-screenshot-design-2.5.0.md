# Store screenshot design: release 2.5.0

Replaces the story in `2026-07-29-store-screenshot-design.md`. That story sold
one block puzzle in a dark "Quiet Editorial" frame. Funfolio is now eight
offline games in the Pressed Paper design, so the story, the frame and the
creative assets change. The pipeline does not change: the editor in
`store-assets/screenshot-editor`, `bun run export:ci`, and the listing tools in
`tools/store_screenshots`.

## What we kept

- Seven phone slots per locale. Every slot now uses the `caption-top-bleed`
  layout; each slide's `exportName` keeps the staged file names
  (`01-hero`, `02-device-bottom`, `03-device-bottom`, `04-hero`,
  `05-device-bottom`, `06-device-bottom`, `07-two-devices`), so the listing
  tools do not change.
- One set of English UI captures for every locale.
- The uppercase label as data. Portrait slides no longer draw it (the design
  has none); the landscape caption column still does.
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
| 7 | MADE OF PAPER | Light or dark. / Always paper. | One 2048 screen split down the middle: light left, dark right |

The label "EIGHT OFFLINE GAMES" opens nothing on the phone; it is the
`choose` field used by future decks. Slot 1's "offline" claim holds because
every game plays without a network; only ads need one.

Store rules: at most about six words per headline, no prices, "free",
discounts, URLs, awards, other platforms or unprovable claims; 4+ content.

## The look

- Theme `pressed-paper`: Parchment `#F5F4ED` paper, NearBlack `#141413` ink,
  one Terracotta `#C96442` accent, Ivory `#FAF9F5` ink on the true-black
  (`#000000`) dark slot. These are the `:core:uikit` tokens.
- Headlines in Source Serif 4 at weight 400, as on the design canvas; the last
  line is Terracotta. Labels in Inter at 500. `app/layout.tsx` loads both
  through `next/font`, so the Linux CI render matches a local render. The serif
  loads as the variable font with its optical-size axis (`axes: ["opsz"]`, as
  the canvas loads it), and every headline sets
  `font-variation-settings: "opsz" 22`: the cut the canvas shows at its 22 px
  headline size, whatever the export size. Without it a 1080 px export gets
  the thin display cut. Scripts Source Serif 4 does not cover (Georgian,
  Armenian, Arabic, Hebrew, Indic, Thai, CJK) use the runner's system faces.
- Flat paper. No blur, gradient, glow or heavy shadow; the old blurred accent
  blobs are gone. `verify:visual` enforces this.
- The layout follows the approved design canvas, kept in
  `store-2.5.0-canvas/Main.dc.html`; see "Layout" below.

## Layout

`caption-top-bleed` in `slide-canvas.tsx` (`CAPTION_TOP_BLEED`) carries the
proportions measured from the design canvas, where each slot is a
206.86 × 440 px card. W and H are the slide's width and height.

| Element | Portrait slides (phone, iPad, Duo outer) |
|---|---|
| Side margin | 0.07 W |
| Headline | top at 0.04 H, 0.86 W wide, left-aligned (right-aligned in ar and he; the screens do not mirror), line height 1.12, last line Terracotta |
| Headline size | 0.106 W, fixed; letter spacing −0.01 em (see below) |
| Screen | the existing device frame, 0.86 W wide, its top at the caption's bottom plus 0.03 H, running off the bottom edge; a frame that would stop short (Duo outer) grows, centred, up to 0.94 W until it runs off |
| Slot 7 | the same single frame; its screen shows the left half of the light 2048 capture and the right half of the dark one, split at one straight vertical line at the centre (`screenshotSplit` on the slide). Both captures show the same game state (score 316, best 2,296), so the board, the score and the pip rail continue across the split. The staged name stays `07-two-devices` |

As on the design canvas, the type size is fixed and the screen moves: a
slide with two headline lines has its screen higher than one with three. In
English every slide keeps 0.106 W; slots 1 and 4 wrap to three lines (as on
the canvas) with the screen top at 0.27 H, the others have two lines and the
screen top at 0.20 H. One slide, never the whole deck, takes a smaller size
only when a word is wider than 0.86 W, the caption needs more than three
lines, or the screen's top would fall below 0.36 H; it then takes the largest
size that removes the problem, no smaller than 0.6 of the design size. CJK
runs wrap between characters and are never one word. Lines are measured in
the DOM after the fonts load, so scripts the serif does not cover fall back
exactly as the rendered caption does. The caption carries
`data-headline-shrink` (`word`, `lines` or `screen-top`) on a slide that
shrank.

Landscape canvases (Android foldable 2400 × 1800, Duo inner 2853 × 2007) set
the label and headline in a left column from 0.07 W to 0.36 W at 0.08 H,
with the headline at 0.068 H at most (a single word must fit the column),
and the device in the right part, 0.38 W to 0.97 W, as large as that allows
and bleeding 0.06 H below the bottom edge. The folded-open pair keeps its
centred caption and grows to the largest size that fits below it.

`verify:visual` measures the exported pixels: on portrait decks there is one
frame, at least 0.80 W wide with a 0.07 W margin, running off the bottom edge;
its top is the caption's bottom plus 0.03 H (±0.01 H) on every slide, with the
line pitch taken from the headline's row profile so that overlapping Arabic
and Georgian lines measure too; and slot 7's screen is light left of its
centre line and dark right of it.

## Device sets

| Set | Canvas | Captures from | Slides |
|---|---|---|---|
| iPhone | 1320 × 2868 (+ 1284, 1206, 1125) | iOS 27.2 simulator, iPhone 17 Pro Max | 7 |
| iPad | 2064 × 2752 (+ 2048 × 2732) | iOS 27.2 simulator, iPad Pro 13-inch (M5), full-screen apps | 7 |
| Android phone | 1080 × 1920 | Resizable emulator, phone mode | 7 |
| iPhone Duo outer | 1398 × 2034 | iPhone Duo simulator, closed | 3 |
| iPhone Duo inner | 2853 × 2007 (`duo-inner-landscape`) | iPhone Duo simulator, open | 3 |
| Android foldable | 2400 × 1800 (`android-fold`, 4:3) | Resizable emulator, foldable mode | 3 |

The iPhone and iPad captures show the Android states: the catalog, Chess
after 12… Rb8, two-player Checkers after 2. d4:f6, Backgammon at the start
with 3-2 to play, a ten-tile Dominoes line, and 2048 at 316 (best 2,296) in
both themes. The status bar reads 9:41 with full bars, ads are off through the
app's own preference, and the iPad runs full-screen apps so the windowing
grabber stays out of the corner.

The iPad deck differs in two slots. Block Blast and 2048 show the shared
adaptive scaffold's portrait two-pane bug on the 13-inch iPad (board at half
size in the bottom left, controls at the top right), so slot 6 shows Fruit
Merge, which the slot's label already names, and slot 7 splits Chess, captured
in one state in both themes. `seed-project.mjs` carries the override
(`ipadShots`); return both slots to Block Blast and 2048 once the scaffold
lays the iPad portrait out correctly. Backgammon's folded board and the
Dominoes tiles also stay phone-sized on the iPad; they are captured as they are.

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

The English cover set for manual upload is committed in
`store-assets/app-store-cover/`: `light/` and `dark/` hold the header,
universal and both search assets, and `play/` holds the light and dark feature
graphic. Each file is an opaque RGB PNG with an embedded sRGB profile, and its
key art lies inside the safe area above (only the margin rulers fall outside).
Its README maps each file to its App Store Connect slot.

## Localization

Captions for all 34 store locales live in `scripts/marketing-copy.mjs`. Game
names follow `docs/design/release-2.5.0/glossary.md`; Block Blast, 2048, Fruit
Merge and Funfolio stay in English, and zh uses the Taiwan names for the
zh-Hant listing. The iPhone Duo lines keep their reviewed 2.1 translations.
Arabic and Hebrew render right to left with right-aligned captions. A slide
whose translated caption would need four lines, or has a word wider than
0.86 W, takes a smaller size on that slide only. Slot 1 shrinks in be, el,
es, fi, fr, he, hy, id, ja, ka, kk, pl, ro, ru, uk and vi (0.076–0.105 W);
slot 2 in be, hy, ka, kk, ky, ru and th; slot 3 in es, it, ka, pt, ro and
ru; slot 6 in hy; slot 7 in ka. No English slide shrinks.

Localized UI captures are possible because the app ships every string, but
cost about 34 locales × 3 capture sessions; they are not part of 2.5.0.

## Verification

```bash
cd store-assets/screenshot-editor
bun run build
bun run verify:project
bun run verify:localizations
bun run verify:visual            # or: node scripts/verify-visual-contract.mjs --export <dir>/en
bun run test:export-contract
bun start -- -H 127.0.0.1 -p 3100
bun run export:ci -- --locale en --output ../../store-assets/ci-exports
```
