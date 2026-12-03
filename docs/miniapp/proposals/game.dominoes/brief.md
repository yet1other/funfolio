# Dominoes MiniApp Brief

**Date:** 2026-11-18
**Phase:** Design proposal (canvas "Funfolio Table Games"); owner review pending
**Shipping status:** Allowlisted by the owner on 2026-11-19
**Next decision:** The owner confirms that v1 has AI opponents only (no two players on one device).

The owner rules from Chess and Checkers apply here:
- one full-screen table, stacked from the top;
- a flat last-move tint;
- light and dark mode with written contrast;
- the shared components.

The canvas files `Dominoes.dc.html` and `DominoesTable.dc.html` are the presentation spec. Mock pixels are dp at the smallest supported viewport, 300 dp wide.

## Product

- **MiniApp ID:** `game.dominoes`; project `:game:dominoes`; resource prefix `dominoes_`.
- **Display name:** Dominoes.
- **Scaffold:** `./gradlew createMiniApp -PminiAppId=game.dominoes -PminiAppName=Dominoes -PminiAppProfile=game`
- **Concept:** Ivory paper tiles with pressed pips on a calm mat. The line of play snakes across the mat. Each player's run to 100 points is kept on a ruled rail at the top margin.
- **Mood words:** Sociable, Steady, Clear.
- **v1 scope:** the Draw game with the double-six set (28 tiles), to 100 points, against 1–3 AI players.

## Evidence and provenance

No external research ran in this session. The rules come from the public sources listed under Rules. All art is original: paper tiles drawn with the `drawMarkedPiece` tile style (`Bevel.kt`: xs corners, a 2 dp Ivory 30% top edge and a 2 dp NearBlack 18% bottom edge). No bar or pub look.

## Signature element: the tally rail

The tally rail is a 28 dp ruled margin under the opponent row, running the full board width.

- **Ticks:** every 5 points (1 dp tall by 6 dp), every 25 points a 10 dp tick with its numeral (`labelSmall`), and a doubled tick at 100.
- **Markers:** each player is a 16 dp disc riding the rail at its score, carrying that player's `PieceMark`:
  - you: `Dot`;
  - opponents: `Bar`, `Ring` and `Cross`.
- **Movement:** after a round, the winner's marker moves along the rail (`combo` 600 ms).
- **Ties:** markers at the same score stack 6 dp apart vertically.

**Why it is new:** domino apps show the match score as numbers. Here the race to 100 is a ruled margin you can read at a glance. It agrees with the Block Blast rulers and the Falling Blocks metronome. The numbers stay in the seat plates.

## Rules

**Public sources:**
- pagat.com, "Draw Game" in the Dominoes section (`pagat.com/tile/wdom/`);
- the Wikipedia article "Dominoes", section "Draw game".

**Engine help:** none needed. The rules are small; write them as original Kotlin.

**Set and deal:**
- 28 tiles, each `a|b` with 0 ≤ a ≤ b ≤ 6.
- Shuffle with a seeded RNG.
- With 2 players, each draws 7 tiles. With 3 or 4 players, each draws 5. The rest is the boneyard.

**Seat order:** you, then clockwise: Left, Top, Right (2 players: you and Top; 3 players: you, Left, Right).

**Lead:**
- **Round 1:** the holder of the highest double leads it. If no one holds a double, the holder of the highest pip total leads that tile (ties: the tile with the higher single end).
- **Later rounds:** the previous round's winner leads any tile. After a tied block, the previous leader's next seat leads.

**Play:**
- On your turn, place one tile that matches the pip value of one of the two open ends. The matching halves touch.
- A double is placed crosswise and is still one end (no spinner).
- If both ends match, you choose the end.

**Draw:** if you cannot play, draw one tile from the boneyard at a time until you can play, then play. If the boneyard is empty and you cannot play, you pass.

**Round end:**
- **Domino:** a player empties their hand and scores the sum of all pips left in the opponents' hands.
- **Block:** no one can play and the boneyard is empty. The player with the lowest pip total scores the sum of all opponents' pips. If two or more players tie for lowest, no one scores.

**Match end:** after a round, the player at 100 or more wins. If more than one player is at 100 or more, the higher score wins. An exact tie plays another round.

**Engine tests to write:**
- the deal sizes;
- the lead rule (highest double, else highest tile);
- end matching, including doubles;
- the draw-until-playable loop;
- the pass;
- domino scoring;
- block scoring and the tie;
- the match end and the tie;
- seeded determinism.

## Modes, undo and turn rules

