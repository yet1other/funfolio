    # Chess MiniApp

    Read [the AI contributor protocol](../../docs/miniapp/AI_CONTRIBUTOR_PROTOCOL.md)
    before making changes. The human workflow is documented in
    [the MiniApp contributor guide](../../docs/CONTRIBUTING_MINIAPP.md).

    Use `MiniAppId("game.chess").storageKey(localName)` for every new persistent key. Never copy another plugin's key prefix.
    Start every moko resource key (strings, plurals, images, files) with `chess_`: Android merges resource names app-wide.
    This project is discovered on the next Gradle invocation, but is not shipped until a maintainer adds it to the production allowlist.
    Verify it with `./gradlew :game:chess:verifyMiniApp`.
    The session-owned Decompose component lives in `component/root/RootComponent.kt` (`RootComponent` + `DefaultRootComponent`); session UI lives in `ui/screen/root/RootContent.kt`.
    

This profile includes a pure state/action/engine seam. Keep rules in `ChessGameEngine`, keep state immutable, and keep UI side-effect free. It is a small starting point, not a universal game engine.


## Chess specifics

- `engine/chesslib/` is a port of kchesslib (Apache-2.0; see its `LICENSE`, `NOTICE` and file headers). Do not change its algorithms; add missing rules in the adapter.
- Everything else reaches chess only through `domain/rules/ChessRules` (the adapter) and the plain types in `ChessModel.kt`.
- The AI (`ai/`) is original and uses only `ChessRules`. It runs on `Dispatchers.Default` and checks time and cancellation every 2048 nodes.
- The iOS tests run from an optimized (release) test binary (`build.gradle.kts`), so perft and the AI timing tests measure shipping code.
- One layout only (owner override): see `docs/miniapp/proposals/game.chess/brief.md`.
