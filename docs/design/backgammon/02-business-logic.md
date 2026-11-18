# Prompt 2: Backgammon rules, AI, store and persistence

## 1. Your task

You are a Kotlin Multiplatform developer on Funfolio. Build the business
logic of the Backgammon MiniApp, `:game:backgammon`, with this content:

- the rules engine, ported as `engine-decision.md` says;
- the AI;
- the Store;
- the Decompose components;
- persistence;
- the audio seam.

Do **not** build the final UI. Another agent ports the design after you.
Give the game a simple placeholder screen, so that it can run and you can
test it.

## 2. Read these files first

1. `AGENTS.md`. Read all of it.
2. `CONTRIBUTING_MINIAPP.md` and `docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md`.
3. The skills `.agents/skills/kotlin/`, `.agents/skills/decompose-mvikotlin/`
   and `.agents/skills/metro-di/`.
4. `docs/miniapp/proposals/game.backgammon/brief.md`.
5. `docs/miniapp/proposals/game.backgammon/engine-decision.md`. Follow its
   decisions.
6. The Chess module, `game/chess/`. It is the model for the structure:
   - the engine port and its adapter (`engine/`, `domain/`, `ChessRules`);
   - the cancellable AI runner (`ai/`);
   - the Store (`component/game/store/`);
   - the components (`component/root/`, `component/game/`,
     `component/result/`);
   - persistence (`data/`);
   - the audio seam (`audio/ChessAudioPlayer.kt`).

## 3. Scaffold

Run this command:

```bash
./gradlew createMiniApp -PminiAppId=game.backgammon -PminiAppName=Backgammon -PminiAppProfile=game
```

Keep the generated structure and names, including the namespaced Metro
factory (`createGameBackgammonSessionGraph`). Do not add Backgammon to the
`miniApps` allowlist in `settings.gradle.kts`.

## 4. What to build

### 4.1 Engine

- Port the wildbg rules engine (commit
  `d000b0e3c9b143640636882a657f27e67c89361f`, under Apache-2.0) into
  `ge.yet.game.backgammon.engine.wildbg`. Use the file table in
  `engine-decision.md`, "Files to port". The owner accepted every decision
  in that document. Also read "Owner overrides" at the top of the brief.
- Do not port the files that `engine-decision.md` excludes: `dice_gen.rs`,
  `cube.rs`, `onnx.rs`, the API, and the web, ubgi, C, WASM, coach and
  benchmark crates.
- Use the `NOTICE` text and the file header from `engine-decision.md`
  exactly.
- Keep the upstream structure where you can, so that a later reader can
  compare the port with the original.
- Add `LICENSE` and `NOTICE` in the engine package. Add the engine to the
  licence list in the same way as Chess (`aboutlibraries.json` and the
  licence docs).
- Port the upstream tests to `commonTest`.
- Put the engine behind one internal adapter, `BackgammonRules`. The rest
  of the module calls only `BackgammonRules`.
- Add the "Engine tests to write" from the brief. Each test must pass.
- Add the four *new* tests from the table "Brief test → upstream coverage"
  in `engine-decision.md`.
- Apply the section "Rules the candidate lacks, or does differently" of
  `engine-decision.md` in original code:
  - the absolute White/Black board around wildbg's side-to-move
    `Position`;
  - per-die legality in `BackgammonRules`: a single step is legal only if
    the remaining dice can still reach one of the legal final positions;
  - the opening roll and the turn flow;
  - the seeded RNG.

  Do not change the ported move-generation, scoring, input-encoding or
  search code. If you find a bug in it, report the bug, and fix it with a
  test and a line in `NOTICE`.

### 4.2 Domain

Make immutable models for these items:

- the position: 24 points, the bar and borne-off checkers for each side;
- the dice, the used dice and the side to move;
- one checker move (one die), and a full play;
- the result: winner, Single, Gammon or Backgammon, and the points.

Write the pip count, the legal moves for the next die and the "no legal
move" check. All of them are pure functions.

### 4.3 AI

