# Solitaire (Klondike) MiniApp Brief

**Date:** 2026-11-18
**Phase:** Design proposal (canvas "Funfolio Table Games"); owner review pending
**Shipping status:** NOT ALLOWLISTED
**Next decision:** Where the shared card face lives (open question 1), and where the four-colour option lives (open question 2).

The owner rules from Chess and Checkers apply here:
- one full-screen table, stacked from the top;
- a flat last-move tint;
- light and dark mode with written contrast;
- the shared components.

Canvas files:
- `Solitaire.dc.html` and `SolitaireTable.dc.html` are the presentation spec.
- `Cards.dc.html` is the card-face spec. Poker uses the same face.

Mock pixels are dp at the smallest supported viewport, 300 dp wide.

## Product

- **MiniApp ID:** `game.solitaire`; project `:game:solitaire`; resource prefix `solitaire_`.
- **Display name:** Solitaire.
- **Scaffold:** `./gradlew createMiniApp -PminiAppId=game.solitaire -PminiAppName=Solitaire -PminiAppProfile=game`
- **Concept:** Klondike on a calm paper mat. Every card is an Ivory paper card with the folio notch cut from its top corner. A fanned column reads like the cut edge of a folio, and every deal can be won.
- **Mood words:** Quiet, Orderly, Satisfying.
- **v1 scope:**
  - Draw 1 and Draw 3;
  - standard scoring (no Vegas scoring);
  - unlimited Undo;
  - Hint;
  - automatic finish;
  - only solvable deals.

## Evidence and provenance

No external research ran in this session. The rules come from the public sources under Rules. The card face is original:
- the suit shapes are new paths drawn for this project, not a font;
- the court cards use a fold emblem instead of portraits;
- the back is a Terracotta paper with a ruled inset.

Nothing copies the look of a commercial solitaire product.

## Signature element: the notched card

Every card, face up or face down, has the `NotchShape` chamfer cut from its top-end corner. The chamfer is `round(w × 0.16)` dp: 6 dp at minimum size, 9 dp at normal size.

In a fanned tableau column each visible strip shows its notch, so the column's edge reads like the cut edge of a folio.

**Why it is new:** playing cards are plain rounded rectangles. The notch is the Funfolio folio mark (the board notch, the 2048 tiles from 128 up) applied to a card, so the card belongs to the family. Poker shares the card, but its own signature is the pot ledger.

## Rules

**Public sources:**
- the Bicycle Cards rules page for Solitaire (Klondike);
- the Wikipedia article "Klondike (solitaire)".

**Solver help:** Solvitaire (github.com/thecharlesblake/Solvitaire), an exact solver for Klondike and other patience games. Its licence is reported as MIT; confirm its LICENSE file before porting. If it is not permissive, write an original depth-first solver (below). Do not read or port any GPL solver.

**Deal:**
- 52 cards, shuffled with a Fisher–Yates shuffle over a SplitMix64 PRNG implemented in the module, so a seed always gives the same deal.
- The tableau has 7 columns: column k (1–7) gets k cards, and only the top card is face up.
- The other 24 cards form the stock, face down.

**Moves:**
- Draw 1 turns one stock card onto the waste. Draw 3 turns three, and only the top waste card is playable.
- An empty stock is recycled by turning the whole waste over.
- A tableau card or run moves onto a card one rank higher of the opposite colour.
- Only a King, or a run headed by a King, moves to an empty column.
- Foundations build up by suit from Ace to King. The top foundation card may move back down to the tableau.
- A face-down tableau card turns face up when it becomes the top card.

**Win:** all 52 cards are on the foundations.

**Automatic finish:** when the stock and waste are empty and every tableau card is face up, the game moves the cards to the foundations by itself (Moments).

**Standard score** (no time bonus in v1; the score never goes below 0):

| Action | Points |
|---|---|
| Waste → tableau | +5 |
| Waste → foundation | +10 |
| Tableau → foundation | +10 |
| Turn over a tableau card | +5 |
| Foundation → tableau | −15 |
| Recycle the waste, Draw 1 | −100 |
| Recycle the waste, Draw 3 | −20 |

