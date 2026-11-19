# Backgammon MiniApp Brief

**Date:** 2026-11-18
**Phase:** Design proposal (canvas "Funfolio Table Games"); owner review pending
**Shipping status:** Allowlisted by the owner on 2026-11-18
**Next decision:** The owner confirms the v1 scope: no doubling cube and no match play.

## Owner overrides (2026-11-18)

These decisions override the sections below where they disagree. The full
evidence is in [`engine-decision.md`](engine-decision.md).

1. **Rules are ported, not written.** The rules engine is ported from
   [wildbg](https://github.com/carsten-wenderdel/wildbg) at
   `d000b0e3c9b143640636882a657f27e67c89361f` into
   `ge.yet.game.backgammon.engine.wildbg`, together with its upstream tests.
   wildbg is dual-licensed Apache-2.0 OR MIT, and Funfolio uses it under
   **Apache-2.0**, as for Chess. Original code wraps the port in
   `BackgammonRules`: per-die legality, the opening roll, turn flow and the
   dice RNG.
2. **Levels 4–5 use the wildbg networks.** The networks are the CC0 contact
   net #21 and race net #22 from
   [wildbg-training](https://github.com/carsten-wenderdel/wildbg-training)
   at `3c9f2655bd7ca26e4991af24732004a2a425a061`. They run on an original
   Kotlin forward pass (`MlpEvaluator`); the ONNX runtime is not used.
3. **Level mapping:**
   - levels 1–3 are original Kotlin, as in the AI table below;
   - level 4 is the network rating of every full play;
   - level 5 is level 4 plus the opponent's reply averaged over the 21
     rolls for the top plays;
   - the race network replaces the "race table".

   The mapping is final only after the think-time benchmark passes
   (`engine-decision.md`, R3).
4. **Weights are stored as float16** (about 0.74 MB in total), provided
   the golden test against upstream wildbg holds an equity tolerance of
   ≤ 0.005. If it does not, they are stored as float32.
5. The sections "Evidence and provenance", "Rules → Engine help" and "AI"
   below no longer say that no permissive engine fits, or that the whole
   AI is original.

The owner rules from Chess and Checkers apply here:
- one full-screen table, stacked from the top;
- a flat last-move tint;
- light and dark mode with written contrast;
- the shared components.

The canvas files `Backgammon.dc.html` and `BackgammonBoard.dc.html` are the presentation spec. Mock pixels are dp at the smallest supported viewport, 300 dp wide; every size below that depends on width says how it grows.

## Product

- **MiniApp ID:** `game.backgammon`; project `:game:backgammon`; resource prefix `backgammon_`.
- **Display name:** Backgammon.
- **Scaffold:** `./gradlew createMiniApp -PminiAppId=game.backgammon -PminiAppName=Backgammon -PminiAppProfile=game`
- **Concept:** The board is a sheet of paper whose 24 points are folded, not painted. Each point is a triangle with a crease down its middle, one half lit and one half in shade. The checkers are the Chess and Checkers paper discs. Dice are small paper cubes.
- **Mood words:** Warm, Tactile, Patient.
- **v1 scope:** single games, against the AI (levels 1–5) or two players on one device. No doubling cube and no match play (open question 1).

## Evidence and provenance

The engine research is in `engine-decision.md`: 15 candidates were screened, and wildbg was chosen for the rules and for the level 4–5 AI. The rules come from public sources, listed under Rules. All art is original geometry drawn in Compose. Nothing copies the look of a commercial backgammon app (no wood-grain board, no felt, no casino trim).

## Signature element: the folded points

Each point is drawn as a folded paper triangle:
- the base sits on the board's outer edge and the apex points to the centre spine;
- a 1 dp crease runs from the base midpoint to the apex;
- the half on the light side keeps the point colour, and the other half takes a `BevelShade` overlay (NearBlack at 18%) in light mode or `edgeLight` (Ivory at 6%) in dark mode.

Points alternate `BgPointA` and `BgPointB`. Nothing animates.

**Why it is new:** backgammon boards paint flat or wood triangles. Here the point is a fold, so the board reads as pressed paper. It agrees with the Fruit Merge crease and the paper pieces of Chess and Checkers.

## Rules

**Public sources:**
- the rules page of the US Backgammon Federation (usbgf.org, "How to play");
- the rules at bkgm.com (`/rules.html`).

**Engine help:** *(Owner override 1.)* Port the wildbg rules engine, as `engine-decision.md` describes. Do not read or port GPL backgammon code; GNU Backgammon is GPL.

**Setup:**
- 24 points; each side has 15 checkers.
- White moves from point 24 toward point 1, and its home board is points 1–6. Black uses the mirror numbering.
- White starts with 2 on 24, 5 on 13, 3 on 8 and 5 on 6. Black has the same on its own numbering (2 on White's 1, 5 on 12, 3 on 17, 5 on 19).

**Start:** each side rolls one die, and the higher die moves first using both dice. On a tie, both reroll.

**Moves:**
- Each die moves one checker that many points forward, to a point that is open. A point is open when it is empty, holds the mover's own checkers, or holds exactly one opponent checker (a blot).
- Landing on a blot hits it: the blot goes to the bar.
- **Doubles:** a double plays four moves of that number.

**Use both dice:** if both dice can be played, both must be played. If only one can be played, play it; and if either one (but not both) can be played, the larger must be played.

**Bar:** a side with checkers on the bar must enter them all, into the opponent's home board, before it moves any other checker. The entry point for a die of n is point 25 − n for White and n for Black.

**Bearing off:**
- Bearing off is allowed only when all 15 of the side's checkers are in its home board.
- A die of n bears off a checker from point n.
- If point n is empty and no checker sits on a higher point, the die may bear off from the highest occupied point.
- A higher die may also move a checker inside the home board.

**No legal move:** when no die can be played, the turn passes ("No legal move", see Moments).

**Game end and score:** the first side to bear off all 15 wins.
- **Single:** the loser has borne off at least one checker. 1 point.
- **Gammon:** the loser has borne off none. 2 points.
- **Backgammon:** the loser has borne off none and still has a checker on the bar or in the winner's home board. 3 points.

The points are shown on the result. Without match play they do not add up.

**Engine tests to write:**
- move generation for each die and for doubles;
- the both-dice and higher-die rule;
- entry from the bar, including a fully closed board;
- bear-off with an empty point;
- hit and re-entry;
- single, gammon and backgammon scoring;
- a pip count of 167 at the start;
- the no-legal-move pass.

## Modes, undo and turn rules

- **Modes:** against the AI (you choose White, Black or Random), or two players on one device. Nothing rotates in two-player mode.
- **A turn:**
  1. Roll.
  2. Move checkers one die at a time.
  3. Done. Done is the primary action once every playable die is used. The turn does not end until Done is tapped, so a part of the turn can be undone.
- **Undo:** takes back the last checker move of the current turn, one die at a time, without limit until Done.
  - After Done, Undo is disabled for that turn, in both modes.
  - Undo is disabled after the game ends, so the result panel has no "Take back".
- **AI turn:** the AI rolls, waits 400 ms, then plays its moves one by one, 420 ms apart (a 260 ms move plus a 160 ms pause).
- **Hint** (levels 1–3 only): one line with an arrowhead from the checker to its target, showing the AI's best next single move (Visual language). The next tap clears it.

## AI (original Kotlin)

*(Owner overrides 2 and 3: levels 1–3 use the original evaluation below; levels 4–5 use the ported wildbg evaluator and its CC0 networks.)*

The AI for levels 1–3 is an evaluation over the features below:
- pip count;
- blots in reach (counted over the 36 rolls);
- made points;
- primes;
- anchors;
- checkers on the bar;
- home-board points;
- race / contact phase.

Its weights are original.

| Level | Name | What it does | Max think |
|---|---|---|---|
| 1 | Novice | Random legal play, but takes a direct bear-off when one exists | 100 ms |
| 2 | Casual | Greedy: prefers hitting, making a point, then safety | 200 ms |
| 3 | Club | 1-ply: evaluates each full play and picks the best | 400 ms |
| 4 | Strong | 1-ply + the opponent's reply averaged over all 21 rolls, using the top 6 plays | 900 ms |
| 5 | Expert | Level 4, plus a race table for bear-off and a running-game evaluation | 1500 ms |

The search runs on `Dispatchers.Default` in a session coroutine, and is cancelled on Undo, Back, hide and teardown.

## Screens and layout

**Portrait.** The rows are stacked from the top, with leftover height below. The board uses the full width less 6 dp on each side, so `B = W − 12`.

| Row | Height | Content |
|---|---|---|
| Opponent row | 34 dp | Turn tab ("Black · AI", Terracotta when it is that side's turn); pip count "Pips 167"; borne-off count |
| Black tray | 20 dp | Black's borne-off checkers as slabs; the tray is the bear-off target for Black |
| Board | `12 × p + 28` | Vertical board (below) |
| White tray | 20 dp | White's borne-off slabs |
| Player row | 52 dp | Turn tab "You · White", the dice (36 dp each), pip count |
| Action row | 52 dp | Undo (44 × 44 dp), primary Roll / Done (44 dp tall, the rest of the width), ⋯ overflow (44 × 44 dp: New game, Resign) |

**Vertical board.** In portrait the standard board is turned 90°:
- left column: points 13–18 at the top, 19–24 at the bottom;
- right column: points 12–7 at the top, 6–1 at the bottom;
- point 1 is the bottom-right row.

White runs up the left column, across the top and down the right column, then bears off into the tray below the board. The bar is a 28 dp band across both columns between the halves.

Sizes:
- Point row height `p = clamp(floor((H − 178 − 28) / 12), 28, 40)`. At H = 568, `p = 30`.
- Column width `B / 2` (144 dp at W = 300).
- Checker diameter `d = p − 2` (28 dp at W = 300).
- Up to `floor((B / 2) / d)` checkers show per point (5 at W = 300).

**Stacks over 5:** the fifth checker shows the total count, a tabular figure at `round(d × 0.46)` sp in semibold. Ink is NearBlack on a White checker, Ivory on a light-mode Black checker, and NearBlack on a dark-mode Black checker.

**Touch:**
- The hit area of a point is its whole row, `B / 2 × p` dp (144 × 30 at W = 300). It is under 44 dp tall, so the game also takes tap-tap (select, then tap a ring) and drag, and a tap resolves to the nearest point centre.
- Bar and tray hit areas are 44 dp tall where they are targets: the tray hit area grows 12 dp into the empty space above or below.

**Landscape (fit rule):**
- The board is horizontal at its standard orientation, with height `H − 12` and width `round(height × 1.25)`.
- The same rows (tabs, trays, dice, actions) stack in a panel beside it that fills the remaining width.
- There is no other layout: no tablet, foldable, tabletop or hinge design.

**Host bar:** the centre tab shows the mode, "Club · level 3" or "Two players". Nothing about level or mode is in the viewport.

## Visual language and tokens

All tokens are local, in `:game:backgammon` `ui/board/BackgammonColors.kt`. `:core:uikit` is unchanged.

| Token | Light | Dark |
|---|---|---|
| `BgField` (between points, trays) | Ivory #FAF9F5 | Dark150 #1E1E1C |
| `BgPointA` | WarmSand #E8E6DC | DarkSurface #30302E |
| `BgPointB`, bar | 45% StoneGray into WarmSand, #BCBBB2 | Dark400 #3A3A38 |
| Last-move tint | 22% Terracotta into the surface: Field #EFD8CE, A #E1C9BA, B #BFA899 | 30% Terracotta into the surface: Field #513327, A #5E4034, B #65473B |
| White checker | Ivory fill, 2 dp NearBlack outline, `Dot` mark NearBlack 60% | Ivory fill, 1.5 dp NearBlack outline, `Dot` mark NearBlack 60% |
| Black checker | NearBlack fill, `Ring` mark Ivory 55% (inner ring at 0.36 d, 1.5 dp) | `BgBlackDark` = 60% WarmSilver into StoneGray, #A09E96; `Ring` mark NearBlack |
| Marks (rings, ticks, hint) | `MarkInkLight` = 40% NearBlack into Terracotta, #81442F | `BgMarkDark` = 40% Ivory into Terracotta, #DDA08A |
| Refused (illegal) | `RefusedLight` = 30% NearBlack into Crimson, #852A29 | `RefusedDark` = 30% Ivory into Crimson, #CA6E6D |
| Crease and shade | NearBlack 18% half-point overlay, 1 dp crease line | Ivory 6% (`edgeLight`), 1 dp |
| Dice | Ivory, 1 dp OliveGray outline, NearBlack pips; used die RingWarm #D1CFC5 with a 2 dp NearBlack `Slash` | The same (the dice are paper), no outline |

**Why not the Chess dark mark ink #D07A5D:** it reaches only 2.63:1 on a tinted Dark400 point. #DDA08A reaches 3.76:1.

**Contrast** (shared `contrastRatio`; write it as `BackgammonColorsTest`):

| Pair | Ratio |
|---|---|
| NearBlack outline or fill on Field / A / B | 17.50 / 14.73 / 9.56 |
| NearBlack on tinted Field / A / B | 13.50 / 11.64 / 8.14 |
| Ivory checker on dark Field / A / B | 15.85 / 12.55 / 10.82 |
| Ivory checker on dark tinted Field / A / B | 10.76 / 8.82 / 7.92 |
| `BgBlackDark` on dark Field / A / B | 6.22 / 4.93 / 4.25 |
| `BgBlackDark` on dark tinted Field / A / B | 4.22 / 3.46 / 3.11 |
| `MarkInkLight` on Field / A / B | 7.12 / 5.99 / 3.89 |
| `MarkInkLight` on tinted Field / A / B | 5.49 / 4.74 / 3.31 |
| `BgMarkDark` on dark Field / A / B | 7.53 / 5.96 / 5.14 |
| `BgMarkDark` on dark tinted Field / A / B | 5.11 / 4.19 / 3.76 |
| Dot mark NearBlack 60% on Ivory | ≥ 4.5 (45% gives only 2.96, so 60% is required) |
| Ring mark Ivory 55% on NearBlack | 5.91 |
| Ring mark NearBlack on `BgBlackDark` | 6.87 |
| Count text: NearBlack on Ivory · Ivory on NearBlack · NearBlack on `BgBlackDark` | 17.50 · 17.50 · 6.87 |
| Dice pips: NearBlack on Ivory · on RingWarm (used) | 17.50 · 11.80 |
| Refused: `RefusedLight` on B / Field | 4.61 / 8.44 |
| Refused: `RefusedDark` on dark B / Field | 3.24 / 4.74 |
| Row text: NearBlack on Parchment · OliveGray on Parchment | 16.72 · 5.98 |
| Row text (dark): Ivory on black · WarmSilver on black | 19.93 · 9.44 |

The sides differ by fill (light versus dark) and by mark: White has the `Dot`, Black has the `Ring`.

**Board marks (calm board):**
- **Selected checker:** the top checker lifts (scale 1.06, `snap` 160 ms), and four 2 dp mark-ink corner ticks frame it.
- **Legal target:** a thin 1.5 dp mark-ink ring of diameter d at the slot where the checker would land. A bear-off target is a 1.5 dp ring rounded rectangle around the tray. No animation.
- **Last move:** the from and to points (and the bar or tray when used) of the opponent's last turn are tinted flat. The tint clears at your first move.
- **Hint:** the only arrow. One 1.5 dp dashed line (6/4) with an open head, from the checker to the target, in mark ink. The next tap clears it.
- **Bar checkers:** centred in the bar band, White on the right half and Black on the left half.
- **Tray slabs:** each borne-off checker is a 6 × 16 dp slab (xs corners) in its side's fill and outline, packed 2 dp apart. A count shows at 15.
- No shadow on true black; light mode uses `liftedPieceShadow` only while a checker is lifted.

## Feedback and rewards

| Event | Visual | Motion (`MotionTokens`, reduced) | Tier |
|---|---|---|---|
| Roll | dice tumble: 3 face swaps 60 ms apart, then land | `drop` 180 ms; reduced: instant faces | — |
| Select | lift + ticks | `snap` 160; reduced: instant | — |
| Move | the checker slides point to point | `snap` 160 per point step, `drop` 180 on landing; reduced: fade 120 | — |
| Hit | the blot flips to the bar | `clear` 280; reduced: fade 150 | S "Hit" at the bar |
| Enter from the bar | slide in | `snap` 160 | — |
| Bear off | the checker turns to a slab in the tray | `drop` 180; reduced: fade 120 | — |
| Illegal drop | the checker returns; the target point pulses once (scale 1.04, `RefusedLight`/`RefusedDark` ring) | `snap` 160 + `merge` 220 once; reduced: instant return | — |
| No legal move | both dice get the `Slash`; the dice pulse once | `merge` 220 once | — |
| Win | the last checker lands in the tray | `combo` 600 ms; reduced: fade 150 | L "Win" |
| Gammon / Backgammon | 24 flecks, board punch 6 dp | `combo` 900 ms; reduced: fade 150, no punch | XL "Gammon" / "Backgammon" |

All popups go through `PopupPlacer`, with an 8 dp board inset. "Hit" anchors on the bar band, and "Win" anchors on the winner's tray.

## Tutorial (wordless)

`TutorialOverlayScaffold` with two spotlights:
1. The Roll button, and the finger taps it.
2. A checker on 24 and its ring on 18. The finger drags 24 → 18 along the column.

The overlay ends on the real action. `TutorialSkipButton` is bottom-end, 44 dp. It is shown on the first game only.

## Moments

- **New-game sheet** (`ClaudeBottomSheet`):
  - Mode: segmented "vs AI" / "Two players".
  - Level: 5 chips, 44 dp tall, labelled Novice … Expert, shown for AI only.
  - Your colour: White / Black / Random.
  - Primary: "Start".
- **No legal move:** the player row's text (where the pip count sits) reads "No legal move" in the refused colour, semibold, and the dice slash.
  - Your own turn passes after 1500 ms, or on Done.
  - The AI passes after 900 ms.
- **Result:** `ResultPanel`, `placement = ResultPanelPlacement.OverBoard`, `score = null`.
  - headline "You win" / "Black wins";
  - `detail` "Gammon · 2 points" or "Single game · 1 point";
  - primary "New game";
  - secondary actions "Change level" and "Review" in one row. Review closes the panel and leaves the board read-only.
  - The first win at a level runs the stamp-only `NewBestSequence(stampLabel = "Level 3 beaten", stampStyle = NewBestStampStyle.Outlined)`.
- **Resign:** confirmed in `PaperDialog`. The loser gets a single game.

## Persistence

Save the versioned `game_snapshot` after every checker move and every roll:
- the 26 slot counts (24 points, the bar, borne off) for each side;
- the dice and the used dice;
- the side to move;
- the moves made this turn (for Undo);
- the seeded dice RNG state;
- mode, level and colour.

Also save `levels_beaten` and `tutorial_seen`.

On resume, the same position and dice come back. A recreated board shows the settled position and does not replay the last move.

## Sound moments

All sounds are procedural and original: `audio/BackgammonProgram.kt`, behind the unchanged `BackgammonAudioPlayer` seam. No preset fitted (the engine cuts a music note at its slot, so `SoftPad` and `GlassBell` click), so every voice is game-owned and fades to silence inside its slot.

- **Table music:** "A courtyard at dusk". A Phrygian dominant (A B♭ C♯ D E F G) at 76 BPM, no drum kit and no kick.
  - A plucked, fretless-lute voice plays four original four-bar phrases: a call, an answer that falls B♭ to A, a low reflection and a sparse coda. The 42-bar arrangement repeats them with seeded degradation, late-only humanized timing and silent bars.
  - A slow A–E drone swells and fades every two bars (18-bar cycle; one pair moves to B♭–F, D–A or G–D).
  - The `tension` control (`BackgammonTension`: a checker on the bar, blots in reach, a close race) adds a soft frame-drum tap (16-bar cycle, gain `t² × 0.5`) and then a high hammered-dulcimer line (20-bar cycle, gain `t³ × 0.26`). The pluck and drone also rise a little. The four cycles line up only after hours.
  - **While the AI thinks** (`onAiThinking`), the `presence` control fades in eight 30 ms steps: the frame drum and the dulcimer drop out, the pluck softens to 60 % and the drone carries on. The store restores it when the AI stops, is cancelled, or the session is shown again.
- **Dice roll:** eight seeded variants, never the same twice in a row. A cup rattle of seeded partials for about 0.2 s, then two dice (two partial combs with delayed attacks) click on the felt three to five times, closer and softer as they settle.
- **Checker move:** a wooden disc slid onto paper and set down, a low thock (116 → 94 Hz body, paper noise); five seeded variants, never the same twice in a row. Lower and rounder than the Checkers step.
- **Select:** a very quiet felt touch.
- **Hit:** a brighter, harder knock, then a short paper slap.
- **Enter:** the move, 15% higher.
- **Bear off:** a soft slide into the tray, rising 150 → 205 Hz.
- **Illegal:** a dull, very short muted knock, well under a move.
- **No legal move:** one low felt tap.
- **Win:** the pluck voice rolls C♯4, E4, A4. A **gammon** rolls A3 to A4, then a bell on E5; a **backgammon** rolls E3 to A4, then a larger bell on A5 with its lower octave.
- **Loss:** the same voice falls D4, C♯4, B♭3, A3.
- **New best:** a felt-and-paper stamp.

The mix keeps a move at least 8 dB over the loudest music, and every SFX peak under 0.6 (the SFX limiter is at 0.9). `BackgammonAudioTest` checks these acoustically; `BackgammonAudioPreviewTest` writes listening WAVs when `FUNFOLIO_AUDIO_PREVIEW_DIR` is set.

## Accessibility

- Each point is one node: "Point 13, 3 white checkers", "Point 6, empty", "Point 5, 1 black checker, last move", "Point 18, legal target".
- The bar is "Bar, 1 white checker". Trays are "White borne off, 4". Dice are "Dice 5 and 3, 3 used".
- Moves are announced politely: "White 24 to 18".
- Tap-tap works everywhere; no gesture is required.
- At 200% type, the row texts wrap and the board keeps its size.

## Acceptance criteria

1. Every rule test above passes.
2. Every contrast pair in the table passes in `BackgammonColorsTest`.
3. The AI stays within its max think time and never blocks the main thread.
4. Undo works per die until Done.
5. Save and resume restore the same dice and position.
6. Light and dark phones match the canvas.

## Open questions (with recommendations)

1. **Doubling cube and match play in v1?** *Recommend:* no. Single games only; the cube and match play to 5 or 7 come in v2.
2. **Must Done be tapped, or does the turn end by itself after the last die?** *Recommend:* tap Done. That keeps partial Undo, and the AI is never delayed.
3. **Hint at levels 1–3 only (as Chess)?** *Recommend:* yes.
4. **Point rows are 30 dp tall at 300 dp width, under the 44 dp target.** *Recommend:* accept, with tap-tap and nearest-point resolution, as Chess accepted 36 dp cells.
