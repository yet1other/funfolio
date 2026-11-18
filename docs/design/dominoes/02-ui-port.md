# Prompt 2: port the Dominoes design to Compose

## 1. Your task

You are a Compose Multiplatform developer on Funfolio. `:game:dominoes`
has its rules, AI, Store and persistence on `main`, with a temporary
placeholder screen. Replace the placeholder with the design from the
canvas and the brief. Do not change the rules, the AI, persistence or
audio.

## 2. Read these files first

1. `AGENTS.md`. Read the section "Pressed Paper Design System" with
   special care.
2. `.agents/skills/compose-multiplatform/` and `.agents/skills/design/`.
3. `docs/miniapp/proposals/game.dominoes/brief.md`. These sections are the
   specification: "Signature element: the tally rail", "Screens and
   layout", "Visual language and tokens", "Feedback and rewards",
   "Tutorial", "Moments" and "Accessibility".
4. The canvas "Funfolio Table Games",
   https://claude.ai/artifact/LtFe4CB7aHsnh7rcUzJq27. Read the files with
   the Artifact `read` action, not with a browser.
   - **First step:** copy `Dominoes.dc.html`, `DominoesTable.dc.html` and
     `Main.dc.html` into `docs/miniapp/proposals/game.dominoes/canvas/`,
     and commit them.
5. The Backgammon UI, the nearest model. It went through this same step:
   - `game/backgammon/.../ui/` (the board Canvas, the rows, the effects,
     the tutorial and the moments);
   - `BackgammonColorsTest`, `BackgammonBoardReplayTest` and
     `BackgammonAccessibilityTest`;
   - the presentation rows in
     `docs/miniapp/proposals/game.backgammon/acceptance.md`.
6. The handover notes that the business-logic agent wrote in
   `docs/miniapp/proposals/game.dominoes/acceptance.md` and in the module
   `AGENTS.md`.

## 3. Rules from the owner (do not change these rules)

- Show one table on the full screen. Stack the rows from the top. Do not
  centre the content vertically. Make the mat as large as the brief says.
- Do not use `AdaptiveGameScaffold` or `LocalAdaptiveGamePane`. Landscape
  is the fit rule in the brief, not a second layout. On a wide landscape
  window (the open iPhone Duo), keep the side panel at least as wide as
  the brief says. Shrink the mat, not the panel. Backgammon had to fix
  this after its first port.
- Show the opponent count and the level only in the host bar tab
  (`TopBarContent`). Do not show them in the viewport.
- Keep the table calm:
  - only the newest table tile has the flat last-move tint;
  - a legal end is a thin mark-ink outline;
  - the open-end dot is static;
  - a pulse plays once, only on a refused play;
  - the "Thinking" bar is determinate and fills once; it does not loop.
- Use each colour from the brief's token table as a named local token in
  `ui/table/DominoesColors.kt`. Do not use an unnamed hex value. Compose's
  `lerp` mixes in Oklab, so write each mixed colour as a named hex
  constant, and check its sRGB recipe in the test, as Backgammon does.
- Use only shared components for these parts: `ResultPanel`
  (`ResultPanelPlacement.OverBoard`, `score = null`), the stamp-only
  `NewBestSequence` with `NewBestStampStyle.Outlined`,
  `ClaudeBottomSheet`, `PaperDialog`, `TutorialOverlayScaffold`,
  `PopupPlacer` with `PopupTier`, `ParticleField`, `PaperIconButton`, the
  primary and secondary buttons, and `drawMarkedPiece` with the `Bevel`
  for the tiles. Do not fork a shared component. If a shared component
  cannot show the canvas, report the gap and use the shared component.
- Known gap: `ResultPanel` stacks two secondary actions when its content
  is narrower than 280 dp. The match result has two ("Change level" and
  "Review table"). Accept the stacked buttons and report it.
- Do not touch `:core:uikit` or the host.

## 4. What to build

1. **The mat and the line of play:**
   - the tiles, with pips on the 3 × 3 grid and the divider;
   - the lanes, the turns at the 8 dp inner margin, and the crosswise
     doubles;
   - the step down from 44 × 22 to 40 × 20 when the line does not fit;
   - the open-end dots;
   - the last-tile tint.

   Draw the mat in one `Canvas`, and cache the paths for each tile size.
   Put the lane layout in a pure function with its own test (see Tests).
2. **The tally rail** (the signature element): the ticks, the numerals, the
   doubled tick at 100, and the markers with their `PieceMark`, stacked
   6 dp apart on a tie.