Undo restores the score exactly.

**Only solvable deals:** the developer generates only deals that a solver can win. In practice:
- A build-time Gradle task (`generateSolitaireDeals`) draws seeds, runs the solver for each mode, and keeps a seed only when the solver wins. It gives up on a seed after 2 000 000 nodes or 10 s.
- It writes `files/solitaire_deals_draw1.txt` and `files/solitaire_deals_draw3.txt`, 2 000 seeds each.
- The app deals only from these lists, picking the next unused seed in a shuffled order.
- A `commonTest` re-solves 200 random seeds from each list.
- A "Replay deal" uses the same seed.

**Solver (if written):**
- a depth-first search over moves in priority order (foundation, reveal, King to empty, other tableau, stock);
- a transposition table on a 64-bit hash of the canonical state, with columns sorted;
- no move straight back, and no stock cycle without progress.

**Engine tests to write:**
- the deal layout;
- each move rule;
- Draw 3 waste access;
- recycling and the score;
- every score row;
- undo restoring the state and the score;
- the auto-finish condition;
- the win;
- seed determinism;
- the solver on 3 known-winnable and 1 known-unwinnable fixture.

## Modes, undo and turn rules

- **Modes:** Draw 1 or Draw 3, chosen on the new-game sheet. The host bar's centre tab shows "Draw 3".
- **Undo:** unlimited, one move at a time, including stock turns and recycles. It is disabled during the automatic finish and after the win.
- **Hint:** unlimited and free. It shows the solver's next move as an arrow (Visual language). If the solver finds no winning line from here (possible after foundation moves), the hint shows the best "safe" move, and the note line reads "No sure win from here: undo to go back".
- **Tap-to-move:** a tap on a face-up card moves it (with the cards on it) to the best legal target, in this order:
  1. a foundation;
  2. a tableau move that reveals a card;
  3. any tableau move;
  4. an empty column (King only).

  With no target, the card is refused (Feedback). A tap on the stock turns it.
- **Drag:** a press of 8 dp movement lifts the card and the cards on it. Legal targets show while dragging, and dropping on a legal target moves the cards. Otherwise they return.
- **Long-press** (300 ms) shows the selection and its legal targets without moving. The next tap on a target moves the card; a tap elsewhere clears the selection.

## AI

There are no opponents. The solver drives Hint and validates deals.

## Screens and layout

**Card size:**
- At viewport width W: `w = floor((W − 12 − 6 × 3) / 7)` (3 dp gaps) and `h = round(w × 1.4)`. The seven columns are centred, with whatever is left split between the two 6 dp margins.
- **Minimum size:** 38 × 53 dp at W = 300.
- **Normal size:** 54 × 76 dp at W = 414.
- **Full face from 46 dp wide:** at 46 dp and wider a card draws the full face (Visual language). Below 46 dp it draws the compact face.

**Portrait.** The rows are stacked from the top. The action row is pinned to the bottom, as in Checkers.

| Row | Height | Content |
|---|---|---|
| Top row | 8 dp inset + h | Stock (column 1), waste (column 2; the Draw 3 fan spreads 12 dp steps into column 3), column 3 otherwise empty, foundations (columns 4–7) |
| Gap | 12 dp | |
| Tableau | down to the action row | 7 columns |
| Action row | 52 dp, pinned to the bottom | Undo (44 × 44), Hint (44 × 44), the score "1 240 · 34 moves" (`labelLarge`, tabular), ⋯ (44 × 44: New deal, Replay deal, Four-colour deck) |

**Tableau overlap:**
- A face-down card shows 8 dp and a face-up card shows 18 dp. The 18 dp strip holds the 12 sp rank and the 10 dp suit index.
- If a column would pass the tableau bottom, its face-up offset shrinks to 14 dp, then its face-down offset to 4 dp, and only then do the face-up offsets shrink further to 12 dp. At a 12 dp offset the index rank draws at 11 sp, so it stays inside the visible strip.
- The longest possible column is 6 face-down + 13 face-up cards: `6 × 4 + 12 × 12 + 53 = 221` dp, which fits the 321 dp tableau at H = 568.