- **Modes:** you against 1, 2 or 3 AI players. Two players on one device are not offered, because each hand must stay hidden (open question 1).
- **Undo:** none. A play reveals hidden information to the AI, and the AI replies at once (open question 2).
- **Your turn:**
  1. Tap a hand tile (it lifts and shows its legal ends), then tap a ringed end. Or drag the tile onto a ringed end.
  2. If only one end is legal, a second tap on the selected tile plays it there.
- **Can't play:** Draw becomes the primary action. Each tap draws one tile. When the boneyard is empty, Pass becomes the primary action.
- **AI turns:**
  - each AI plays after 500 ms (the seat shows "Thinking", see AI);
  - plays are animated one by one;
  - AI draws are shown as face-down tiles that slide to its seat, 180 ms each.

## AI (original Kotlin)

| Level | Name | What it does | Max think |
|---|---|---|---|
| 1 | Novice | Random legal tile | 100 ms |
| 2 | Casual | Plays its heaviest tile | 150 ms |
| 3 | Club | Heaviest tile, but keeps a spread of suits in hand and prefers doubles early | 250 ms |
| 4 | Strong | Level 3, plus tracking of suits each opponent could not play, to block them | 400 ms |
| 5 | Expert | Monte Carlo: 200 deals of the hidden tiles consistent with the known passes, choosing the tile with the best expected round score | 900 ms |

Thinking state: the seat plate shows "Thinking" and a 2 dp determinate bar that fills over the actual think time (minimum 500 ms). There is no loop.

## Screens and layout

**Portrait.** The rows are stacked from the top, with leftover height below. The board width is `B = W − 12` (288 dp at W = 300).

| Row | Height | Content |
|---|---|---|
| Opponent row | 48 dp | 1–3 seat plates in one row. Each is `(B − 12) / 3` wide with xs 4 dp gaps, an Ivory/Dark300 plate and md corners. A plate holds the `PieceMark` disc (16 dp), the name ("Kip"), the match score, and the hand count as face-down mini tiles (5 × 10 dp, up to 7 shown, then "+n") plus the number. The seat to act has a 2 dp mark-ink outline. |
| Tally rail | 28 dp | Signature (above) |
| Mat | `H − 48 − 28 − 24 − 92 − 52` (324 dp at H = 568) | Line of play (below) |
| Note line | 24 dp | "Your turn", "No match: draw", "Kip passes" (`bodySmall`, onSurfaceVariant) |
| Hand row | 92 dp | Your tiles standing at 36 × 72 dp, 6 dp gaps, centred |
| Action row | 52 dp | Boneyard (44 dp tall; a face-down tile glyph and "14"), primary Draw / Pass when needed (44 dp tall), ⋯ (44 × 44: New match, Rules) |

**Line of play.** The line is laid in horizontal lanes 44 dp tall, with a 4 dp gap between lanes. The first tile goes at the centre of the middle lane.

- **Table tile size:** 44 × 22 dp (horizontal) and 22 × 44 dp (a crosswise double, or a turn tile).
- **Growth:** the right end grows right and the left end grows left.
- **Turns:** when the next tile would pass the mat's 8 dp inner margin, it is placed upright (22 × 44) at the margin, dropping into the next lane. The right end turns downward and the left end upward. The line then continues in the opposite direction on that lane.
- **Space:** at H = 568 the mat holds 6 lanes. If the line would leave the mat, every table tile shrinks one step (44 × 22 → 40 × 20) and the lanes re-flow.
- **Open ends:** each open end carries a 6 dp mark-ink dot just past the tile's outer edge, on the mat. This is a static open-end marker.

**Minimum tile size and pips:**
- The minimum tile is **40 × 20 dp** (each half 20 × 20).
- Pip diameter = 0.18 × half size: 3.6 dp at minimum, 4 dp at 22, 6.5 dp in the hand.
- Pips sit on a 3 × 3 grid at 24% / 50% / 76% of the half. The smallest gap between two pips is 1.2 dp at minimum size.
- The divider between the halves is 1 dp DarkWarm at 70%.

**Hand overflow:**
- up to 7 tiles at 36 × 72;
- 8–9 tiles shrink to 28 × 56 with 4 dp gaps;
- 10 or more tiles use two rows of 28 × 56, and the hand row grows to 124 dp (the mat shrinks).

**Touch:** a hand tile's hit area is its full 36 × 72 dp (with 28 dp tiles, the hit area widens to 44 dp over the gaps). An end target's hit area is at least 44 × 44 dp, centred on the slot. A dragged tile needs no aim: anywhere on the mat it drops at the nearest legal end, which is filled while the tile is held (owner request for a wider drop area, 2026-12-03).

