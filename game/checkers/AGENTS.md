    # Checkers MiniApp

    Read [the AI contributor protocol](../../docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md)
    before making changes. The human workflow is documented in
    [the MiniApp contributor guide](../../docs/CONTRIBUTING_MINIAPP.md).

    Use `MiniAppId("game.checkers").storageKey(localName)` for every new persistent key. Never copy another plugin's key prefix.
    Start every moko resource key (strings, plurals, images, files) with `checkers_`: Android merges resource names app-wide.
    This project is discovered on the next Gradle invocation, but is not shipped until a maintainer adds it to the production allowlist.
    Verify it with `./gradlew :game:checkers:verifyMiniApp`.
    The session-owned Decompose component lives in `component/root/RootComponent.kt` (`RootComponent` + `DefaultRootComponent`); session UI lives in `ui/screen/root/RootContent.kt`.


This profile includes a pure state/action/engine seam. Keep rules in `CheckersGameEngine`, keep state immutable, and keep UI side-effect free. It is a small starting point, not a universal game engine.


## Checkers specifics

- `engine/draughts/` is a one-to-one Kotlin port of polish-draughts-java (MIT; see its `LICENSE` and file headers). Do not change its algorithms; add missing behaviour in the adapter.
- Everything else reaches the rules only through `domain/rules/CheckersRules` and the plain types in `CheckersModel.kt`. The game always plays `Rules.RUSSIAN`.
- The AI is the ported `Engine`, run by `ai/DefaultCheckersAiRunner` on `Dispatchers.Default` and cancelled with its caller.
- `OracleTest` embeds the upstream oracle sample (`OracleBrazilianFixture.kt`, `OracleRussianFixture.kt`) unchanged.
- The iOS tests run from an optimized (release) test binary (`build.gradle.kts`).
- One layout only (owner override): see `docs/miniapp/proposals/game.checkers/brief.md`.
