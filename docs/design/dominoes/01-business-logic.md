# Prompt 1: Dominoes rules, AI, store and persistence

## 1. Your task

You are a Kotlin Multiplatform developer on Funfolio. Build the business
logic of the Dominoes MiniApp, `:game:dominoes`, with this content:

- the rules of the Draw game, as original Kotlin;
- the AI, five levels;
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
4. `docs/miniapp/proposals/game.dominoes/brief.md`. These sections are the
   specification: "Rules", "Modes, undo and turn rules", "AI",
   "Persistence" and "Sound moments".
5. `docs/design/dominoes/README.md`, "The owner's decisions for v1".
6. The Backgammon module, `game/backgammon/`. It is the model for the
   structure, and it is the newest game:
   - the rules adapter (`engine/BackgammonRules.kt`) and the seeded dice
     RNG;
   - the cancellable AI runner with a deadline (`ai/`);
   - the Store with `pendingEvent` and `Intent.EventPlayed`
     (`component/game/store/`);
   - the components (`component/root/`, `component/game/`,
     `component/result/`);
   - persistence (`data/`);
   - the audio seam (`audio/BackgammonAudioPlayer.kt`), including
     `setTension` and `onAiThinking`;
   - `docs/miniapp/proposals/game.backgammon/acceptance.md`.

## 3. Scaffold

Run this command:

```bash
./gradlew createMiniApp -PminiAppId=game.dominoes -PminiAppName=Dominoes -PminiAppProfile=game
```

Keep the generated structure and names, including the namespaced Metro
factory (`createGameDominoesSessionGraph`). Do not add Dominoes to the
`miniApps` allowlist in `settings.gradle.kts`.

## 4. What to build

### 4.1 Rules

- Write the rules in `ge.yet.game.dominoes.engine` as pure functions over
  immutable models. Put them behind one internal object, `DominoesRules`.
  The rest of the module calls only `DominoesRules`.
- Put the Draw-game rules behind a `RuleSet` interface, with one
  implementation, `DrawGame`. Do not write Block or All Fives. The seam is
  for v2.
- Apply every rule in the brief's "Rules" section:
  - the 28-tile double-six set and the seeded shuffle;
  - the deal: 7 tiles for 2 players, 5 tiles for 3 or 4 players;
  - the seat order;
  - the lead in round 1 and in later rounds, including the lead after a
    tied block;
  - end matching; a double is crosswise and is one end (no spinner);
  - draw one tile at a time until the player can play; pass when the
    boneyard is empty;
  - domino scoring, block scoring, and the tied block (no score);
  - the match to 100, and another round on an exact tie.
- Write every test in the brief's "Engine tests to write".
- Make the shuffle come from a seeded RNG that the game owns. Save its
  state. Tests use a fixed seed.

### 4.2 Domain

Make immutable models for these items:

- a tile (`a|b`, with `a ≤ b`) and its pip total;
- a hand for each seat, and the boneyard in its order;
- the line of play: the tiles in order, the two open ends, and the
  orientation of each tile (horizontal, crosswise double);
- the turn, the seat to act and the passes;
- the round result (domino or block, the winner, the points) and the
  match result;
- the suits that each seat could not play (the AI uses this).

Keep the **layout** of the line (lanes, turns and tile size) out of the
domain. It belongs to the UI. The domain gives only the order of the tiles
and which end each tile went to.

### 4.3 AI

Make five levels, as the brief's AI table says. All of them are original
Kotlin.

- **Level 1:** a random legal tile.
- **Level 2:** the heaviest legal tile.
- **Level 3:** the heaviest tile, but keep a spread of suits in hand, and
  prefer doubles early.
- **Level 4:** level 3, plus the suits that each opponent could not play,
  to block them.
- **Level 5:** Monte Carlo. Deal the hidden tiles 200 times, consistent
  with the known passes. Play each candidate tile with level 3 for all
  seats to the end of the round. Choose the tile with the best expected
  round score.
- The AI sees only what a player at the table sees: its own hand, the line
  of play, the hand counts, the boneyard count and the passes. Write a test
  that proves this: two deals that differ only in hidden tiles give the
  same choice at levels 1–4.
- Run the search on `Dispatchers.Default` in a session coroutine. Cancel
  it on Back, hide and teardown.
- The runner enforces the brief's max think time with a deadline. When the
  deadline comes, level 5 returns its best tile so far.
- **Timing tests:** do not assert a strict raw duration. Earlier Chess
  tests failed under machine load because of this. Test that the runner
  obeys its deadline and its cancellation. Measure the speed of level 5 in
  a separate benchmark that is not a gate. Report the times in a release
  build on the Android emulator and the iOS simulator.

### 4.4 Store and components

Use MVIKotlin and Decompose, as Backgammon does.

- `component/root/RootComponent.kt`: `RootComponent` and
  `DefaultRootComponent`, with a nested `Factory` and a `Child` stack
  (Game, Round result, Match result).