**Touch:**
- A card's hit area is its visible strip (18 dp at least) across the card's width, and the whole card for the top card.
- Strips under 44 dp tall are helped by long-press selection and by drag with an 8 dp slop.
- The stock and the empty-column hit areas are at least 44 × 44 dp.

**Landscape (fit rule):**
- The table takes the width less a 200 dp side panel, with the seven columns centred in it. The panel holds the score and the mode at the top, and Undo, Hint and ⋯ at its bottom.
- Card height is `h = floor((H − 60) / 4.4)` and width `w = round(h / 1.4)`: 30 × 42 dp at H = 248.
- In landscape the overlaps are 8 / 18 dp and compress to 3 / 9 dp, so the longest column (`6 × 3 + 12 × 9 + 42 = 168` dp) fits under the top row.

## Visual language and tokens

**The card face** is shared, and Poker uses the same spec. At card width w:

| Part | Spec |
|---|---|
| Body | Ivory #FAF9F5 in both themes (the card is paper); corners `round(w × 0.11)` dp (4 at 37, 6 at 54); `NotchShape` chamfer `round(w × 0.16)` at the top end |
| Outline | Light: 1 dp OliveGray, so the card holds 3:1 on WarmSand. Dark: none. |
| Index | Rank in sans SemiBold `round(w × 0.32)` sp (12 at 37, 17 at 54) at x 3, y 2 dp; the suit glyph `round(w × 0.27)` dp (10 / 15) right after the rank, top 3 dp |
| Full face (w ≥ 46 dp) | Indices in two corners: the bottom-end index is rotated 180°. |
| Number cards, full face | The traditional pip layouts for 2–10, with pips `round(w × 0.18)` dp. They sit in a pip field from 32% to 68% of the width and 30% to 70% of the height, which stays clear of both indices. Pips in the lower half are rotated 180°. |
| Aces, full face | One suit glyph `round(w × 0.5)` dp, centred at 50% / 50% inside a 1 dp suit-ink medallion ring 8 dp wider |
| J / Q / K, full face | A court panel inset `round(w × 0.16)` from the sides and `round(h × 0.27)` from the top and bottom, so it clears both indices. It has a 1 dp outer frame and a 0.75 dp inner frame in suit ink, and a 5–6% wash of the suit ink. Inside: the suit glyph (`round(panel h × 0.26)`) at the top and again rotated 180° at the bottom, and 1 / 2 / 3 stacked chevron folds (1.6 dp strokes) across the middle: the fold emblem. |
| Compact face (w < 46 dp) | Number cards and aces: one suit glyph `round(w × 0.46)` dp, centred horizontally at 58% of the height (below the index). Courts: the serif letter J, Q or K at `round(w × 0.46)` sp in the same place, with 1 / 2 / 3 small folds under it. |
| Back | The Ivory card body with a `max(2, round(w × 0.07))` dp margin around a Terracotta field. The field has a crease lattice (1 dp diagonal lines, Ivory 22%, every `max(5, w × 0.17)` dp), a 1.2 dp Ivory inner rule inset 3 dp, and a centred diamond medallion (40% of the field width, a 1.5 dp Ivory outline with an Ivory core). The notch is on both the body and the field. |
| Depth | Light: a 1 dp NearBlack 12% bottom edge; a lifted card gets the lifted shadow. Dark: none (true black). |
| Suits (two-colour) | Hearts and Diamonds Crimson #B53333; Spades and Clubs NearBlack |
| Suits (four-colour) | Spades NearBlack; Hearts Crimson; Diamonds `SuitBlue4` = 45% NearBlack into FocusBlue, #285D8A; Clubs `SuitGreen4` = 30% NearBlack into Olive, #535D48 |
| Last move | The card(s) moved last are tinted with 20% Terracotta into the face, `CardLast` #F0DBD1 |

