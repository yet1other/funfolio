# Poker: the agent prompts

These prompts build the Poker MiniApp (`game.poker`, `:game:poker`). They
were copied from `docs/miniapp/game-pipeline/` and use the placeholders
`<Game>` = Poker, `<id>` = poker, `<Pkg>` = Poker. Give each prompt to a
different agent, in this order:

| Step | Prompt | Output | Starts after |
|---|---|---|---|
| 3 | [03-business-logic.md](03-business-logic.md) | Rules, hand evaluator, AI, store, persistence, audio seam and a placeholder screen | — |
| 4 | [04-ui-port.md](04-ui-port.md) | The canvas design in Compose | Step 3 |
| 5 | [05-audio.md](05-audio.md) | Original music and SFX | Step 3; parallel with step 4 |
| 7 | [07-translation.md](07-translation.md) | Every app language | Steps 4 and 5 |

## Stages that do not run

- **Stage 1 (design).** Done before this pipeline: the brief is
  [`docs/miniapp/proposals/game.poker/brief.md`](../../miniapp/proposals/game.poker/brief.md)
  and the canvas is "Funfolio Table Games",
  https://claude.ai/artifact/LtFe4CB7aHsnh7rcUzJq27 (`Poker.dc.html`,
  `PokerTable.dc.html`, `Cards.dc.html`, `Main.dc.html`). Copies of these
  files are in `docs/miniapp/proposals/game.poker/canvas/`.
- **Stage 2 (engine research).** Not needed. The brief allows an original
  7-card evaluator (all 21 five-card subsets, ranked by category and then by
  kickers). The betting rules, the side pots and the AI are original Kotlin.
  No third-party poker code is ported, so there is no licence work.
- **Stage 8 (ship).** Not started. Poker stays off the `miniApps`
  allowlist until the owner decides open question 1 of the brief (the
  "Simulated Gambling" age rating for the whole app).

## The owner's decisions for v1

The brief's open questions use the brief's recommendations:

1. Poker is not on the allowlist (see stage 8 above).
2. 3 AI levels: Loose, Steady, Sharp.
3. Fixed blinds 10 / 20. No rising blinds.
4. No mucking: every active hand is shown at showdown.
5. No pre-action buttons.
6. The card face is the shared card in `:core:uikit` `game/cards/`
   (the same face as Solitaire). Do not draw a new card.

## Game-specific facts for each stage

- **Stage 5, music:** "Late lounge" in A minor at 70 BPM (brief, "Sound
  moments"). This key and tempo differ from Chess, Checkers, Backgammon,
  Dominoes and Solitaire. No casino jingles, coins or slot-machine sounds.
- **Stage 6, icon: does not run.** The owner drew the icon (two hole cards,
  a club and a spade, and one Terracotta play chip, in the table-games frame).
  Stage 3 committed the owner's SVG as it is, as
  `game/poker/src/commonMain/moko-resources/images/poker_miniapp_icon.svg`.
- **Stage 7, name:** Poker is a classic game; use its usual local name in
  each language.

## Lessons that every prompt repeats

- Commit only with `git commit -- <paths>`. Do not use `--amend`.
- Timing tests test the deadline and the cancellation, not a raw duration.
- A finished game reopens on its result panel with no open sheet.
- The shared `ResultPanel` stacks two secondary actions below 280 dp. This
  is a known gap; report it, do not fork the component.
