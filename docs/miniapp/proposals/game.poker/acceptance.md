# Poker acceptance record

**MiniApp:** `game.poker` (`:game:poker`) · **Branch:** `feat/game-poker` · **Shipping status:** NOT ALLOWLISTED

**Scope of this record:** the business logic (rules, AI, store, components, persistence, audio
seam, placeholder screen) on `feat/game-poker`, built from `docs/design/poker/03-business-logic.md`.
The presentation (the canvas design replacing the placeholder screen) and the music come in later
steps of `docs/design/poker/README.md`.

Owner decisions for v1 (relayed for this stage): not allowlisted; AI levels Loose, Steady and
Sharp; fixed blinds 10 / 20 and a starting stack of 2 000; no mucking (every live hand is shown at
a showdown); no pre-action buttons; the card face is the shared `:core:uikit` card.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | All rule and evaluator tests pass | `PokerBettingTest` (19): blinds and the button (heads-up too), short blinds, the big blind's option, clockwise action, skipped seats, minimum raises and bets, all-in raises that do and do not reopen the action, short all-ins that add up, no raise when nobody can answer, the uncalled bet, fold stats, raise sizes. `PokerShowdownTest` (15): main and side pots, odd chips, split pots, show order, table end, seeded determinism, the first button. `PokerEvaluatorTest` (7): every category with its kickers, the wheel, partial hands, 20 000 random hands against a brute-force reference | passed (JVM harness; CI iOS simulator) |
| 2 | Side pots correct in 1 000 seeded random all-in hands against a brute-force reference | `PokerRandomAllInTest.randomAllInHandsPayOutLikeTheBruteForceReference` | passed (JVM harness; CI iOS simulator) |
| 3 | Every contrast pair passes in `PokerColorsTest` | Presentation stage | not-run (no colours in this stage) |
| 4 | No purchase, shop or currency symbol in any screen, string or asset (lint test over `poker_` strings) | The lint test comes with the UI strings. The strings in this stage (`poker_miniapp_title`, `poker_miniapp_description`, `poker_mode_tab`, `poker_seats`, `poker_level_*`) and the placeholder's literals show none of ¤ $ € £ ¥ ₽ ₾, "buy", "shop" or "coins" (checked by grep; the only `$` are the `%1$s` format arguments and Kotlin string templates) | not-run (no test yet) |
| 5 | Bust offers a free new table at once | `RootComponentTest.aBustOpensTheResultContentOnlyAndChangeTableOpensTheSheet`, `aFinishedSavedTableReopensOnItsResultWithoutTheSheet` (Free new table deals the same setup at once); `PokerStoreTest.goingBustEndsTheTable`, `leavingAsksFirstThenEndsTheTable` | passed (CI iOS simulator) |
| 6 | The card face matches Solitaire | Presentation stage (the shared `:core:uikit` card) | not-run |

## Task requirements

| Requirement | Evidence | Status |
|---|---|---|
| Scaffold `game.poker`, package `ge.yet.game.poker`, `createGamePokerSessionGraph`; not allowlisted | `PokerSessionGraph`; `settings.gradle.kts` untouched. The scaffold was made by running the generator's renderer directly, because `./gradlew createMiniApp` cannot configure here (Google Maven is blocked) | passed |
| Rules as pure functions behind one internal `PokerRules` | `engine/PokerRules.kt` (with `PokerPots`, `PokerEvaluator`, `PokerSizing`, `PokerRng`) | passed |
| Seeded shuffle owned by the game, its state saved | `engine/PokerRng.kt` (SplitMix64); `PokerTable.rngState`; `theSameSeedDealsTheSameTable`, `aResumedTableDealsTheSameNextHands`, `PokerPersistenceTest.aResumedTableDealsTheSameNextHands` | passed |
| Three original AI levels with the brief's think times | `ai/PokerStrategy.kt`, `ai/PokerEquity.kt`, `ai/PokerAiLevel.kt`; `PokerAiTest` (16) | passed |
| The AI sees only what its seat can see | `PokerView`; `theAiSeesOnlyWhatItsSeatCanSee`, `theViewHoldsNoOtherHoleCardsAndNoDeck` | passed |
| Search on `Dispatchers.Default`, cancelled on hide and teardown; a deadline per level; the best action so far at the deadline | `DefaultPokerAiRunner`; `theRunnerStopsAtTheDeadlineAndReturnsTheBestActionSoFar`, `eachLevelHasItsOwnDeadline`, `theRunnerStopsWhenItsCoroutineIsCancelled`; `PokerStoreTest.hidingStopsTheAiAndShowingStartsItAgain` | passed |
| AI speed measured in a benchmark, not a gate | `PokerBenchmark`, `PokerBenchmarkTest`; table below | passed (JVM only) |
| Store intents and the hand speed (deal 160 ms, 60 ms apart; street 600 ms; showdown hold 2 400 ms or a tap; next hand on tap, or by itself after 2 400 ms when you folded) | `PokerStoreTest` (18) | passed (CI iOS simulator) |
| Root stack Game / Result; `ContentOnly` on the result; reopen a finished table on its result with no sheet; Back | `RootComponentTest` (5) | passed (CI iOS simulator) |
| Mode tab "6 seats · Steady" in `TopBarContent` | `PokerSession.TopBarContent` → `RootTopBarContent` (`poker_mode_tab`, `poker_seats`, `poker_level_*`) | passed (compiled, not rendered in a test) |
| Visual events with ids; no replay after recreation | `PokerVisualEvent`; `PokerStoreTest.aPlayedEventIsNotPlayedAgain` | passed |
| "Thinking" per seat with its start time | `PokerStore.PokerThinking(seat, startedAt, thinkMillis, maxMillis)`; `yourCallLetsTheAiActAfterItsThinkTimeThenTheFlopComes` | passed |
| Persistence: `table_snapshot` v1, `best_stack`, `levels_beaten`, `tutorial_seen`, `four_colour`; saved after every action; resume at the same action | `data/PokerPersistence.kt`, `data/PokerSchemas.kt`; `PokerPersistenceTest` (10; also run in a scratch JVM harness) | passed |
| Audio seam with `setTension` and `onAiThinking`; `PokerTension`; adapter over `SessionAudioProgram` with presets only | `audio/`; `PokerAudioTest` (7, numeric only, not heard) | passed (CI iOS simulator) |
| Placeholder screen in `ui/placeholder/` | `PokerPlaceholderScreen`, `PokerPlaceholderResult` | passed (compiled; not run on a device) |
| Full-game test: 200 seeded tables | `PokerFullGameTest`: 200 tables of 2 to 6 seats, all three levels at each table with 24 rollouts each (instead of 120 / 250 / 400) and at most 250 hands. JVM run: 148 tables reached an end, 25 758 hands, 95 826 decisions, 701 all-in raises. Every action legal, every chip kept after every action, every pot paid, the finished tables won by one seat holding every chip | passed (JVM harness; CI iOS simulator) |

