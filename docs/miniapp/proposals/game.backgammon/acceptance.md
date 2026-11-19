# Backgammon acceptance record

**MiniApp:** `game.backgammon` (`:game:backgammon`) · **Branch:** `feat/game-backgammon` · **Shipping status:** Allowlisted by the owner on 2026-11-18

**Scope of this record:** the business logic (rules port, adapter, AI, store, components,
persistence, audio seam) on `feat/game-backgammon`, and the presentation (the canvas
design replacing the placeholder screen) on `feat/backgammon-ui`. The presentation rows
are under "Presentation" below.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | Every rule test passes | 100 ported upstream rule tests (`engine/wildbg/*Test`); the brief's engine tests and the four new tests from engine-decision.md in `BackgammonRulesTest` (higher die forced without a bar checker, a closed board for all 21 rolls, hit then re-entry across a side switch, zero playable dice); `BackgammonRulesPropertyTest` (per-die steps reach exactly wildbg's finals over 240 random turns); `BackgammonFullGameTest` (200 seeded AI games, 12,777 turns, every move through the per-die rules, every result legal) | passed |
| 2 | Every contrast pair passes in `BackgammonColorsTest` | `BackgammonColorsTest.every_contrast_pair_of_the_brief_holds` (all 45 ratios of the table with the shared `contrastRatio`, each within 0.01 of the brief), `the_dot_mark_needs_sixty_percent`, `the_named_mixes_match_their_recipes` | passed |
| 3 | The AI stays within its max think time and never blocks the main thread | Runner deadline and cancellation: `BackgammonAiTest.theRunnerStopsAtTheDeadline…` (test clock), `theRunnerStopsWhenItsCoroutineIsCancelled`; the search runs on `Dispatchers.Default`. R3 benchmark below: every level far under its limit on all three targets. No frame profile was taken | passed (frame profile not-run) |
| 4 | Undo works per die until Done | `BackgammonRulesTest.undoWorksPerDieUntilDone`, `BackgammonStoreTest.undoWorksPerDieUntilDone`; no Undo after the game ends (`bearingOffTheLastChecker…`) | passed |
| 5 | Save and resume restore the same dice and position | `BackgammonPersistenceTest` (mid-turn with a hit, RNG state, results, corrupt saves); `BackgammonStoreTest.aResumedGameKeepsItsPositionAndDice`, `aResumedAiTurnStartsTheAiAgain` | passed |
| 6 | Light and dark phones match the canvas | iOS renders of every canvas state at 300 × 620 in light and dark, each beside the canvas phone (rasterised from the committed `canvas/BackgammonBoard.dc.html`); remaining differences listed under "Presentation" | passed (differences listed) |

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
| Visual events with ids, no replay after recreation | `BackgammonStoreTest.aPlayedEventIsNotPlayedAgainByARecreatedScreen`; `BackgammonBoardReplayTest` (a recreated table is pixel-identical to the settled one; it fails when the de-duplication is removed) | passed |
| Persistence: `game_snapshot` v1, `levels_beaten`, `tutorial_seen`, saved after every move and roll | `BackgammonPersistenceTest` (6) | passed |
| Audio seam, `BackgammonTension`, adapter over `SessionAudioProgram` with the three presets | `BackgammonAudioTest` (5); store reports tension | passed (numeric only, not heard) |
| Placeholder screen in `ui/placeholder/` | Replaced by the canvas design and deleted | passed |
| 200-game full-game test | `BackgammonFullGameTest`: 78 single, 59 gammon, 63 backgammon | passed |

## Presentation (`feat/backgammon-ui`)

| Requirement | Evidence | Status |
|---|---|---|
| Canvas sources in the repository | `canvas/Backgammon.dc.html`, `BackgammonBoard.dc.html`, `Main.dc.html` | passed |
| One full-screen table, rows stacked from the top, board `B = W − 12`, `p = clamp(floor((H − 206) / 12), 28, 40)` | `TableMetrics`, `BackgammonPortraitLayout`; renders; `BackgammonAccessibilityTest.at_200_percent…` (board 300 × 452 incl. trays and overhang at 300 × 568) | passed |
| Landscape is the fit rule, not a second layout; no `AdaptiveGameScaffold` | `BackgammonLandscapeLayout`; the panel keeps at least 220 dp (open iPhone Duo, see deviations) | passed |
| Mode and level only in the host-bar tab | `BackgammonTopBarTab`; nothing in the viewport | passed |
| Board in one Canvas, paths and strokes cached per geometry | `BackgammonBoardCanvas`, `BoardDrawCache`; folded points with crease and shade, Dot/Ring checkers, counts over the per-point limit, bar band, trays with slabs | passed |
| Calm board: flat last-move tint, thin target ring, the hint is the only arrow, one pulse only on a refused move | renders 04, 05, 06; refused ring pulses once (`merge`) | passed |
| Every brief colour a named local token | `ui/board/BackgammonColors.kt` | passed |
| Input: tap-tap, drag with a lifted preview, nearest point centre, 44 dp bar and tray hit areas | `BoardGeometry.targetAt`, `trayHit`, `barHit`; tap-tap and drag played on the iPhone Duo | passed |
| Rows and actions (Undo, Roll/Done, ⋯ with Hint, New game, Resign) | `BackgammonRows.kt`; renders | passed |
| Feedback rows with `MotionTokens` and reduced-motion fallbacks; popups through `PopupPlacer` | board flights (snap, drop, clear, combo), dice tumble and pulse, `BackgammonBoardEffects` (S Hit, L Win, XL Gammon/Backgammon, 24 flecks, 6 dp punch) | passed (still frames only) |
| Wordless tutorial, two spotlights, first game only | `BackgammonTutorialOverlay`; renders 01; on the Duo it ended on the first real move | passed |
| Moments: new-game sheet, No legal move, result with Change level and Review, Resign dialog | `NewGameSheet`, player-row line, `BackgammonResultPanel`, `ResignDialog`; renders 02, 07, 09 | passed |
| Accessibility: one node per point, the bar and each tray; polite move announcements; 200% type | `BackgammonAccessibilityTest` (3) | passed |
| Real host on the iPhone Duo | Owner's uncommitted allowlist entry; app built for the simulator; linkage-package checksums identical before and after; new game, tap-tap, drag, Done, the AI's turn with the tint and the hit blot on the bar, open pose landscape | passed |

