# Poker (Texas Hold'em) MiniApp Brief

**Date:** 2026-11-18
**Phase:** Design proposal (canvas "Funfolio Table Games"); owner review pending
**Shipping status:** NOT ALLOWLISTED
**Next decision:** The owner accepts the age-rating change in "Simulated gambling" for the whole app, before any work starts.

The owner rules from Chess and Checkers apply here:
- one full-screen table, stacked from the top;
- a flat last-move tint;
- light and dark mode with written contrast;
- the shared components.

Canvas files:
- `Poker.dc.html` and `PokerTable.dc.html` are the presentation spec.
- The card face is the Solitaire face (`Cards.dc.html`, Solitaire brief "Visual language").

Mock pixels are dp at the smallest supported viewport, 300 dp wide.

## Simulated gambling (binding rules)

This game simulates gambling with play chips. These rules are not optional:

- **No purchases:** no chip sales, shop, bonus wheel, daily gift, reward video for chips, "buy", "top up" or "get more" action anywhere.
- **No currency:** no real currency symbols or words. Amounts are plain tabular numbers with the chip glyph: a 10 dp ring, 1.5 dp stroke, with a 2 dp centre dot, drawn in the text colour.
- **Out of chips:** the game offers a free new table at once (Moments). Nothing about it is timed or limited.
- **No chip art from photos.** No real casino names, logos or felt-and-gold look.
- **Store age rating:** the store listings must declare simulated gambling.
  - App Store Connect: "Simulated Gambling", set to the frequency the owner confirms. "Frequent/Intense" gives 17+.
  - Google Play: the IARC questionnaire answer "Simulated gambling" (expected PEGI 12 / ESRB Teen; the final rating comes from IARC).
  - **This applies to the whole Funfolio app once Poker ships in the allowlist.** It is open question 1.

## Product

- **MiniApp ID:** `game.poker`; project `:game:poker`; resource prefix `poker_`.
- **Display name:** Poker.
- **Scaffold:** `./gradlew createMiniApp -PminiAppId=game.poker -PminiAppName=Poker -PminiAppProfile=game`
- **Concept:** No-Limit Texas Hold'em at one calm paper table against 1–5 AI players. The pot is not a pile of chips: it is a small ruled ledger in the middle of the table. Each street is entered as a line, and the total is ruled underneath.
- **Mood words:** Composed, Readable, Tense.
- **v1 scope:**
  - one table, 2 to 6 seats (you + 1–5 AI);
  - fixed blinds 10 / 20;
  - starting stack 2 000;
  - 3 AI levels;
  - play chips only.

## Evidence and provenance

No external research ran in this session. The rules come from public sources (Rules). The cards are the shared original card face. Seats, the ledger and the dealer button are original Pressed Paper drawings.

## Signature element: the pot ledger

The pot ledger is a 92 × 68 dp Ivory card (DarkSurface in dark mode) in the middle row of the table:
- a "Pot" label;
- one ruled line per finished street (Preflop, Flop, Turn, River), each with its amount;
- a double rule;
- the total.

Side pots split the total line into "Main 220 · Side 120". Each side pot shows the `PieceMark`s of its eligible seats, and with more than one side pot a tap opens the full ledger in a `ClaudeBottomSheet`. When a street ends, the bets slide into the ledger and the new line is written (`snap` 160).

**Why it is new:** poker tables show chip piles. A ledger shows where the pot came from, street by street, without chip art. It agrees with the family's ruled margins and the Chess and Checkers score sheets.

## Rules

**Public sources:**
- the Wikipedia article "Texas hold 'em";
- "Robert's Rules of Poker" by Robert Ciaffone, freely available, for the betting procedure, the minimum raise and side pots.

**Engine help:** PokerHandEvaluator (github.com/HenryRLee/PokerHandEvaluator), a fast 5–7 card evaluator. Its licence is reported as Apache-2.0; confirm the LICENSE before porting. Otherwise write an original 7-card evaluator (all 21 five-card subsets ranked by category, then kickers). Do not read or port GPL poker code. The AI is original.

**Deck and seed:** 52 cards, shuffled with a Fisher–Yates shuffle over a SplitMix64 PRNG with a per-hand seed.

**Button and blinds:**
- The dealer button moves one seat clockwise each hand.
- The seat left of the button posts the small blind (10), and the next seat posts the big blind (20).
- Heads-up, the button posts the small blind and acts first before the flop.
- A seat with fewer chips than the blind posts what it has and is all-in.

