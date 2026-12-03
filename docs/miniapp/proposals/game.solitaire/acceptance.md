# Solitaire acceptance record

**MiniApp:** `game.solitaire` (`:game:solitaire`) · **Branch:** `solitaire` · **Shipping status:** Allowlisted by the owner on 2026-12-03

**Scope of this record:** stage 4, the business logic (rules, the lonelybot solver port, Hint,
deal lists, store, components, persistence, audio seam) on `solitaire`. The card face is stage 3
(`:core:uikit`). The table design, stage 5, is in the Presentation section; shipping, stage 9, and
the open items are at the end.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | All rule tests and the solver fixtures pass | `SolitaireRulesTest` (33): the deal layout and seed determinism, tableau and foundation building, runs, empty columns, Draw 1 and Draw 3 stock and waste, recycles, every score-table row and the floor at 0, Undo of every move kind, illegal moves, the automatic finish, tap-to-move order and refusal, the safe move, replay equals apply. `LonelybotUpstreamTest` (11), `LonelybotGoldenTest` (2: golden seeds up to 50 000 visits, result, visits, unique states and depth equal to upstream), `SolitaireSolverTest` (12), `SolitaireSolverRunnerTest` (4) | passed |
| 2 | 200 random seeds from each deal list are won by the solver in CI | `SolitaireDealListTest` (3): 200 random seeds per list re-solved within the 2 000 000-visit limit alone (no deadline), every replayed line legal and won; the cursor walks the list and wraps | passed |
| 3 | Contrast pairs in `SolitaireColorsTest` and `CardFaceColorsTest` | `SolitaireColorsTest` (2): 13 table pairs and 5 named mixes; `CardFaceColorsTest` (5) | passed |
| 4 | Longest column fits at 300 × 568 | `SolitaireLayoutTest`: 6 face down and 13 face up with 38 dp cards and strips of at least 12 dp | passed |
| 5 | Undo restores the state and the score | `SolitaireRulesTest` Undo tests; `SolitaireFullGameTest`: Undo of each whole won game (400 games) returns the first deal exactly; `SolitaireStoreTest` Undo tests | passed |
| 6 | Card face matches `Cards.dc.html`, and Poker renders the same face | `CardGeometryTest` (9) holds the sizes; the departures are listed below. The canvas is not in the repository, so it was not compared again at stage 9, and Poker does not exist yet | not-run |
| 7 | Court figures and head glyphs, golden images | `CourtFiguresTest` (6) checks the paths, boxes and symmetry. There are no golden images | not-run |
| 8 | Longest column fits at 414 × 736 with the 28 dp strip | `SolitaireLayoutTest`: the full face and `fullFaceStrip` are kept | passed |

## Task requirements