## Not run here

| Check | Why | Status |
|---|---|---|
| `./gradlew :game:poker:…` on this machine | Google Maven is blocked here, so the project build cannot configure; CI on `feat/game-poker` is the compiler | not-run (CI used instead) |
| Android host tests | No game module enables an Android host test target (Gradle warns "android host tests are not enabled"), so `allTests` runs `iosSimulatorArm64Test` only | not-run |
| `:androidApp:assembleDebug` | Needs the Android build here | not-run |
| Android emulator, iOS simulator app run | Not available here | not-run |
| AI times on the emulator and the simulator | Not measured; JVM times only (below) | not-run |

## AI think-time benchmark (`ai/PokerBenchmark`)

JVM (the local harness, OpenJDK 21), 67 decisions sampled from 2 seeded tables, each level at its
full rollout count with no deadline. Milliseconds.

| Level | Rollouts | Mean | p95 | Max | Deadline |
|---|---|---|---|---|---|
| Loose | 120 | 0.05 | 0.19 | 0.22 | 900 |
| Steady | 250 | 0.11 | 0.41 | 0.62 | 1 200 |
| Sharp | 400 | 0.30 | 0.96 | 1.17 | 1 600 |

The shown think time (600–1 600 ms) is a drawn minimum; the search itself is far under it.
The Android emulator, the iOS simulator and physical devices were not measured.

## Deviations from the brief and the task

- **Seats are identities.** Seat 0 is you; the AI seats are Kip, Mo, Ada, Rui and Lev by seat
  index. The snapshot saves stacks and out flags per seat; names and marks follow the index and
  are not saved.
- **The hand is saved as its deck and steps.** `table_snapshot` keeps the deck order and the engine
  steps of the current hand (actions, street deals, the showdown), plus the hole cards, board,
  street, bets and ledger as cross-checks. Load replays the steps on the engine.
- **No burn cards**; the board follows the hole cards in the deck.
- **A short big blind still sets the bet to 20** for the other seats.
- **The ledger gets one line when a street's betting closes**; the uncalled part of a bet goes
  back then.
- **The first button is drawn from the table seed.**
- **Folding is allowed even when a check is free** (the AI turns such a fold into a check).
- **Nobody may raise when no other seat can answer.**
- **Short all-ins that add up to a full raise reopen the action.**
- **Next hand.** The brief has two passages; the store starts the next hand by itself after
  2 400 ms only when you folded, and otherwise waits for "Next hand".
- **The showdown is not replayed on resume**; a hand restored at its end shows its result.
- **Result buttons.** Primary: "Free new table" after a bust, "New table" otherwise, both with the
  same setup; secondary: "Change table", which opens the sheet.
- **Leaving mid-hand** gives up the chips you had put in; the result shows the chips behind.
- **Audio program.** A preset-only stand-in for "Late lounge" (70 BPM, A minor, `AnalogBass`,
  `SoftPad`, `GlassBell`); the 3 dB drop while you act is the `backdrop` control.
- **Banner.** `wantsBanner = true`, as in every other game.
- **Evaluator.** An original 21-subset evaluator, not a ported one, so there is no NOTICE or
  licence entry.
- **Commit order.** The store commit includes the repository and audio interfaces with an
  in-memory repository and a silent player; the persistence and audio commits replace them.
- **Scaffold.** The game profile's `PokerGameState`/`PokerGameEngine` and their tests were removed
  in the store commit; the rules are behind `PokerRules`.
- **Placeholder text** is English literals, not resources, because the UI port deletes it.
