# Game pipeline: staged agent prompts for a new Funfolio game

These prompts build one new game as a MiniApp, in stages. Each stage goes to
a different agent. They are written in ASD-STE100 Simplified Technical
English. Backgammon and Dominoes were built this way; their prompts are in
`docs/design/backgammon/` and `docs/design/dominoes/`.

## How to use the templates

1. Copy this folder to `docs/design/<id>/`.
2. Replace the placeholders in every file:

   | Placeholder | Meaning | Example |
   |---|---|---|
   | `<Game>` | Display name | `Backgammon` |
   | `<id>` | Project and resource name (lower case, no dots) | `backgammon` |
   | `<Pkg>` | Kotlin class prefix | `Backgammon` |

   The MiniApp ID is `game.<id>`, the project is `:game:<id>`, the Kotlin
   package is `ge.yet.game.<id>`, and every resource key starts with `<id>_`.
3. Delete the stages that the game does not need (for example stage 2 when
   the rules are small), and say why in `docs/design/<id>/README.md`.
4. Add the facts that only this game has (rules source, AI levels, special
   states) where a template says **Game-specific**.
5. Give each prompt to an agent, in the order below. Check and merge each
   result into `main` before the next stage starts, unless the table says
   that two stages can run in parallel.

## The stages

| Stage | Prompt | Output | Starts after |
|---|---|---|---|
| 1 | [01-design.md](01-design.md) | A design canvas and `docs/miniapp/proposals/game.<id>/brief.md` | — |
| 2 | [02-engine-research.md](02-engine-research.md) | `engine-decision.md` (no code). Optional | Stage 1 approved |
| 3 | [03-business-logic.md](03-business-logic.md) | Branch `feat/game-<id>`: rules, AI, store, persistence, audio seam, placeholder screen | Stage 2 accepted, or stage 1 if there is no stage 2 |
| 4 | [04-ui-port.md](04-ui-port.md) | Branch `feat/<id>-ui`: the canvas design in Compose | Stage 3 merged |
| 5 | [05-audio.md](05-audio.md) | Branch `feat/<id>-audio`: original music and SFX | Stage 3 merged; parallel with stage 4 |
| 6 | [06-catalog-icon.md](06-catalog-icon.md) | Branch `feat/<id>-icon`: the catalog icon | Stage 3 merged; any time after |
| 7 | [07-translation.md](07-translation.md) | Branch `feat/<id>-l10n`: every app language | Stages 4 and 5 merged (the strings are final) |
| 8 | [08-ship.md](08-ship.md) | The allowlist entry, the store text, the acceptance record | The owner reviewed the game on a device |

## The owner's gates

The owner decides at these points. An agent does not decide for the owner:

- after stage 1: the brief's open questions and the canvas;
- after stage 2: each recommendation in `engine-decision.md`;
- after stage 4: the look on a real device, against the canvas;
- after stage 5: the sound, by ear (an agent can only measure it);
- before stage 8: the game goes on the allowlist only when the owner says so.

## Rules for every stage (every prompt repeats the ones it needs)

**Git**

- Work in a **worktree** (`git worktree add ../funfolio-<id>-<stage> -b <branch> main`).
  Do not switch the owner's checkout to another branch. An agent did this,
  and the owner's own commits landed on the wrong branch.
- Commit only with `git commit -- <paths>`. Do not use `git commit --amend`,
  and do not run `git commit` without paths. An agent amended a commit and
  took the owner's staged files into it.
- Each stage ends with a branch and commits. An icon agent once left its work
  uncommitted in the owner's checkout.
- Do not push or merge. The owner or the reviewing session does that.

**The owner's files**

- Do not touch uncommitted files in the owner's checkout, for example the
  generated iOS linkage files (`app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.swiftpm-locks/`, the Xcode `Package.resolved`) and `settings.gradle.kts`
  when it has uncommitted changes.
- An iOS app build can rewrite the linkage files. Checksum them before and
  after each build, and restore them if they change.

**Devices**

- Use the Android emulator and the iOS simulator. Do not use the owner's
  connected phone unless the owner says so.
- If you create a simulator, give it a clear name, delete it at the end, and
  never delete a simulator that you did not create.
- On the iOS simulator, wait about 300 ms after a tap before a screenshot.
  Do not tap during the push animation of a new screen; UIKit drops the tap.

**Scratch files**

- Put screenshots, renders and logs in your scratch folder, not in the
  repository. Send the important images with your report, then delete the
  image files.

**Tests**

- Test the behaviour, not the raw speed. AI timing tests that measured raw
  durations failed under machine load. Test that a runner obeys its deadline
  and its cancellation, and measure speed in a separate benchmark.
- A recreated screen must not play the last event again. Every game has a
  replay test for this.
- A finished game reopens on its result panel **without** an open modal
  sheet. Chess and Checkers froze because of this.

**Shared components**

- Use the shared Pressed Paper components. If a shared component cannot do
  what the canvas shows, report the gap and use the shared component. Do not
  fork it. Known gap: `ResultPanel` stacks two secondary actions below 280 dp.