- The Store intents: select a hand tile, play on an end, drag-drop, Draw,
  Pass, Next round, New match, and Review table.
- Apply every turn rule in the brief:
  - a tap on a hand tile selects it and gives its legal ends;
  - if only one end is legal, a second tap on the selected tile plays it;
  - a play on a wrong end is refused;
  - when the player cannot play, Draw is the primary action; each Draw
    draws one tile; when the boneyard is empty, Pass is the primary
    action;
  - each AI plays after 500 ms at least, and its draws come one by one,
    180 ms apart;
  - a pass shows "Pass" on that seat for 900 ms.
- There is no Undo.
- The frame mode is `ContentOnly` on the result children, and `Standard`
  everywhere else.
- `MiniAppSession.TopBarContent` shows the mode tab text
  ("3 opponents · level 2").
- Publish visual events (play, draw, pass, refused, domino, round points,
  block, match win) with an id for each event. Use `pendingEvent` and
  `Intent.EventPlayed(id)`, as Backgammon does. A recreated screen must
  show the settled table and must **not** play the last event again.
- Expose the "Thinking" state for each seat, with the think start time,
  so that the UI can fill the 2 dp bar over the real think time.

### 4.5 Persistence

- Use `MiniAppSessionContext.storage` and a versioned snapshot named
  `match_snapshot`. Use the fields that the brief's Persistence section
  lists.
- Also save `levels_beaten` and `tutorial_seen`.
- Save after every play, every draw and every pass.
- On resume, the same table comes back. If it is an AI's turn, the AI
  starts again.

### 4.6 Audio seam

Write `audio/DominoesAudioPlayer.kt`, an interface with one method for
each semantic event:

- `start`, `onSelect`, `onPlay`, `onDraw`, `onPass`, `onIllegal`;
- `onDomino`, `onRoundPoints(toPlayer: Boolean)`, `onBlock`;
- `onMatchWin`, `onMatchLoss`, `onNewBest`;
- `setTension(level)`;
- `suspend fun onAiThinking(thinking: Boolean)`. Copy the Backgammon
  pattern: the Store calls it in its own scope when an AI starts and stops
  thinking, when the AI is cancelled, and when the session is shown again.

Also:

- Write `DominoesTension.of(table)`: low at the deal; higher when hands
  are small, when the boneyard is empty, and when a player is near 100.
  Quantize it to steps of 0.05.
- Call the player from the Store, in the same way as Backgammon.
- Write a simple adapter over `SessionAudioProgram`. Use existing presets
  only (`WoodenPlacementThock`, `PlacementClick`, `SuccessSweep`). The
  composer replaces this program later. Keep the seam stable.

### 4.7 Placeholder screen

- Make one simple Compose screen that shows the following:
  - the seats, with their hand counts and scores, as text;
  - the line of play as text (for example `[6|6] [6|3] [3|1]`);
  - your hand as buttons, and the legal ends;
  - the buttons Draw and Pass, and the boneyard count.
- It is a temporary screen. Do not style it. Put it in
  `ui/placeholder/`, so that the UI agent can delete it.

## 5. Rules (do not change these rules)

- Keep the rules and all implementation details `internal`. Only the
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
  - `settings.gradle.kts`, if it has uncommitted changes.

## 6. Verification

```bash
./gradlew :game:dominoes:allTests
./gradlew :game:dominoes:validateMiniAppDependencies
./gradlew :game:dominoes:verifyMiniApp
./gradlew :game:dominoes:compileAndroidMain :game:dominoes:compileKotlinIosSimulatorArm64
./gradlew :androidApp:assembleDebug
```

Also write a full-match test: AI players play 200 seeded matches to the
end, with 2, 3 and 4 players and mixed levels. Each match must end with a
legal result. No match may break a rule. The tile count must always be 28.
To keep the run time down, you may leave level 5 out of this test, but say
so in the report.

## 7. Delivery

- Make a branch from `main`: `feat/game-dominoes`.
- Make small commits, each of which compiles. Use this order:
  1. the scaffold;
  2. the rules, the `RuleSet` seam and their tests;
  3. the AI for levels 1–4 and the cancellable runner;
  4. the level 5 Monte Carlo AI and the benchmark;
  5. the store and the components;
  6. persistence;
  7. the audio seam;
  8. the placeholder screen;
  9. the full-match test;
  10. the docs: the module `AGENTS.md` and
      `docs/miniapp/proposals/game.dominoes/acceptance.md`, in the same
      format as Backgammon. Mark each criterion as passed, not run or
      blocked.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths. The
  owner has staged files of their own, and an amend takes them into your
  commit. If a commit message is wrong, leave it and say so in the report.
- Do not push or merge.
- Report:
  - the commits;
  - the test counts;
  - the commands that you ran and their exit codes;
  - the level 5 times;
  - each place where you departed from the brief;
  - what the UI agent and the composer must know about the seams.
