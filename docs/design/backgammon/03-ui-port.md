# Prompt 3: port the Backgammon design to Compose

## 1. Your task

You are a Compose Multiplatform developer on Funfolio. `:game:backgammon`
has its rules, AI, Store and persistence on `main`, with a temporary
placeholder screen. Replace the placeholder with the design from the
canvas and the brief. Do not change the rules, the AI, persistence or
audio.

## 2. Read these files first

1. `AGENTS.md`. Read the section "Pressed Paper Design System" with
   special care.
2. `.agents/skills/compose-multiplatform/` and `.agents/skills/design/`.
3. `docs/miniapp/proposals/game.backgammon/brief.md`. These sections are
   the specification: "Screens and layout", "Visual language and tokens",
   "Feedback and rewards", "Tutorial", "Moments" and "Accessibility".
4. The canvas "Funfolio Table Games",
   https://claude.ai/artifact/LtFe4CB7aHsnh7rcUzJq27. Read the files with
   the Artifact `read` action, not with a browser.
   - **First step:** copy `Backgammon.dc.html`, `BackgammonBoard.dc.html`
     and `Main.dc.html` into
     `docs/miniapp/proposals/game.backgammon/canvas/`, and commit them.
     Earlier agents worked without the canvas sources, because nobody
     had committed them.
5. The Chess and Checkers UI, the nearest model:
   - `game/chess/.../ui/board/`, `ui/screen/game/`, `ui/screen/result/`;
   - `ChessBoardColorsTest` and `ChessBoardReplayTest`;
   - the iOS screenshot harnesses in `game/chess/src/iosTest/`.
6. The handover notes that the business-logic agent wrote in
   `docs/miniapp/proposals/game.backgammon/acceptance.md`.

## 3. Rules from the owner (do not change these rules)

- Show one table on the full screen. Stack the rows from the top. Do not
  centre the content vertically. Make the board as large as the brief
  says.
- Do not use `AdaptiveGameScaffold` or `LocalAdaptiveGamePane`. Landscape
  is the fit rule in the brief, not a second layout.
- Show the mode and the level only in the host bar tab (`TopBarContent`).
  Do not show them in the viewport.
- Keep the board calm:
  - the last move is a flat tint;
  - a legal target is a thin ring;
  - the hint is the only line with an arrowhead;
  - a pulse plays once, only on a refused move.
- Use each colour from the brief's token table as a named local token in
  `ui/board/BackgammonColors.kt`. Do not use an unnamed hex value.
- Use only shared components for these parts: `ResultPanel`
  (`ResultPanelPlacement.OverBoard`, `score = null`), the stamp-only
  `NewBestSequence` with `NewBestStampStyle.Outlined`,
  `ClaudeBottomSheet`, `PaperDialog`, `TutorialOverlayScaffold`,
  `PopupPlacer` with `PopupTier`, `ParticleField`, `PaperIconButton`, and
  the primary and secondary buttons. Do not fork a shared component. If a
  shared component cannot show the canvas, report the gap and use the
  shared component.
- Do not touch `:core:uikit` or the host.

## 4. What to build

1. **The board:**
   - the folded points with their creases;
   - the paper checkers, with the `Dot` and `Ring` marks;
   - stacks of more than 5 checkers, with a count;
   - the bar band;
   - the trays with their slabs;
   - the dice, with the used-die `Slash`;
   - the coordinate and size formulas from the brief.

   Draw everything in one `Canvas`, and cache the paths and strokes for
   each cell size.
2. **Input:**
   - tap-tap selection and drag;
   - a tap goes to the nearest point centre;
   - the bar and tray hit areas are 44 dp tall;
   - drag shows a lifted preview, as Chess does.
3. **Rows:** the opponent row, the trays, the player row with the dice,
   and the action row (Undo, Roll/Done and the ⋯ menu with New game and
   Resign).
4. **Feedback:** every row of the brief's "Feedback and rewards" table,
   with its `MotionTokens` name and its reduced-motion fallback. Popups go
   through `PopupPlacer`.
5. **Tutorial:** the two wordless spotlights from the brief.
6. **Moments:**
   - the new-game sheet;
   - "No legal move";
   - the result panel, with the actions "Change level" and "Review";
   - the Resign dialog.
7. **Accessibility:**
   - one semantics node for each point, the bar and each tray, with the
     descriptions from the brief;
   - polite announcements of moves;
   - at 200% type, the rows wrap and the board keeps its size.
8. Delete `ui/placeholder/`.

## 5. Tests

- `BackgammonColorsTest`: every contrast pair in the brief, with the
  shared `contrastRatio`.
- `BackgammonBoardReplayTest`: a recreated board shows the settled
  position and does not play the last event again.
- Accessibility tests: the node descriptions, and the layout at 200% type.
- Do not add more tests than these. The owner does not want extra test
  suites.

## 6. Visual verification

1. Copy the Chess screenshot harness pattern into
   `game/backgammon/src/iosTest/`. Render each canvas state at 300 × 620 in
   light and in dark:
   - the first open with the tutorial;
   - the new-game sheet;
   - a normal turn;
   - a selected checker with targets;
   - the last move;
   - a checker on the bar and bear-off;
   - a refused move;
   - "No legal move";
   - the popups;
   - the result panel;
   - one landscape phone.
2. Put each render beside the canvas phone for the same state. Write down
   every difference that remains.
3. Make a real-host check on the iPhone Duo simulator:
   - Add a temporary allowlist entry, and revert it before you commit.
   - An iOS app build can rewrite the owner's linkage-package files.
     Checksum them before and after the build, and restore them if they
     change.
   - On the simulator, wait about 300 ms after a tap before you take a
     screenshot. Do not tap during the push animation of a new screen.
     UIKit drops those taps. An earlier agent took these effects for a
     bug.
4. Do not leave screenshots in the repository. Put them in your scratch
   folder, and delete them after your report.

## 7. Verification commands

```bash
./gradlew :game:backgammon:allTests
./gradlew :game:backgammon:verifyMiniApp
./gradlew :androidApp:assembleDebug
```

## 8. Delivery

- Make a branch from `main`: `feat/backgammon-ui`. Use these commits:
  1. the canvas copies;
  2. the board;
  3. the rows and the actions;
  4. the feedback and the tutorial;
  5. the moments;
  6. accessibility;
  7. the docs.
- Commit by explicit paths (`git commit -- <paths>`). Do not push or
  merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/`, `app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.github/`, `.swiftpm-locks/`, the Xcode `Package.resolved`).
- Update the presentation rows in `acceptance.md`.
- Report:
  - the commits;
  - the side-by-side image paths;
  - the remaining differences from the canvas;
  - the gaps in shared components;
  - the commands that you ran and their exit codes.
