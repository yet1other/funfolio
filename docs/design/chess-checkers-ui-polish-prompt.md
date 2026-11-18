# Prompt: Chess and Checkers UI fixes after owner review

You are a Compose Multiplatform developer on Funfolio. Chess (`:game:chess`) and
Checkers (`:game:checkers`) are on `main` and are not allowlisted. The owner
played both games and found the problems below. Fix them. Do not change the
rules, the AI, persistence or audio. Do not touch `:core:uikit` or the host.

## Read first

- `AGENTS.md`, and the section "Pressed Paper Design System" in particular.
- `docs/miniapp/proposals/game.chess/brief.md`, `…/game.checkers/brief.md`,
  and the canvas sources in `docs/miniapp/proposals/game.{chess,checkers}/canvas/`.
- Board code: `game/{chess,checkers}/src/commonMain/kotlin/ge/yet/game/{chess,checkers}/ui/board/`.
- Sheets: `…/ui/screen/game/ChessSheets.kt` and `CheckersSheets.kt`.

## 1. Dark mode: the board breaks and the last move is not visible

The owner said: "in the dark theme the board sometimes breaks and it is not
clear where the player moved."

These causes are already known. Confirm them, and look for more:

- **Checkers, last move.** `CheckersBoard.kt` draws the last move as a dashed
  thread in `selection` at 40% alpha. It draws the thread **before** the discs,
  so the disc covers the end of the thread and the origin cell is empty. On the
  dark cell (#1E1E1C) a 40% Terracotta dash is almost invisible. The thread is
  also hidden while a move animates.
- **Checkers, dark colours.** `blackStraightedge = StoneGray` on the dark cell
  has almost no contrast. `blackFill = StoneGray` discs on `DarkSurface` light
  cells are close in lightness.
- **Chess, last move.** The straightedge for Black's move in dark mode is
  `WarmSilver`, and there is no mark on the from or to cell.
- **"Sometimes breaks."** Reproduce it before you fix it:
  - switch the theme in Settings during a game, during an AI move and during
    an animation;
  - resume a saved game in dark mode;
  - test with the system dark mode and with the app's own setting;
  - check every `remember` key on the colours (`BoardDrawCache`, `PieceStrokes`,
    labels, effects);
  - check that no path reads light-only constants.

  Write down the exact steps that reproduce it, and add a test that fails
  before the fix.

**Requirement:** in both themes, a player sees at once which piece moved last
and where it came from. Use the new last-move mark from item 3 below. Each
mark and piece colour needs a contrast of at least 3:1 against the cells that
it sits on in both themes. Check this with the shared `contrastRatio` and add
the result to `ChessBoardColorsTest` and the Checkers colours test.

## 2. The move sheet: bigger, as a table

`MoveListSheet` is a narrow list now, and it is capped at 520 dp. Make it a
real score sheet:

- Make it a large sheet that opens to almost full height. It scrolls inside
  and keeps the title fixed.
- Make it a table with a header row: `#`, `White`, `Black`. Use tabular
  figures and fixed column widths, a thin `outlineVariant` rule between rows,
  and a light zebra fill (`stateOverlay`) on every other row.
- Show the current (last) ply in semibold with a Terracotta left mark. When
  the sheet opens, it scrolls to the last row.
- Chess: SAN with piece letters, as now. Checkers: the move in board
  notation, with `:` for captures (`c3:e5:g3`). Checkers gets the same sheet.
  If it has no sheet now, add one, and connect "All moves" to it.
- At 200% font scale the table keeps three columns. Long entries wrap inside
  their cell. Do not switch to one column unless the cell width is under 72 dp.
- Accessibility: each row is one node, read as "Move 12, White e4, Black e5".

## 3. Move markers look irritating and ugly

The owner said: "the step pointers look too irritating and look ugly." The
current markers are:

- Chess: two straightedges at once (the last two plies), each with an origin
  dot and an arrowhead, and over them the legal-move dots and capture wedges;
- Checkers: dots at 28% of the cell, a dashed must-capture ring that pulses,
  the dashed stitch, and the faint dashed lines to the next landings.

Together they make the board look busy, like a diagram. Make them calm:

- **Last move:** remove the arrows. Tint the from cell and the to cell with a
  flat colour: Terracotta mixed into the cell colour, about 22% on light cells
  and about 30% on dark cells. Check it in both themes. Show only the newest
  ply. No outline, no arrowhead, no dot.
- **Hint:** the only place where a line with an arrowhead stays. Use one thin
  dashed line, and remove it on the next tap.
- **Legal moves:** a small solid dot at about 18% of the cell, `dot` colour at
  about 25% alpha. For a capture, use a thin ring at 0.9 of the cell, not corner
  wedges. No animation.
- **Checkers must-capture:** a thin solid ring, not dashed, with no pulse
  except one pulse when a step is refused. Remove the lines to the next
  landings. Show only the knots on the landing cells.
- **Checkers stitch:** keep it while the player builds a capture path and
  while it animates. After the move it becomes the last-move cell tint above,
  so the old thread no longer stays on the board.

Before you change the code, render the current board and one or two calm
variants side by side, in light and dark, at 300×620, for each game. Use the
existing iOS screenshot harness. Give the owner the image paths. Then build
the calmest variant that still shows every needed state. Write down every
departure from the brief or canvas in the brief's "owner overrides" section.

## Verification

```bash
./gradlew :game:chess:allTests :game:checkers:allTests
./gradlew :game:chess:verifyMiniApp :game:checkers:verifyMiniApp
./gradlew :androidApp:assembleDebug
```

- Harness renders, before and after, in light and dark, for these states:
  the opening position, after one move by each side, with a piece selected,
  in check, in a Checkers multi-capture, and the move sheet with 40+ plies.
- A real-host check on the iPhone Duo simulator with a temporary allowlist
  entry: switch the theme during a game, and open the move sheet. Revert the
  entry before you commit.

## Delivery

- Work on a new branch from `main` (`fix/chess-checkers-ui-polish`). Commit
  by explicit paths, one commit per item per game. Do not push or merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/`, `app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.github/`, `settings.gradle.kts`).
- Report:
  - the dark-mode root cause with the reproduction steps;
  - the contrast table;
  - the before and after image paths;
  - the commands that you ran and their exit codes;
  - what remains unchecked.