**Landscape (fit rule):** the mat fills the height, with width `W − 12 − 280`. A 280 dp panel beside it stacks the seat plates, the tally rail, the note, the hand and the actions. The hand is one row that fits the panel and the height the other rows leave (at most 36 × 72, as on the canvas), so the actions never scroll off; it wraps to a second row only below 18 dp tile width (owner decision, 2026-11-19).

**Host bar:** the centre tab shows "3 opponents · level 2".

## Visual language and tokens

All tokens are local, in `:game:dominoes` `ui/table/DominoesColors.kt`.

| Token | Light | Dark |
|---|---|---|
| Page | Parchment #F5F4ED | true black #000000 |
| Mat | WarmSand #E8E6DC, lg 22 corners | Dark150 #1E1E1C, lg corners, `edgeLight` top edge |
| Tile face | Ivory #FAF9F5 with a 1.5 dp DarkWarm outline, bevel | Ivory, no outline, bevel highlight only (no shade on dark) |
| Pips | NearBlack | NearBlack |
| Face-down tile (seats, boneyard) | OliveGray #5E5D59 with an Ivory `Slash` mark | StoneGray #87867F with a NearBlack `Slash` mark |
| Last tile tint | 22% Terracotta into the face, #EFD8CE | 30% Terracotta into the face, #EBCCBF |
| Marks (targets, end dots, ticks) | `MarkInkLight` #81442F | `MarkInkDark` #D07A5D (30% is safe here: marks sit on the mat, not on tinted tiles) |
| Refused | `RefusedLight` #852A29 | `RefusedDark` #CA6E6D |
| Seat plate | Ivory, 1 dp OliveGray outline | DarkSurface #30302E, `edgeLight` |

**Contrast:**

| Pair | Ratio |
|---|---|
| Tile outline DarkWarm on the WarmSand mat | 8.71 |
| Ivory tile on the dark mat (Dark150) | 15.85 |
| Pips NearBlack on Ivory / last-tint light / last-tint dark | 17.50 / 13.50 / 12.22 |
| Divider DarkWarm on Ivory | 10.34 |
| Face-down OliveGray on WarmSand · StoneGray on Dark150 | 5.27 · 4.57 |
| Slash: Ivory on OliveGray · NearBlack on StoneGray | 6.26 · 5.04 |
| Marks: `MarkInkLight` on WarmSand · `MarkInkDark` on Dark150 | 5.99 · 5.27 |
| Refused: `RefusedLight` on WarmSand · `RefusedDark` on Dark150 | 7.11 · 4.74 |
| Rail ticks and text: OliveGray on Parchment · WarmSilver on black | 5.98 · 9.44 |
| Plate text: NearBlack on Ivory · Ivory on DarkSurface | 17.50 · 12.55 |
| Secondary text: OliveGray on Ivory · WarmSilver on DarkSurface | 6.26 · 5.95 |

**Table marks (calm):**
- **Selected hand tile:** lifts 8 dp (`snap` 160) and shows four 2 dp mark-ink corner ticks.
- **Legal end:** a 1.5 dp mark-ink outline the size of the tile's footprint at that end, with sm 8 corners. No animation.
- **Last move:** only the newest tile on the table is tinted. Tiles drawn from the boneyard are not.
- **Hint:** none in v1.

## Feedback and rewards

| Event | Visual | Motion (reduced) | Tier |
|---|---|---|---|
| Select tile | lift + ticks | `snap` 160 (instant) | — |
| Play tile | the tile slides to its end and turns to its orientation | `snap` 160 slide + `drop` 180 settle (fade 120) | — |
| Wrong end / no match | the tile nudges 4 dp toward the line and back; the open-end dots pulse once in the refused colour | `tap` 80 out, `snap` 160 back, `merge` 220 pulse once (instant) | — |
| Draw | a face-down tile slides from the boneyard to the hand and flips | `drop` 180 + flip `tap` 80 (fade 120) | — |
| Pass | the seat plate shows "Pass" for 900 ms | `tap` 80 (instant) | — |
| Domino | the last tile lands; 8 flecks | `merge` 220 | M "Domino" at the hand |
| Round points | the winner's rail marker moves | `combo` 600 (fade 150) | L "+23" on the rail, PopupPlacer bias Below |
| Block | all hands turn face up | `clear` 280 (fade 150) | S "Blocked" |
| Match win | 24 flecks, mat punch 6 dp | `combo` 900 (fade 150, no punch) | XL "Match" |

## Tutorial (wordless)

`TutorialOverlayScaffold`:
1. Spotlight a hand tile and its ringed end. The finger drags the tile onto the end.
2. A scripted no-match turn: spotlight the Draw action, and the finger taps it.

