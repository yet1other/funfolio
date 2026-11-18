# Prompt: fix in-game popups on iOS and make the result panel flexible

You are a Kotlin Multiplatform engineer on Funfolio who knows both iOS and
Compose. This task has two parts. They touch different code, so do them in
this order, one after the other, on one branch:

- **Part A:** a host bug on iOS. Popups inside a game do not draw until the
  next touch.
- **Part B:** a design-system gap in `:core:uikit`. `ResultPanel` and
  `NewBestSequence` are too rigid for Chess and Checkers.

Chess and Checkers are on `main` and **on the allowlist**, so the real app
already includes them and you do not need a temporary allowlist entry.
Shipped games: Block Blast, 2048, Fruit Merge, Falling Blocks, Chess and
Checkers.

## Read first

- `AGENTS.md`: the `app/iosApp` and `:composeApp` rows, and the section
  "Pressed Paper Design System".
- Part A:
  - `app/iosApp/iosApp/UI/screens/miniapp/MiniAppView.swift`
  - `composeApp/src/iosMain/kotlin/ge/yet/game/MiniAppViewController.kt`
  - `composeApp/src/iosMain/kotlin/ge/yet/game/RootSheetViewController.kt`
  - `app/iosApp/iosApp/UI/screens/root/RootView.swift` and `Decompose/StackView`
  - `core/uikit/.../components/sheet/ClaudeBottomSheet.kt`
- Part B:
  - `core/uikit/.../components/result/ResultPanel.kt`
  - `core/uikit/.../game/NewBestSequence.kt`
  - `docs/design/redesign-implementation-plan.md`, for the result-panel and
    new-best rules
  - every caller of the two components:
    - `game/blockblast/.../ui/result/ResultCard.kt`
    - `game/twentyfortyeight/.../ui/result/ResultContent.kt`
    - `game/fruitmerge/.../ui/FruitMergeResultContent.kt`
    - `game/fallingblocks/.../ui/screen/result/ResultCard.kt`
    - `game/chess/.../ui/screen/result/ChessResultContent.kt`
    - `game/checkers/.../ui/screen/result/CheckersResultContent.kt`
  - the canvas result phones in
    `docs/miniapp/proposals/game.chess/canvas/Chess.dc.html` (search for
    "LEVEL 3 BEATEN") and the Checkers equivalent
  - the "blocked (shared component)" rows in
    `docs/miniapp/proposals/game.{chess,checkers}/acceptance.md`
- Versions in `gradle/libs.versions.toml`: Compose Multiplatform 1.12.2,
  Material 3 1.10.0-alpha05 and Kotlin 2.4.20.

---

## Part A: in-game popups on iOS

### The bug, as reported

During a real-app check on the iPhone Duo simulator, a previous agent saw
the following:

- Inside a running MiniApp, a Compose popup does not appear when it opens.
  This covers a `ModalBottomSheet` (through `ClaudeBottomSheet`), a
  `DropdownMenu` (the Chess ⋯ menu) and other `Popup`/`Dialog` layers.
- The popup is still there and catches touches. The game looks frozen, the
  native Back and Settings do not respond, and the system edge swipe does
  not respond.
- The popup draws only after the next touch. That touch is usually read as
  a tap outside, so the popup closes at once.
- 2048's restart confirmation sheet does the same. So the cause is the host
  or Compose on iOS, not one game.
- Root's Settings and Review sheets seem to work. They live in a separate
  transparent `ComposeUIViewController` that SwiftUI presents over the app.
- The main thread was idle, so the app did not hang.

The agent used injected simulator taps. Nobody has confirmed the bug with a
real finger on a device.

### Steps

1. **Reproduce in a reliable way.**
   - Test these popups: the 2048 restart sheet, the Chess ⋯ menu, the Chess
     move sheet and the Checkers new-game sheet.
   - Test on the iPhone Duo simulator and on a standard iPhone simulator.
     Drive them with an XCUITest or `simctl` input, and record video
     (`xcrun simctl io … recordVideo`).
   - Test on a real device if you have one. If the bug does not happen with
     real input, say so clearly, and find out why simulator input differs.
2. **Isolate.** Change one thing at a time and record the result after each
   change:
   - a minimal test screen with a `Popup` and then a `ModalBottomSheet`;
   - without `InteractivePopEnabler`;
   - without `.ignoresSafeArea()`;
   - without the toolbar;
   - without `withoutNavigationBar()`;
   - with the `ComposeUIViewController(configure = { … })` options that
     this CMP version has (platform or popup layers, among others);
   - hosted outside `NavigationStack`.

   Also check whether the redraw request or `CADisplayLink` fires while the
   popup is open, and search the JetBrains CMP issue tracker for known iOS
   popup or redraw issues in these versions.
3. **Fix at the root.**
   - Fix it in `MiniAppView.swift`, in `MiniAppViewController.kt`, or with a
     correct `ComposeUIViewController` configuration.
   - Do not add a workaround in each game, and do not force a redraw with a
     timer.
   - If the cause is a Compose bug, use the smallest documented setting that
     avoids it. Add a comment with the upstream issue link, and write down
     the upgrade that would let you remove it.
4. **Keep the existing behaviour:**
   - Back and Settings stay native toolbar items, in the side column on
     iPhone Duo;
   - the interactive edge-swipe pop still works and cancels correctly;
   - the top and bottom edges still defer system gestures;
   - `TopBarContent` stays between the toolbar items;
   - Root's sheets still draw over the whole app, including during a
     game-data reset;
   - `ContentOnly` screens still hide the toolbar.

### Tests for Part A

- If the platform can test it, add an `iosTest` in `:composeApp` that hosts
  `MiniAppViewController` and asserts that a popup draws without further
  input. If it cannot, add an XCUITest to the iOS app target and document
  how to run it.