**Remaining differences from the canvas**

- The player row's dice follow the turn tab (8 dp gap) instead of sitting at x = 118.
- Undo is a 44 dp icon button (the brief) where the canvas draws a 72 dp "Undo" text button.
- The select state rings only the single-die targets (8 and 10); the canvas also rings the
  combined 5 + 3 landing on 5.
- The "last move" note names the moves in the bottom player's numbering; the canvas mock
  shows "Black 12–17, 12–20", which is not a legal pair of single dice.
- "No legal move" rings the waiting bar checker without a pulse (owner rule: a pulse only
  on a refused move); the dice still pulse once as the brief's table says.
- The tutorial's second step shows 24 → 18 only when a 6 was rolled, otherwise the legal
  move from the farthest point; when the opening roll falls to the player, the Roll
  spotlight is skipped (the opening dice are already rolled).
- A checker slides in one `snap` (160 ms) and lands with `drop` (180 ms) instead of one
  `snap` per point step, so long moves and the AI's 260 ms moves stay short.
- The tutorial scrim is the shared 55% (the canvas dark mock uses 72%) and has no Ivory
  spotlight ring; Skip is the shared 48 dp button.
- The result panel stacks Change level and Review (see shared-component gaps) and the rows
  fade under it, as in Chess.
- Popups: only the event's own tier shows (the canvas shows Hit, Win and Gammon together
  as a demo); L "Win" is for single games, XL for gammon and backgammon.
- Landscape keeps both trays as two halves of the tray column; the canvas draws one.

**Shared-component gaps (reported, not forked)**

- `ResultPanel` stacks two secondary actions below 280 dp of content width, so at 300 dp
  "Change level" and "Review" never share a row as the canvas shows.
- `PaperIconButton` is 48 dp and `PrimaryTerracottaButton` 52 dp; the action row holds them
  to the brief's 44 dp with a size modifier.
- `TutorialSkipButton` is at least 48 dp (brief: 44 dp); `TutorialOverlayScaffold` has one
  scrim alpha (55%) in both themes and no spotlight ring.
- `liftedPieceShadow` is a `Modifier` for composables, so the lifted checker inside the
  Canvas draws no shadow.
- There is no shared "more" (⋯) icon; a local `MoreDots` vector feeds `PaperIconButton`.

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
- **Tutorial:** the store keeps only `tutorial_seen` and `CompleteTutorial`; the overlay derives its step from the state (see Presentation).
- **Resign** in two-player mode resigns for the side to move.
- **First-open sheet:** before any checker has moved there is no game to return to, so
  putting the new-game sheet away starts the drafted game.
- **Landscape fit:** the board is `H − 12` tall unless that leaves the panel narrower than
  220 dp (the open iPhone Duo); then the board shrinks so the panel's buttons stay usable.

## Not verified

- Android on a device or emulator: only `compileAndroidMain` and `:androidApp:assembleDebug`
  ran; the UI was seen on iOS only.
- Motion in real time (only still frames, some mid-animation, were captured), and a
  screen reader in use (the semantics were checked in tests).
- Audio by ear.
- A frame profile while the AI thinks.

## Provenance

- Rules and evaluator: wildbg `d000b0e3c9b143640636882a657f27e67c89361f`, Apache-2.0 (elected
  from Apache-2.0 OR MIT); `LICENSE`, `NOTICE` and a header on every ported file.
- Networks: wildbg-training `3c9f2655bd7ca26e4991af24732004a2a425a061`, CC0-1.0, SHA-256 in `NOTICE`.
- Listed in `aboutlibraries.json` (wildbg, Apache-2.0; wildbg-training networks, CC0-1.0).
- Adapter, AI levels 1–3, `MlpEvaluator`, store, persistence, audio seam and presentation: original.
