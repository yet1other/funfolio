# Pressed Paper Redesign: Implementation Plan

This plan brings the **Pressed Paper** design
([Funfolio Redesign canvas](https://claude.ai/artifact/41NAi52u1CsFbUqsrFWWge))
into the code, one phase at a time. Each phase ends in one reviewable
change: a commit or a PR that builds, passes its tests and leaves the app
shippable.

Read `AGENTS.md` and the `.agents/skills/` files that match each phase
before you start it. The canvas is the visual source of truth. `AGENTS.md`
is the source of truth for architecture and ownership.

## Owner decisions that override the canvas

These choices come from the product owner. They win over anything on the
canvas.

1. **Catalog icons.** Do not build the canvas's 3×3 "pressed grid" icons.
   The new icons are generated separately from
   [`quiver-icon-prompts.md`](quiver-icon-prompts.md) and land as
   `images/<project>_miniapp_icon.svg` (Phase 4).
2. **No theme button in the catalog.** The canvas puts a round button at
   the top of the catalog. Remove it: the catalog has only the large
   `Funfolio` title and the cards. Dark theme stays a toggle in Settings,
   as it is now (`onDarkThemeToggled`).
3. **Host system buttons stay as they are.** Keep the MiniApp frame's Back
   and Settings controls exactly as they are now: native toolbar items with
   SF Symbols on iOS (Liquid Glass on iOS 26 and later), and the current
   Material top-bar icon buttons on Android. Do not restyle them into the
   canvas's 44 pt circles. Only the center `TopBarContent` and the viewport
   take the new style.

## Open questions to answer before Phase 1

The canvas lists 12 open questions (Implementation board). These ones block
work. Get an answer from the owner and record it in this file:

| # | Question | Blocks | Suggested default |
|---|---|---|---|
| Q1 | Do the canvas hexes match the design-system artifact? | Phase 1 | Keep `Color.kt` and `Theme.kt`. Fix only real mismatches. |
| Q2 | Primary color: Terracotta (code) or Coral (design system)? | Phase 1 | Terracotta `primary`, Coral `tertiary`, as now. |
| Q5 | Bundle Source Serif 4 and Inter (OFL, about 0.6 MB), or keep the platform fonts? | Phase 1 | Bundle them. |
| Q6 | Remap the 2048 tile ramp and the Fruit Merge colors onto the palette? | Phases 7, 8 | Yes, as on the canvas. |
| Q7 | Add a tabletop arrangement and a hinge keep-out to `AdaptiveGameScaffold`? | Phase 5 | Yes. |
| Q8 | Which API gives the iPhone Duo hinge rectangle to Compose? | Phase 5 | Spike it in Phase 5. Until then, fall back to the even 50/50 split. |
| Q11 | Revive for 2048 and Falling Blocks? | Phases 7, 9 | No. Out of scope for the redesign. |

### Owner answers (recorded 2026-11-15)

The owner accepted the suggested default for every question above:

- **Q1:** Keep `Color.kt` and `Theme.kt`. Fix only real mismatches found
  while building Phase 1.
- **Q2:** Terracotta stays `primary`; Coral stays `tertiary`.
- **Q5:** Keep the platform fonts (revised by the owner on 2026-11-15,
  replacing the first answer to bundle them). The type scale uses
  `FontFamily.Serif` and `FontFamily.SansSerif` in Compose and the system
  serif (`.serif` design) and SF in SwiftUI. Nothing is bundled, and no OFL
  notices are needed.
- **Q6:** Remap the 2048 tile ramp and the Fruit Merge colors onto the
  palette, as on the canvas.
- **Q7:** Add the tabletop arrangement and the hinge keep-out to
  `AdaptiveGameScaffold`.
- **Q8:** Spike the iPhone Duo hinge API in Phase 5; until then use the even
  50/50 split. Spike result (Phase 5): Compose reads hinges through Material 3
  Adaptive's `windowPosture`, whose iOS implementation always reports no
  hinges, so no hinge rectangle reaches Compose on the iPhone Duo. iOS keeps
  the even 50/50 split; Android uses the reported `FoldingFeature` bounds.
- **Q11:** No revive for 2048 or Falling Blocks in this redesign.

## Phase overview

| Phase | Scope | Main modules | Depends on |
|---|---|---|---|
| 0 | Branch, baseline screenshots, decisions | — | — |
| 1 | Design tokens and fonts | `:core:uikit`, `iosApp` theme | 0 |
| 2 | Shared components | `:core:uikit` | 1 |
| 3 | Shared game kit: marks, bevel, popups, motion | `:core:uikit` | 1 |
| 4 | App shell: catalog, Settings, Review, frame | `:feature:catalog`, `:composeApp`, `iosApp` | 2 |
| 5 | Adaptive, foldables, iPhone Duo | `:core:uikit`, `iosApp` | 1 |
| 6 | Block Blast | `:game:blockblast` | 2, 3, 5 |
| 7 | 2048 | `:game:twentyfortyeight` | 2, 3, 5 |
| 8 | Fruit Merge | `:game:fruitmerge` | 2, 3, 5 |
| 9 | Falling Blocks | `:game:fallingblocks` | 2, 3, 5 |
| 10 | Motion, performance and accessibility pass | all | 6–9 |
| 11 | Docs, store assets, release check | `AGENTS.md`, `fastlane`, store assets | 10 |

Phases 6–9 do not touch each other's files. After Phase 5 they can run in
parallel, one developer or session per game.

---

## Phase 0: Preparation

1. Make a branch for the redesign, for example `feat/pressed-paper`. Merge
   each phase into it as its own PR.
2. Take baseline screenshots of every screen on one Android phone, one
   iPhone, one tablet and one foldable, in light and dark. Keep them next to
   the PRs for before/after review.
3. Answer the questions above and record the answers in this file.

**Done when** the branch exists, the screenshots are saved and Q1, Q2 and
Q5 have answers.

## Phase 1: Design tokens and fonts

**Goal:** the design system exists in code. No screen looks different yet,
apart from type and shape.

1. **Colors**, in `core/uikit/.../theme/Color.kt`. Keep every existing
   value. Add only the derived tokens from the Tokens board: `PrimaryPressed`,
   `PrimaryDisabled`, `StateOverlay` (light and dark), `EdgeLight`,
   `Piece6Dark`, `InkMark`, `InkMarkDark` and `Crease`. Each one is an alpha
   of an existing color or a mix of two.
2. **Scheme**, in `Theme.kt`. Change the roles only where Q1 and Q2 say so.
   Expose the extra tokens through a `CompositionLocal`
   (`LocalFunfolioColors`), not through new `MaterialTheme` roles.
3. **Type**, in `Type.kt`. Bundle Source Serif 4 and Inter as moko fonts in
   `:core:uikit` (`src/commonMain/moko-resources/fonts/`, keys prefixed
   `uikit_`). Rebuild the scale from the Tokens board:
   - score display: Serif 400, 56/60, tabular figures
   - display: Serif 34/40
   - headline: Serif 28/34
   - title-serif: Serif 22/28
   - title: Inter 600, 17/24
   - body-lg 17/26, body 15/22
   - label: Inter 500, 15/20
   - overline: 13/18, +6% tracking
   - caption: 12/16

   Map each style to the `MaterialTheme.typography` role named on the board.

   NOTE: This replaces today's very large sizes (`titleMedium` is 32 sp).
   Check every caller of `titleLarge`, `titleMedium` and `titleSmall`
   (catalog card, score chips, results) and pick the new role on purpose.
4. **Shapes**, in a new `theme/Shape.kt`: xs 4, sm 8, md 14, lg 22, xl 28,
   plus a `NotchShape` (12 dp chamfer, top-right). Wire them into
   `FunfolioTheme`.
5. **Spacing**, in a new `theme/Spacing.kt`: a 4 dp grid from s1 to s16,
   exposed through `LocalSpacing`.
6. **Motion tokens**, in a new `motion/MotionTokens.kt`: tap, press-in,
   snap, drop, clear, merge, combo, game-over, pane-move and sheet, each with
   a duration, an easing and a reduced-motion fallback. Reuse
   `rememberReducedMotion()`.
7. **iOS**, in `iosApp/iosApp/UI/theme/FunfolioTheme.swift`. Mirror the
   color roles, `Font.custom(_:size:relativeTo:)` for both families
   (register them in `Info.plist`), `NotchShape` and the spacing enum.

**Tests**
- A unit test that checks the contrast pairs listed on the Tokens board
  (for example, ink on Parchment ≥ 4.5:1, white on Terracotta ≥ 4.5:1).
- A test that every motion token has a reduced-motion value.

**Verify**
```bash
./gradlew :core:uikit:allTests :core:uikit:compileAndroidMain :core:uikit:compileKotlinIosSimulatorArm64
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
```

## Phase 2: Shared components

**Goal:** every component on the Components board, with all six states
(default, pressed, focused, disabled, loading, error).

1. Buttons in `components/button/`: primary (52 dp, md 14), secondary and
   icon button (48 dp circle, `contentDescription` required). Pressed is a
   60 ms press-in to 0.97 scale plus one darker step. Nothing grows on
   touch. Focus is a 2 dp `FocusBlue` ring with a 2 dp offset.
2. Toggle: a 52×32 track inside a 48 dp row. It commits at once and has no
   loading state.
3. Score chip, in `components/score/CompactScoreCard.kt`: an overline plus a
   28 sp serif numeral with tabular figures. It has an increment state
   (`+120` and a coral underline), an empty best (`—`), a loading skeleton
   and a "not saved" error.
4. Sheet, in `components/sheet/ClaudeBottomSheet.kt`: xl 28 top corners and
   a 36×4 handle. It has dragging, busy and error states.
5. Dialog: xl 28. A destructive action uses crimson text with a verb.
6. New `components/result/ResultPanel.kt`: an lg 22 card with a serif
   headline, the score display, one primary and one secondary button. All
   four games use it in Phases 6–9.
7. New `components/tutorial/TutorialOverlayScaffold.kt`: a NearBlack scrim
   at 55%, a dashed spotlight, a ghost finger, one looped hint of 1.2 s and a
   48 dp Skip slot. Each game supplies its own content and its own Skip
   placement. Fruit Merge keeps Skip in the Next slot.
8. Dark mode: depth comes only from lightness steps and the `EdgeLight` top
   edge. No shadows on true black.

**Tests:** Compose UI tests for the state of each component: semantics,
the enabled flag, a 48 dp minimum touch size and content descriptions.

**Verify**
```bash
./gradlew :core:uikit:allTests
```

## Phase 3: Shared game kit

**Goal:** the family elements that all four games share.

1. **Piece marks**, in `core/uikit/.../game/PieceMarks.kt`. Draw the six
   glyphs (dot, bar, ring, cross, chevron, square) in a `DrawScope`. Each
   piece color id maps to one mark, so color is never the only signal.
2. **Bevel**, in `game/Bevel.kt`: a paper-tile bevel (2 dp top Ivory at 30%,
   2 dp bottom NearBlack at 18%, corner xs 4). Use `Piece6Dark` for the
   charcoal piece on black.
3. **Popup placement.** Move
   `game/blockblast/.../ui/game/effects/PopupPlacement.kt` into `:core:uikit`
   as the shared policy, together with its tests. Add the canvas's
   S/M/L/XL tiers as a `PopupTier` with size, rise, duration and overshoot
   from the game tokens. Add an 8 dp grid inset and a "clamp to pane" bound
   for foldables.
4. **Reward curve helper**: anticipation hold 0.96 → overshoot 1.12 →
   settle 1.0, plus area-preserving squash (`sx · sy = 1`).
5. **Particles**: one `Canvas` pass. At most 24 particles per event and 48
   alive in total. Use only `graphicsLayer` transforms and alpha. No blur
   and no `RenderEffect`.
6. **New-best sequence**: the old best gets a strike-through (200 ms), the
   new number counts up (600 ms), then the "New best" stamp (220 ms). All
   games use it.

**Tests:** move the `PopupPlacerTest` cases and add tier and pane-clamp
cases. Add unit tests for the particle budget and the squash area.

**Verify**
```bash
./gradlew :core:uikit:allTests :game:blockblast:allTests
```

## Phase 4: App shell

**Goal:** the catalog, Settings and Review in the new style. The host frame
controls do not change.

1. **Catalog**, Android in `feature/catalog/.../ui/` and iOS in
   `iosApp/iosApp/UI/screens/catalog/CatalogView.swift`:
   - Large literal `Funfolio` title, collapsing. **No button in the header.**
   - Card: lg 22, flat, min 72 dp, title in the new `title` style (Inter
     600, 17) with a one-line subtitle in `body`. One action only.
   - Icon tile: 52 dp with a 14 dp / pt clip. It shows the new Quiver SVG.
   - Grid: one column below 840 dp, two at 840 dp and above, a 1200 dp cap,
     32 dp gutters when expanded. On a flat-open foldable (about 700 dp),
     one centred column with a 560 dp cap.
   - Empty state from the Shell board.

   NOTE: A subtitle per game is new manifest copy. Add it as a moko string
   in each game (`<project>_miniapp_subtitle`) and expose it through
   `MiniAppManifest`. This is an API change in `:miniapp:compose`; get it
   reviewed. If it is not approved, ship the cards without subtitles.
2. **Icons.** Replace the four `images/<project>_miniapp_icon.svg` files
   with the Quiver output after the export checklist passes.
3. **Settings**, in `composeApp/.../screen/settings/`: the new sheet, rows
   and toggles. Keep the real list of toggles (dark theme, music, sound
   effects, vibration, ads). Build the three reset states (confirm,
   progress "n of 4", result with "Try again").
4. **Review**, in `composeApp/.../screen/review/AppReviewContent.kt`: a
   serif headline, one primary and one secondary button.
5. **MiniApp frame**, in `composeApp/.../screen/miniapp/MiniAppFrame.kt` and
   `iosApp/iosApp/UI/screens/miniapp/MiniAppView.swift`: **keep Back and
   Settings unchanged.** Change only the tokens around them (background,
   the style of the score chip in `TopBarContent`). The banner keeps its
   zero-space policy.

**Tests:** update `CatalogContentTest` and `RootContentTest`. Assert that the
catalog has no header action, that a card is one click target and that the
reset states render.

**Verify**
```bash
./gradlew :feature:catalog:allTests :feature:root:allTests :composeApp:compileAndroidMain
./gradlew :composeApp:iosSimulatorArm64Test :composeApp:linkDebugFrameworkIosSimulatorArm64
./gradlew verifyMiniApp
```
Build the Xcode scheme on a simulator and check the native catalog in light
and dark.

## Phase 5: Adaptive layouts, foldables and iPhone Duo

**Goal:** every posture from the Adaptive board works in the shared
scaffold, so the games get it for free.

1. In `core/uikit/.../adaptive/AdaptiveGameScaffold.kt`:
   - Add a `Tabletop` arrangement for a horizontal hinge: board on top,
     controls at the bottom.
   - Add a hinge keep-out: the hinge bounds plus 8 dp on each side. No cell,
     control or text line goes there.
   - Size cells only from the pane that holds the board.
   - Animate a pane change with `pane-move` (240 ms). In reduced motion,
     jump.
   - Keep today's rules: compact-height two-pane only at a width of
     368 dp or more, primary max 520/560 dp, supporting pane 280–360 dp.
2. Read the hinge from Android `WindowInfoTracker` / `FoldingFeature`. For
   the iPhone Duo, do a spike (Q8). If no API reports a hinge rectangle, use
   the even 50/50 split and record this in `AGENTS.md`.
3. Leave the top 24 dp and the bottom 30 dp gesture edges free of
   controls.

**Tests:** unit tests for `adaptiveGameMetrics` covering folded, book,
tabletop, iPhone Duo landscape, phone landscape and tablet. Add a
hinge-crossing assertion.

**Verify**
```bash
./gradlew :core:uikit:allTests
./gradlew :androidApp:connectedDebugAndroidTest   # on a foldable emulator
```

## Phases 6–9: Games

Each game follows the same recipe. Do one game per PR.

1. Board and pieces in the new paper style. Use the kit from Phase 3.
2. The signature element.
3. Feedback for each action, with the durations from the Motion board.
4. The reward ladder through the shared popup placer.
5. The wordless tutorial on `TutorialOverlayScaffold`.
6. Result, revive (where it exists) and the new-best moment on
   `ResultPanel`. Results use frame mode `ContentOnly`.
7. Sound moments as procedural declarations in the game's `audio/` file,
   through `:miniapp:audio-presets` first (read
   `.agents/skills/miniapp-procedural-audio/SKILL.md`).
8. Layouts for portrait, landscape, tablet and foldable through
   `AdaptiveGameScaffold`.

Common verification for each game:
```bash
./gradlew :game:<name>:allTests :game:<name>:validateMiniAppDependencies
./gradlew :game:<name>:compileAndroidMain :game:<name>:compileKotlinIosSimulatorArm64
./gradlew :game:<name>:verifyMiniApp
```

### Phase 6: Block Blast

- Pieces: inked paper tiles with a bevel and a mark. Empty cell: WarmSand
  (dark `#1E1E1C`) with a 1 dp hairline. Ghost: the piece color at 35%, with
  the mark at 80%.
- **Margin rulers**: one tick for each row (left edge) and each column (top
  edge). While a piece is held, a tick fills to a 3 dp bar in the piece color
  when the drop would complete that line. Put the "would complete" check in
  the domain or engine layer, not in the view, and unit-test it.
- Feedback: lift to 1.06, 64 dp above the finger. Ghost snap 160 ms. Drop
  squash 1.08×0.93. An invalid drop returns along an arc (140 + 120 ms).
- Rewards: S/M/L/XL on the cleared line. Replace `ComboText`'s hard-coded
  white with a theme color. Remove the glitch effect and the confetti rain.
  The canvas uses the ink ring and flecks instead.
- No moves: desaturate row by row (1200 ms), then the revive offer.
- Files: `ui/game/GameGrid.kt`, `BlockPiece.kt`, `PieceTray.kt`,
  `ui/game/effects/*`, `ui/overlay/GestureTutorial.kt`, `ui/result/*`,
  `audio/BlockBlastAudio.kt`.

### Phase 7: 2048

- Tiles: ledger tiles with serif numerals. Remap the ramp in
  `ui/board/TileStylePolicy.kt` onto the palette (Q6). Keep the numeral
  contrast at 4.5:1 or more for every step, and test it.
- **Pip rail**: n pips under the numeral, where n = log2(value). From 128
  up, the tile gets the folio notch.
- Motion: slide 120 ms, blocked nudge 4 dp / 160 ms, spawn 120 ms after a
  100 ms delay, merge stamp 0.92 → 1.10 → 1 in 220 ms, win 2048 in 900 ms.
- Tutorial: the swipe pill pointer. It is Ivory on dark and NearBlack at 85%
  on light. Keep the light-theme readability fix from commit `9111aec6`.
- Files: `ui/board/TileStylePolicy.kt`, `Tile.kt`, `Board.kt`,
  `MoveTransition.kt`, `ui/overlay/*`, `ui/result/ResultContent.kt`,
  `audio/TwentyFortyEightAudio.kt`.

### Phase 8: Fruit Merge

- Fruits: flat paper discs with a stem notch and a mark. Tiers 7–10 use
  doubled marks. Replace the off-palette Material greens and reds in
  `ui/FruitRenderer.kt` with palette mixes (Q6). **Do not change** the
  physics radii in `domain/model/FruitLevel.kt`.
- **The crease**: the danger line is a paper fold. While a fruit sits above
  it, the dash gap narrows from 12 to 4 dp, a shade forms, and tick notches
  count down one per second.
- Motion: drop stretch 0.9×1.1, impact squash 1.12×0.89, merge pop 220 ms,
  +120 ms per chain link, watermelon 900 ms. Shake: ±2° twice, capped at
  8 dp.
- Keep the tutorial Skip in the Next slot (commit `01d3f4c8`).
- Files: `ui/FruitVisualSpec.kt`, `FruitRenderer.kt`, `FruitMergeBoard.kt`,
  `FruitMergeTutorial.kt`, `FruitMergeResult*.kt`, `audio/FruitMergeAudio.kt`.

### Phase 9: Falling Blocks

- Replace `ui/board/CrtBoard.kt` with a new `LedgerBoard.kt`: a ruled
  column with 1.5 dp gaps and a hairline frame. No glow, no scanlines and no
  vignette. Delete the CRT code after the switch.
- Pieces: the six shared colors, plus StoneGray with a slash mark as the
  seventh. Ghost: a 1.5 dp dashed outline, no fill.
- **Metronome margin**: one tick for each gravity step on the left rule.
  The ticks get denser with the level. At a level-up, the margin wipes down
  ("page turn", 300 ms) and the level numeral stamps. Drive the music tempo
  from the same tick source.
- Motion: move or rotate snap 60 ms, hard drop and lock 150 ms, row fold
  280 ms with a 90 ms cascade, four lines 700 ms, top out 1200 ms.
- Files: `ui/board/*`, `ui/tutorial/*`, `ui/screen/result/*`,
  `audio/FallingBlocksAudio.kt`.

## Phase 10: Motion, performance and accessibility

1. **Reduced motion**: every animation has its fallback (a fade of 150 ms or
   less, no screen movement). Test it on each game with the system setting
   on.
2. **Performance**: 60 fps on a mid-range Android phone (profile with the
   Macrobenchmark or Baseline Profile module) and on an older iPhone. No
   full-screen infinite animation. Only the tutorial hint and the revive
   ring loop, and both stop when hidden.
3. **Accessibility**:
   - Text contrast 4.5:1 or more.
   - Touch targets of 48 dp / 44 pt or more.
   - Every piece color also has a mark.
   - TalkBack and VoiceOver labels on every control and tile.
   - At 200% font scale, no text is cut off. Rows become stacks above 1.3×.
     At 1.5× and above, `TopBarContent` moves into the supporting pane. The
     score display is capped at 1.6× (Q10), and its accessibility label
     carries the full value.
4. Compare against the Phase 0 baseline screenshots on every device class.

## Phase 11: Docs and release

1. Update `AGENTS.md`: the fonts, the shared game kit in `:core:uikit`, the
   lifted popup placer, the adaptive postures, the catalog rules (no header
   action, subtitles if approved) and the new verification commands.
2. Regenerate the store screenshots (`store-assets/screenshot-editor`,
   `.github/workflows/store-screenshots.yml`).
3. Update `aboutlibraries.json` if new libraries or fonts are added. Add the
   OFL notices for Source Serif 4 and Inter.
4. Run the full set of checks:
   ```bash
   ./gradlew verifyMiniApp
   ./gradlew :androidApp:assembleDebug
   ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64 :composeApp:iosSimulatorArm64Test
   ```
   Then build the iOS app in Xcode and do a manual pass of each game on a
   phone, a tablet and a foldable.

## Status (2026-11-15)

Phases 1–11 are implemented on `feat/pressed-paper`, one commit per phase.

- Fonts: platform serif and sans faces (owner decision), so no font files
  or OFL notices ship. `aboutlibraries.json` only drops ConfettiKit, which
  Block Blast no longer uses.
- Checks run: `verifyMiniApp`, `:androidApp:assembleDebug`,
  `:composeApp:linkDebugFrameworkIosSimulatorArm64`,
  `:composeApp:iosSimulatorArm64Test`, `:core:uikit:allTests`, and an Xcode
  Debug build of the `iosApp` scheme for the iPhone Duo simulator.
- Still open:
  - store screenshots (step 2): the owner's in-progress
    `store-assets` work is left untouched;
  - the Quiver icons (owner supplies them);
  - a manual pass on a phone, tablet and foldable, and 60 fps profiling;
  - the Falling Blocks landscape side pane, moving `TopBarContent` into the
    supporting pane at 1.5× font scale, and the reset "n of 4" progress;
  - `NewBestSequence` in 2048, Fruit Merge and Falling Blocks (Block Blast
    uses it).

## Definition of done (the whole redesign)

- [ ] Every color comes from the design system or is a named alpha or mix
      of its colors.
- [ ] The catalog has no theme button. Back and Settings in the frame are
      unchanged.
- [ ] The four new Quiver icons ship and pass the export checklist.
- [ ] Every screen exists in light and dark. Every game screen works in
      portrait, landscape, tablet and foldable.
- [ ] No cell, control or text crosses a hinge.
- [ ] Every animation has a reduced-motion version. 60 fps on a mid-range
      phone.
- [ ] No two popups overlap. Popups stay inside the grid.
- [ ] Each game has its signature element: margin rulers, pip rail, crease
      and metronome margin.
- [ ] All tests and `verifyMiniApp` pass. The iOS app builds in Xcode.