3. **The rows:** the seat plates (mark, name, score, face-down mini tiles,
   the act outline, "Thinking" with its bar, "Pass"), the note line, the
   hand row with its overflow rules, and the action row (the boneyard,
   Draw or Pass, and ⋯ with New match and Rules).
4. **Input:**
   - tap-tap: tap a hand tile, then a ringed end;
   - a second tap on the selected tile plays it when only one end is
     legal;
   - drag a tile onto a ringed end, with a lifted preview;
   - the hit areas from the brief ("Touch").
5. **Feedback:** every row of the brief's "Feedback and rewards" table,
   with its `MotionTokens` name and its reduced-motion fallback. Popups go
   through `PopupPlacer`.
6. **Tutorial:** the two wordless spotlights from the brief, with a 44 dp
   skip button. Show it on the first match only.
7. **Moments:** the new-game sheet, the round result, the match result
   with the stamp, and the "Start a new match?" dialog.
8. **Accessibility:**
   - the descriptions from the brief for the hand tiles, the table tiles,
     the open ends, the boneyard, the seats and the rail (one node);
   - polite announcements of plays;
   - at 200% type, the plates wrap to two lines and the mat shrinks.
9. Delete `ui/placeholder/`.

## 5. Tests

- `DominoesColorsTest`: every contrast pair in the brief, with the shared
  `contrastRatio`, and every mixed colour against its sRGB recipe.
- `DominoesLineLayoutTest`: the line of play never leaves the mat. Test a
  28-tile line, and lines from real seeded games with 2, 3 and 4 players,
  at 300 × 568 and in landscape. This is acceptance criterion 3 in the
  brief.
- `DominoesTableReplayTest`: a recreated table shows the settled table and
  does not play the last event again. Break the de-duplication on purpose
  once, and make sure that the test fails.
- Accessibility tests: the node descriptions, and the layout at 200% type.
- Do not add more tests than these. The owner does not want extra test
  suites.

## 6. Visual verification

1. Write a temporary iOS screenshot harness in
   `game/dominoes/src/iosTest/`, as the Backgammon agent did. Do not commit
   it. Render each canvas state at 300 × 568 in light and in dark:
   - the first open with the tutorial;
   - the new-game sheet;
   - your turn with a selected tile and its ringed ends;
   - a long line with turns into a second and third lane;
   - "No match: draw", and a full boneyard draw;
   - an AI seat "Thinking", and a seat "Pass";
   - a refused play;
   - the popups (Domino, round points, Blocked);
   - the round result and the match result;
   - a hand of 10 tiles in two rows;
   - one landscape phone.
2. Put each render beside the canvas phone for the same state. Write down
   every difference that remains.
3. Look at the pips at 40 × 20 dp at 1× and at 3×. They must be easy to
   count (acceptance criterion 4).
4. Make a real-host check on the iPhone Duo simulator, closed and open:
   - Add a temporary allowlist entry, and revert it before you commit. If
     `settings.gradle.kts` already has the owner's uncommitted changes,
     do not touch the file and do not commit it.
   - An iOS app build can rewrite the owner's linkage-package files.
     Checksum them before and after the build, and restore them if they
     change.
   - On the simulator, wait about 300 ms after a tap before you take a
     screenshot. Do not tap during the push animation of a new screen.
     UIKit drops those taps.
5. Do not leave screenshots in the repository. Keep them in your scratch
   folder until the owner has read the report.

## 7. Verification commands

```bash
./gradlew :game:dominoes:allTests
./gradlew :game:dominoes:verifyMiniApp
./gradlew :game:dominoes:compileAndroidMain :game:dominoes:compileKotlinIosSimulatorArm64
./gradlew :androidApp:assembleDebug
```

## 8. Delivery

- Make a branch from `main`: `feat/dominoes-ui`. Use these commits:
  1. the canvas copies;
  2. the mat and the line layout;
  3. the tally rail;
  4. the rows and the actions;
  5. the feedback and the tutorial;
  6. the moments;
  7. accessibility;
  8. the docs.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths. The
  Backgammon UI agent amended a commit and took the owner's staged files
  into it. If a commit message is wrong, leave it and say so in the
  report.
- Do not push or merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/`, `app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.github/`, `.swiftpm-locks/`, the Xcode `Package.resolved`, and
  `settings.gradle.kts` when it has uncommitted changes).
- Update the presentation rows in `acceptance.md`.
- Report:
  - the commits;
  - the side-by-side image paths;
  - the remaining differences from the canvas;
  - the gaps in shared components;
  - the commands that you ran and their exit codes;
  - what you could not check.
