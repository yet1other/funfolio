# Checkers MiniApp Brief

**Date:** 2026-11-15
**Phase:** Implemented on `feat/game-checkers` (rules and AI ported from polish-draughts-java, Russian rules, full playable loop); maintainer review pending
**Shipping status:** NOT ALLOWLISTED
**Next decision:** Maintainer review and the owner's final catalog icon; then the allowlist entry
**Acceptance record:** [`acceptance.md`](acceptance.md)

## Owner overrides (2026-11-15)

These decisions override the sections below where they disagree.

1. **One full-screen board, no adaptive layout** (the same rule as Chess). Portrait follows the canvas phones: the opponent's row, the board (the full width less 6 dp a side), the player's row, the note line and the move strip from the top, with the action row pinned to the bottom. Landscape puts the same tabs, the note, the full move list and the actions in a panel beside the board. Cell size is `floor(boardSide / 8)`. No tablet, foldable, tabletop, hinge or face-to-face layouts; nothing rotates in two-player mode. The move strip shows the last move pairs; "All moves" opens the full list in a `ClaudeBottomSheet`.
2. **Rules and AI are ported, not written.** All nine classes of [polish-draughts-java](https://github.com/czlonkowski/polish-draughts-java) at `fa18e8c5132a2abdc71a620e5647af5aa4a142c9` (MIT) are translated one to one into Kotlin with its six test classes, behind one adapter, `CheckersRules`. Its `Engine` (alpha-beta, iterative deepening, time limit, cancellation) is the AI; no second AI is written.
3. **v1 product decisions:** Russian rules only, no rule-set picker (`Rules.BRAZILIAN` stays in the port, unused); a capture is confirmed automatically when only one completion is possible; the draw counts are the ported library's (threefold repetition; 15 moves each with only kings and no capture); 5 AI levels from the ported `Engine`; undo is two plies against the AI and one between two players, unlimited, and disabled after the game ends (no "Take back"); no revive; the cell tokens are local named mixes in `:game:checkers`; display name Checkers.
4. **Presentation follows the canvas (2026-11-17).** `canvas/Checkers.dc.html` and `canvas/CheckersBoard.dc.html` are the presentation spec: turn tabs with piece counts, the note line, 44 dp actions (Undo and one context action: Clear path while a path is built, Hint at levels 1–3, otherwise New game, with a ⋯ overflow for New game and Resign when the context action is not New game), the level as the host bar's centre tab, the two-layer king, the stitch path, the must-capture ring (no margin chevron; the margin is 16 dp) and the result panel anchored under the final board. Where the shared `ResultPanel` and `NewBestSequence` cannot draw the canvas panel, the shared components win (see `acceptance.md`).
5. **Calm board and dark-mode contrast (owner review, 2026-11-17).** These replace the sections below and the canvas board marks where they disagree.
   - **Last move:** its from and to cells are tinted flat with Terracotta mixed into the dark cell at 30%, in both themes, also while the move animates. The sewn thread at 40% no longer stays on the board (it was 1.7:1 on the dark-mode cell, hidden under the disc and missing during the run).
   - **Must-capture:** a thin 1.5 dp solid ring (not dashed); it pulses once only when a step is refused.
   - **Building a capture:** the dashed stitch, loops and knots stay while the path is built and while it runs; the next landings show only a thin solid knot ring (1.5 dp), with no faint lines to them.
   - **Legal step:** a solid dot 18% of the cell across (was 28%). No animation.
   - **Hint:** the only line with an arrowhead: one 1.5 dp dashed thread (6/4) through the path with an open head, no knots or loops; the next tap clears it.
   - **3:1 on the dark cell and the tinted dark cell, both themes** (`CheckersBoardColorsTest`, shared `contrastRatio`). Departures: the dot is NearBlack at 60% (light) and Ivory at 50% (dark), not 25%, which reaches only about 1.6:1; marks (selection, must-capture ring, knots, stitch, hint) use #81442F (Terracotta deepened 40% with NearBlack) in light and #D07A5D (Terracotta lifted 15% toward Ivory) in dark; Black's dark-mode fill is #93928A (StoneGray lifted 30% toward WarmSilver); the refused step is #852A29 in light and #CA6E6D in dark instead of Crimson.
   - **No replay on recreation:** a recreated board (Android recreates the Activity on a system theme change) shows the settled position instead of running the last capture again.
6. **The move sheet is a score sheet (owner review, 2026-11-17).** "All moves" opens a large `ClaudeBottomSheet` to about 94% of the height with a fixed title and header row (`#`, White, Black) over rows that scroll inside, and it opens scrolled to the newest row. Tabular figures, fixed columns (the number column is 36 dp and grows with the type to 72 dp; White and Black share the rest), a 1 dp `outlineVariant` rule between rows and a `stateOverlay` zebra fill on every other row; the newest ply is semibold with a 3 dp Terracotta mark at the row's left edge. Entries are board notation, `-` for a step and `:` for a capture (`c3:e5:g3`); a long capture may wrap after a colon. At 200% type the three columns stay and entries wrap in their cell; only a cell under 72 dp falls back to one ply per line. Each row is one accessibility node read as "Move 12, White …, Black …". Departure: the column header is hidden from screen readers because each row already names both sides.

## Product

- **Working MiniApp ID:** `game.checkers` (project `:game:checkers`)
- **Proposed display name:** Checkers (en). In locales where the game is called draughts or shashki, the localized name is used.
- **Scaffold:** `./gradlew createMiniApp -PminiAppId=game.checkers -PminiAppName=Checkers -PminiAppProfile=game`
- **Concept:** Paper discs on a pressed board, the pair to Chess. A capture is a stitched thread that the player draws through the board, landing by landing. The thread is sewn tight when the move is confirmed, and the jumped discs lift away one by one. The player plays an original offline AI or a friend on one device.
- **Mood words:** Friendly, Clear, Rhythmic.

## Evidence and provenance

No external research ran in this session. The principle drawn from draughts apps (label: inference) is: a clear mandatory capture and multi-jump paths. All art is original paper discs drawn in code.

**Owner override:** the rules and the AI are a Kotlin port of polish-draughts-java (MIT), checked by its own tests, including the comparison with pydraughts on the upstream sample of 633 Brazilian and 609 Russian positions; see `game/checkers/src/commonMain/kotlin/ge/yet/game/checkers/engine/draughts/LICENSE`.

## Rule sets: differences (owner chooses)

| Rule | Russian (shashki) | English (checkers) | International |
|---|---|---|---|
| Board | 8×8, 12 men each | 8×8, 12 men each | 10×10, 20 men each |
| Who starts | White | Black (dark) | White |
| Men move | one diagonal forward | one diagonal forward | one diagonal forward |
| Men capture backward | yes | no | yes |
| King moves | any distance on a diagonal (flying) | one cell, forward or back | flying |
| King capture | from a distance; lands on any empty cell beyond | short jump only | from a distance; lands on any empty cell beyond |
| Capture choice | any capture sequence (not the longest) | any capture sequence | the maximum number of pieces is mandatory |
| Promotion during a capture | becomes king at once and continues capturing as king | the move ends at promotion | promotes only if the move ends on the last rank |
| Draw rules (proposed) | threefold repetition; 15 moves each with kings only and no capture | threefold; 40 moves each with no capture and no man move | threefold; 25 moves each with kings only and no capture |

**Recommendation:** Russian for v1. It has flying kings and backward captures without the 10×10 board, so it fits phones. English is a cheap second option: the same engine with flags. International needs ≥ 36 dp × 10 = 360 dp of board.

## Rules (engine spec, Russian; other sets are flags)

- **Board:** play is on dark cells only. a1 is a dark cell at White's lower left. White men start on rows 1–3 and Black men on rows 6–8.
- **Turn:** each turn is one move, either a step or a capture sequence.
- **Mandatory capture:** if any capture exists for the side to move, that side must capture. When several of its pieces can capture, any of them may be chosen.
- **Capture:**
  - A man jumps an adjacent enemy piece diagonally, forward or backward, to the empty cell directly beyond.
  - A king jumps an enemy piece on its diagonal at any distance, if all cells between are empty, and lands on any empty cell beyond.
  - After each jump, if another jump is possible from the landing cell, it must continue.
  - The same piece cannot be jumped twice.
  - Captured pieces stay on the board until the sequence ends, and they block (the "Turkish strike" rule). Then all are removed at once.
- **Promotion:** a man that reaches the far row becomes a king. If it arrives during a capture and can capture again as a king, it continues as a king.
- **End:**
  - The side to move with no legal move (no pieces, or all blocked) loses.
  - Draw by threefold repetition of position and side to move.
  - Draw after 15 moves by each side with kings only, no capture and no man move.
  - Resign is available in AI mode.

**Engine tests to write:**
- forced capture;
- choosing among sequences;
- a king's long capture with several landing cells;
- Turkish strike blocking;
- promotion during a capture that continues;
- no legal move = loss;
- both draw rules;
- the English and International flags (backward capture off, short king, maximum-capture rule, promotion only at the end).

## Shared system with Chess (and differences)

| Chess item (7.2 items 9–13) | Checkers |
|---|---|
| Board, cell tokens, coordinates | Same tokens and margin coordinates. Only dark cells are interactive. Light cells get no content description beyond "not playable". |
| AI levels (5) | The same 5 names, mapped onto the ported engine's levels: Novice = BEGINNER (depth 1, 45% careless), Casual = NOVICE (depth 2, 18%), Club = INTERMEDIATE (depth 4), Strong = ADVANCED (depth 6), Expert = STRONG (depth 9). Max think 150 / 300 / 600 / 900 / 2500 ms is the engine's time limit. *(Override 2: the engine's depths replace the proposed ones.)* |
| Undo | The same rule: two plies vs AI, one ply between two players, unlimited, disabled after the game ends. A capture sequence is one ply. |
| Hint | As in Chess: levels 1–3 only, the engine's best move shown as a dashed thread for 2 s, counted on the result. |
| Two players | Nothing rotates, on any device *(override 1: no face-to-face or tabletop)*. |
| Promotion reward | Tier M (Chess uses tier M with a picker). Checkers has no picker: promotion is automatic. |
| Check signal | Not used. Its place is taken by the **must-capture** signal. |
| Large reward | Win: tier XL "Win" (the same timing as checkmate). |

## Signature element: the stitch path

A capture is a dashed thread drawn through the board. A small knot is drawn at each landing cell, and a short loop over each jumped piece.

- When the player selects a piece that must capture, every possible first landing shows a knot outline.
- Tapping a landing adds it to the thread, and the next landings appear.
- When the path is complete (no more jumps), the thread draws tight: the dashes join into a solid line in 160 ms (`snap`). Then the piece runs the path, one jump every 180 ms (`drop`), and each jumped disc lifts and slides off at the end.
- A drag along the path builds the same thread.

It is new because the multi-jump is drawn first and played second. It is different from the Chess straightedge: Chess rules a straight line after the move, Checkers sews a path before it. Both use the same ink and stroke weights.

## Visual language

- **Board:** the Chess cell tokens. Dark cells carry the play.
- **Men:** paper discs at 78% of the cell, with the bevel.
  - White side: Ivory with a 2 dp NearBlack outline (single contour).
  - Black side: NearBlack with an Ivory inner ring (double contour). In dark mode: StoneGray with a NearBlack inner ring.
- **King:** a second paper disc stacked 3 dp up and slightly smaller, plus the `Cross` mark on top. That is two signals besides color: a stacked layer and a mark.
- **Must-capture:** each piece that must capture gets a Terracotta dashed ring around its disc (6/4 dashes). Its cell shows the `Chevron` mark in the board margin row, pointing at it.
- **Selected:** corner ticks (same as Chess).
- **Legal step:** the `Dot` mark.
- **Landing (capture):** a knot outline (`Ring` mark, dashed).
- **Last move:** the sewn thread stays at 40% until the next move.

## Feedback

| Action | Feedback | Sound |
|---|---|---|
| Select | corner ticks, 80 ms | tick |
| Step | slide 160 ms (`snap`) | disc tap |
| Illegal step while a capture is mandatory | the disc nudges toward the target 4 dp and back (80 ms `tap` out, 160 ms `snap` back); the must-capture rings pulse once (scale 1.1, 220 ms `merge`) | the blocked tone |
| Add a landing | knot fills, 80 ms | thread pluck, rising one step per landing |
| Confirm the path | the thread tightens (160 ms), then each jump takes 180 ms (`drop`, in the 150–250 ms range) | a hop per jump |
| Capture removal | jumped discs lift and slide off in a 60 ms stagger, 280 ms each (`clear`); 8 flecks per disc (capped at 24 per event) | soft slaps |
| Multi-capture of 3+ | tier L "×3" at the final landing | rising cadence |
| Promotion | the second layer drops on (`drop`, 180 ms) and the cross stamps; tier M "King" | `PowerUp` soft |
| Win | tier XL "Win"; 24 flecks; punch 6 dp; 900 ms | `SuccessSweep` cadence |

## Layout

*(Owner override 1 replaces this section.)* One layout on every device, the same fit rule as Chess: the board is the largest square left after the info strip, which sits above and below the board in portrait and beside it in landscape. Cell size is `floor(boardSide / 8)`. The coordinate margin is 16 dp (owner override 4 removed the must-capture chevron); the board never drops below 8 × 36 dp cells for large type (the strip scrolls instead). 10 × 10 is not offered.

## Tutorial (wordless)

1. Tap a man, then tap a dot.
2. A capture is mandatory: the dashed ring pulses on the capturing piece and the finger taps the landing knot.
3. A double jump: the finger taps two knots, and the thread tightens.

Skip is available.

## Moments, persistence, states

- **Result:** `ResultPanel` with headline "Win", "Loss" or "Draw", the winning side (or "Draw") as the score line and "28 moves. <reason>" below it (the display style cannot fit "Black · 28 moves" on a phone). New game / Review; no Take back (override 3).
- **Persistence:** save after every move:
  - `game_snapshot`, versioned: rule set, positions, side to move, history as moves (for undo and repetition), mode, AI level, color;
  - `levels_beaten`, `tutorial_seen`, and `ai_level_last` (as in Chess). `rule_set_last` is not stored: v1 has only Russian rules.
- **Resume:** the same position. A half-built capture path is not saved; the player re-selects.
- **Errors:** a corrupt save starts a new game, with the Chess one-line note.
- **Loading:** none. The AI "Thinking" tab is the same as in Chess.

## Sound moments

| Role | Trigger | Source |
|---|---|---|
| Music | open | Original "summer porch" in G Mixolydian, 88 BPM: a game-owned wooden marimba over a walking bass, swung eighths, no kick drum |
| Intensity | position change | `intensity` control from `CheckersTension`: calm on a full board, higher with few discs, a lift while a capture waits. It fades in off-beat plucked stabs, then a soft wood tick |
| select | select | game declaration: a barely audible touch on a disc's rim |
| step | step | game declaration: a flat wooden disc set down, brighter and flatter than Chess, five seeded variants that never repeat back to back |
| landing | each knot added | game declaration: a wooden mallet note, F4 then +2 semitones per landing |
| hop | each jump during playback | the step's family, lighter and higher |
| blocked | illegal / must capture | game declaration: a dull, very short muted knock |
| king | promotion | game declaration: G4 struck, D5 blooming in |
| win | win | game declaration: a G4–A4–B4–D5–G5 mallet cadence |
| loss | loss | game declaration: a calm D5–C5–A4–G4 mallet cadence |
| draw | draw | game declaration: two suspended chords (F–G–C, G–A–D) |
| stamp | new best | game declaration: a paper stamp on a desk |

## Accessibility

- Each cell has a content description: "c3, white man", "d4, black king, must capture", "e5, landing 2".
- Capture paths can be built with tap-tap. A screen reader announces each landing ("landing 2 of 3 possible").
- 200% type is handled as in Chess.

## Open questions (with recommendations)

*Decided by the owner overrides: Russian only; no 10×10; the ported library's draw counts; auto-confirm when only one completion is left.*

1. **Rule sets in v1:** *Recommend:* Russian only, with English as a fast follow (the engine flags exist). If more than one ships, use a rule-set picker on the new-game sheet (segmented control: Russian / English / International), with each choice's rules summarized in two lines.
2. **10×10 on a phone:** *Recommend:* not on phones in portrait below 360 dp of board width. The minimum cell is 34 dp.
3. **Draw rules:** confirm the proposed draw counts for each set (they differ by federation).
4. **Move confirmation:** auto-confirm when the thread has only one possible completion? *Recommend:* yes. The player confirms only when there is a real branch.