**Deal:** two hole cards each, face down, one at a time clockwise from the small blind.

**Betting rounds:**
- **Preflop:** action starts left of the big blind.
- **Flop** (3 community cards), **Turn** (1) and **River** (1): action starts with the first active seat left of the button.

**Actions:**
- **Fold.**
- **Check**, when nothing is owed.
- **Call:** match the current bet, or go all-in for less.
- **Bet / Raise:**
  - a raise is at least the size of the previous bet or raise in this round, and the first bet is at least the big blind;
  - any amount up to all-in is allowed (no limit);
  - an all-in for less than a full raise does not reopen the betting to players who have already acted.

A round ends when every active seat has acted and all bets are equal, or all but one seat have folded.

**Side pots:** when a seat is all-in, it can win only what it matched from each other seat. The rest goes into side pots, in order of all-in size.

**Showdown:**
- The last aggressor on the river shows first; with no bet on the river, the first active seat left of the button shows first.
- In v1, every active seat's cards are shown at showdown (no mucking), for clarity.

**Hand ranking:** Royal flush (the ace-high straight flush), Straight flush, Four of a kind, Full house, Flush, Straight (A-2-3-4-5 is the lowest), Three of a kind, Two pair, Pair, High card. Equal hands split the pot, and an odd chip goes to the first winner left of the button.

**Hand names** as shown:
- "Two pair, kings and sevens";
- "Flush, ace high";
- "Full house, nines over fours";
- "Straight, eight high";
- "Pair of sevens";
- "High card, king".

**Seat out:** a seat with no chips leaves the table.

**Session end:**
- you have no chips (bust);
- you are the last seat with chips (table won);
- you leave.

**Engine tests to write:**
- the blind posting, including heads-up;
- the action order for each street;
- the minimum raise;
- an all-in that does not reopen action;
- side pots with three all-ins;
- split pots and the odd chip;
- every hand category and its kickers;
- the wheel straight (A-2-3-4-5);
- the showdown order;
- seat elimination;
- seed determinism.

## Modes, undo and turn rules

- **Modes:** one table against the AI, with 2–6 seats chosen on the new-game sheet.
- **Undo:** none (hidden information and AI replies).
- **Your turn:** the action row is enabled only on your turn.
  - Fold, Check or Call, and Raise ("Bet" when nothing is owed). Raise opens the raise panel.
  - Before your turn, no pre-action buttons in v1.
- **AI turn:** the seat shows the thinking state. The AI acts after its think time.
- **Hand speed:**
  - each deal card `snap` 160 ms, 60 ms apart;
  - a street change waits 600 ms;
  - the showdown holds 2 400 ms or until you tap;
  - the next hand starts on tap of "Next hand", or by itself after 2 400 ms when you have folded.

## AI (original Kotlin)

The AI uses its hand strength and position, the pot odds, and an equity estimate from a Monte Carlo rollout against assumed ranges.

| Level | Name | What it does | Think (shown) |
|---|---|---|---|
| 1 | Loose | Plays many hands; calls too often; bluffs 4%; never folds a pair | 600–900 ms |
| 2 | Steady | Opens by position from a starting-hand chart; calls when equity beats pot odds; c-bets 55%; bluffs 8% | 700–1 200 ms |
| 3 | Sharp | 400-rollout equity against ranges narrowed by the actions seen; sizes by board texture; bluffs 10–12% with blockers; adjusts to your fold rate | 900–1 600 ms |

The think time is drawn from the range with a seeded RNG. The work runs on `Dispatchers.Default`.

**Thinking state:** the seat plate's bottom edge has a 2 dp determinate bar that fills over the think time, and the plate's status line says "Thinking". There is no loop.

## Screens and layout

**Portrait.** The rows are stacked from the top, with leftover height below. The table width is `B = W − 12` (288 dp at W = 300).

| Row | Height | Content |
|---|---|---|
| Table mat | 234 dp | Seat row A (68 dp: up to 3 plates of 84 × 68), 6 dp gap, row B (68 dp: left plate · pot ledger 92 × 68 · right plate), 4 dp gap, the community cards (70 dp, centred), 4 dp padding |
| Gap | 10 dp | |
| Your zone | 84 dp | Your hole cards at 60 × 84 (6 dp gap) and your plate (146 × 84 dp: stack, position tag, dealer button, the live hand name "Pair of sevens" in `titleSmall`), centred together in the row |
| Note line | 24 dp | "Kip raises to 120" (`bodySmall`) |
| Raise panel | 120 dp, only while open | Value, slider, presets, confirm (below) |
| Action row | 52 dp | Fold · Check / Call 40 · Raise: three 44 dp buttons sharing the width less the ⋯ button, with 6 dp gaps; Raise is primary and the others secondary. ⋯ (44 × 44, Leave table) is the last button in the row, because the host bar is host-owned. |

