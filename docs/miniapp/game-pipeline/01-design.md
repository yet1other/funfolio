# Stage 1: design <Game> for Funfolio

## 1. Your task

You are the game designer for Funfolio. Design the game **<Game>** as a new
MiniApp. Make:

1. a **design canvas** with every screen state in light and dark mode;
2. a **brief**, `docs/miniapp/proposals/game.<id>/brief.md`, that the
   developers build from.

Do not write code.

**Game-specific:** write here what the owner wants: the rules variant, the
modes (AI levels, two players on one device), the audience and anything the
owner has excluded.

## 2. Read these files first

1. `AGENTS.md`. Read the sections "Pressed Paper Design System", the
   MiniApp host description and the catalog description with special care.
2. `.agents/skills/design/` and `.agents/skills/puzzle-game-creation/`
   (research and interview rules).
3. The closest shipped games, as models for the brief and the canvas:
   - `docs/miniapp/proposals/game.chess/brief.md`;
   - `docs/miniapp/proposals/game.backgammon/brief.md` and
     `docs/miniapp/proposals/game.backgammon/canvas/`;
   - `docs/miniapp/proposals/game.dominoes/brief.md` and
     `docs/miniapp/proposals/game.dominoes/canvas/`.
4. `core/uikit/` (the theme tokens and the shared components).

## 3. Research first

- Find one or two public sources for the rules (for example pagat.com or a
  federation rule book). Record the URL and the date.
- If the game has a well-known open-source engine or solver, name it and its
  licence in the brief. Do not name GPL, LGPL, AGPL or MPL code.
- Label each fact: observed, rule source, inference or proposal. Do not
  invent rules.
- Ask the owner only the questions that research cannot answer. Ask 1–3
  questions at a time, each with your recommendation.

## 4. Rules from the owner (do not change these rules)

### 4.1 Layout

- One table on the full screen. Stack the rows from the top in portrait.
  Do not centre the content vertically. Leave the extra height at the
  bottom.
- Make the board or table as large as possible, with a 6 dp side margin.
- Landscape is a fit rule, not a second design: the same rows go in a panel
  beside the board. On a wide landscape window (an open foldable or the
  iPhone Duo), the panel keeps its minimum width and the board shrinks.
- The host owns the top bar (Back on the left, Settings on the right). The
  game can put one centre tab in it, for example "Club · level 3". Do not put
  the level or the mode in the viewport.
- Draw each phone at 300 × 620 px with a 52 px host bar.

### 4.2 Marks

- Keep the board calm: no arrows for the last move, no pulsing rings, no
  dashed lines to every target.
- The last move is a flat tint: Terracotta mixed into the surface, about 22%
  on light and about 30% on dark surfaces.
- A legal target is a small solid dot or a thin ring, not animated.
- Only a hint has an arrowhead. The next tap removes the hint.
- A pulse plays once, only for a refused move.

### 4.3 Dark mode and contrast

- Every state in light and in dark. The dark background is true black, with
  no shadows; depth comes from lightness steps and `edgeLight`.
- Every mark, piece and pip: at least 3:1 against every surface it sits on.
  Text: at least 4.5:1. Write each contrast pair and its value in the brief.

### 4.4 Shared components and motion

- `ResultPanel` (`ResultPanelPlacement.OverBoard`, `score = null` for games
  without a score), the stamp-only `NewBestSequence` with
  `NewBestStampStyle.Outlined` for a first win at a level, a wordless
  `TutorialOverlayScaffold`, `ClaudeBottomSheet`, `PaperDialog`,
  `PopupPlacer` with `PopupTier` (only XL can punch the board),
  `ParticleField`.
- Only Pressed Paper tokens or named mixes of tokens. Colour is never the
  only signal.
- No glow longer than 300 ms, no blur, no scanlines, no vignettes. No new
  infinite animation.
- Each motion uses a `MotionTokens` name and has a reduced-motion fallback
  (instant, or a fade of 150 ms or less).
- Touch targets are at least 44 × 44 dp. Keep the screen edges free for
  system gestures.

### 4.5 Originality

- Original art only. Do not copy the look of an existing app or brand.
- One **signature element** that agrees with the family (the Block Blast
  margin rulers, the 2048 pip rail, the Fruit Merge crease, the Backgammon
  folded points, the Dominoes tally rail). Say why it is new.

## 5. What to deliver

### 5.1 The canvas

Make one design canvas with `<Game>.dc.html`, `<Game>Board.dc.html` and
`Main.dc.html`. Show these phones, in light and in dark:

1. the first open, with the tutorial;
2. the new-game sheet (mode and level);
3. a normal turn;
4. a selected piece with its legal targets;
5. the last move;
6. the special state of this game (**Game-specific**);
7. a refused move;
8. each reward popup tier that the game uses;
9. the result panel, with the stamp where it applies;
10. one landscape phone.

Under each phone, write one caption: the state, the sizes, the motion and the
sound.

### 5.2 The brief

Use the sections of the Backgammon brief: Product, Evidence and provenance,
Signature element, Rules (with "Engine tests to write"), Modes, undo and turn
rules, AI (one row for each level, with its max think time), Screens and
layout, Visual language and tokens (with the contrast table), Feedback and
rewards, Tutorial, Moments, Persistence, Sound moments, Accessibility,
Acceptance criteria, Open questions (each with a recommendation).

- Every size in dp, every colour as a token or a named mix, every motion with
  its token, duration and fallback.
- "Sound moments": the character of each sound (wood, felt, paper, card),
  no arcade sounds; quiet, original music without drums. Name a key and tempo
  that no shipped game uses (read the other games' `audio/` programs).
- "Accessibility": the description of each cell, piece and button.
- Set "Shipping status: NOT ALLOWLISTED".

## 6. Check your work

- [ ] Each state in light and in dark.
- [ ] Nothing centred vertically in portrait.
- [ ] No level or mode text in the viewport.
- [ ] No arrows for the last move.
- [ ] No mark relies on colour only.
- [ ] Each contrast pair written and passing.
- [ ] Only shared components, or the brief says why.
- [ ] One signature element, explained.

## 7. Delivery

- Make a branch `docs/<id>-design` in a worktree. Commit the brief and copies
  of the canvas files in `docs/miniapp/proposals/game.<id>/canvas/`, with
  `git commit -- <paths>`. Do not use `--amend`. Do not push or merge.
- Report: the canvas link, the brief path, the open questions with your
  recommendations, and what you could not design.
