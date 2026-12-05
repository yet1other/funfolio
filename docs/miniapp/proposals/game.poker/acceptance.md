# Poker acceptance record

**MiniApp:** `game.poker` (`:game:poker`) · **Branch:** `feat/game-poker` · **Shipping status:** NOT ALLOWLISTED

**Scope of this record:** the business logic (rules, AI, store, components, persistence, audio
seam) on `feat/game-poker`, built from `docs/design/poker/03-business-logic.md`, and the
presentation (the canvas design, which replaced the stage-3 placeholder screen), built on
`feat/game-poker-ui` from `docs/design/poker/04-ui-port.md`. The music and the sounds (stage 5)
have their own **Audio** section.

Owner decisions for v1 (relayed for this stage): not allowlisted; AI levels Loose, Steady and
Sharp; fixed blinds 10 / 20 and a starting stack of 2 000; no mucking (every live hand is shown at
a showdown); no pre-action buttons; the card face is the shared `:core:uikit` card.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | All rule and evaluator tests pass | `PokerBettingTest` (19): blinds and the button (heads-up too), short blinds, the big blind's option, clockwise action, skipped seats, minimum raises and bets, all-in raises that do and do not reopen the action, short all-ins that add up, no raise when nobody can answer, the uncalled bet, fold stats, raise sizes. `PokerShowdownTest` (15): main and side pots, odd chips, split pots, show order, table end, seeded determinism, the first button. `PokerEvaluatorTest` (7): every category with its kickers, the wheel, partial hands, 20 000 random hands against a brute-force reference | passed (JVM harness; CI iOS simulator) |
| 2 | Side pots correct in 1 000 seeded random all-in hands against a brute-force reference | `PokerRandomAllInTest.randomAllInHandsPayOutLikeTheBruteForceReference` | passed (JVM harness; CI iOS simulator) |
| 3 | Every contrast pair passes in `PokerColorsTest` | `ui/board/PokerColorsTest`: every contrast pair of the brief with `contrastRatio`, every token identity and every mix recipe | passed (CI iOS simulator) |
| 4 | No purchase, shop or currency symbol in any screen, string or asset (lint test over `poker_` strings) | `PokerAccessibilityTest.no_string_names_a_purchase_a_shop_or_a_currency` resolves every string and plural of the module and finds none of ¤ $ € £ ¥ ₽ ₾, "buy", "shop", "coin(s)", "cash" or "purchase" (format arguments such as `%1$s` are dropped first). The assets are the shared card and mark drawings; the module adds none | passed (CI iOS simulator) |
| 5 | Bust offers a free new table at once | `RootComponentTest.aBustOpensTheResultContentOnlyAndChangeTableOpensTheSheet`, `aFinishedSavedTableReopensOnItsResultWithoutTheSheet` (Free new table deals the same setup at once); `PokerStoreTest.goingBustEndsTheTable`, `leavingAsksFirstThenEndsTheTable` | passed (CI iOS simulator) |
| 6 | The card face matches Solitaire | Every face, back and slot is the shared `ge.yet.game.uikit.game.cards` card (`PokerBoard`, `PokerPlates`); `:core:uikit` is untouched; the side-by-side sheets show it | passed (code and CI render; not on a device) |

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
| Placeholder screen in `ui/placeholder/` | Stage 3 only; replaced and deleted by the presentation (below) | passed (superseded) |
| Full-game test: 200 seeded tables | `PokerFullGameTest`: 200 tables of 2 to 6 seats, all three levels at each table with 24 rollouts each (instead of 120 / 250 / 400) and at most 250 hands. JVM run: 148 tables reached an end, 25 758 hands, 95 826 decisions, 701 all-in raises. Every action legal, every chip kept after every action, every pot paid, the finished tables won by one seat holding every chip | passed (JVM harness; CI iOS simulator) |

## Not run here

| Check | Why | Status |
|---|---|---|
| `./gradlew :game:poker:…` on this machine | Google Maven is blocked here, so the project build cannot configure; CI on `feat/game-poker` is the compiler | not-run (CI used instead) |
| Android host tests | No game module enables an Android host test target (Gradle warns "android host tests are not enabled"), so `allTests` runs `iosSimulatorArm64Test` only | not-run |
| `:androidApp:assembleDebug` | Needs the Android build here | not-run |
| Android emulator, iOS simulator app run | Not available here | not-run |
| AI times on the emulator and the simulator | Not measured; JVM times only (below) | not-run |

