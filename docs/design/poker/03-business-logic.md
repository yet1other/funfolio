# Stage 3: Poker rules, AI, store and persistence

## 1. Your task

You are a Kotlin Multiplatform developer on Funfolio. Build the business
logic of the Poker MiniApp, `:game:poker`:

- the rules engine (ported, if `engine-decision.md` says so, or original);
- the AI levels;
- the Store and the Decompose components;
- persistence;
- the audio seam;
- a simple **placeholder screen**, so that the game runs and can be tested.

Do not build the final UI. Another agent ports the design after you.

## 2. Read these files first

1. `AGENTS.md`. Read all of it.
2. `CONTRIBUTING_MINIAPP.md` and `docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md`.
3. `.agents/skills/kotlin/`, `.agents/skills/decompose-mvikotlin/` and
   `.agents/skills/metro-di/`.
4. `docs/miniapp/proposals/game.poker/brief.md` and, if it exists,
   `engine-decision.md`. Follow the owner's decisions in them.
5. The newest games, as the model: `game/dominoes/` (original rules,
   Monte Carlo AI) and `game/backgammon/` (a ported engine behind an
   adapter). Read with special care:
   - the rules adapter and the seeded RNG;
   - the cancellable AI runner with a deadline;
   - the Store with `pendingEvent` and `Intent.EventPlayed(id)`;
   - `component/root/RootComponent.kt` (Game and Result children,
     `frameMode`);
   - the audio seam with `setTension` and `onAiThinking`;
   - the module `AGENTS.md` and `acceptance.md`.

## 3. Scaffold

In a worktree on a new branch from `main` (section 8), run:

```bash
./gradlew createMiniApp -PminiAppId=game.poker -PminiAppName=Poker -PminiAppProfile=game
```

Keep the generated names, including the namespaced Metro factory. Do **not**
add the game to the `miniApps` allowlist in `settings.gradle.kts`.

## 4. What to build

### 4.1 Rules

- Put the rules behind one internal adapter, `PokerRules`. The rest of the
  module calls only that adapter.
- **Ported engine:** use the file table, the `LICENSE`/`NOTICE` text and the
  upstream tests from `engine-decision.md`. Keep the upstream structure. Do
  not change the ported algorithms; if you find a bug, report it, and fix it
  with a test and a line in `NOTICE`. Add the engine to the licence list as
  Chess does (`aboutlibraries.json`).
- **Original rules:** pure functions over immutable models. If the brief asks
  for variants later, put the rules behind a `RuleSet` interface.
- Write every test in the brief's "Engine tests to write".
- The game owns a seeded RNG. Save its state. Tests use a fixed seed.

### 4.2 AI

- Make the levels in the brief's AI table.
- The AI sees only what a player at the table sees. Write a test for this
  when the game has hidden information.
- Run the search on `Dispatchers.Default` in a session coroutine. Cancel it on
  Back, hide and teardown. A deadline enforces the brief's max think time;
  at the deadline the search returns its best move so far.
- **Timing tests:** test the deadline and the cancellation. Do not assert a
  raw duration. Measure speed in a separate benchmark that is not a gate, and
  report the release-build times on the Android emulator and the iOS
  simulator.

### 4.3 Store and components

- MVIKotlin and Decompose, as in Dominoes. `RootComponent` with a `Child`
  stack (Game, Result). The frame mode is `ContentOnly` on the result child
  and `Standard` elsewhere.
- Apply every turn rule in the brief (timings, refusals, passes, undo).
- `MiniAppSession.TopBarContent` shows the mode tab text.
- Publish visual events with an id. A recreated screen shows the settled
  position and does **not** play the last event again.
- A finished game reopens on its result panel with **no** open sheet
  (`sheetOpen = false` on restore). The result panel's New game opens the
  sheet. Write a root test: play to the end, reopen, check the sheet and
  Back.

### 4.4 Persistence

- `MiniAppSessionContext.storage` with a versioned snapshot. Use the fields in
  the brief's Persistence section. Also save `levels_beaten` and
  `tutorial_seen`.
- Save after every move. On resume, the same position comes back; if it is
  the AI's turn, the AI starts again.

### 4.5 Audio seam

- `audio/PokerAudioPlayer.kt`: one method for each semantic event in the
  brief's "Sound moments", plus `setTension(level)` and
  `suspend fun onAiThinking(thinking: Boolean)`. Copy the Dominoes pattern.
- `PokerTension.of(state)`, quantized to steps of 0.05.
- A simple adapter over `SessionAudioProgram` with existing presets only. The
  composer replaces the program later; keep the seam stable.

### 4.6 Placeholder screen

One plain Compose screen in `ui/placeholder/`: the position as text, the
legal moves as buttons, and the main actions. Do not style it.

## 5. Rules (do not change these rules)

- Keep the engine and implementation details `internal`. Only the plugin,
  the session binding, the child-graph factory and the app binding bridge
  cross the module boundary.
- Do not import `com.russhwolf.settings`, platform audio or native-ad
  modules. Do not touch `:core:uikit`, `:composeApp`, `:feature:*` or the
  native hosts (the licence list in `aboutlibraries.json` is the one
  exception, in its own commit).

## 6. Verification

```bash
./gradlew :game:poker:allTests
./gradlew :game:poker:validateMiniAppDependencies
./gradlew :game:poker:verifyMiniApp
./gradlew :game:poker:compileAndroidMain :game:poker:compileKotlinIosSimulatorArm64
./gradlew :androidApp:assembleDebug
```

Also write a full-game test: AI players play 200 seeded games to the end;
every game ends legally and breaks no rule. You may leave the slowest level
out to keep the run short; say so.

## 7. Write the acceptance record

`docs/miniapp/proposals/game.poker/acceptance.md`, in the Dominoes format.
Mark each criterion passed, not run or blocked, with its evidence.

## 8. Delivery

- Work in a worktree on `feat/game-poker` from `main`. Do not switch the
  owner's checkout.
- Small commits that each compile, in this order: scaffold; rules and tests;
  AI and runner; store and components; persistence; audio seam; placeholder
  screen; full-game test; docs.
- Commit only with `git commit -- <paths>`. Do not use `--amend`. Do not push
  or merge.
- Report: the commits, the test counts, the commands with exit codes, the AI
  times, each departure from the brief, and what the UI agent and the
  composer must know about the seams.
