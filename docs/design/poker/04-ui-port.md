# Stage 4: port the Poker design to Compose

## 1. Your task

You are a Compose Multiplatform developer on Funfolio. `:game:poker` has its
rules, AI, Store and persistence on `main`, with a placeholder screen.
Replace the placeholder with the design from the canvas and the brief. Do not
change the rules, the AI, persistence or the audio.

## 2. Read these files first

1. `AGENTS.md`, with special care for "Pressed Paper Design System".
2. `.agents/skills/compose-multiplatform/` and `.agents/skills/design/`.
3. `docs/miniapp/proposals/game.poker/brief.md`: "Signature element",
   "Screens and layout", "Visual language and tokens", "Feedback and
   rewards", "Tutorial", "Moments" and "Accessibility" are the specification.
4. The canvas files in `docs/miniapp/proposals/game.poker/canvas/`. If they are
   not there, read the canvas with the Artifact `read` action and commit
   copies first.
5. The Dominoes and Backgammon UI, the nearest models: `game/dominoes/.../ui/`,
   `game/backgammon/.../ui/`, and their `ColorsTest`, `ReplayTest`,
   `AccessibilityTest` and layout tests.
6. The handover notes in `acceptance.md` and the module `AGENTS.md`.

## 3. Rules from the owner (do not change these rules)

- One table on the full screen, rows stacked from the top, the board as
  large as the brief says.
- Do not use `AdaptiveGameScaffold`. Landscape is the brief's fit rule. On a
  wide landscape window (an open foldable, the iPhone Duo) the side panel
  keeps its minimum width and the board shrinks. Both Backgammon and Dominoes
  had to fix this after their first port.
- The mode and level go only in the host bar tab (`TopBarContent`).
- Calm marks: a flat last-move tint, thin rings for legal targets, an
  arrowhead only for a hint, a pulse once only for a refused move.
- Every colour is a named local token in `ui/board/PokerColors.kt`. Compose's
  `lerp` mixes in Oklab, so write each mixed colour as a named hex constant
  and test its sRGB recipe.
- Shared components only: `ResultPanel`, `NewBestSequence`,
  `ClaudeBottomSheet`, `PaperDialog`, `TutorialOverlayScaffold`,
  `PopupPlacer` with `PopupTier`, `ParticleField`, `PaperIconButton`, the
  primary and secondary buttons. Report a gap; do not fork.
- Do not touch `:core:uikit` or the host.
- The new-game sheet is never composed under the result panel
  (`sheetOpen && chromeVisible`).

## 4. What to build

1. The board in one `Canvas`, with paths cached for each cell size, and every
   formula from the brief.
2. Input: tap-tap and drag, the hit areas from the brief (at least 44 dp).
3. The rows and the actions.
4. Every row of "Feedback and rewards", with its `MotionTokens` name and its
   reduced-motion fallback. Popups through `PopupPlacer`.
5. The wordless tutorial.
6. The moments: the new-game sheet, the result panel, the dialogs.
7. Accessibility: the descriptions from the brief, polite announcements, and
   the layout at 200% type.
8. Delete `ui/placeholder/`.

## 5. Tests

- `PokerColorsTest`: every contrast pair in the brief, with `contrastRatio`.
- `PokerBoardReplayTest`: a recreated board does not play the last event
  again. Break the de-duplication on purpose once, and make sure that the
  test fails.
- A layout test for the brief's fit rules (portrait, landscape, the largest
  content).
- Accessibility tests.
- Do not add more test suites than these.

## 6. Visual verification

1. Write a temporary iOS screenshot harness in `game/poker/src/iosTest/` (do
   not commit it). Render each canvas state at 300 × 620 in light and dark.
2. Put each render beside the canvas phone for the same state. Write down
   every difference that remains.
3. Real-host check on the iPhone Duo simulator, closed and open, and on the
   Android emulator. If the game is not allowlisted, add a temporary
   allowlist entry and revert it; if `settings.gradle.kts` has the owner's
   uncommitted changes, do not touch it. Checksum the owner's linkage files
   before and after each iOS build.
4. Also check an iPad portrait and landscape window. Report layout bugs; do
   not hide them.
5. Keep screenshots in your scratch folder; send the side-by-side sheets with
   the report, then delete the images.

## 7. Verification commands

```bash
./gradlew :game:poker:allTests
./gradlew :game:poker:verifyMiniApp
./gradlew :game:poker:compileAndroidMain :game:poker:compileKotlinIosSimulatorArm64
./gradlew :androidApp:assembleDebug
```

## 8. Delivery

- Work in a worktree on `feat/poker-ui` from `main`.
- Commits that each compile: the canvas copies (if needed); the board; the
  rows and actions; feedback and tutorial; moments; accessibility; docs (the
  presentation rows in `acceptance.md` and the module `AGENTS.md`).
- Commit only with `git commit -- <paths>`. Do not use `--amend`. Do not push
  or merge.
- Report: the commits, the side-by-side sheets, the remaining differences
  from the canvas, the shared-component gaps, the device checks, and the
  commands with exit codes.
