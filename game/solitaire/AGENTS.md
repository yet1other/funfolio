# Solitaire MiniApp

Read [the AI contributor protocol](../../docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md)
before making changes. The human workflow is documented in
[the MiniApp contributor guide](../../docs/CONTRIBUTING_MINIAPP.md).

Use `MiniAppId("game.solitaire").storageKey(localName)` for every new persistent key. Never copy another plugin's key prefix.
Start every moko resource key (strings, plurals, images, files) with `solitaire_`: Android merges resource names app-wide.
This project is discovered on the next Gradle invocation, but is not shipped until a maintainer adds it to the production allowlist.
Verify it with `./gradlew :game:solitaire:verifyMiniApp`.
The session-owned Decompose component lives in `component/root/RootComponent.kt` (`RootComponent` + `DefaultRootComponent`); session UI lives in `ui/screen/root/RootContent.kt`.

Keep the rules pure and the state immutable, and keep UI side-effect free.

## Solitaire specifics

Klondike, Draw 1 or Draw 3, standard scoring, unlimited Undo. The scaffold's placeholder
`SolitaireGameState`/`SolitaireGameEngine` seam was removed: the rules live behind
`engine/SolitaireRules`.

- **Rules.** `engine/SolitaireRules` is the only entry: pure functions over the immutable models
  in `domain/model/` (`Card`, `Column`, `Deal`, `Move`, `Played`, `SolitaireState`). The draw
  count and the recycle penalty sit behind `RuleSet` (`DrawOne`, `DrawThree`). The deal comes
  from `engine/SolitaireRng` (SplitMix64 + Fisher–Yates), so a seed deals the same cards on
  Android and iOS. `SolitaireState.history` is the Undo stack: each `Played` keeps what Undo
  needs (reveal, score before, cards drawn), so Undo is exact, stock turns and recycles included.
  Tap-to-move (`tapMove`, `legalTargets`), the automatic finish (`canAutoFinish`,
  `nextFinishMove`) and Hint's fallback (`safeMove`) are pure functions here too.