Make five levels with the mapping in `engine-decision.md`, "Levels":

- **Levels 1–3:** original Kotlin. Use the behaviour in the brief's AI
  table and the hand-weighted features that it lists.
- **Levels 4–5:** port the wildbg evaluator layer into
  `ge.yet.game.backgammon.engine.wildbg.eval`. These are the files
  `Inputs`, `Probabilities`, `Evaluator`, `CompositeEvaluator` and
  `MultiPlyEvaluator`, with their upstream tests.
  - Replace `onnx.rs` with an original `MlpEvaluator`: Gemm, the
    activation (HardSigmoid for contact, `max(0, min(1, x/6 + 0.5))`;
    ReLU for race), three hidden layers, then Gemm and softmax. Use flat
    `FloatArray` weights. Evaluate a batch of positions as one
    matrix–matrix product.
  - **Weights.** Write a one-off conversion script. It changes
    `data/0021/contact.onnx` and `data/0022/race.onnx` from wildbg-training
    (commit `3c9f2655bd7ca26e4991af24732004a2a425a061`, CC0) into
    `backgammon_contact.bin` and `backgammon_race.bin`.
    - The output format is little-endian float16, with a small header that
      gives the layer sizes and the activation.
    - The script must check the SHA-256 of each source file against
      `NOTICE`. It must also check the exact op list (`Gemm`, the
      activation, `Softmax`) and the exact shapes, and stop on any
      difference.
    - Keep the script in `game/backgammon/tools/`, outside every source
      set. Do not commit the `.onnx` files.
    - Ship the `.bin` files as moko file resources. Load them once for
      each session, off the main thread.
  - **Golden test.** Build upstream wildbg at the pinned commit with the
    same two networks. Record its output for the starting position, three
    contact positions and three race positions. Write a test that checks
    our `MlpEvaluator` against these values: the equity within 0.005, and
    each probability within 0.01.
    - If float16 fails this test, use float32 weights, and report it.
    - Record how you made the golden values in the test file's comment.
  - **Benchmark gate (`engine-decision.md`, R3).** Measure the move
    generator, one `MlpEvaluator` batch, level 4 and level 5. Measure in a
    release build:
    - on the Android emulator;
    - on the iOS simulator;
    - on the owner's real device only if the owner gives you access.

    Report the times for each level. If level 5 goes past 1500 ms, apply
    the mitigations in R3, in this order:
    1. batched inference;
    2. top 4 plays instead of 6;
    3. an anytime deadline;
    4. the level 4 choice as the fallback.
  - Tune level 3 against level 4 in self-play duels (R7). Report the win
    rates.
- Run the search on `Dispatchers.Default` in a session coroutine. Cancel
  it on Undo, Back, hide and teardown.
- The runner enforces the time limit with a deadline. When the deadline
  comes, the search returns its best play so far.
- **Timing tests:** the earlier Chess AI tests failed under machine load,
  because they measured raw speed. Do not repeat this. Test that the runner
  obeys its deadline and its cancellation. Do not assert a strict raw
  duration. Measure speed in a separate benchmark that is not a gate.
- Make the dice come from a seeded RNG that the game owns. Save its state.
  Tests use a fixed seed.

### 4.4 Store and components

Use MVIKotlin and Decompose, as Chess does.

- `component/root/RootComponent.kt`: `RootComponent` and
  `DefaultRootComponent`, with a nested `Factory` and a `Child` stack
  (Game, Result).
- The Store intents: Roll, select a checker or slot, move, drag-drop,
  Undo, Done, Hint, New game, Resign and Review.
- Apply every turn rule in the brief:
  - Roll, then move one die at a time, then Done;
  - Undo works per die until Done;
  - no Undo after the game ends;
  - the AI waits 400 ms after its roll, then plays each move 420 ms
    apart;
  - "No legal move" passes the turn after 1500 ms for the player and
    after 900 ms for the AI;
  - the next tap clears the Hint.
- The frame mode is `ContentOnly` on the result child, and `Standard`
  everywhere else.
