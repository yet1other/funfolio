# Prompt 3: make the store screenshots match the approved design

## 1. Your task

You are the store designer for Funfolio. The 2.5.0 store art is on the
branch `feat/release-2.5.0-store-art`. Its story, captions, captures,
translations, fonts and covers are approved. Its **layout is not**: the
exported screenshots do not look like the approved design canvas.

Change the layout of every phone and foldable slide so that it matches the
design. Do not change the story, the captions, the captures, the
translations or the covers.

Work on the same branch, `feat/release-2.5.0-store-art`.

## 2. What the owner saw, and why it happened

The owner compared the English export with the design. A review found
these causes. They are mistakes in the earlier work, not limits of the
tool.

| Design | Export | Cause |
|---|---|---|
| The headline is at the top, **left-aligned**, large. | The headline is centred and smaller. | The preset layouts in `slide-canvas.tsx` (`getDefaultRects`) hard-code `align: "center"`. |
| The screen is almost the full width of the slide and **runs off the bottom edge**. | A small phone, about 55% of the width, floats in the middle with empty paper around it. | `phoneW` in `src/lib/constants.ts` was changed to cap the phone at 64% of the canvas height. On 1080 × 1920 this gives about 0.52 of the width instead of 0.84. |
| The screen starts at the same height on every slide. | The phone sits at a different height from slide to slide. | `hero` puts the device 15% below the bottom edge; `device-bottom` puts it 2% above it. |
| The game UI can be read at thumbnail size. | The game UI is too small to read. | The two causes above. |

The editor can do the design layout:
- each slide can store its own rectangles in `slide.transforms` (`x`, `y`,
  `width`, `height` for the caption and each device); `rectFor()` uses them
  before the preset;
- the caption component already supports `align: "left"`
  (`split-landscape` uses it).

The earlier commit "lay out every slot as on the design canvas" changed the
order and the copy, but not the geometry.

## 3. Read these files first

1. The design: `Main.dc.html` in the canvas "Funfolio 2.5.0 Store Art".
   The owner has the canvas; a copy of the HTML is also at
   `/private/tmp/claude-501/-Users-yet--claude-spares-spare-IVa6w2/8aa97f33-8025-4b79-bd03-0991d9e8fe7d/scratchpad/canvas/project/Main.dc.html`.
   If that path is gone, ask the owner for the canvas link and read it with
   the Artifact `read` action. Copy `Main.dc.html` and `Cover.dc.html` into
   `docs/superpowers/specs/store-2.5.0-canvas/`, and commit them first, so
   that the design is in the repository.
2. `docs/superpowers/specs/2026-11-20-store-screenshot-design-2.5.0.md`.
3. `store-assets/screenshot-editor/README.md`.
4. `store-assets/screenshot-editor/src/components/editor/slide-canvas.tsx`
   (`getDefaultRects`, `rectFor`, the caption component) and
   `src/lib/constants.ts` (`phoneW`, `phoneWSmall`, `tabletPW`).
5. The tool's own skill, `SKILL.md` in
   https://github.com/ParthJadhav/app-store-screenshots. Our editor was
   made from it. Read how it intends layouts and per-slide transforms to
   work. The editor in our repository has local changes; where the two
   differ, our code wins.

## 4. The design, measured

The design draws each slide at 200 px wide and 440 px tall (ratio 0.455,
close to a 9:19.5 phone). Use these proportions of the slide width `W` and
height `H`:

| Element | Design value | Proportion |
|---|---|---|
| Side margin | 14 px | 0.07 W |
| Top margin to the headline | 18 px | 0.04 H |
| Headline | Serif 22 px, line height 1.12, two lines, left-aligned; the second line is Terracotta | type size 0.11 W |
| Gap between the headline and the screen | 14 px | 0.03 H |
| Screen | from the side margin to the side margin (0.86 W); its top is at about 0.20 H; it runs past the bottom edge; only the top corners are rounded (18 px at 200 px = 0.09 W) | |
| Slide 7 | two screens side by side, 6 px apart (0.03 W), light on the left, dark on the right, each with rounded top corners | |
| Paper | Ivory `#FAF9F5` in the design; keep the deck's current paper colour (section 6) | |

The design has no eyebrow label above the headline. The current deck has
one ("CHESS", "TWO PLAYERS"). Keep the label only if it fits above the
headline without pushing the screen below 0.22 H. If it does not fit,
remove it on the phone slides, and say so in your report.

