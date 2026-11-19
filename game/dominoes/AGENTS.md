    # Dominoes MiniApp

    Read [the AI contributor protocol](../../docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md)
    before making changes. The human workflow is documented in
    [the MiniApp contributor guide](../../docs/CONTRIBUTING_MINIAPP.md).

    Use `MiniAppId("game.dominoes").storageKey(localName)` for every new persistent key. Never copy another plugin's key prefix.
    Start every moko resource key (strings, plurals, images, files) with `dominoes_`: Android merges resource names app-wide.
    This project is discovered on the next Gradle invocation, but is not shipped until a maintainer adds it to the production allowlist.
    Verify it with `./gradlew :game:dominoes:verifyMiniApp`.
    The session-owned Decompose component lives in `component/root/RootComponent.kt` (`RootComponent` + `DefaultRootComponent`); session UI lives in `ui/screen/root/RootContent.kt`.
    

Keep the rules pure and the state immutable, and keep UI side-effect free.


## Dominoes specifics

The scaffold's placeholder `DominoesGameState`/`DominoesGameEngine` seam was removed: the rules
live behind `engine/DominoesRules`, as in Backgammon.

- **Rules.** `engine/DominoesRules` is the only entry: pure functions over the immutable
  models in `domain/model/` (`Tile`, `LineOfPlay`/`Placement`, `DominoesRound`,
  `DominoesMatch`, `RoundResult`, `MatchResult`). The game-specific parts (deal size, round 1
  lead, draw-or-pass, domino and block scoring, the match to 100) sit behind the `RuleSet`
  interface; v1 has one implementation, `DrawGame`. Block and All Fives are v2: add a
  `RuleSet`, do not branch inside `DominoesRules`.
- **Domain, not layout.** `LineOfPlay` gives the tiles in play order, the end each tile went to
  (`Placement.end`, null for the lead), the open ends and each tile's orientation (a double is
  `CROSSWISE` and is one end; no spinner). Lanes, turns and tile size are the UI's layout and
  are derived from that order (`LineOfPlay.ordered()` reads left to right).
- **Shuffle.** `engine/DominoesRng` is a SplitMix64 step over one Long; the match keeps its
  state (`DominoesMatch.rngState`), so a resumed match deals the same later rounds.
- **Voids.** `DominoesRound.voids` are the suits a seat showed it lacks (on a draw or a pass).
  A draw resets them to the open ends (the unseen tile may hold the older suits). A seat that
  draws a playable tile holds it against its voids only until it plays it on the same turn.
- **AI.** `ai/` reads only `DominoesView` (own hand, line, hand counts, boneyard count, voids).
  Levels 1–4 are `DominoesStrategy`/`DominoesHeuristics`; level 5 is `DominoesMonteCarlo` (200
  deals consistent with the voids, level 3 playouts for every seat, best mean round score,
  anytime). `DefaultDominoesAiRunner` runs on `Dispatchers.Default` with the level's deadline;
  tests check the deadline and cancellation with a test clock, never raw speed.
  `DominoesBenchmark` measures and never gates.
- **Store.** `component/game/store/DominoesStore` owns the turn rules (tap-tap, drop, Draw/Pass,
  500 ms AI minimum, 180 ms AI draws, 900 ms "Pass"), the per-seat `DominoesThinking` (start
  mark, minimum and deadline) and the round-end sequence. One-shot events have ids
  (`pendingEvent` + `Intent.EventPlayed`); a recreated screen must never play the last one
  again. Root (`component/root/RootComponent`) stacks Game, Round result and Match result;
  results are `ContentOnly`.
- **Persistence.** `data/` writes the versioned `match_snapshot` (v1) after every play, draw and
  pass, plus `levels_beaten` and `tutorial_seen`. Load replays the line and checks the 28
  tiles; any failure reports a corrupt save.
- **Sound** goes only through `audio/DominoesAudioPlayer`; `DominoesProgram` is a placeholder
  built from three presets for the composer to replace. The `tension` and `presence` controls
  and the SFX names in `DominoesAudio` are the seam.
- **UI.** `ui/table/` holds the mat Canvas (`DominoesMat`), the pure lane layout
  (`DominoesLineLayout`, tested by `DominoesLineLayoutTest`), tile drawing with cached pip paths, the
  tally rail, the effects layer (flights, popups, flecks) and the table's accessibility nodes; every
  colour is a named token in `DominoesColors.kt`. `ui/screen/game/` stacks the rows from the top
  (portrait) or beside the mat (landscape, a 280 dp panel); no `AdaptiveGameScaffold`. One-shot
  events go through `rememberFreshEvent`, so a recreated table never replays the last one. The mode
  tab ("3 opponents · level 2") is `ui/screen/root/RootTopBarContent`, the only place the opponent
  count and level show.
- Status and evidence: `docs/miniapp/proposals/game.dominoes/acceptance.md`.