**Why 20% for the last move:** "about 22%" was asked, but at 22% Crimson text drops to 4.41:1. At 20% it is 4.52:1.

Each suit always has its own shape: heart, diamond, spade and club are distinct silhouettes. In four-colour mode they also differ in colour.

**Table tokens** (local, `:game:solitaire` `ui/table/SolitaireColors.kt`):

| Token | Light | Dark |
|---|---|---|
| Page | Parchment | true black |
| Mat | WarmSand #E8E6DC | Dark150 #1E1E1C, `edgeLight` top edge |
| Empty slot | 1 dp OliveGray outline, md corners. Foundations carry their suit glyph outline in OliveGray. | 1 dp WarmSilver outline and glyph |
| Marks (targets, selection, hint) | `MarkInkLight` #81442F | `MarkInkDark` #D07A5D |
| Refused | `RefusedLight` #852A29 | `RefusedDark` #CA6E6D |

**Contrast:**

| Pair | Ratio |
|---|---|
| Card outline OliveGray on the WarmSand mat | 5.27 |
| Ivory card on the dark mat | 15.85 |
| Rank text NearBlack on Ivory / on `CardLast` | 17.50 / 13.83 |
| Crimson on Ivory / on `CardLast` | 5.72 / 4.52 |
| `SuitBlue4` on Ivory / `CardLast` | 6.59 / 5.21 |
| `SuitGreen4` on Ivory / `CardLast` | 6.59 / 5.21 |
| Back body Ivory: with its OliveGray outline on WarmSand · on Dark150 | 5.27 · 15.85 |
| Back rule: Ivory on Terracotta | 3.70 |
| Slot outline: OliveGray on WarmSand · WarmSilver on Dark150 | 5.27 · 7.51 |
| Marks: `MarkInkLight` on WarmSand / Ivory / `CardLast` | 5.99 / 7.12 / 5.63 |
| Marks: `MarkInkDark` on Dark150 / Ivory | 5.27 / 3.01 |
| Refused: `RefusedLight` on Ivory / WarmSand · `RefusedDark` on Dark150 | 8.44 / 7.11 · 4.74 |
| Row text: NearBlack on Parchment · WarmSilver on black | 16.72 · 9.44 |

**Table marks (calm):**
- **Selection:** the run lifts (scale 1.04; `liftedPieceShadow` in light only), with four 2 dp mark-ink corner ticks on the head card.
- **Legal target:** a 2 dp mark-ink outline around the target card or empty slot, at the card's corner radius. No animation.
- **Last move:** the moved card or cards get the flat `CardLast` tint until the next move.
- **Hint:** the only arrow. One 1.5 dp dashed line (6/4) with an open head, from the hinted card's index to the target, in mark ink. The next tap clears it.

## Feedback and rewards

| Event | Visual | Motion (reduced) | Tier |
|---|---|---|---|
| Stock turn | the card flips onto the waste | `snap` 160 (fade 120) | — |
| Move | the run slides to the target | `snap` 160, 30 ms stagger per card (fade 120) | — |
| Reveal | the tableau card flips | `tap` 80 scale-x flip (instant) | S "+5" by the card |
| To a foundation | the card lands | `drop` 180 (fade 120) | S "+10" by the foundation |
| Suit complete (King lands) | the foundation stack presses once (`Squash` 1.08 × 0.926) | `merge` 220 (instant) | M "Spades complete" |
| Refused | the card shakes 3 dp twice; its strip edge flashes the refused colour once | `tap` 80 × 2 (instant + no flash) | — |
| Automatic finish | the cards fly to the foundations in rank order | `snap` 160 each, 80 ms stagger (fade 120, all at once) | L "Finishing" at the foundations |
| Win | the four Kings stamp; 24 flecks; table punch 6 dp | `combo` 900 (fade 150, no punch) | XL "Solved" |

Popups go through `PopupPlacer` with an 8 dp inset. The foundation popups use bias Below, so they never cover the next tableau move for longer than 300 ms.

## Tutorial (wordless)