The design shows the screen as a box with rounded top corners. Use the
existing device frame (the camera-free Android phone frame, the iPhone frame
and the measured Duo bezels), placed at this size and position, so that its
lower part is cut by the bottom edge. Do not invent a new frame.

## 5. What to change

1. **One new layout.** Add one layout to `getDefaultRects`, named
   `caption-top-bleed`, with the rectangles in section 4:
   - the caption at `x 0.07 W`, `y 0.04 H`, width `0.86 W`, left-aligned;
   - one device at `x 0.07 W`, width `0.86 W`, top at the bottom of the
     caption plus `0.03 H`, and a height from the frame's aspect ratio, so
     that it runs past the bottom edge;
   - a two-device variant for slide 7.

   Use the same layout on every phone slide (slides 1–7), so that the screen
   starts at the same height on all of them.
2. **Revert the 64% cap** in `phoneW` and `phoneWSmall`. The preset
   layouts that still exist must keep working as before.
3. **Headline size.** Use one type size for every slide in a locale (about
   0.11 W). Make it smaller only when a translated line does not fit in
   `0.86 W`, and make it smaller for the whole locale, not for one slide.
   Long Georgian, Belarusian and Armenian lines may wrap to three lines; the
   screen then moves down, but its top must stay above `0.30 H`.
4. **Right-to-left.** In `ar` and `he`, mirror the alignment: the caption is
   right-aligned. The screens do not mirror.
5. **Android foldable (2400 × 1800, landscape).** Use the same idea, in
   landscape: the caption in a left column (`0.07 W` to `0.36 W`), aligned to
   the left, at the top; the device in the right part, as large as the
   height allows, running off the bottom edge. The device must take at least
   55% of the slide width.
6. **iPhone Duo** (outer 1398 × 2034, inner 2853 × 2007): the outer deck
   uses the portrait layout; the inner deck uses the landscape layout from
   item 5. Keep the "folded-open" pair slide as it is, but make its devices
   as large as the slide allows.
7. **Do not use per-slide `transforms`** to fix the layout. Fix it in the
   layout, so that all locales and devices follow it. Remove any old
   transforms that would override the new layout.
8. Update `verify-visual-contract.mjs` so that it checks the new layout:
   the device is at least 0.80 W wide on portrait phone slides, it touches
   the bottom edge, and its top is at the same y on every slide of a deck.
   It must fail on the old export.

## 6. Do not change

- The captions and their translations, the captures, the covers and the
  feature graphic, the fonts, the colours.
- The staged file names that the listing tools use.
- The App Store and Play upload steps. Do not upload anything.

## 7. Verification

1. Run:
   ```bash
   cd store-assets/screenshot-editor
   bun run build
   bun run verify:localizations
   bun run verify:visual
   bun run test:export-contract
   cd ../..
   python3 -m unittest tools.store_screenshots.test_app_store_listing tools.store_screenshots.test_ios_release tools.store_screenshots.test_play_listing tools.store_screenshots.test_readme_docs tools.store_screenshots.test_verify_exports
   ```
   `verify:project` fails until the iPhone and iPad captures exist. That is
   known; report it. The Bundler test errors on this machine; that is also
   known.
2. Export English, Georgian and Arabic with `bun run export:ci` (see the
   README).
3. **Side by side with the design.** Render the design's seven slides from
   `Main.dc.html` at the same pixel size as the Android phone export
   (1080 × 1920). Put each design slide beside its export, for English, in
   one contact sheet. Do the same at thumbnail size (200 px wide). Measure
   on the export: the side margin, the headline's top and left edge, the
   device width, and the device's top. Each value must be within 2% of the
   design proportion in section 4. Write the measured values in a table in
   your report.
4. Make a contact sheet for Georgian and Arabic, and one for the foldable and
   Duo decks.
5. Put every image in your scratch folder, not in the repository. Update the
   committed English baseline only as the pipeline README says.

## 8. Delivery

- Work on `feat/release-2.5.0-store-art`. Use these commits:
  1. the design canvas copies;
  2. the new layout, the reverted width cap and the deck changes;
  3. the visual-contract check;
  4. the refreshed English baseline, if the README keeps it in Git;
  5. the spec update: describe the layout in
     `2026-11-20-store-screenshot-design-2.5.0.md`.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths.
- Do not push or merge. Do not download simulator runtimes in this task.
- Report:
  - the measured table (design proportion, export value, difference);
  - the contact-sheet paths (design beside export, English; Georgian;
    Arabic; foldable and Duo);
  - where the export still differs from the design, and why;
  - the commands that you ran and their exit codes.
