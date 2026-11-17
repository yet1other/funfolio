# Chess MiniApp Brief

**Date:** 2026-11-15
**Phase:** Implemented on `feat/game-chess` (rules ported from kchesslib, original AI, full playable loop); maintainer review pending
**Shipping status:** NOT ALLOWLISTED
**Next decision:** Maintainer review and the owner's catalog icon; then the allowlist entry
**Acceptance record:** [`acceptance.md`](acceptance.md)

## Owner overrides (2026-11-15)

These decisions override the sections below where they disagree.

1. **One full-screen board, no adaptive layout.** Portrait follows the canvas phones, stacked from the top: the opponent's row, the board (the full width less 6 dp a side, limited only by the height the rest needs), the player's row, the move strip and the action row; leftover height stays below. Landscape puts the same rows, the full move list and the actions in a panel beside the board. Cell size is `floor(boardSide / 8)`. No tablet/foldable book/tabletop/hinge/iPhone Duo/face-to-face layouts; `AdaptiveGameScaffold` panes and `LocalAdaptiveGamePane` are not used. The move strip shows the last move pairs; "All moves" opens the full list in a `ClaudeBottomSheet`. Nothing rotates in two-player mode; Flip turns only the board view.
2. **Rules are ported, not written.** The rules core is ported from [kchesslib](https://github.com/cvb941/kchesslib) at `06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149` (Apache-2.0, a Kotlin Multiplatform fork of bhlangonijr/chesslib) with its upstream tests, behind one adapter, `ChessRules`.
3. **The AI is original** (negamax alpha-beta, iterative deepening, MVV-LVA and killers, quiescence, a transposition table on the port's Zobrist key). No Stockfish or other GPL engine is used or read.
4. **v1 product decisions:** AI and two players on one device; no clock; no puzzles; Hint at levels 1–3 only; 5 AI levels; threefold repetition and the fifty-move rule applied automatically; letter notation (SAN). Undo is two plies against the AI and one between two players, unlimited, and **disabled after the game ends** (so the result panel has no "Take back"). No revive. `BoardLightCell` and `BoardDarkCell` are local named mixes in `:game:chess`; `:core:uikit` is unchanged. Display name: Chess.
5. **Presentation follows the canvas (2026-11-17).** `canvas/Chess.dc.html` and `canvas/ChessBoard.dc.html` are the presentation spec: turn tabs, the move strip, 44 dp actions (Undo, Hint and a ⋯ overflow with New game and Resign vs the AI; Undo, Flip and the overflow for two players), the level as the host bar's centre tab, the board details and the result panel anchored under the final board. Where the shared `ResultPanel` and `NewBestSequence` cannot draw the canvas panel, the shared components win (see `acceptance.md`).
6. **Calm board and dark-mode contrast (owner review, 2026-11-17).** These replace the straightedge (Signature element), the board-state list and the board colours in *Visual language* where they disagree, and the canvas board marks.
   - **Last move:** the newest ply only. Its from and to cells are tinted flat with Terracotta mixed into the cell: 22% on light squares, 30% on dark squares, in both themes. No line, arrowhead, origin dot or outline. The straightedge is gone; Black's reply no longer has a StoneGray/WarmSilver line.
   - **Hint:** the only line with an arrowhead: one 1.5 dp dashed rule (6/4) with an open head; the next tap clears it (as well as the move and the 2 s timer).
   - **Legal move:** a solid dot 18% of the cell across. **Capture:** a 1.5 dp ring 90% of the cell across, not corner wedges. No animation.
   - **3:1 on every cell a mark or piece sits on, both themes** (`ChessBoardColorsTest`, shared `contrastRatio`). This needed departures from the brief and the owner's prompt: the dot and capture ring are NearBlack at 60% (light) and Ivory at 50% (dark), not 25–35%, because 25% alpha reaches only about 1.6:1; marks (selection ticks, hint, drag outline) use Terracotta deepened with 40% NearBlack (#81442F) in light, since brand Terracotta is 2.0:1 on the light dark cell, and Terracotta lifted 15% toward Ivory (#D07A5D) in dark; Black's dark-mode fill is StoneGray lifted 30% toward WarmSilver (#93928A), since StoneGray is 2.8:1 on a tinted DarkSurface cell; the dark-mode check ring and hatch are Crimson lifted 30% toward Ivory (#CA6E6D), since Crimson is 2.2:1 on DarkSurface. The tint itself is a cell colour, about 1.3–1.5:1 against the plain cell, not a 3:1 mark.
   - **No replay on recreation:** a recreated board (Android recreates the Activity on a system theme change) shows the settled position; the last move, its popups and flecks play once per event.
7. **The move sheet is a score sheet (owner review, 2026-11-17).** "All moves" opens a large `ClaudeBottomSheet` to about 94% of the height with a fixed title and header row (`#`, White, Black) over rows that scroll inside, and it opens scrolled to the newest row. Tabular figures, fixed columns (the number column is 36 dp and grows with the type to 72 dp; White and Black share the rest), a 1 dp `outlineVariant` rule between rows and a `stateOverlay` zebra fill on every other row; the newest ply is semibold with a 3 dp Terracotta mark at the row's left edge. Entries are SAN with piece letters. At 200% type the three columns stay and entries wrap in their cell; only a cell under 72 dp falls back to one ply per line. Each row is one accessibility node read as "Move 12, White …, Black …". Departure: the column header is hidden from screen readers because each row already names both sides.

## Product

- **Working MiniApp ID:** `game.chess` (project `:game:chess`)
- **Proposed display name:** Chess. The name of a public-domain game, not of a reference app. Alternative: Folio Chess.
- **Scaffold:** `./gradlew createMiniApp -PminiAppId=game.chess -PminiAppName=Chess -PminiAppProfile=game`
- **Concept:** A calm ledger page with an 8×8 board pressed into it. The pieces are flat cut-paper silhouettes with a light bevel, so the board reads at a glance. Each move is ruled in ink with a straightedge arrow, and the move list fills the margin like a scorebook. The player plays an original offline AI or a friend on the same device.
- **Mood words:** Calm, Exact, Considered.

## Evidence and provenance

No external research ran in this session. The principle drawn from chess apps (label: inference) is: clear legal-move hints, a clean move list, a calm board. All piece shapes are original geometric paper cuts designed for this proposal. No piece font, set or board theme is copied.

**Owner override:** the rules core (board, move generation, SAN, FEN) is ported from kchesslib (Apache-2.0) with its upstream tests; see `game/chess/src/commonMain/kotlin/ge/yet/game/chess/engine/chesslib/LICENSE` and `NOTICE`. The AI search and evaluation are original Kotlin; no chess engine (for example Stockfish) is used, read or ported.

## Signature element: the straightedge

The last move is drawn as a thin ruled ink line from the origin cell's center to the target cell's center. It has a small tick at the origin and an open chevron at the target. A knight's move is drawn as two ruled segments with a right-angle corner, not a curve. The line is Terracotta at 70% for the player's or White's move, and StoneGray for the reply. Only the last two plies show.

It is new because it records the move as an ink rule on paper instead of tinting cells. It agrees with the family's ruled margins: the Block Blast rulers and the Falling Blocks metronome.

## Rules (FIDE Laws of Chess, play rules; engine spec)

**Board and setup:** 8×8 with files a–h and ranks 1–8. a1 is a dark cell. White pieces start on ranks 1–2, Black on 7–8, queens on their own color (d1, d8). White moves first.

**Moves.** A piece moves to an empty cell or captures an opponent piece on its target cell. No piece may move through another, except the knight.

- King: one cell in any direction.
- Queen: any distance on a rank, file or diagonal.
- Rook: any distance on a rank or file.
- Bishop: any distance on a diagonal.
- Knight: an L shape (2+1), jumping over pieces.
- Pawn:
  - It moves forward one to an empty cell, or two from its start rank if both cells are empty.
  - It captures one cell diagonally forward.
  - **En passant:** a pawn that has just made a two-cell advance past an enemy pawn's capture cell may be captured as if it had moved one. This is allowed only on the very next ply.
  - **Promotion:** a pawn reaching the last rank is replaced, in the same move, by a queen, rook, bishop or knight of its color, as the player chooses.

**Castling:** king and rook move together. The king moves two cells toward the rook, and the rook jumps to the cell the king crossed. It is legal only if all of these are true:

- neither piece has moved;
- all cells between them are empty;
- the king is not in check;
- the king does not cross or land on an attacked cell.

**Check and legality:** a move is legal only if it does not leave its own king attacked. Check is when the side to move has its king attacked.

**Game end:**
- **Checkmate:** in check with no legal move. The checking side wins.
- **Stalemate:** not in check and no legal move. Draw.
- **Threefold repetition:** the same position occurs for the third time with the same side to move, the same castling rights and the same en-passant possibility. Draw, applied automatically.
- **Fifty-move rule:** 50 moves by each side (100 plies) with no capture and no pawn move. Draw, applied automatically.
- **Insufficient material:** draw, applied automatically, when checkmate is impossible: K v K, K+B v K, K+N v K, or K+B v K+B with both bishops on the same color.
- **Resign:** in AI mode only, from the overflow action.

The app applies the claim-based FIDE draws (3-fold and 50-move) automatically. This is owner question 6.

**Notation:** standard algebraic (SAN) as shown in a move list: piece letter (K Q R B N, none for pawns), disambiguation by file, then rank, then both, `x` for a capture, the target cell, `=Q` for promotion, `O-O` or `O-O-O`, and the suffix `+` for check or `#` for mate. The move list uses figurines only if the owner prefers them. Letters are the default because screen readers say them.

**Engine tests to write:**
- perft node counts from the start position and from at least four published perft positions (the numbers are public facts; the positions are written from scratch);
- each special move;
- SAN round-trip;
- all draw rules;
- check legality with pinned pieces;
- FEN import and export, used for saving.

## Modes, undo and turn rules

- **Modes:** vs AI (choose your color: White, Black or random), and two players on one device.
- **Undo, vs AI:** Undo takes back the player's last move and the AI reply (two plies). It is unlimited. Pressing it while the AI thinks cancels the search and takes back the player's last ply. *(Override: no "Take back" after the game ends.)*
- **Undo, two players:** Undo takes back one ply. It is unlimited and asks for no confirmation. Undo is never offered after the game ends.
- **Two players on one device:** nothing rotates, on any device. A pressed tab beside the side to move and the move list show whose turn it is. *(Override: no face-to-face or tabletop layout.)*

## AI (original Kotlin, `:game:chess` only)

- **Search:** negamax alpha-beta with iterative deepening, move ordering (captures by MVV-LVA, killer moves, then the rest), and a quiescence search on captures. A transposition table keyed by the ported engine's Zobrist key (2^18 entries at Expert, smaller at lower levels; override 2–3).
- **Evaluation:** material plus original piece-square tables, a bishop pair bonus, passed pawns and king safety in the middlegame.
- **Threading:** the search runs on `Dispatchers.Default` in a session-scoped coroutine. It checks the time and `isActive` every 2048 nodes, and is cancelled on Undo, Back, hide and session teardown.

| Level | Name | Target behavior | Depth / noise | Max think |
|---|---|---|---|---|
| 1 | Novice | misses simple tactics; sometimes leaves pieces hanging | depth 1, ±250 cp eval noise, picks among top 4 | 150 ms |
| 2 | Casual | sees one-move captures; no plans | depth 2, ±120 cp, top 3 | 300 ms |
| 3 | Club | avoids blunders; basic tactics | depth 3 + quiescence, ±40 cp | 700 ms |
| 4 | Strong | two- or three-move combinations | iterative deepening, no noise | 1500 ms |
| 5 | Expert | best effort in its time budget | iterative deepening, full table | 3000 ms |

The AI waits at least 250 ms before its reply shows, so a move never appears in the same frame as the player's.

- **Thinking state:** the opponent's turn tab shows "Thinking" and a determinate ink bar that fills over the level's max think time. It is finite and has no loop. Input on the board is locked except selecting your own pieces to look at their legal moves.

## Screens and layout

*(Owner override 1 replaces the original multi-layout plan.)*

One layout on every device. The board is the primary content and is always square: the largest square that fits the viewport after the compact info strip is reserved. Cell size is `floor(boardSide / 8)`, so no cell has a fractional size; the board is centred.

- **Info strip, in order:** the opponent's row (turn tab, captured pieces, material +n); the board; the player's row; the move strip (the last 6 plies; a tap opens the full list in a `ClaudeBottomSheet`); the action row (Undo, Hint at levels 1–3, New game).
- **Placement:** on the viewport's long side. Portrait: the opponent row above the board, the rest below. Landscape: all of it, in the same order, in a column beside the board. This is a fit rule, not a second layout.
- **Orientation:** the player sits at the bottom (Black at the bottom when playing Black against the AI); in two-player mode White is at the bottom and nothing rotates.
- **Minimum cell:** 36 dp, so the board is at least 288 dp (302 dp with the coordinate margin). At large type the strip below the board scrolls instead of shrinking the board. Drag shows a lifted preview 56 dp above the finger and a dashed target cell; tap-tap always works.
- **No** hinge keep-out, foldable book, tabletop, iPhone Duo split or face-to-face mode.

## Visual language and tokens

| Item | Light | Dark |
|---|---|---|
| Page | Parchment | true black |
| Light cell `BoardLightCell` | Ivory #FAF9F5 | DarkSurface #30302E |
| Dark cell `BoardDarkCell` | mix 45% StoneGray + 55% WarmSand = #BCBBB2 | Dark150 #1E1E1C |
| White piece | Ivory fill, 2 dp NearBlack outline (single contour) | Ivory fill, 1.5 dp NearBlack outline |
| Black piece | NearBlack fill, 1.5 dp Ivory inner line inset 2 dp (double contour) | StoneGray fill, 1.5 dp NearBlack inner line (double contour) |

**Contrast:**
- Light mode: the outline (NearBlack) is ≥ 9:1 on both cells. The black fill is ≥ 9:1.
- Dark mode: the Ivory fill is 12.7:1 on DarkSurface and 16:1 on Dark150. The StoneGray fill is 3.7:1 on DarkSurface and 4.6:1 on Dark150.

**Second signal:** single contour (White) versus double contour (Black), plus fill lightness.

**Pieces:** original flat cuts with the bevel from `Bevel.kt`, drawn as Compose `Path`s in `ui/piece/PieceShapes.kt`:
- pawn: a disc on a short trapezoid;
- rook: a block with two square cut notches;
- knight: a folded paper head, two angled planes with a fold line;
- bishop: a tall drop with a diagonal slit;
- queen: a fan of three points on a base;
- king: a tall base with a cut cross slot.

Each piece is recognizable by its silhouette at 36 dp. The canvas board shows the shapes at 36 and 56 dp.

**Board states** (each has a shape signal):
- **Selected:** four Terracotta corner ticks inside the cell, and the piece lifts (scale 1.06, `liftedPieceShadow` in light, none in dark).
- **Legal move:** the `Dot` mark at 28% of the cell, in NearBlack at 35% (Ivory at 35% in dark).
- **Legal capture:** four corner wedges (triangles) on the target cell.
- **Last move:** the straightedge line, plus a `StateOverlay` on the origin and target cells.
- **Check:** the king's cell gets a Crimson 2 dp ring and diagonal hatch lines at 25%. Then a small S popup "+" by the king (tier S).
- **Drag preview:** the lifted piece 56 dp above the finger at scale 1.15, and the target cell outlined with a dashed line.
- **Illegal drop:** the piece returns along its path in 160 ms (`snap`) and the origin cell shakes ±2 dp once. The "blocked" sound plays.
- **Coordinates:** file letters and rank numbers are in the board margin in OliveGray `labelSmall` (sans 11). They never sit in the cells.

## Feedback and rewards

| Event | Tier / visual | Sound |
|---|---|---|
| Select | corner ticks in 80 ms (`tap`) | soft tick |
| Move | slide 160 ms (`snap`); the straightedge draws in 160 ms (`snap`) | wood thock |
| Capture | the captured piece flips flat and slides to the tray, 280 ms (`clear`); 8 flecks; tier S "+3" material change next to the tray, not on the board | thock + paper slap |
| Castle | king then rook, 160 ms each, 60 ms stagger | two thocks |
| Promotion | the piece lifts and turns (two 110 ms halves); tier M "=Q" by the cell | rising bell |
| Check | ring and hatch; tier S "+" | short alert, not the error sound |
| Checkmate | tier XL "Checkmate" anchored over the losing king and clamped to the board (8 dp inset); 24 flecks; board punch 6 dp; 900 ms (`combo` max) | resolved cadence |
| Draw | tier M "Draw", with the reason in the panel | soft two-chord |
| New best (AI level beaten for the first time) | `NewBestSequence` with the stamp "Level 3 beaten" | stamp |

## Promotion picker

An inline picker with four tiles (Q, R, B, N). It opens over the promotion cell, grows away from the board edge, and is clamped inside the board. Each tile is ≥ 48 dp with an accessible name ("Promote to queen"). Back or tapping outside cancels the move. *(Override: no face-to-face rotation. When the board is narrower than 4 × 48 dp the tiles form a 2 × 2 block instead of a `PaperDialog`, because `PaperDialog` has no four-choice form.)*

## Tutorial (wordless)

A three-step scene on a near-empty board:
1. Tap a knight: a spotlight on the knight and a finger tap.
2. Tap a dot: a finger moves to a legal dot.
3. Drag a rook to capture: the finger drags.

Each step ends on the real action. A skip button is available (`TutorialSkipButton`). It is shown on the first game only.

## Moments

- **Pause:** not needed. A host hide keeps the position, and the AI search is cancelled and restarts when the game is visible again.
- **Result:** `ResultPanel` with:
  - headline "Checkmate", "Stalemate", "Draw" or "Resigned";
  - score text such as "White wins", with "34 moves." leading the reason line (the display style cannot fit "White wins · 34 moves" on a phone);
  - primary "New game", secondary "Review", which closes the panel and shows the final board with the move list (read only);
  - supporting: the reason line and the hints used. *(Override: no "Take back"; undo is disabled after the game ends.)*
- **Error:** a corrupt save (bad FEN or SAN) falls back to a new game. A one-line non-blocking note shows in the move list area: "Saved game could not be read."

## Persistence

Save after every ply and at the end of the game:
- `game_snapshot`, versioned: start FEN, SAN move list, mode, AI level, player color, hints used and a resignation (no face-to-face flag: override 1);
- `ai_level_last`;
- `levels_beaten` (a set);
- `tutorial_seen`.

On launch, an unfinished game resumes at the same ply, with the last move line shown. If it was the AI's turn, the search restarts.

## Sound moments

| Role | Trigger | Source |
|---|---|---|
| Music | game open | Original "study at night" in D Dorian, 66 BPM: a game-owned felt-struck piano over swelling open-fifth pad dyads; no drums. The host's Music setting decides whether it plays |
| Intensity | position change | `intensity` control from `ChessTension`: low in the opening, higher as material leaves the board, a lift in check. It fades in a low felt pulse, then a high glint line |
| select | select a piece | game declaration: a barely audible felt touch |
| move | any move | game declaration: a weighted wooden piece set down (body thump, woody tock, small click), five seeded variants that never repeat back to back |
| capture | capture | game declaration: a second, lighter and higher wooden knock layered on the move |
| castle | castle | the move's family, lower, layered on the king's move |
| check | check | game declaration: a soft low bell on A3 with a sub-octave |
| blocked | illegal drop | game declaration: a dull, muted knock, quieter than a move |
| promote | promotion | game declaration: D4 struck, A4 blooming in |
| mate | checkmate | game declaration: a G4–A4–B4–D5 cadence over a low D bell |
| draw | draw | game declaration: two suspended chords (C–F–G, D–G–A) |
| stamp | new best | game declaration: a paper stamp on a desk |

## Accessibility

- Each cell has a content description: "e4, white knight" or "e4, empty". The state is appended: "selected", "legal move", "capture", "check", "last move from g1".
- Moves are announced politely: "White knight g1 to f3" ("Nf3").
- Select and move with tap-tap; no gesture is required.
- At 200% type, the move list wraps to one column and the board keeps its size. The material score uses `cappedScoreStyle`.

## Acceptance criteria

1. Perft matches at depth 1–4 from the start position and from the positions in the tests.
2. All draw rules and special moves are covered.
3. The AI never blocks the main thread: no frame over 32 ms during a search on a mid-range device.
4. Each level stays within its max think time.
5. Save and resume restore the same ply.
6. Pieces meet 3:1 on both cells in both modes.
7. Every board state has a shape signal.

## Open questions (with recommendations)

*All seven are decided by the owner overrides above: both modes, no clock, no puzzles, Hint at levels 1–3, 5 levels, automatic draws, letters.*

1. **Modes:** AI only, or AI and two players? *Recommend:* both. Two players costs little once the rules engine exists.
2. **Clock:** timed games? *Recommend:* not in v1. A clock adds a pause policy and fold rules. Plan it as v2 with a 10+0 and a 5+3 preset.
3. **Puzzles (mate in N):** *Recommend:* not in v1. If added, puzzles must be original or come from a public-domain source with a written licence.
4. **Hint action:** *Recommend:* yes, at levels 1–3 only. It shows the AI's best move as a dashed straightedge for 2 s, costs nothing, and is counted on the result.
5. **AI levels:** *Recommend:* 5, as above.
6. **Draw claims:** apply threefold and fifty-move automatically (app convention), or offer a "Claim draw" button (strict FIDE)? *Recommend:* automatic.
7. **Figurine notation:** letters or figurines in the move list? *Recommend:* letters.