**Seat positions by count** (you are always the bottom zone):
- 2 seats: row A centre;
- 3: row A left and right;
- 4: row A all three;
- 5: row A three + row B left;
- 6: row A three + row B left and right.

**Seat plate** (84 × 68 dp, md corners):
- line 1: a 14 dp `PieceMark` disc, the name (`labelLarge`), and the dealer button when it applies;
- line 2: the chip glyph and the stack;
- line 3: a status pill ("SB 10", "BB 20", "Call 40", "Raise 120", "Check", "Fold", "All-in") or two face-down card backs (14 × 20);
- bottom: the thinking bar.

At showdown the plate shows two face-up cards at the minimum card size 37 × 52 dp, with the name and hand name in one 14 dp line under them.

**Community cards:** `w = min(58, floor((B − 16 − 4 × 4) / 5))` (50 × 70 at W = 300; the formula gives 51, rounded down to an even 50), `h = round(w × 1.4)`, with 4 dp gaps, centred in the mat. Undealt cards show as empty slots (1 dp outline). From 46 dp wide, community and hole cards draw the full face (pips, court panels, two indices; Solitaire brief, Visual language).

**Dealer button:** an 18 dp Ivory disc with a 1.5 dp NearBlack outline and "D" (10 sp bold NearBlack). It sits at the plate's top-end corner, overlapping 4 dp.

**Raise panel** (`Surface` at sheet colour, lg corners, inside the viewport, under the note line):
- "Raise to" (`labelMedium`) and the value (serif 24 sp, tabular);
- the slider: a 4 dp track (RingWarm / Dark400), with the active part and the 24 dp thumb in Terracotta (light) / `MarkInkDark` (dark). The thumb has a 2 dp Ivory ring and a 48 dp touch;
- the range runs from the minimum raise to all-in, in steps of the big blind (20), snapping to the presets;
- presets: Min · ½ pot · Pot · All-in, four 44 dp pills;
- confirm "Raise to 240" (primary, 52 dp) and Cancel (text button, 44 dp).

**Landscape (fit rule):** the table mat fills the height, with width `W − 12 − 240`. A 240 dp panel beside it stacks your zone, the note, the raise panel (when open) and the actions.

**Host bar:** the centre tab shows "6 seats · Steady".

## Visual language and tokens

The cards are the shared face. Other tokens are local, in `:game:poker` `ui/table/PokerColors.kt`.

| Token | Light | Dark |
|---|---|---|
| Page | Parchment | true black |
| Mat | WarmSand, xl 28 corners | Dark150, `edgeLight` top edge |
| Seat plate | Ivory, 1 dp OliveGray outline | DarkSurface, `edgeLight` |
| Seat to act | 2 dp mark-ink outline + status "To act" | the same in `MarkInkDark` |
| Folded seat | The plate keeps its text contrast and shows a "Fold" pill with a 2 dp `Slash` mark over the card-back slot; no alpha dimming | the same |
| Pot ledger | Ivory, 1 dp RingWarm rules, NearBlack text | DarkSurface, Dark400 rules, Ivory text |
| Status pill | WarmSand, NearBlack text | Dark400, Ivory text |
| Marks (to act, winning underline) | `MarkInkLight` #81442F | `MarkInkDark` #D07A5D |
| Refused (invalid raise) | `RefusedLight` #852A29 | `RefusedDark` #CA6E6D |
| Last action | The seat's status pill is tinted 22% Terracotta into WarmSand (#E1C9BA) in light, 30% into Dark400 (#65473B) in dark | — |

The last action is shown by a flat tint on the slot (the status pill) of the last seat that acted. No arrows.

**Contrast:**