## Presentation (stage 4, `feat/game-poker-ui`)

Built from `docs/design/poker/04-ui-port.md` and the canvas boards Poker, PokerTable and Cards.
CI (`poker-check.yml`) compiles Android and iOS and runs `allTests` on the iOS simulator.

| Requirement | Evidence | Status |
|---|---|---|
| The placeholder replaced by the canvas design | `ui/placeholder/` deleted; `ui/screen/game/PokerScreen`, `ui/board/`, `ui/screen/result/PokerResultContent`, `ui/tutorial/PokerTutorialOverlay` | passed (CI compile; side-by-side sheets) |
| One full-screen table, rows stacked from the top; no `AdaptiveGameScaffold` | `PokerScreen`; `PokerLayoutTest.portrait_rows_stack_from_the_top_as_on_the_canvas` (300 × 620: mat 288 × 234 at 6, 4; hole cards 60 × 84 at 10, 248; actions 288 wide) | passed (CI iOS simulator) |
| Landscape: the 240 dp panel keeps its width, the board shrinks | `PokerLayoutTest` at 620 × 248 and 568 × 248 (mat `W − 252`, panel content 230 dp at `W − 236`) | passed (CI iOS simulator) |
| Mode and level only in the `TopBarContent` tab | `RootTopBarContent` (`poker_mode_tab`); the table screen shows neither. The new-table sheet (where they are chosen) and the "Table won" detail ("6 seats · Sharp · 112 hands", as the brief asks) are the only other uses | passed (code) |
| Every colour a named token in `ui/board/PokerColors.kt`; mixes as hex with tested recipes | `PokerColorsTest` (token identities and mix recipes) | passed (CI iOS simulator) |
| Every card face and back is the shared `ge.yet.game.uikit.game.cards` card; `:core:uikit` untouched | `PokerBoard` (`CommunityCards`, `HoleCards`), `PokerPlates` (backs), `PokerResultContent`; `git diff a34312a -- core/` is empty | passed (code; sheets) |
| Shared components only | `ResultOverBoard`, `NewBestSequence`, `ClaudeBottomSheet`, `PaperDialog`, `TutorialOverlayScaffold`, `PopupPlacer` / `PopupTier`, `ParticleField`, `PaperIconButton`, the primary and secondary buttons. The raise slider is the module's own (no shared slider) | passed, with the gaps below |
| A sheet shows only when `sheetOpen && chromeVisible` | `PokerScreen` | passed (code) |
| A recreated board does not play the last event again | `PokerBoardReplayTest` (0 differing pixels after recreation). With the de-duplication broken on purpose (`rememberFreshEvent` returning every event) the test failed on CI run 47378226861 (654 pixels changed; the only failure of 116), and the break never reached this branch | passed (CI iOS simulator) |
| Accessibility: plate, pot, card and slider descriptions; a polite announcement of the newest action; 200% type | `PokerAccessibilityTest` (5, plus the strings lint) | passed (CI iOS simulator) |
| Side-by-side sheets at 300 × 620, light and dark | Temporary iOS harness on the throwaway branch `feat/game-poker-ui-shots` (deleted); remaining differences below | passed (CI iOS simulator render; not on a device) |

### Remaining differences from the canvas

Compared at 300 × 620 (and 620 × 248 landscape), light and dark, against the canvas boards
rendered from their own drawing code. The harness table reproduces the canvas "turn" stacks and
cards exactly; the other states are rendered from nearby store states.

- **Note line.** It reads the last action ("Flop · Lev calls 40"); the canvas shows the bet you
  face ("Flop · Kip bets 40").
- **⋯ (more).** It ends the note row in portrait (a 44 dp round button) instead of being a fourth
  button in the action row. In landscape the actions stack in two rows (Fold and Call, then Raise
  and ⋯); the canvas has one row of three.
- **Action widths.** Fold, Call and Raise are weighted 80 : 106 : 90, not 76 : 94 : 56, because the
  shared `PaperButton` padding ellipsizes "Raise" and "Call 40" at the canvas widths.
- **The last actor's pill is tinted** ("Call 40" on Lev), as the brief asks; the canvas "turn"
  board shows no tint.
