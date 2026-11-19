# Dominoes acceptance record

**MiniApp:** `game.dominoes` (`:game:dominoes`) · **Branch:** `feat/game-dominoes` · **Shipping status:** NOT ALLOWLISTED

**Scope of this record:** the business logic (rules, `RuleSet` seam, AI, store, components,
persistence, audio seam, placeholder screen) on `feat/game-dominoes`. The presentation (the
canvas design) and the music come in the later steps of `docs/design/dominoes/README.md`.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | All rule tests pass | `DominoesRulesTest` (22): deal sizes, seat order, the round 1 lead (highest double, else highest tile with the higher-end tie-break), later leads and the lead after a tied block, end matching, a crosswise double as one end, the choice of end, refused wrong ends, the draw-until-playable loop, the pass, domino scoring, block scoring, a block caused by a play, the tied block, the match end and the tie at the top, seeded determinism. `DominoesFullMatchTest`: 200 seeded AI matches (see below) | passed |
| 2 | Every contrast pair passes in `DominoesColorsTest` | UI step | not-run |
| 3 | The line of play never leaves the mat (28 tiles; 2, 3 and 4 players) | UI step (the layout is not in the domain) | not-run |
| 4 | Pips are countable at 40 × 20 dp | UI step, design review on a device | not-run |
| 5 | Resume restores the same table | `DominoesPersistenceTest` (8): mid-round with draws and voids, the RNG (same later deals), round 1's required lead, finished rounds and matches, corrupt saves; `DominoesStoreTest.aResumedMatchKeepsItsTableAndAResumedAiTurnStartsTheAiAgain`, `aResumedFinishedRoundGoesStraightToItsResult` | passed |

## Task requirements

| Requirement | Evidence | Status |
|---|---|---|
| Scaffold with `createMiniApp … -PminiAppProfile=game`; `createGameDominoesSessionGraph`; not allowlisted | `DominoesSessionGraph`; `settings.gradle.kts` untouched | passed |
| Rules as pure functions behind one internal `DominoesRules`; a `RuleSet` interface with one `DrawGame` | `engine/DominoesRules.kt`, `engine/RuleSet.kt` | passed |
| Seeded shuffle owned by the game, its state saved | `engine/DominoesRng.kt` (SplitMix64); `DominoesMatch.rngState`; `theSameSeedDealsTheSameMatch`, `aResumedMatchDealsTheSameLaterRounds` | passed |
| Domain models (tile, hands, boneyard order, line with ends and orientation, turn and passes, round and match results, voids); no layout in the domain | `domain/model/DominoesTile.kt`, `DominoesModel.kt`, `DominoesSetup.kt` | passed |
| Five original AI levels | `ai/DominoesStrategy.kt` (levels 1–4), `ai/DominoesMonteCarlo.kt` (level 5); `DominoesAiTest` (10), `DominoesMonteCarloTest` (8) | passed |
| The AI sees only the public table | `DominoesView`; `DominoesAiTest.theAiSeesOnlyThePublicTableAtLevelsOneToFour` (60 seeded positions, hidden tiles dealt again, same choice at levels 1–4) | passed |
| Search on `Dispatchers.Default`, cancelled on Back, hide and teardown; deadline per level; level 5 returns its best so far | `DefaultDominoesAiRunner`; runner tests with a test clock (`theRunnerStopsAtTheDeadline…`, `eachLevelHasItsOwnDeadline`, `theRunnerStopsWhenItsCoroutineIsCancelled`); `DominoesMonteCarloTest.theSearchStopsWhenTheBudgetIsSpent…`; `DominoesStoreTest.hidingCancelsTheAiAndShowingStartsItAgain`; the store's jobs are cancelled in `dispose` | passed |
| Level 5 speed measured in a separate benchmark, not a gate; release times on the Android emulator and the iOS simulator | `DominoesBenchmark`, `DominoesBenchmarkTest`; table below | passed |
| Store intents (select, play on an end, drop, Draw, Pass, Next round, New match, Review) and the turn rules (second tap plays a single legal end, wrong end refused, Draw then Pass primary, AI ≥ 500 ms, AI draws 180 ms apart, "Pass" 900 ms); no Undo | `DominoesStoreTest` (19) | passed |
| Root stack Game / Round result / Match result; `ContentOnly` on results | `RootComponentTest` (4) | passed |
| Mode tab "3 opponents · level 2" in `TopBarContent` | `DominoesSession.TopBarContent` → `RootTopBarContent` | passed (not rendered in a test) |
| Visual events with ids; no replay after recreation | `DominoesVisualEvent`; `DominoesStoreTest.aPlayedEventIsNotPlayedAgainByARecreatedScreen`, `aResumedFinishedRoundGoesStraightToItsResult` | passed |
| "Thinking" per seat with its start time | `DominoesStore.DominoesThinking(seat, startedAt, minimumMillis, maxMillis)`; `anAiPlaysNoSoonerThan500MsAndShowsThinkingWithItsStartTime` | passed |
| Persistence: `match_snapshot` v1, `levels_beaten`, `tutorial_seen`; saved after every play, draw and pass | `data/DominoesPersistence.kt`, `data/DominoesSchemas.kt`; store tests check the save after each | passed |
| Audio seam with `setTension` and `onAiThinking`; `DominoesTension.of`; adapter over `SessionAudioProgram` with the three presets | `audio/`; `DominoesAudioTest` (7, numeric only, not heard) | passed |
| Placeholder screen in `ui/placeholder/` | `DominoesPlaceholder.kt`; `DominoesPlaceholderTest` drives a tap-tap play through the real store | passed |
| Full-match test: 200 seeded matches, 2/3/4 players, mixed levels | `DominoesFullMatchTest`: 67 / 67 / 66 matches, 1,551 rounds, 40,318 moves; 1,378 dominoes, 169 blocks, 4 tied blocks. Every move legal, 28 tiles after every move, voids true, turn order, results and scores checked. **Level 5 is left out** (levels 1–4 only) to keep the run short | passed |