- Manual matrix on video: each popup listed in step 1 opens on the first
  tap, closes with a tap outside and does not block Back. Do this on iPhone
  Duo (folded and open) and one standard iPhone. Then repeat after an edge
  swipe, and after you open Settings from a game.

---

## Part B: a flexible ResultPanel and NewBestSequence

### The gaps

| Canvas (dark phone) | `:core:uikit` now |
|---|---|
| No score line. A 26 sp serif title, then a 13 sp `onSurfaceVariant` line ("White wins · 34 moves") | `ResultPanel` always draws `score` in `displayLarge`. Chess fills it with "1–0" or "0–1", which is large and pushes the panel up over the board |
| The stamp alone: outlined in Terracotta, 2 dp border, 4 dp radius, 11 sp bold, 0.12 em tracking, uppercase, rotated −4° | `NewBestSequence` always draws the struck old value and the counted new value beside a **filled** stamp. Chess and Checkers have no number to count, so a stray "2" (the level) shows |
| A full-width primary button, then **two** secondary buttons in one row (Review, Take back), 44 dp each | One optional secondary button, full width, 52 dp |
| Panel surface #1E1E1C in dark mode (Dark150), radius 22, 12 dp from the screen edges, anchored at the bottom | `colorScheme.surface` (#30302E), `shapes.large` |

### What to build

Make **additive, source-compatible** changes. Every current call must
compile unchanged and render pixel-identical.

1. **`ResultPanel`:**
   - Accept an optional score. When it is null, there is no score line and
     no score semantics.
   - Add an optional `detail` line under the headline (`bodyMedium`,
     `onSurfaceVariant`).
   - Add a secondary-actions form that takes one or two actions and puts
     two of them side by side with equal weight. At 200% font scale or
     under 280 dp width, they stack.
   - Keep `supporting` as the slot for the stamp.
   - Do not add a headline-style parameter for one game. If the canvas's
     26 sp serif title differs from `headlineMedium` only by size, use the
     token and record the difference as accepted.
   - Do not add a colour parameter. If a panel over a board needs the
     darker surface, decide it as a design-system rule (for example,
     "a result panel over a board uses `surfaceContainerLow`") and apply
     it through a named token, not a per-game hex value.
2. **`NewBestSequence`:**
   - Add a stamp-only form for achievements that have no score to count
     (for example, "Level 3 beaten"). It does no strike and no count. It
     runs only the stamp phase (220 ms, overshoot from 1.3), with a fade in
     reduced motion. Its semantics announce only the label, politely.
   - Make the stamp style a parameter, `Filled` (now) or `Outlined` (the
     canvas). Extract one internal `Stamp` composable so that the two forms
     cannot drift.
   - Do not change the timeline constants or the existing count form.
3. **Callers:**
   - Update only Chess and Checkers to use the new forms: no score, a
     detail line, the outlined stamp, and two secondary buttons where the
     game has them. "Take back" stays hidden in Checkers if the brief's
     owner overrides say so.
   - Remove the "1–0" workaround and the "blocked" rows from both
     acceptance files, and record the new evidence.
   - The other four games stay untouched.

### Rules for Part B

- Do not fork either component into a game module.
- Keep `:core:uikit` free of game semantics: there must be no "level",
  "chess" or "move" in it.
- Follow the design-system rules:
  - no glow over 300 ms;
  - no shadows in dark mode;
  - the reduced-motion fallbacks;
  - `contrastRatio` ≥ 4.5:1 for the detail line and ≥ 3:1 for the outlined
    stamp, in both themes.

### Tests for Part B

- Add tests in `:core:uikit` that prove these points:
  - a null score draws no score node;
  - two secondary actions sit in one row and stack at 2× font scale;
  - the stamp-only form shows no number and announces only the label;
  - the outlined stamp passes the contrast check in light and dark.
- Regression: render the result screen of all six games in light and dark,
  before and after. Use the existing iOS screenshot harnesses, or a new
  `iosTest` harness in `:core:uikit`. The four other games must be
  pixel-identical. Give the owner the image paths.

---

## Verification (both parts)

```bash
./gradlew :core:uikit:allTests
./gradlew :game:blockblast:allTests :game:twentyfortyeight:allTests :game:fruitmerge:allTests :game:fallingblocks:allTests
./gradlew :game:chess:allTests :game:checkers:allTests
./gradlew :composeApp:iosSimulatorArm64Test :composeApp:allTests
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
./gradlew verifyMiniApp :androidApp:assembleDebug
```

Then build the `iosApp` scheme for the simulator with `xcodebuild`, and
check the Chess and Checkers result screens in the real app on iPhone Duo.

## Delivery

- Work on one new branch from `main`: `fix/ios-popups-and-result-panel`.
  Make these commits, in this order:
  1. the iOS popup fix;
  2. `:core:uikit`;
  3. Chess;
  4. Checkers.

  Commit by explicit paths. Do not push or merge.
- The owner has uncommitted files that you must not touch:
  - `store-assets/`
  - `tools/store_screenshots/`
  - `app/iosApp/KotlinMultiplatformLinkedPackage/`
  - `.github/`
  - `.swiftpm-locks/`
  - the Xcode `Package.resolved`

  An iOS app build can rewrite the linkage package. Checksum those files
  before and after the build, and restore them if they change.
- Update `AGENTS.md` if the hosting rules or the Pressed Paper component
  list change.
- Report:
  - **Part A:** the root cause, with the evidence from the isolation step;
    the fix; the upstream issue, if there is one; the video paths;
  - **Part B:** the new public API, with signatures; the token decision for
    the dark panel; the before and after image paths;
  - the commands that you ran and their exit codes;
  - what you could not check, for example a real device.
