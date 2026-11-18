    # Backgammon MiniApp

    Read [the AI contributor protocol](../../docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md)
    before making changes. The human workflow is documented in
    [the MiniApp contributor guide](../../docs/CONTRIBUTING_MINIAPP.md).

    Use `MiniAppId("game.backgammon").storageKey(localName)` for every new persistent key. Never copy another plugin's key prefix.
    Start every moko resource key (strings, plurals, images, files) with `backgammon_`: Android merges resource names app-wide.
    This project is discovered on the next Gradle invocation, but is not shipped until a maintainer adds it to the production allowlist.
    Verify it with `./gradlew :game:backgammon:verifyMiniApp`.
    The session-owned Decompose component lives in `component/root/RootComponent.kt` (`RootComponent` + `DefaultRootComponent`); session UI lives in `ui/screen/root/RootContent.kt`.
    

## Backgammon specifics

- `engine/wildbg/` (rules) and `engine/wildbg/eval/` (evaluator) are a port of wildbg
  (Apache-2.0; see its `LICENSE`, `NOTICE` and file headers). Do not change their move
  generation, scoring, input encoding or search; add missing rules in the adapter. A bug
  fix there needs a test and a line in `NOTICE`.
- Everything else reaches the engine only through `engine/BackgammonRules` (absolute
  board, per-die legality, opening roll, turn flow, seeded dice) and the plain types in
  `domain/model/`. `engine/MlpEvaluator` (original forward pass) and
  `engine/BackgammonNetwork` wrap the evaluator layer for the AI.
- The network weights are moko file resources (`files/backgammon_*.bin`, float16)
  converted by `tools/convert_wildbg_nets.py`; never commit the `.onnx` sources. Android
  reads them through the app `Context` (`androidMain` `BackgammonPlatformBindings`).
- The AI (`ai/`) runs on `Dispatchers.Default` with a deadline; tests check the deadline
  and cancellation with a test clock, never raw speed. `BackgammonBenchmark` measures.
- The presentation spec is the canvas copy in
  `docs/miniapp/proposals/game.backgammon/canvas/` with the brief's "Screens and layout"
  and "Visual language and tokens". `ui/board/` draws the whole table in one Canvas
  (`BackgammonBoardCanvas`; paths and strokes cached per `BoardGeometry`, which holds the
  brief's size formulas, hit areas and nearest-point resolution), the dice in their own
  small Canvas, the popups/flecks/punch in `BackgammonBoardEffects` and one semantics node
  per point, the bar and each tray in `BackgammonBoardSemantics`. Every colour is a named
  token in `BackgammonColors.kt`; a mix is stored as its sRGB hex and checked against its
  recipe in `BackgammonColorsTest` (Compose's `lerp` mixes in Oklab).
- `ui/screen/game/` stacks the rows from the top (`BackgammonPortraitLayout`); landscape is
  the fit rule (`BackgammonLandscapeLayout`), not a second design. Do not use
  `AdaptiveGameScaffold`. The mode and level show only in the host-bar tab.
- One-shot events play once through `rememberFreshEvent` (saveable) and the store's
  `EventPlayed`; `BackgammonBoardReplayTest` guards it.
- Sound goes only through `audio/BackgammonAudioPlayer`; the program behind it is a
  placeholder for the composer.
- Status and evidence: `docs/miniapp/proposals/game.backgammon/acceptance.md`.