- **Solver.** `engine/lonelybot/` is a port of [lonelybot](https://github.com/vuonghy2442/lonelybot)
  (MIT, commit `41023bcd7cd9ea90bfbe9540d0220289b564e3fb`); its `LICENSE` and `NOTICE` (with the
  list of changes) are in that directory, and every file starts with its source file and the
  licence. Do not edit the port except to follow upstream; keep it `internal`.
  `engine/SolitaireSolver` is the only entry: it maps a game position to lonelybot's mid-game
  facade (the solver sees the face-down cards and the stock order), searches with the full
  pruner, re-checks an "Unsolvable" with the rigorous cycle pruner (upstream issue #15), converts
  the line to standard moves and **replays every move through `SolitaireRules`**. A line counts
  only when the replay is legal and wins. Results: `Won(moves)`, `NoWin`, `Unknown` (limit,
  deadline or a failed replay). `engine/LongHashSet` (original) is the transposition table.
- **Hint.** `DefaultSolitaireSolverRunner` runs the solver on `Dispatchers.Default` with a 400 ms
  deadline and a 2 000 000-visit limit (`SolitaireHintBudget`); cancelling the caller stops the
  search within 256 visits. `SolitaireHint.of`: `Won` → its first move (the rest is cached, so a
  player who follows it gets the next hint without a search); `NoWin` → the safe move and the
  note "No sure win from here: undo to go back"; `Unknown` → the safe move without the note.
- **Deal lists.** `files/solitaire_deals_draw1.txt` and `files/solitaire_deals_draw3.txt`:
  2 000 solver-won seeds each, one per line, after a `#` header with the generator version, the
  master seed, the solver commit and the limits. The app deals the next seed of the mode's list
  (`used_seed_cursor_draw1/3`, wrapping after 2 000); the lists are in the generator's
  (pseudo-random) order. Replay deal uses the same seed. `SolitaireDealFiles` reads them through
  a platform binding (`androidMain`/`iosMain` `di/SolitairePlatformBindings`).
- **Store.** `component/game/store/SolitaireStore` owns the input (stock tap, tap-to-move,
  long-press selection with targets, move to a target, drop, a direct move), Undo, Hint, the
  automatic finish (one card every 80 ms), the win (900 ms before the result), the New deal and
  Replay dialog (`State.dialog`), the new-game sheet (`draftMode`, Deal) and the four-colour
  toggle. Undo and Hint are off during the finish and after the win; the game never declares a
  loss. One action publishes a list of visual events with increasing ids (`events`,
  `pendingEvents`, `Intent.EventPlayed`); a recreated screen never plays them again. Root
  (`component/root/RootComponent`) stacks Game and Result; Result is `ContentOnly`. A won deal
  reopens on its result with no sheet; the result's New deal opens the sheet.
- **Persistence.** `data/` writes the versioned `deal_snapshot` (v1: seed, draw count, every
  pile with its face-up runs, foundations, score, move count and the Undo stack as moves) after
  every move, plus `best_score_draw1`, `best_score_draw3`, `used_seed_cursor_draw1`,
  `used_seed_cursor_draw3`, `four_colour` and `tutorial_seen`. Load replays the moves from the
  seed and requires every saved pile, the score and the move count to match; otherwise the save
  is corrupt and the game starts on the sheet with a note.
- **Sound** goes only through `audio/SolitaireAudioPlayer` (one call per "Sound moments" row,
  `onFinishStep(index)` and `setTension`). `SolitaireAudio.program` is a placeholder built from
  existing presets for the composer to replace; the SFX names, the `tension` control and
  `SolitaireTension.of` (share of cards home, steps of 0.05; 1 during the finish) are the seam.
- **UI.** One full-screen table, no `AdaptiveGameScaffold`. `ui/table/TableGeometry` (the brief's size
  formulas) and `TableLayout` (where every card lies, pure) feed `SolitaireTable`, one Canvas that
  draws every card with the shared `:core:uikit` card; only a lifted run is its own layer.
  `TableMotion` starts a flight for each card whose place differs between two layouts, so moves,
  Undo, stock turns and the automatic finish share one path. Popups, flecks, presses and shakes come
  from events through `rememberFreshEvents`, so a recreated table never replays the last one.
  Colours are named tokens in `SolitaireColors.kt`. `ui/screen/game/` puts the action row under the
  table, or a 208 dp side panel in landscape (the table shrinks, the panel does not). The mode tab
  ("Draw 1" / "Draw 3") is `ui/screen/root/RootTopBarContent`, the only place the mode shows during play.
- **Tutorial.** `SolitaireLesson` is a scripted table in `State.lesson`, shown over the first deal
  until the tutorial was seen; the store plays only the step's own move and the deal stays untouched.

## Tests and gated runs

Normal tests run in `commonTest` on the iOS simulator (`./gradlew :game:solitaire:allTests`).
The port's fidelity: `LonelybotUpstreamTest` (the upstream unit and midgame tests) and
`LonelybotGoldenTest` (every golden seed up to 50 000 visits; the golden file holds upstream
`lonecli rate klondike-solver 0 <draw>` results for Klondike-Solver seeds 0–999, recorded at the
pinned commit, and the port must match the result, the total visits, the unique states and the
maximum depth exactly).

Gated runs are iOS tests in `src/iosTest/.../gated/`. They return at once unless an environment
variable is set; the simulator passes a host variable `SIMCTL_CHILD_<NAME>` to the test as
`<NAME>`. `--rerun` makes Gradle run the test again with the new environment.

```bash
# Generate the deal lists (writes both files; prints the winnable shares)
SIMCTL_CHILD_SOLITAIRE_GENERATE_DEALS="$PWD/game/solitaire/src/commonMain/moko-resources/files" \
  ./gradlew :game:solitaire:iosSimulatorArm64Test --tests '*SolitaireDealBankGenerator*' --rerun -i
# All 2 × 1 000 golden rows, and upstream's ignored no-cycle test
SIMCTL_CHILD_SOLITAIRE_FULL_GOLDEN=1 SIMCTL_CHILD_SOLITAIRE_NO_CYCLE=1 \
  ./gradlew :game:solitaire:iosSimulatorArm64Test --tests '*LonelybotGatedTest*' --rerun -i
# The solver benchmark (not a gate)
SIMCTL_CHILD_SOLITAIRE_BENCHMARK=1 \
  ./gradlew :game:solitaire:iosSimulatorArm64Test --tests '*SolitaireSolverBenchmark*' --rerun -i
```

The committed lists were generated on 2026-12-02 by generator 1 (master seed
`5769526867445289474`) on the iOS simulator (debug test binary), with the limits of 2 000 000
visits or 10 s per seed:

| Mode | Candidates | Kept (won) | No win | Dropped by a limit | Time |
|---|---|---|---|---|---|
| Draw 1 | 2 245 | 2 000 (89.08 %) | 162 | 83 | 771 s |
| Draw 3 | 2 486 | 2 000 (80.45 %) | 365 | 121 | 572 s |

The 10 s deadline depends on the machine, so another run may drop a different few seeds;
the visit limit and the kept seeds' wins do not (`SolitaireDealListTest` re-solves 200 seeds of
each list within the visit limit alone).

Status and evidence: `docs/miniapp/proposals/game.solitaire/acceptance.md`.