| Pair | Ratio |
|---|---|
| Plate outline OliveGray on the WarmSand mat | 5.27 |
| Plate text NearBlack on Ivory · Ivory on DarkSurface | 17.50 · 12.55 |
| Secondary plate text OliveGray on Ivory · WarmSilver on DarkSurface | 6.26 · 5.95 |
| Pill text NearBlack on WarmSand / on tinted pill #E1C9BA | 14.73 / 11.64 |
| Pill text Ivory on Dark400 / on tinted pill #65473B | 10.82 / 7.92 |
| Card on the mat: OliveGray card outline on WarmSand · Ivory card on Dark150 | 5.27 · 15.85 |
| Card back Terracotta on WarmSand / Dark150 | 3.12 / 4.28 |
| Marks: `MarkInkLight` on WarmSand / Ivory · `MarkInkDark` on Dark150 / DarkSurface | 5.99 / 7.12 · 5.27 / 4.17 |
| Dealer button: NearBlack on Ivory (text and outline) · Ivory disc on DarkSurface | 17.50 · 12.55 |
| Slider thumb: Terracotta on WarmSand · `MarkInkDark` on Dark150 | 3.12 · 5.27 |
| Refused: `RefusedLight` on WarmSand · `RefusedDark` on Dark150 | 7.11 · 4.74 |
| Row text: NearBlack on Parchment · WarmSilver on black | 16.72 · 9.44 |

The seats differ by name and by `PieceMark`:
- you: `Dot`;
- the AI seats: `Bar`, `Ring`, `Cross`, `Chevron` and `Square`.

The marks are drawn in the text colour, not by seat colour.

