# Dominoes: the agent prompts

These four prompts build the Dominoes MiniApp (`game.dominoes`,
`:game:dominoes`). They are written in ASD-STE100 Simplified Technical
English. Give each prompt to a different agent, in this order:

| Step | Prompt | Output | Starts after |
|---|---|---|---|
| 1 | [01-business-logic.md](01-business-logic.md) | Branch `feat/game-dominoes`: rules, AI, store, persistence, audio seam and a placeholder screen | — |
| 2 | [02-ui-port.md](02-ui-port.md) | Branch `feat/dominoes-ui`: the canvas design in Compose | Step 1 merged into `main` |
| 3 | [03-audio.md](03-audio.md) | Branch `feat/dominoes-audio`: music and SFX | Step 1 merged into `main`; it can run in parallel with step 2 |
| 4 | [04-icon.md](04-icon.md) | Branch `feat/dominoes-icon`: the catalog icon | Any time; it touches only one SVG file |

There is no engine-research step. The brief says that the Draw game is
small enough to write as original Kotlin, and the AI (including the Monte
Carlo level) is original too.

Steps 2 and 3 touch different packages (`ui/` and `audio/`). They touch the
store in one place only (the audio seam that step 1 already made), so you
can run them at the same time in separate worktrees.

## The source documents

- Brief: [`docs/miniapp/proposals/game.dominoes/brief.md`](../../miniapp/proposals/game.dominoes/brief.md)
- Canvas: "Funfolio Table Games",
  https://claude.ai/artifact/LtFe4CB7aHsnh7rcUzJq27. Read the files
  `Dominoes.dc.html`, `DominoesTable.dc.html` and `Main.dc.html`.
- The nearest model: Backgammon (`game/backgammon/`), which went through the
  same four steps. Its `AGENTS.md` and
  `docs/miniapp/proposals/game.backgammon/acceptance.md` record the seams.

## The owner's decisions for v1

The brief's open questions use the brief's recommendations:

1. AI opponents only (1, 2 or 3). There is no two-player mode on one
   device.
2. There is no Undo.
3. A player draws until the boneyard is empty. No tiles stay in the
   boneyard.
4. Block scoring: the lowest hand scores the sum of all other hands' pips.
5. Only the Draw game in v1. Keep the rules behind a `RuleSet` seam for
   Block and All Fives in v2.
6. Dominoes was off the allowlist until the owner reviewed it. The owner added it on 2026-11-19.

## Lessons from Backgammon (every prompt repeats the ones it needs)

- An agent used `git commit --amend` and took the owner's staged files into
  its commit. Commit only with `git commit -- <paths>`. Do not use
  `--amend`.
- The icon agent did not make a branch or a commit. Each prompt ends with a
  branch and a commit.
- Timing tests must test the deadline and cancellation, not a raw duration.
- The shared `ResultPanel` stacks two secondary actions below 280 dp. This
  is a known gap; report it, do not fork the component.