- **Raise panel.** About 130 dp tall instead of 120, with a 36 dp slider band instead of 48, so the
  panel and the confirm row fit a 568 dp phone with 44 dp presets. The ½ pot preset is not
  highlighted when the value equals half the pot.
- **Seat marks** are the shared piece marks: Mo's ring draws as a small dot and Lev's square is
  hollow.
- **Card indices.** The shared card turns the bottom-corner index upside down; the canvas keeps it
  upright.
- **Fonts.** The renders use the test host's fonts, so weights and widths differ slightly.
- **Win moment.** The canvas "rewards" board is caught mid-animation (+120, +1 260, the
  "Kip · Full house" banner, "Table won"); the harness captures the settled table, so the popups
  were not compared. Its note wraps to two lines at 300 dp because ⋯ ends the row.
- **States.** The "special" and "blocked" renders are on the flop (pot 120) rather than the turn
  (pot 280), and the "rewards" render's pot is 420 rather than 480: fixture differences, not
  layout.

### Shared-component gaps

- **No shared slider.** The raise panel draws its own (track, thumb, 44 dp touch band, the
  slider semantics with ±big-blind custom actions).
- **The shared card draw takes no alpha.** Fades (the reduced-motion deal, the flips) wrap it in a
  `saveLayer`.
- **`PaperButton`'s 22 dp side padding** cannot fit the canvas action widths (76 / 94 / 56 in
  portrait, 70 / 72 / 74 in landscape).
- **The shared piece marks differ from the canvas seat marks** (Mo's ring, Lev's square).
- **The shared card's bottom index is rotated**, unlike the canvas cards.

### Not checked

| Check | Why | Status |
|---|---|---|
| iPhone Duo simulator (closed and open), Android emulator, iPad windows | No simulator, emulator or device here | not-run |
| `:androidApp:assembleDebug` | Google Maven is blocked here; CI compiles `:game:poker` for Android only | not-run |
| Real fonts in the renders | The harness renders with the test host's fonts | not-run |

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
- **Audio program.** Stage 3 shipped a preset-only stand-in; stage 5 replaced it (see "Audio").
  The 3 dB drop while you act is the `backdrop` control.
- **Banner.** `wantsBanner = true`, as in every other game.
- **Evaluator.** An original 21-subset evaluator, not a ported one, so there is no NOTICE or
  licence entry.
- **Commit order.** The store commit includes the repository and audio interfaces with an
  in-memory repository and a silent player; the persistence and audio commits replace them.
- **Scaffold.** The game profile's `PokerGameState`/`PokerGameEngine` and their tests were removed
  in the store commit; the rules are behind `PokerRules`.
- **Placeholder text** was English literals; the UI port deleted it with `ui/placeholder/`.

## Audio

**Branch:** `feat/game-poker-audio` (from `feat/game-poker` at `a34312a`), built from
`docs/design/poker/05-audio.md`. This section replaces the "preset-only stand-in" line under
Deviations and the audio-seam row's "presets only" wording above. Nobody has listened to the
music or the sounds; every check below is numeric.