The skip button is 44 dp. It is shown on the first match only.

## Moments

- **New-game sheet** (`ClaudeBottomSheet`):
  - Opponents: segmented 1 / 2 / 3.
  - Level: 5 chips, 44 dp, Novice … Expert.
  - A note line "Play to 100".
  - Primary "Deal".
- **Round result:** `ResultPanel`, `placement = OverBoard`, `score = null`.
  - headline "Round to you" / "Round to Kip" / "Blocked · no score";
  - `detail` "Kip 12 · Mo 4 · Ada 7 → +23";
  - primary "Next round", secondary "Review table".
- **Match result:** `ResultPanel` OverBoard, `score = null`.
  - headline "Match won" / "Kip wins the match";
  - `detail` "You 104 · Kip 71 · Mo 58";
  - primary "New match", secondaries "Change level" and "Review table".
  - The first match win at a level runs the stamp-only `NewBestSequence("Level 2 beaten", NewBestStampStyle.Outlined)`.
- **Leave mid-match:** ⋯ → New match → `PaperDialog` "Start a new match? This match will be lost."

## Persistence

Save the versioned `match_snapshot` after every play, draw and pass:
- seed and RNG state;
- each hand;
- the boneyard order;
- the line of play (tiles, ends, lane layout);
- turn;
- scores;
- the passes known to the AI (suits each seat could not play);
- level and opponent count.

Also save `levels_beaten` and `tutorial_seen`.

On resume, the same table comes back. No replay on recreation.

## Sound moments

- **Table music:** "Kitchen table". An original waltz in F major, 72 BPM in 3/4 (the program's cycle tempo is 96, one bar a cycle). A soft tine voice (a small electric piano, game-owned) plays four original four-bar phrases over a round plucked bass that walks root and fifth. The 55-bar form has two-bar vamps where the tine rests, silent bars and seeded degradations. No drum kit and no kick. Every voice fades inside its slot.
- **Tension:** brushes on a soft snare come in first, then soft off-beat chords on beats two and three, then a high reed line (small hands, an empty boneyard, a player near 100).
- **AI thinking:** `presence` fades to 0 in eight steps. The brushes, chords and reed drop out, the tine softens to 60 % and the bass carries on.
- **Select:** a light ceramic click of a tile lifted.
- **Play:** a bright, dry ceramic clack with a small body (about 330 Hz), with 5 seeded variants in a no-repeat order.
- **Draw:** a tile slid across the mat (band-limited pink noise, about 145 ms) and a soft click as it lands, with 3 seeded variants.
- **Pass:** a single soft knuckle knock on wood.
- **Wrong end:** a muted low two-step, quieter than a play.
- **Domino:** three quick ceramic clacks in a run.
- **Round points:** the tine rolled up F4, A4, C5, F5. Points to an opponent: a calmer, shorter A3, C4, F4.
- **Block:** a soft, uneven spread of clacks as the hands turn face up.
- **Match:** the tine rolled up from C4 to F5, then a warm F major chord that swells and fades. A lost match: C5, A4, G4, F4, a calm fall.
- **New best:** a paper stamp.

## Accessibility

- **Hand tile:** "Your tile 6 and 3, playable on the left end".
- **Table tile:** "Table tile 5 and 5, double". The newest table tile adds ", last played".
- **Open ends:** "Left end, 3. Right end, 6".
- **Boneyard:** "Boneyard, 14 tiles".
- **Seat:** "Kip, 4 tiles, 71 points, thinking".
- **Rail:** one node, "Scores: you 64, Kip 71, Mo 58, target 100".
- Plays are announced politely: "Kip plays 6 and 6 on the right end".
- Tap-tap play works everywhere. At 200% type the plates wrap to two lines and the mat shrinks.

## Acceptance criteria

1. All rule tests pass.
2. Every contrast pair passes in `DominoesColorsTest`.
3. The line of play never leaves the mat: tested with a 28-tile line and with 2, 3 and 4 players.
4. Pips are countable at 40 × 20 dp (design review on a device).
5. Resume restores the same table.

## Open questions (with recommendations)

1. **Two players on one device?** *Recommend:* not in v1. Hidden hands need a pass-the-device screen; that is a v2 "hide hand" mode.
2. **Undo?** *Recommend:* none. The AI acts on the play at once.
3. **Leave 2 tiles in the boneyard (some house rules)?** *Recommend:* no; draw until the boneyard is empty.
4. **Block scoring:** lowest hand scores all others' pips (as specified), or the difference? *Recommend:* all others' pips.
5. **Other games (Block, All Fives) later?** *Recommend:* v2. The engine keeps the rules behind a `RuleSet` seam.
