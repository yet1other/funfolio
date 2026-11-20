# Prompt 4: headline type and the split slide 7

## 1. Your task

You are the store designer for Funfolio. The 2.5.0 store art is on the
branch `feat/release-2.5.0-store-art`. Its layout (`caption-top-bleed`) is
now close to the approved design canvas. The owner found two differences
that remain:

1. **The headlines do not look like the design.** They are too small, and
   the letters are thinner than on the canvas.
2. **Slide 7 is wrong.** The design shows **one screen split down the
   middle**: the left half in the light theme, the right half in the dark
   theme. The export shows two separate phones.

Fix these two items. Do not change anything else.

## 2. Work in a worktree

Do **not** switch the owner's checkout to another branch. The previous agent
did this, and the owner's own commits landed on this branch by mistake.

```bash
git worktree add ../funfolio-store-art feat/release-2.5.0-store-art
```

Work and commit only in that worktree. Copy `local.properties` if a Gradle
command needs it. Remove the worktree when you finish.

## 3. Read these files first

1. The design: `docs/superpowers/specs/store-2.5.0-canvas/Main.dc.html`.
2. `docs/superpowers/specs/2026-11-20-store-screenshot-design-2.5.0.md`.
3. `docs/design/release-2.5.0/03-store-art-layout-fix.md`, the previous
   prompt. Section 5, item 3 of that prompt asked for one screen height on
   every slide. **This prompt replaces that rule** (see section 4).
4. `store-assets/screenshot-editor/src/app/layout.tsx` (the font loading),
   `src/components/editor/slide-canvas.tsx` (`caption-top-bleed`, the
   headline size, the two-device layout of slide 7) and
   `scripts/verify-visual-contract.mjs`.

## 4. Item 1: headline type

### What is wrong, and why

| Design | Export | Cause |
|---|---|---|
| Serif 22 px on a 200 px slide: **0.11 W** | about **0.078 W** in English | The previous prompt asked that the screen start at the same height on every slide. Slides 1 and 4 need three lines at full size, so the agent made the type smaller for the whole deck. |
| Source Serif 4 loaded as a **variable font with the optical-size axis** (`opsz` 8–60); at the canvas size the browser uses the text cut, which is sturdier | `next/font` loads Source Serif 4 at weight 400 with **no `opsz` axis**; large exports get a thinner cut | `layout.tsx` does not request the axis. |

### The rule now

Follow the design: **the type size is fixed, and the screen moves.**

- Headline: Source Serif 4, weight 400, **0.106 W**, line height 1.12,
  letter spacing −0.01 em, left-aligned (right-aligned in `ar` and `he`).
  The second line (the Terracotta part) starts on a new line, as now.
- The screen's top is the bottom of the caption plus 0.03 H. It is different
  on slides with two and three lines. This is correct; the design does the
  same.
- Make the type smaller only on the slide that needs it, and only when one
  of these is true:
  - one word is wider than 0.86 W;
  - the caption needs more than three lines;
  - the screen's top would go below 0.36 H.

  Then use the largest size that removes the problem, on that slide only.
  Report each slide and locale where this happens.
- **Optical size.** Load Source Serif 4 with the `opsz` axis
  (`next/font/google` with `axes: ["opsz"]` and a variable weight; read the
  Next.js docs for the exact options). Set the headline to
  `font-variation-settings: "opsz" 22`, so that the export uses the same
  optical cut that the design shows at its own size. Check by eye that the
  letter shapes match the canvas at thumbnail size (stroke contrast,
  serifs, the shape of "a" and "g").
- Keep Inter 500 for the labels, as now.
- Scripts that Source Serif 4 does not cover (Georgian, Armenian, Arabic,
  Hebrew, Indic, Thai, CJK) keep their fallback faces. Apply the same size
  rule to them.

## 5. Item 2: slide 7, one split screen

- Use **one** device frame, in the same place and size as on the other
  slides: 0.86 W wide, at the side margins, running off the bottom edge.
- Inside the screen:
  - the **left half** shows the left half of the light 2048 capture;
  - the **right half** shows the right half of the dark 2048 capture;
  - the split is one straight vertical line at the centre of the screen,
    with no gap. A 1 px line in the light theme's outline colour is allowed
    if the edge looks unclear; do not add a shadow, a gradient or a blur.
- The two captures must show the same game state, so that the board, the
  score and the pip rail continue across the split. They do now (score 316
  and best 2,296 in both). If a capture changes, capture both again from the
  same state.
- Do this as a screen option of the existing frame (for example a
  `screenshotSplit` field on the slide). Do not draw a new frame, and do
  not make a new image file by hand.
- Use it on slide 7 of the Android and the iPhone decks. The headline and its
  placement follow item 1, as on every other slide.
- Remove the two-device layout from slide 7. Keep the staged file name that
  the listing tools use for slide 7 (`exportName`); change it only if the
  listing tools and their tests change in the same commit.

## 6. Do not change

The captions and translations, the captures, the colours, the margins, the
device widths, the covers, the feature graphic, the foldable and Duo decks
(only the headline rule in item 1 applies to them), and the upload steps.
Do not upload anything.

## 7. Verification

1. Update `scripts/verify-visual-contract.mjs`:
   - remove the check "the screen top is at the same y on every slide";
   - add: the screen top is the caption bottom plus 0.03 H (±1%), on every
     slide;
   - add: on slide 7 there is one device; the left half of its screen is
     light and the right half is dark (sample the pixels on both sides of the
     centre line);
   - it must fail on the current export.
2. Run:
   ```bash
   cd store-assets/screenshot-editor
   bun run build
   bun run verify:localizations
   bun run verify:visual
   bun run test:export-contract
   cd ../..
   python3 -m unittest tools.store_screenshots.test_app_store_listing tools.store_screenshots.test_ios_release tools.store_screenshots.test_play_listing tools.store_screenshots.test_readme_docs tools.store_screenshots.test_verify_exports
   ```
   `verify:project` fails until the iPhone and iPad captures exist, and the
   Bundler test errors on this machine. Both are known; report them.
3. Export English, Georgian and Arabic with `bun run export:ci`. If port 3100
   is busy, use another port, and stop every server that you started.
4. Make these contact sheets in your scratch folder:
   - the design beside the export, English, at 200 px wide and at
     1080 × 1920;
   - a crop of slide 1's headline from the design and from the export, at the
     same pixel height, one above the other, to compare the letter shapes;
   - slide 7 in English, Georgian and Arabic;
   - Georgian and Arabic, all slides.
5. Measure and write in a table: the headline size (as a fraction of W) on
   every English slide, the screen top on every slide, and the number of
   headline lines. Mark each slide where the type was made smaller, and why.

## 8. Delivery

- Commit on `feat/release-2.5.0-store-art`, in the worktree:
  1. the font loading with the `opsz` axis and the headline rule;
  2. the split screen on slide 7;
  3. the visual-contract check;
  4. the refreshed English Android baseline (as the pipeline README says);
  5. the spec update.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths.
- Do not push or merge.
- Report:
  - the measurement table;
  - the contact-sheet paths;
  - each place where the export still differs from the design, and why;
  - the commands that you ran and their exit codes.
