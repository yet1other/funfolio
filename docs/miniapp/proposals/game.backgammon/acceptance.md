# Backgammon acceptance record

**MiniApp:** `game.backgammon` (`:game:backgammon`) · **Branch:** `feat/game-backgammon` · **Shipping status:** NOT ALLOWLISTED

**Scope of this record:** the business logic (rules port, adapter, AI, store, components,
persistence, audio seam) and a temporary placeholder screen. The final UI is ported later
by another agent; its criteria are marked not-run here.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | Every rule test passes | 100 ported upstream rule tests (`engine/wildbg/*Test`); the brief's engine tests and the four new tests from engine-decision.md in `BackgammonRulesTest` (higher die forced without a bar checker, a closed board for all 21 rolls, hit then re-entry across a side switch, zero playable dice); `BackgammonRulesPropertyTest` (per-die steps reach exactly wildbg's finals over 240 random turns); `BackgammonFullGameTest` (200 seeded AI games, 12,777 turns, every move through the per-die rules, every result legal) | passed |
| 2 | Every contrast pair passes in `BackgammonColorsTest` | UI work, not in this scope | not-run |
| 3 | The AI stays within its max think time and never blocks the main thread | Runner deadline and cancellation: `BackgammonAiTest.theRunnerStopsAtTheDeadline…` (test clock), `theRunnerStopsWhenItsCoroutineIsCancelled`; the search runs on `Dispatchers.Default`. R3 benchmark below: every level far under its limit on all three targets. No frame profile was taken | passed (frame profile not-run) |
| 4 | Undo works per die until Done | `BackgammonRulesTest.undoWorksPerDieUntilDone`, `BackgammonStoreTest.undoWorksPerDieUntilDone`; no Undo after the game ends (`bearingOffTheLastChecker…`) | passed |
| 5 | Save and resume restore the same dice and position | `BackgammonPersistenceTest` (mid-turn with a hit, RNG state, results, corrupt saves); `BackgammonStoreTest.aResumedGameKeepsItsPositionAndDice`, `aResumedAiTurnStartsTheAiAgain` | passed |
| 6 | Light and dark phones match the canvas | UI work, not in this scope | not-run |

## Task requirements

| Requirement | Evidence | Status |
|---|---|---|
| wildbg rules port at `d000b0e3`, upstream tests, LICENSE/NOTICE, file headers | `engine/wildbg/` (9 files), `LICENSE` (upstream `LICENSE-APACHE`, blob `261eeb9e`), `NOTICE` verbatim from engine-decision.md | passed |
| One internal adapter `BackgammonRules`; absolute board, per-die legality, opening roll, turn flow, seeded RNG | `engine/BackgammonRules.kt`, `engine/BackgammonDiceRng.kt`; `BackgammonRulesTest` (31) and `BackgammonRulesPropertyTest` (1) | passed |
| Ported move generation, scoring, encoding and search unchanged | No algorithm change. One upstream test assertion depends on the network (see Deviations) | passed |
| Domain: position, dice, used dice, side, checker move, play, result; pure pip count, next-die moves, no-move check | `domain/model/`; `BackgammonRules.pipCount`, `legalMoves`, `hasNoLegalMove` | passed |
| Levels 1–3 original (random + direct bear-off, greedy, 1-ply over hand-weighted features) | `ai/BackgammonSearch.kt`, `ai/BackgammonEvaluation.kt`; `BackgammonAiTest` | passed |
| Evaluator port (inputs, probabilities, evaluator, composite, multi-ply) with upstream tests | `engine/wildbg/eval/` and 33 ported tests | passed |
| `MlpEvaluator` (Gemm, HardSigmoid/ReLU ×3, Gemm, softmax; flat FloatArray; batched) | `engine/MlpEvaluator.kt`; `MlpEvaluatorGoldenTest.aBatchEqualsSingleEvaluations` | passed |
| Conversion script with SHA-256, op-list and shape checks | `game/backgammon/tools/convert_wildbg_nets.py` (no third-party packages); run output matched the NOTICE hashes | passed |
| Weights as moko file resources, loaded once per session off the main thread | `files/backgammon_contact.bin` (375,132 B), `backgammon_race.bin` (365,532 B), float16; `data/BackgammonNetworks` (session scope, `Dispatchers.Default`) | passed |
| Golden test against upstream wildbg (equity ≤ 0.005, probabilities ≤ 0.01) | `MlpEvaluatorGoldenTest`: worst equity Δ 0.00056, worst probability Δ 0.00028 with float16 | passed |
| Benchmark gate R3 (release build) | Table below | passed |
| Level 3 tuned against level 4 (R7) | Table below | passed (report) |
| Store intents and turn rules (400 ms, 420 ms, 1500/900 ms passes, Hint cleared by the next tap) | `BackgammonStoreTest` (16 tests) | passed |
| Frame mode ContentOnly on Result, Standard elsewhere; mode tab in `TopBarContent` | `RootComponentTest`; `BackgammonSession.TopBarContent` | passed (tab text not rendered in a test) |
| Visual events with ids, no replay after recreation | `BackgammonStoreTest.aPlayedEventIsNotPlayedAgainByARecreatedScreen`; the placeholder claims each event once | passed (store level) |
| Persistence: `game_snapshot` v1, `levels_beaten`, `tutorial_seen`, saved after every move and roll | `BackgammonPersistenceTest` (6) | passed |
| Audio seam, `BackgammonTension`, adapter over `SessionAudioProgram` with the three presets | `BackgammonAudioTest` (5); store reports tension | passed (numeric only, not heard) |
| Placeholder screen in `ui/placeholder/` | Compiles for Android and iOS | passed (not run in the app, see below) |
| 200-game full-game test | `BackgammonFullGameTest`: 78 single, 59 gammon, 63 backgammon | passed |

