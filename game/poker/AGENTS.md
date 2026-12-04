    # Poker MiniApp

    Read [the AI contributor protocol](../../docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md)
    before making changes. The human workflow is documented in
    [the MiniApp contributor guide](../../docs/CONTRIBUTING_MINIAPP.md).

    Use `MiniAppId("game.poker").storageKey(localName)` for every new persistent key. Never copy another plugin's key prefix.
    Start every moko resource key (strings, plurals, images, files) with `poker_`: Android merges resource names app-wide.
    This project is discovered on the next Gradle invocation, but is not shipped until a maintainer adds it to the production allowlist.
    Verify it with `./gradlew :game:poker:verifyMiniApp`.
    The session-owned Decompose component lives in `component/root/RootComponent.kt` (`RootComponent` + `DefaultRootComponent`); session UI lives in `ui/screen/root/RootContent.kt`.
    

Keep the rules pure and the state immutable, and keep UI side-effect free.


## Poker specifics

No-Limit Texas Hold'em, 2 to 6 seats (you are seat 0; the AI seats are Kip, Mo, Ada, Rui and Lev
by seat index), fixed blinds 10 / 20, starting stack 2 000, play chips only. The scaffold's
`PokerGameState`/`PokerGameEngine` seam was removed: the rules live behind `engine/PokerRules`.

- **Simulated gambling.** Read the brief's binding rules before adding any string or screen: no
  purchases, no currency symbols or words, a free new table at once after a bust.
- **Rules.** `engine/PokerRules` is the only entry: pure functions over the immutable models in
  `domain/model/` (`Card`, `PokerTable`, `PokerHand`, `HandPlayer`, `HandEvent`, `HandResult`,
  `HandValue`). A hand runs `startHand` → `apply` while `BETTING` → `advance` at each
  `STREET_END` → `COMPLETE`. The store pauses at `STREET_END` before dealing the next street.
  Side pots are `PokerPots`; the evaluator (`PokerEvaluator`) is original (best 5 of 7 over the
  21 subsets) and is checked against a brute-force reference. No burn cards; the uncalled part
  of a bet goes back when the street closes; a short all-in reopens the action only when the
  short raises add up to a full raise.
- **Shuffle.** `engine/PokerRng` (SplitMix64). The table keeps the generator state
  (`PokerTable.rngState`), so a resumed table deals the same later hands; the first button is
  drawn from the seed.
- **AI.** `ai/` reads only `PokerView` (its own hole cards, the board, public chips, the action
  history and the fold rates). `PokerStrategy` plays Loose, Steady and Sharp; `PokerEquity` is
  the Monte Carlo rollout (Sharp narrows each opponent's range by its actions). The runner
  (`DefaultPokerAiRunner`) works on `Dispatchers.Default` with a deadline per level and returns
  its best action so far. Tests check the deadline and cancellation with a test clock, never raw
  speed; `PokerBenchmark` measures and never gates.
- **Store.** `component/game/store/PokerStore` owns the hand flow: the deal, the AI think time
  (seeded from the level's range, shown through `PokerThinking`), the street pause, the win, the
  showdown hold and the table end. One-shot visual events (`PokerVisualEvent`) have ids
  (`pendingEvent` + `Intent.EventPlayed`); a recreated screen must not play the last one again.
  Root (`component/root/RootComponent`) stacks Game and Result; Result is `ContentOnly`, and Back
  there goes to the host.
- **Persistence.** `data/` writes the versioned `table_snapshot` (v1) after every action, plus
  `best_stack`, `levels_beaten`, `tutorial_seen` and `four_colour`. The snapshot keeps the
  current hand as its deck and engine steps; load deals it again and replays every step, so any
  mismatch (an illegal step, a wrong card, a lost chip) reports a corrupt save.
- **Sound** goes only through `audio/PokerAudioPlayer`. `PokerProgram` is a placeholder built
  from the shared presets for the composer to replace; the `tension`, `presence` and `backdrop`
  controls and the SFX names in `PokerAudio` are the seam.
- **UI.** `ui/placeholder/` is a plain, unstyled screen for stage 3 (English literals, no
  design); the UI port replaces it. The mode tab ("6 seats · Steady") is
  `ui/screen/root/RootTopBarContent`.
- Status and evidence: `docs/miniapp/proposals/game.poker/acceptance.md`.


## Audio

This section replaces the "placeholder" wording of the **Sound** and **Audio program** notes above.

- **Program.** `audio/PokerProgram` is original and game-owned: "Late lounge" in A natural minor
  (no G sharp), 70 BPM, one engine cycle a 4/4 bar on a 12-step triplet grid. Six tracks:
  `poker_vibes` (soft-mallet vibraphone, the tune), `poker_bass` (upright, in two),
  `poker_horns` (muted two-note shells, once a bar), and three tension layers, `poker_snaps`,
  `poker_comp` (muted archtop, Charleston) and `poker_harmon` (harmon horn). The score is in
  `PokerScore`: chords, four 4-bar parts plus a 2-bar vamp, and a 54-bar `Form` of 16 sections.
- **Controls.** `tension` (default 0.10) gains the layers by 0.60·t², 0.55·t³ and 0.60·t⁴, so the
  snaps come first, then the comp, then the harmon horn; the core tracks rise only a little.
  `presence` (faded in 8 steps by the adapter) multiplies the three layers and takes the
  vibraphone to 60 %. `backdrop` maps 0..1 to 0.708..1 on every track (−3 dB while you act); the
  adapter steps it at once, because `onYouToAct` is not suspending.
- **Every music voice decays inside its slot** (sustain 0): the engine cuts a note at its slot end,
  and a voice runs for its whole slot, so slots are kept close to the envelope length (tested).
  Voices have at most four sines and no vibrato, FM or detune.
- **SFX.** `PokerAudio` holds the names. Deals (5), folds (3), flips (3), calls and bets (3 sizes ×
  3) and raises (3 × 3) are seeded variants played in a fixed no-repeat order per session
  (`dealVariant`, `foldVariant`, `flipVariant`, `chips`, `raise`; calls, bets and raises share one
  count). Size by chips put in: up to 3 big blinds, up to 15, more (3, 5, 8 token clicks). Tokens,
  taps and slides are click combs (equal-spaced partials, a click per base period; a rising base
  makes the clicks come faster). Tonal SFX (`tonalSfx`) use A-minor notes only.
- **Levels.** Music peaks at about 0.15 at full tension (tested under 0.35); SFX peaks stay
  under 0.6 (limiter 0.9); every move's loudest 60 ms is at least 8 dB over the music's RMS at
  full tension.
- **Tests.** `PokerAudioTest` (commonTest, with `PokerAudioAnalysis`) is numeric; nobody has
  listened. `iosTest/.../PokerAudioPreviewTest` writes WAVs and a stats file only when
  `FUNFOLIO_AUDIO_PREVIEW_DIR` is set (`SIMCTL_CHILD_FUNFOLIO_AUDIO_PREVIEW_DIR` for Gradle).
- Status and evidence: the **Audio** section of `docs/miniapp/proposals/game.poker/acceptance.md`.