| Requirement | Evidence | Status |
|---|---|---|
| Scaffold `:game:solitaire`, `createGameSolitaireSessionGraph` | `SolitaireSessionGraph` | passed |
| Rules engine, internal, pure, immutable | `engine/SolitaireRules`, `RuleSet` (`DrawOne`, `DrawThree`), `SolitaireRng` (SplitMix64 + Fisher–Yates) | passed |
| lonelybot port (MIT, `41023bcd7cd9ea90bfbe9540d0220289b564e3fb`) with LICENSE and NOTICE | `engine/lonelybot/LICENSE` (copied from that commit), `NOTICE` (list of changes), a source and licence header in every file. `LICENSE` and `NOTICE` were missing until stage 9 | passed |
| Replay referee | `SolitaireSolver` replays every line through `SolitaireRules`; a failed replay is `Unknown`. `SolitaireSolverTest` covers it | passed |
| CyclePruner re-check of "Unsolvable" | `SolitaireSolver` re-checks with the rigorous cycle pruner (upstream issue #15); `SolitaireSolverTest` | passed |
| Golden file | `engine/lonelybot` golden: upstream `lonecli rate` for Klondike-Solver seeds 0–999, Draw 1 and 3. `LonelybotGoldenTest` (≤ 50 000 visits) in every run; the gated `LonelybotGatedTest` holds all 2 × 1 000 rows | passed (all 2 000 rows in the gated run) |
| Hint: 400 ms deadline; Won → first move; NoWin → safe move + note; Unknown → safe move | `SolitaireHint`, `DefaultSolitaireSolverRunner`, `SolitaireHintBudget`; `SolitaireSolverRunnerTest` (deadline and cancellation timing), `SolitaireStoreTest` hint tests (cached line, note, cancel on move and hide) | passed |
| Deal lists: 2 000 seeds each, gated generator, 2 000 000 visits or 10 s per seed | `data/SolitaireDealSeeds.kt`; `gated/SolitaireDealBankGenerator`; table below | passed |
| Tap-to-move and the automatic finish | `SolitaireRules.tapMove`, `canAutoFinish`, `nextFinishMove`; `SolitaireStoreTest` (finish one card every 80 ms, Undo and Hint off, win after 900 ms) | passed |
| MVIKotlin store, Decompose Root Game/Result, `ContentOnly` on Result | `SolitaireStore`, `SolitaireStoreFactory`, `RootComponent`; `RootComponentTest` (3) | passed |
| Visual events with ids, not replayed after recreation | `SolitaireVisualEvent`, `pendingEvents`, `Intent.EventPlayed`; `SolitaireStoreTest` | passed |
| New deal confirmation dialog in state | `State.dialog` (`NEW_DEAL`, `REPLAY`); `SolitaireStoreTest` | passed |
| A finished game reopens on its result with `sheetOpen = false` | `RootComponentTest` (plays known deal 37547 Draw 1 to the win, reopens, checks the result, the sheet and Back) | passed |
| Best score per mode with previous and new best | `Label.Won(previousBest, newBest)`, `SolitaireResultSnapshot`; `SolitaireStoreTest`, `SolitairePersistenceTest` | passed |
| Persistence: `deal_snapshot`, `best_score_draw1/3`, `used_seed_cursor_draw1/3`, `four_colour`, `tutorial_seen`; save after every move | `data/SolitairePersistence`, `data/SolitaireSchemas`; `SolitairePersistenceTest` (8: round trip mid-game and won, corrupt and mismatched saves, keys); store tests check the save after each move | passed |
| Audio seam `SolitaireAudioPlayer`, `SolitaireTension.of`, adapter over `SessionAudioProgram` | `audio/`; `SolitaireAudioTest` (3, numeric only, not heard) | passed |
| Full-game test: 200 deals per list to the win, every move legal, score matches the table, Undo of the whole game | `SolitaireFullGameTest` (2): 400 games; the score table is computed in the test, independently of the rules | passed |
| Deadline and cancellation timing tests | `SolitaireSolverRunnerTest` (4) | passed |
| Separate benchmark, not a gate; release times on the Android emulator and the iOS simulator | `gated/SolitaireSolverBenchmark`; table below | passed |
| Licence entry in `aboutlibraries.json` | `composeApp/.../files/aboutlibraries.json` (`io.github.vuonghy2442:lonelybot`), with the exact upstream licence text since stage 9 | passed |

Test counts (iOS simulator, `:game:solitaire:allTests`): 141 tests in 21 classes, 0 failures.
The four gated tests return at once without their variables.

## Presentation (stage 5)

The canvas design in Compose: one `Canvas` table (`ui/table`), the action row and the landscape
panel, the sheet, the dialogs, the three-step tutorial, the result and the moments.

| Check | Evidence | Status |
|---|---|---|
| Canvas states beside the app, light and dark | Turn, selection, tutorial, sheet, last moves, blocked, special, rewards, result and landscape rendered at the canvas size and compared by eye | passed |
| Layout sizes | `SolitaireLayoutTest` | passed |
| Popups and flecks do not replay after recreation | `SolitaireBoardReplayTest`; it fails when the de-duplication is not saveable | passed |
| Screen reader, 200 % text, targets | `SolitaireAccessibilityTest` (semantics only; VoiceOver and TalkBack were not used) | passed |
| Automatic finish and the win | The real store driven from a nearly won table, rendered frame by frame on iOS | passed |
| iPhone Duo simulator, closed and open | Started from the catalog: sheet, tutorial, hint, selection, moves, refusal, side panel | passed |
| Android emulator | Phone, tablet portrait and unfolded size: restored deal, hint, refusal, menu. Dark theme and landscape were not checked; the owner checks Android | not-run (partial) |
| iPad | No iPad simulator runtime is installed; the owner checks the iPad | not-run |

Differences from the canvas:

- Undo and Hint are 44 dp icon buttons, not text buttons, and the landscape panel does not repeat
  the mode (the host toolbar shows it).
- The result follows the shared `ResultPanel` order: the detail is above the score. A new best only
  adds the "Best score" stamp: the score shows once, and the old best is not shown.
- The refusal note can take two lines at 300 dp.
- There is no deal animation, and no M popup during the automatic finish.
- A card dropped on an illegal place returns without a note.
- Closing the first sheet deals the game drafted in it.

### Fixes after the stage 5 build was played (2026-12-03)

| Bug | Change | Evidence |
|---|---|---|
| The corner suit read as one more pip | It is smaller (13% of the width) and sits higher, above the first pip row; pips are 15% of the width, in a field of 33–67% × 32–68% | `CardGeometryTest` checks the drawn extents at 46–130 dp; the deck rendered at 46, 53, 54 dp and at tablet widths, light and dark, on iOS and Android |
| The "10" was cut off | Every rank stays between the outline and its neighbour; a wider one is condensed | `CardGeometryTest` measures each rank in the system font; the same renders |
| Overlapping cards merged in the dark theme | The 1 dp OliveGray outline is drawn in both themes, on faces, backs, lifted and flying cards | `CardFaceColorsTest`: at least 3:1 on Ivory and on the last-moved tint |
| No popup or flip after a process death | Only the store decides which events were played; the saved id in the UI is gone | `SolitaireBoardReplayTest`; a real process death on the emulator (`am kill`), then a move that turned a card |
| A refusal note came back | The player's next action removes the refusal from the store | `SolitaireStoreTest`, `SolitaireAccessibilityTest`; repeated on the emulator |
| The result showed a new best twice and wrapped its stamp | The stamp alone | `SolitaireResultPanelTest`: 280 dp panel with 160% text |

Departures from `Cards.dc.html`, all in the full face and the dark theme: the corner suit's size and
place, the rank 1 dp higher, the pip size and field, the condensed "10", and the dark outline.

## Deal lists

Generated on 2026-12-02 by generator 1 (master seed `5769526867445289474`) on the iOS simulator
(debug test binary), limits 2 000 000 visits or 10 s per seed.

| Mode | Candidates | Kept (won) | No win | Dropped by a limit | Time |
|---|---|---|---|---|---|
| Draw 1 | 2 245 | 2 000 (89.08 %) | 162 | 83 | 771 s |
| Draw 3 | 2 486 | 2 000 (80.45 %) | 365 | 121 | 572 s |

## Solver benchmark (`gated/SolitaireSolverBenchmark`, not a gate)

All 2 000 seeds of each list. "Deal": solve from the deal with the deal-list limit (2 000 000
visits, no deadline). "Hint": from the position 20 moves along the winning line, with Hint's own
budget (400 ms, 2 000 000 visits). Milliseconds.

| Target | Measurement | Median | p90 | p99 | Max | Visits/s | Hint won in 400 ms |
|---|---|---|---|---|---|---|---|
| Android emulator (arm64), ART | Deal Draw 1 | 0.2 | 3.7 | 102.1 | 348.3 | 7.2 M | |
| | Hint Draw 1 | 0.1 | 3.0 | 71.5 | 169.7 | 9.7 M | 2 000 / 2 000 |
| | Deal Draw 3 | 0.1 | 6.5 | 108.5 | 222.7 | 9.2 M | |
| | Hint Draw 3 | 0.1 | 3.3 | 49.0 | 190.1 | 9.9 M | 1 999 / 2 000 |
| iOS simulator, release test binary | Deal Draw 1 | 0.9 | 54.6 | 1 220.3 | 8 031.1 | 0.53 M | |
| | Hint Draw 1 | 0.8 | 15.2 | 279.2 | 401.5 | 2.4 M | 1 991 / 2 000 |
| | Deal Draw 3 | 0.6 | 27.7 | 360.3 | 906.5 | 2.4 M | |
| | Hint Draw 3 | 0.5 | 18.2 | 209.2 | 406.5 | 2.1 M | 1 993 / 2 000 |

The few hints past the deadline fall back to the safe move (no note), as designed. The iOS
build searches 3–14 times fewer visits per second than ART; not investigated (see deviations).
Not measured on a physical device.

How it was run: iOS, the gated test from a release test binary (a temporary Gradle init script
adding `binaries.test("bench", RELEASE)`, not committed), run with `xcrun simctl spawn` on the
iPhone Duo simulator. Android, a Java driver compiled against the module's `compileAndroidMain`
classes and the Kotlin standard library, dexed with `d8` and run with `app_process` on the
emulator. No Gradle configuration was committed.

## Gated runs

| Run | Command (in `game/solitaire/AGENTS.md`) | Status |
|---|---|---|
| Deal-list generator | `SIMCTL_CHILD_SOLITAIRE_GENERATE_DEALS=…` | passed (the committed lists) |
| Full golden (2 × 1 000 rows) and upstream's no-cycle test | `SIMCTL_CHILD_SOLITAIRE_FULL_GOLDEN=1 SIMCTL_CHILD_SOLITAIRE_NO_CYCLE=1` | passed (2026-12-02, debug binary: full golden 842 s, no-cycle 39 s) |
| Benchmark | `SIMCTL_CHILD_SOLITAIRE_BENCHMARK=1` | passed (table above) |

## Deviations from the brief and the task

- **Gated runs are iOS tests**, switched on by `SIMCTL_CHILD_<NAME>`, not Android host tests or
  Gradle tasks (the module has no Android host tests).
- **Commit order.** The store and components, persistence and audio seam are one commit: the
  Metro session bindings need all three to compile.
- **Hint at the deadline** returns the safe move (`Unknown`), not a best-so-far line: lonelybot's
  search has no partial line to offer.
- **Replay deal also asks for confirmation** (`Dialog.REPLAY`), like New deal.
- **Deal order.** The app deals the lists in the generator's (pseudo-random) order, with a
  cursor per mode that wraps after 2 000; there is no per-install shuffle.
- **The 10 s generator limit depends on the machine**, so another run may drop a different few
  seeds; the visit limit and the kept seeds' wins do not.
- **The winnable fixture's Draw 3 solve** needs about 19 M visits, so `SolitaireSolverTest`
  checks it in Draw 1 only.
- **iOS solver speed.** The Kotlin/Native build is markedly slower than ART on the same port;
  Hint still meets its deadline in 99.5–99.7 % of mid-game positions. Profiling it is a
  follow-up.

## Shipping (stage 9, 2026-12-03)

| Check | Evidence | Status |
|---|---|---|
| Allowlist | `settings.gradle.kts`; `:miniapp:bundle:verifyMiniAppBundle` | passed |
| `verifyMiniApp` | Passed with `--max-workers=2`. The first run, with every suite in parallel, failed on two AI think-time tests (`ChessSearchTest`, `CheckersAiTest`); both pass alone | passed |
| Android and iOS builds | `:androidApp:assembleDebug`, `:composeApp:linkDebugFrameworkIosSimulatorArm64`, the Xcode `iosApp` scheme after `integrateLinkagePackage` | passed |
| Catalog, Android emulator (unfolded size) | Icon and name shown; the game opens and restores a saved deal | passed |
| Catalog, iPhone Duo simulator (closed) | Icon and name shown; the game opens on the New deal sheet | passed |

## Open items

- iPad; Android dark theme and landscape phone; a physical device for the solver's speed.
- TalkBack and VoiceOver by ear; native-speaker checks of the translations (the list is in the
  glossary).
- Golden images of the court figures, and the same face in Poker (criteria 6 and 7).
- Shared components: `NewBestSequence` wraps its stamp on a 300 dp phone, `ResultPanel` stacks two
  secondary actions below 280 dp, the popup label is copied in each game, and Canvas drawing has
  no shared lifted shadow.