## R3 think-time benchmark (`ai/BackgammonBenchmark`)

Positions: the turn starts of 6 seeded Club self-play games (275–286 positions; every third
for level 5). Level 5 is measured without a deadline, to see its raw cost. Milliseconds.

| Target | Move generator mean / max | Contact batch of 20 | Level 3 mean / max | Level 4 mean / p95 / max | Level 5 (top 6) mean / p95 / max | Level 5 (top 4) max |
|---|---|---|---|---|---|---|
| iOS simulator, release test binary | 0.07 / 1.78 | 1.41 | 0.10 / 2.15 | 0.99 / 3.10 / 19.0 | 93 / 311 / 448 | 278 |
| Android emulator (arm64, API 36), ART | 0.07 / 1.70 | 1.11 | 0.08 / 1.36 | 0.72 / 2.25 / 12.5 | 71 / 230 / 382 | 271 |
| Pixel 6a (API 37), ART | 0.19 / 6.35 | 1.85 | 0.28 / 4.15 | 1.26 / 4.05 / 22.2 | 127 / 403 / 929 | 505 |

Every level stays under its limit (100 / 200 / 400 / 900 / 1500 ms) everywhere, so of the R3
mitigations only batched inference is in use; level 5 keeps the top 6 plays, the anytime
deadline and the level 4 fallback stay in place as safeguards.

How it was run: iOS, `BackgammonBenchmarkTest` with 6 games from a release test binary
(a temporary, uncommitted build change). Android, the same benchmark code compiled by
`compileAndroidMain`, dexed with `d8` and run with `dalvikvm64` on the device (a temporary,
uncommitted driver). No Gradle configuration was committed.

## R7 duels (seeded, colours alternate)

| Pairing | Games | Result |
|---|---|---|
| Level 3 (first weights) vs level 4 | 400 | level 3 wins 18.3% |
| Level 3 (shipped point-building weights) vs level 4 | 400 + 600 | 20.3%, 19.2% |
| Other level 3 weight sets vs level 4 | 400–600 each | 16.0–17.8% |
| Level 2 vs level 1 | 400 | 99.5% |
| Level 3 vs level 2 | 400 | 71.8% |
| Level 5 vs level 4 | 200 | 54% |
| Level 3 vs level 4 with equity noise ±0.1 / ±0.2 / ±0.3 | 400 each | 26.5% / 40.3% / 49.8% |
| Level 4 with noise ±0.1 / ±0.2 / ±0.3 vs level 4 | 400 each | 41.5% / 28% / 21.5% |

Hand-weighted features plateau near 20% against the network, so the gap between Club and
Strong is large. Level 4 ships without noise; `BackgammonNetworkPlayer(levelFourNoise = …)`
is ready if the owner wants a softer Strong (±0.1 keeps it clearly above Club). Owner decision.

## Deviations from the brief and the task

- **Upstream test `gameOverOngoing`** asserts −1 < equity < 0 for an out-of-distribution race.
  That holds for the networks bundled with wildbg (−0.80); upstream wildbg built with the CC0
  race net #22 returns +0.7068, and so does our port. The test pins the upstream value with the
  shipped net. This is a weakness of net #22, not a port bug.
- **Android weight loading** needs the app `Context` (moko raw resources). A platform binding
  container contributed to `AppScope` (`androidMain`/`iosMain` `BackgammonPlatformBindings`)
  provides the reader; this is the first game with platform source sets.
- **Licence list** is `:composeApp`'s `aboutlibraries.json`, as for Chess. The task forbids
  touching `:composeApp` but asks for this entry; it is a data-only change in its own commit.
- **Commit order:** the store commit includes the repository and audio interfaces with an
  in-memory repository and a silent player, replaced in the persistence and audio commits.
- **Tutorial:** only `tutorial_seen` and a `CompleteTutorial` intent; the overlay is UI work.
- **Resign** in two-player mode resigns for the side to move.

## Not verified

- The placeholder screen inside the app: the game is not allowlisted, so no app build
  includes it, and allowlisting is not allowed here. `:androidApp:assembleDebug` passes
  without it.
- Colours, contrast, layout, motion and accessibility (UI work).
- Audio by ear.
- A frame profile while the AI thinks.

## Provenance

- Rules and evaluator: wildbg `d000b0e3c9b143640636882a657f27e67c89361f`, Apache-2.0 (elected
  from Apache-2.0 OR MIT); `LICENSE`, `NOTICE` and a header on every ported file.
- Networks: wildbg-training `3c9f2655bd7ca26e4991af24732004a2a425a061`, CC0-1.0, SHA-256 in `NOTICE`.
- Listed in `aboutlibraries.json` (wildbg, Apache-2.0; wildbg-training networks, CC0-1.0).
- Adapter, AI levels 1–3, `MlpEvaluator`, store, persistence, audio seam and placeholder: original.