**Your live hand:** a tap on your hole cards lifts them 6 dp (`snap` 160) and underlines, with a 2 dp mark-ink bar, every card of your current best hand (yours and the board's). Your plate names it ("Pair of sevens"). The next tap clears it.

**Showdown:** the five cards of the winning hand rise 6 dp and get a 2 dp mark-ink underline bar under each. The other cards stay unchanged, with no dimming.

## Feedback and rewards

| Event | Visual | Motion (reduced) | Tier |
|---|---|---|---|
| Deal | cards fly from the mat centre to the seats | `snap` 160, 60 ms apart (fade 120, all at once) | — |
| Check | the pill writes "Check" | `tap` 80 (instant) | — |
| Call / Bet / Raise | a bet line with the chip glyph slides in front of the plate | `snap` 160 (fade 120) | — |
| Street end | the bets slide into the ledger; a new line is written; community cards flip | `snap` 160 + flip `tap` 80 per card, 80 ms apart (fade 120) | — |
| Invalid raise (typed below min) | the value shakes 3 dp twice and flashes the refused colour once | `tap` 80 × 2 (instant) | — |
| Win a pot | the ledger total slides to the winner | `drop` 180 (fade 120) | S "+120" at the winner's plate |
| Win with a straight or better | the same + the hand name | `merge` 220 | M "+480 · Flush" |
| Win an all-in showdown | 16 flecks | `combo` 600 (fade 150) | L "+1 260" |
| Table won | 24 flecks, mat punch 6 dp | `combo` 900 (fade 150, no punch) | XL "Table won" |

Popups go through `PopupPlacer`, placed off the community cards (bias Above the plate), and fade to 40% after 300 ms.

## Tutorial (wordless)

`TutorialOverlayScaffold`:
1. Spotlight your hole cards, then the community row (a finger rests on each).
2. Spotlight the Check button; the finger taps it.
3. Spotlight Raise; the finger taps it, then slides the thumb to ½ pot.

The skip button is 44 dp. It is shown on the first table only.

## Moments

- **New-game sheet** (`ClaudeBottomSheet`):
  - Seats: segmented 2 / 3 / 4 / 5 / 6.
  - Level: 3 chips, 44 dp, Loose / Steady / Sharp.
  - A fixed line "Blinds 10 / 20 · Stack 2 000 · play chips".
  - Primary "Sit down".
- **End of a hand:** the note line names the winner and the hand ("Kip wins 480 · Two pair, kings and sevens"). "Next hand" replaces the action row until tapped or 2 400 ms pass. A seat that busts shows "Out" and leaves the table at the next hand.
- **Bust (end of the session):** `ResultPanel`, `placement = OverBoard`, `score = null`.
  - headline "Out of chips";
  - `detail` "Best stack 3 140 · 38 hands";
  - primary **"Free new table"** (a new table with the same settings and 2 000 chips), secondary "Change table".
- **Table won:** `ResultPanel` OverBoard, `score` = the final stack "12 000".
  - headline "Table won", `detail` "6 seats · Sharp · 112 hands";
  - primary "New table", secondary "Change table".
  - A new best stack for the session or all time runs the count form of `NewBestSequence(previousBest, newBest, "Best stack")`.
- **Leave:** ⋯ → Leave table → `PaperDialog` "Leave this table? Your chips reset." Then the result panel for the session, headline "Left the table".

## Persistence

Save the versioned `table_snapshot` after every action:
- seats, with names, marks, stacks, AI level and the out flag;
- the button position;
- the hand seed and the deck order;
- hole and community cards;
- the street and the bets;
- the pot ledger lines;
- the action history this hand;
- the session stats: hands played, best stack.

Also save `best_stack`, `tutorial_seen` and `four_colour` (the card option, as in Solitaire).

On resume the hand continues at the same action. No replay on recreation.

## Sound moments

- **Table music:** "Late lounge". Original, in A natural minor (Aeolian, no raised G sharp), 70 BPM in 4/4 with a slow triplet swing (twelve steps a bar). A soft-mallet vibraphone plays the tune with a slow fan beat; an upright bass walks in two; muted horn chords breathe once a bar (Am9, Fmaj9, Dm9, Em7, G9, Cmaj7, Bm7b5). The 54-bar form (about 3 min 5 s) has two-bar vamps where the vibraphone rests, silent bars and seeded degradations. No drum kit and no kick. Every voice fades inside its slot. It drops 3 dB while you have to act.
- **Tension:** finger snaps on two and four come in first, then a muted archtop comp on the Charleston rhythm, then a harmon-muted horn line (later streets, a pot large against your chips, a seat all-in).
- **AI thinking:** `presence` fades to 0 in eight steps. The snaps, comp and harmon horn drop out, the vibraphone softens to 60 % and the bass and horn chords carry on.
- **Deal:** a light card flick on felt per card, with 5 seeded variants in a no-repeat order (about 65 ms, gone before the next card).
- **Check:** two soft knuckle taps on felt.
- **Call / bet:** clay play tokens clicking onto felt, the clicks coming faster as the stack settles: 3 clicks up to 3 big blinds, 5 up to 15, 8 above. 3 seeded variants of each.
- **Raise:** the same tokens, louder and a little brighter, set down with a felt thock.
- **All-in:** a long felt slide that swells for about 0.4 s, then a clatter of tokens.
- **Fold:** cards slid face down across felt (about 0.25 s), 3 seeded variants.
- **Flop / turn / river:** a crisp card flip per card, 3 seeded variants.
- **Win a pot:** tokens gathered across felt, then the vibraphone rolled up A4, C5, E5 and a soft bell on A5. A pot to an opponent: the tokens gathered alone, quieter.
- **Invalid raise:** a muted low two-step, the second lower, quieter than a check.
- **Bust:** a low felt thud, then two muted horn notes falling C4 to A3.
- **Table won:** the vibraphone rolled up from A3 through E4, A4, C5 to E5, then a bell on A5 over A4.

No slot-machine, coin or casino jingles.

## Accessibility

- **Card:** "Ace of spades, face up", "Your card, 7 of hearts", "Community card 3, king of diamonds", "Face-down card".
- **Seat:** "Kip, 980 chips, big blind, raised to 120, to act" / "Mo, folded" / "Ada, thinking".
- **Pot:** "Pot 340: preflop 60, flop 120, turn 160. Side pot 120, Kip and you".
- **Slider:** "Raise to 240, 240 of 2 000"; accessibility actions add or subtract one big blind.
- Actions are announced politely: "Kip calls 40".
- At 200% type, plate lines wrap and the mat grows downward (the leftover height absorbs it).

## Acceptance criteria

1. All rule and evaluator tests pass.
2. Side pots are correct in 1 000 seeded random all-in hands, checked against a brute-force reference in tests.
3. Every contrast pair passes in `PokerColorsTest`.
4. No screen, string or asset contains a purchase, a shop or a currency symbol (a lint test over `poker_` strings for ¤ $ € £ ¥ ₽ ₾ and "buy", "shop", "coins").
5. Bust offers a free new table at once.
6. The card face matches Solitaire.

## Open questions (with recommendations)

1. **The age rating rises for the whole app.** Shipping Poker adds "Simulated Gambling" to Funfolio's rating. *Recommend:* accept it only after checking the current store category and audience. Otherwise keep Poker unshipped (discovery is not shipping).
2. **AI levels:** 3 or 5? *Recommend:* 3 for v1 (Loose, Steady, Sharp).
3. **Rising blinds (tournament feel)?** *Recommend:* not in v1; fixed 10 / 20.
4. **Muck losing hands at showdown?** *Recommend:* no; show all hands in v1 for learning.
5. **Pre-action buttons (check/fold in advance)?** *Recommend:* not in v1.
6. **Where does the card face live?** The same question as Solitaire 1. *Recommend:* `:core:uikit` `game/cards/`.