`TutorialOverlayScaffold` on a scripted deal:
1. Spotlight a black 6 and a red 7 (6♠ and 7♥ on the canvas). The finger drags the 6 onto the 7.
2. Spotlight an Ace. The finger taps it, and it goes to its foundation.
3. Spotlight the stock. The finger taps it.

The skip button is 44 dp. It is shown on the first deal only.

## Moments

- **New-game sheet** (`ClaudeBottomSheet`): Draw segmented "Draw 1" / "Draw 3"; a toggle row "Four-colour deck" (`PaperToggleRow`); primary "Deal".
- **No sure win:** see Hint. The game never declares a loss. ⋯ → New deal asks in `PaperDialog`: "Start a new deal? This deal will count as unfinished."
- **Win:** `ResultPanel`, `placement = OverBoard`, with the score line "1 240".
  - `detail` "Draw 3 · 112 moves";
  - primary "New deal", secondary "Replay deal".
  - A new best score for the mode runs the count form of `NewBestSequence(previousBest, newBest, "Best score")` in `supporting`.

## Persistence

Save the versioned `deal_snapshot` after every move:
- the seed and mode;
- all piles with face-up flags;
- the score and the move count;
- the undo stack (moves only);
- the hint state is not saved.

Also save `best_score_draw1`, `best_score_draw3`, `used_seed_cursor_draw1/3`, `four_colour` and `tutorial_seen`.

On resume, the same deal comes back. No replay on recreation.

## Sound moments

- **Table music:** a slow original music-box bell line (one note every 2 to 3 beats at 60 BPM, E♭ major), with no drums and no noise layer. The first version had a `SoftRain` bed; the owner heard it as a fault, so it was removed.
- **New deal:** a soft card riffle (filtered noise bursts, 400 ms), then seven light flicks.
- **Stock turn:** a dry card flick.
- **Move:** card sliding on card (short noise, 90 ms).
- **Foundation:** a crisp card tap.
- **Reveal:** a soft paper turn.
- **Recycle:** a swish.
- **Refused:** a muted low two-step.
- **Suit complete:** a two-note wooden chime.
- **Finishing:** rising card flicks, +1 semitone each, capped at 12.
- **Win:** a soft rolled chord with `GlassBell` on top.

## Accessibility

- **Card:** "7 of hearts, face up", "Face-down card", "7 of hearts, face up, last moved", "Queen of spades, face up, legal target".
- **Piles:** "Stock, 18 cards", "Waste, 3 of clubs on top", "Hearts foundation, 4 of hearts", "Column 5, 3 face-down cards, top 9 of spades".
- Moves are announced politely: "7 of hearts to column 2".
- Accessibility actions on a selected card: "Move to foundation", "Move to column n".
- At 200% type the action row text wraps; the cards keep their size.

## Acceptance criteria

1. All rule tests and the solver fixtures pass.
2. 200 random seeds from each deal list are won by the solver in CI.
3. Every contrast pair passes in `SolitaireColorsTest` and `CardFaceColorsTest`.
4. The longest column fits at 300 × 568.
5. Undo restores the state and the score.
6. The card face matches `Cards.dc.html` at 38 × 53 and 54 × 76 dp, and Poker renders the same face.

## Open questions (with recommendations)

1. **Where does the card face live?** Solitaire and Poker must draw the same card, but one game cannot depend on another. *Recommend:* a small `PlayingCard` drawing (the face, the back, the suit paths and `CardFaceColors`) in `:core:uikit` `game/cards/`, as a shared game-kit piece. The alternative is identical copies in both games, held equal by a golden-image test.
2. **Four-colour deck "in Settings":** host Settings belongs to `:feature:settings`, and a MiniApp cannot add rows to it. *Recommend:* a toggle on the new-game sheet and in the ⋯ menu, saved in each card game's storage. A host-wide toggle needs a new host API.
3. **Vegas scoring and a timer?** *Recommend:* not in v1.
4. **Deal bank size:** 2 000 seeds per mode? *Recommend:* yes (about 20 KB each). The task can grow it later.
5. **Confirm Solvitaire's licence before porting.** Otherwise write the original solver described above.