- `MiniAppSession.TopBarContent` shows the mode tab text ("Club · level 3"
  or "Two players").
- Publish visual events (moved, hit, entered, borne off, refused, no legal
  move, won) with an id for each event. A recreated screen must show the
  settled position and must **not** play the last event again. Chess had
  this bug; see `ChessBoardReplayTest`.

### 4.5 Persistence

- Use `MiniAppSessionContext.storage` and a versioned snapshot named
  `game_snapshot`. Use the fields that the brief's Persistence section
  lists.
- Also save `levels_beaten` and `tutorial_seen`.
- Save after every checker move and after every roll.
- On resume, the same position and the same dice come back. If it is the
  AI's turn, the AI starts again.

### 4.6 Audio seam

- Write `audio/BackgammonAudioPlayer.kt`, an interface with one method for
  each semantic event:
  - `onRoll`, `onSelect`, `onMove`, `onHit`, `onEnter`, `onBearOff`,
    `onIllegal`, `onNoMove`;
  - `onWin(kind)`, `onLoss`, `onNewBest`;
  - `setTension(level)`.
- Write a `BackgammonTension.of(position)`: low in the opening; higher
  while a checker is on the bar, when blots are in reach, and in a close
  race. Quantize it to steps of 0.05.
- Call the player from the Store, in the same way as Chess.
- Write a simple adapter over `SessionAudioProgram`. Use existing presets
  only: `WoodenPlacementThock`, `PlacementClick`, `SuccessSweep`. The
  composer replaces this program later. Keep the seam stable.

### 4.7 Placeholder screen

- Make one simple Compose screen that shows the following:
  - the position as text, or as plain boxes;
  - the dice;
  - the buttons Roll, Done and Undo;
  - a list of legal moves.
- It is a temporary screen. Do not style it. Put it in
  `ui/placeholder/`, so that the UI agent can delete it.

## 5. Rules (do not change these rules)

- Keep the engine and all implementation details `internal`. Only the
  plugin, the session binding, the child-graph factory and the app binding
  bridge cross the module boundary.
- Do not import `com.russhwolf.settings`, platform audio or native-ad
  modules.
- Do not touch `:core:uikit`, `:composeApp`, `:feature:*` or the native
  hosts.
- Do not touch the owner's uncommitted files:
  - `store-assets/`
  - `tools/store_screenshots/`
  - `app/iosApp/KotlinMultiplatformLinkedPackage/`
  - `.github/`
  - `.swiftpm-locks/`
  - the Xcode `Package.resolved`

## 6. Verification

```bash
./gradlew :game:backgammon:allTests
./gradlew :game:backgammon:validateMiniAppDependencies
./gradlew :game:backgammon:verifyMiniApp
./gradlew :game:backgammon:compileAndroidMain :game:backgammon:compileKotlinIosSimulatorArm64
./gradlew :androidApp:assembleDebug
```

Also write a full-game test: two AI players play 200 seeded games to the
end. Each game must end with a legal result. No game may break a rule.

## 7. Delivery

- Make a branch from `main`: `feat/game-backgammon`.
- Make small commits, each of which compiles. Use this order:
  1. the scaffold;
  2. the wildbg rules port and its tests;
  3. the adapter;
  4. the original AI for levels 1–3;
  5. the evaluator port, `MlpEvaluator`, the conversion script, the weights
     and the golden test;
  6. the benchmark and the tuning results;
  7. the store and the components;
  8. persistence;
  9. the audio seam;
  10. the placeholder screen;
  11. the docs, including the licence list for wildbg and the CC0 networks.
- Commit by explicit paths (`git commit -- <paths>`). The owner has staged
  files of their own.
- Do not push or merge.
- Add `docs/miniapp/proposals/game.backgammon/acceptance.md`, in the same
  format as Chess. Mark each criterion as passed, not run or blocked.
- Report:
  - the commits;
  - the test counts;
  - the commands that you ran and their exit codes;
  - each place where you departed from the brief;
  - what the UI agent and the composer must know about the seams.