| Requirement | Evidence | Status |
|---|---|---|
| Original "Late lounge" music: A minor, 70 BPM, no drum kit, clearly not Backgammon (A Phrygian dominant, 76, oud), Chess, Checkers or Dominoes | `PokerProgram`, `PokerScore` (A natural minor, triplet swing, vibraphone lead, upright bass, muted horn shells, 54-bar form); `program_declares_…`, `every_score_note_and_tonal_sfx_note_is_in_a_natural_minor` | passed (JVM harness; CI iOS simulator; numeric only, not heard) |
| Tension on quiet layers; louder with tension | snaps, comp, harmon horn at 0.60·t², 0.55·t³, 0.60·t⁴; `music_is_deterministic_quiet_click_free_and_grows_with_tension` (RMS rises 0 → 0.5 → 1, at least ×1.25) | passed |
| Presence thins the music while an AI thinks; backdrop −3 dB while you act | `the_music_thins_while_an_ai_thinks_and_drops_3_db_while_you_act` (presence 0 under 0.85× RMS, no click; backdrop 0 at 0.66–0.76× RMS) | passed |
| No clicks, including presence 0 | the largest sample step under 0.05 at tension 0, 0.5, 1 and presence 0; every voice decays inside its slot (`music_voices_stay_cheap_to_render`) | passed |
| One SFX per seam method; dry felt, card and clay-token sounds; no coins or jingles | 36 SFX (`PokerAudio.allSfx`); `each_sfx_meets_its_acoustic_brief` (peak, first-60 ms RMS, brightness, length for each) | passed |
| The most frequent sound has seeded variants, never twice in a row | deal: 5 variants; fold, flip: 3; calls, bets and raises: 3 per size; `a_deal_is_a_short_light_flick_…` | passed |
| More chips, more clicks (3–5, capped at 8); a raise is firmer | 3 / 5 / 8 clicks by size; `tokens_click_more_for_more_chips_and_a_raise_is_firmer` | passed |
| Tonal SFX in key, cadence direction | pot A4 → C5 → E5 → bell A5; table won A3 → … → E5 → bell A5; bust C4 → A3; `tonal_sfx_move_in_the_right_direction` | passed |
| A move at least 8 dB over the loudest music; SFX peaks well under the 0.9 limiter | every move's loudest 60 ms over 2.52× the music RMS at tension 1; every SFX peak under 0.6 (highest about 0.56) | passed |
| Control values through the adapter | `the_adapter_maps_…`, `controls_are_sent_only_when_they_change_…`, `thinking_fades_presence_…`, `rejected_commands_are_dropped_without_retry` | passed |
| Env-gated WAV preview writer | `iosTest/.../PokerAudioPreviewTest` (writes only when `FUNFOLIO_AUDIO_PREVIEW_DIR` is set) | passed (compiled; not run with the variable) |

**Render cost** (local JVM copy of the engine, OpenJDK 21, CPU time per 60 s of music at 44.1 kHz,
median of 7): Poker 2.33 s at tension 0 and 2.60 s at tension 1; Dominoes 1.88 s and 2.02 s;
Backgammon 2.23 s and 2.25 s. Poker costs about 1.25× Dominoes and 1.05–1.15× Backgammon, about
4 % of one core in real time.

**Deviations.** The SFX names are now variants (`poker_deal_1…5`, `poker_fold_1…3`,
`poker_flip_1…3`, `poker_chips_{size}_{variant}`, `poker_raise_{size}_{variant}`); the
`PokerAudioPlayer` interface is unchanged. The `backdrop` drop is one step, not a fade, because
`onYouToAct` is not suspending. The test renderer holds controls fixed for a whole render, so
the step itself (a 3 dB gain change on sounding notes) is not measured. The brief's `AnalogBass`, `SoftPad` and
`GlassBell` are replaced by game-owned voices: those presets sustain, and the engine cuts a note
at its slot end.

**Not run:** listening (nobody has heard it); `:miniapp:audio:allTests` and
`:miniapp:audio-presets:allTests` (the shared audio modules are not changed here, and the local
build cannot configure); `:androidApp:assembleDebug`, the emulator and the simulator app (not
available here); the level on a device speaker.

## Translation

| Criterion | Evidence | Status |
|---|---|---|
| Every app locale has every base key and placeholder | `python3 tools/l10n/check_moko_locales.py`: "OK: 1 module(s), 36 app locales, every key and placeholder matches base" (186 keys: 183 strings, 3 plurals) | passed |
| Plural categories per language | one/few/many/other in ru, uk, be, pl; six in ar; other only in ja, ko, zh, th, vi, id | passed (script) |
| No currency, purchase or shop wording in any locale | strings lint regex over every locale; az, hy, ka drop "free" from "Free new table" because their words for free carry money roots | passed |
| Game terms in the glossary | "Poker" section in `docs/design/release-2.5.0/glossary.md` | passed |
| Locales checked without a native speaker | da, de, fr, id, ja, nl, pl, ru, sv, zh | passed |
| Locales that need a native speaker | ar, az, be, bn, el, es, fi, he, hi, hu, hy, it, ka, kk, ko, ky, nb, pt, ro, tg, th, tk, tr, uk, uz, vi | open |
| Cut-off text on a 300 dp table (fi Kippaa/Panosta, pl pills with four-digit amounts, long ar/hi/bn hand names) | no emulator here | not run |

- "Your hand: %s" no longer lowercases the hand name, which broke German nouns and CJK names.
- ar and he add a left-to-right mark to `poker_popup_win` and also to `poker_popup_win_hand`, so "+480" does not read as "480+".
- In he, the seat name Lev (לב) is the same word as the hearts suit; a screen reader may confuse them.
