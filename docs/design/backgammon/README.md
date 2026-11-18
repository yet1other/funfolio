# Backgammon: the agent prompts

These five prompts build the Backgammon MiniApp (`game.backgammon`,
`:game:backgammon`). They are written in ASD-STE100 Simplified Technical
English. Give each prompt to a different agent, in this order:

| Step | Prompt | Output | Starts after |
|---|---|---|---|
| 1 | [01-engine-research.md](01-engine-research.md) | `engine-decision.md`, no code | — |
| 2 | [02-business-logic.md](02-business-logic.md) | Branch `feat/game-backgammon`: rules, AI, store, persistence and a placeholder screen | Done: `engine-decision.md` accepted on 2026-11-18 (wildbg rules and CC0 nets) |
| 3 | [03-ui-port.md](03-ui-port.md) | Branch `feat/backgammon-ui`: the canvas design in Compose | Step 2 merged into `main` |
| 4 | [04-audio.md](04-audio.md) | Branch `feat/backgammon-audio`: music and SFX | Step 2 merged into `main`; it can run in parallel with step 3 |
| 5 | [05-icon.md](05-icon.md) | Branch `feat/backgammon-icon`: the catalog icon | Any time; it touches only one SVG file |

Steps 3 and 4 touch different packages (`ui/` and `audio/`). They touch the
store in one place only (the audio seam that step 2 already made), so you
can run them at the same time in separate worktrees.

## The source documents

- Brief: [`docs/miniapp/proposals/game.backgammon/brief.md`](../../miniapp/proposals/game.backgammon/brief.md)
- Canvas: "Funfolio Table Games",
  https://claude.ai/artifact/LtFe4CB7aHsnh7rcUzJq27. Read the files
  `Backgammon.dc.html`, `BackgammonBoard.dc.html` and `Main.dc.html`.

## The owner's decisions for v1

The brief's open questions use the brief's recommendations until the owner
says otherwise:

1. There is no doubling cube and no match play. Single games only.
2. The player taps Done to end a turn. Undo works one die at a time until
   Done.
3. Hint is available at levels 1–3 only.
4. Point rows are 30 dp tall at 300 dp width. Tap-tap selection and
   nearest-point taps make up for the small size.
5. Backgammon was off the allowlist until the owner reviewed it. The owner added it on 2026-11-18.