## Level 5 think-time benchmark (`ai/DominoesBenchmark`)

Positions: every turn with two or more legal plays in 6 seeded Club matches (2, 3 and 4
players): 622 positions; every second one for level 5. Level 5 runs all 200 deals with no
deadline, to see its raw cost. Milliseconds. Debug (unoptimized) iOS test binary for comparison:
level 5 mean 195.6 / p95 568 / max 580 ms (1 match).

| Target | Level 1 max | Level 2 max | Level 3 max | Level 4 mean / max | Level 5 mean / p95 / max |
|---|---|---|---|---|---|
| iOS simulator, release test binary | 0.01 | 0.00 | 0.01 | 0.01 / 0.10 | 18.7 / 54.4 / 114.5 |
| Android emulator (arm64, API 36), ART | 0.09 | 0.06 | 0.13 | 0.02 / 0.08 | 8.7 / 25.7 / 58.9 |

Every level is far under its limit (100 / 150 / 250 / 400 / 900 ms), so level 5 completes all
200 deals; the deadline stays as a safeguard. Level 5 was not measured on a physical device.

How it was run: iOS, `DominoesBenchmarkTest` with 6 matches from a release test binary (a
temporary, uncommitted build change). Android, the benchmark code compiled by
`compileAndroidMain` (a temporary, uncommitted copy plus a `main` driver), dexed with `d8` and
run with `dalvikvm64` on the emulator. No Gradle configuration was committed.

**Duels** (two-player matches to 100, seeded, seats alternating; iOS release binary; report only):

| Pairing | Matches | Stronger level wins |
|---|---|---|
| Level 2 vs level 1 | 200 | 67.5% |
| Level 3 vs level 2 | 200 | 68.5% |
| Level 4 vs level 3 | 200 | 67.5% |
| Level 5 vs level 3 | 60 | 90.0% |
| Level 5 vs level 4 | 60 | 78.3% |

## Deviations from the brief and the task

- **Lane layout is not saved.** The brief's Persistence list includes "lane layout"; the task
  keeps the layout out of the domain. The snapshot saves the tiles in play order with each
  tile's end, from which the UI derives the lanes again.
- **Block detection.** A round blocks as soon as no seat can play and the boneyard is empty,
  so the remaining seats do not each show a "Pass" first.
- **Voids after a draw.** A seat that draws a playable tile holds it against its voids until it
  plays it the same turn (the voids are what the table saw it could not play).
- **Level 5's score** is the seat's own round points when it wins the round and minus the
  winner's points when another seat wins (0 after a tied block).
- **The AI's draws happen while the seat shows "Thinking"**; the play comes no sooner than
  500 ms after the turn starts.
- **Commit order.** The store commit includes the repository and audio interfaces with an
  in-memory repository and a silent player; the persistence and audio commits replace them.
- **Scaffold.** The game profile's placeholder `DominoesGameState`/`DominoesGameEngine` and their
  tests were removed in the store commit; the rules are behind `DominoesRules`.
- **Placeholder text** is English literals, not resources, because the UI port deletes it.
