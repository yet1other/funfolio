# Review: iOS native host migration (`6c4430a4..feat/ios-native-host`)

Reviewed commits: `4adf29f7`, `d732a55d`, `e9211df9`, `4050b27a`. `28b0c3d1` and `b05c686e` do not touch
`iosApp/` or the iOS entry points and were not examined further.

## Summary

No Critical or High defect was found. All seven Gradle verification commands passed, `validateMiniAppResources`
passed, and the iOS app built and ran on the iPhone Duo simulator (iOS 27.2). On that simulator, Catalog, launch,
toolbar Back, Settings and the theme switch all behaved correctly. The main risk is a latent stack desync: when
the interactive edge swipe pops the screen, SwiftUI pops before Kotlin decides whether the session consumes Back.
No shipped game can reach this path today, but any MiniApp that follows the documented `handleBack()` contract
could. The branch is safe to merge for the four shipped games, provided that defect 1 is fixed before a MiniApp
consumes Back without a full-window popup, and that the `AGENTS.md` statements in defect 4 are corrected.

## Defects

> **Status of defect 1: fixed.** `StackView` now keeps the shown path in `@State` and syncs it from Kotlin. After a
> system pop, it pushes the screen again when Kotlin's stack did not follow. In the iOS 16.0 fallback, the
> popped controller is restored the same way. The consumed-Back path could not be exercised end to end, because
> no shipped game reaches it.

```text
[Medium] Edge-swipe pop is committed visually before Kotlin decides; a consumed Back desyncs the stack
File: iosApp/iosApp/Decompose/StackView.swift:20-23 (iOS 16.1+), iosApp/iosApp/Decompose/StackView.swift:99-106 (iOS 16.0 fallback), iosApp/iosApp/UI/screens/root/RootView.swift:29-31
Scenario: A running MiniApp whose session returns true from handleBack() while it shows an in-content overlay
  (the documented case in MiniAppSession.kt:45-63: "dismissing a Playing overlay"), and the overlay is drawn
  inside Content and not in a Compose popup layer → the user completes the left-edge swipe → NavigationStack pops
  to Catalog and calls the path setter with [] → RootView calls root.onBackClicked() → session.handleBack()
  returns true, so DefaultRootComponent.kt (onBackClicked, null-sheet branch) does not close the session → the
  Kotlin stack stays [Catalog, Running] and does not emit, so StackView is not re-rendered. The screen shows
  Catalog while the session remains active and Visible: its audio keeps playing, and every Catalog tap is dropped
  because MiniAppRuntimeCoordinator.launch() returns early while `active != null`. The iOS 16.0 fallback behaves
  the same: UINavigationController has already removed the controller when viewDidAppear calls onBack(0).
Reachability today: not reachable with the four shipped games. Only 2048 returns true (DefaultPlayingComponent.kt:64-68,
  while an overlay is open). On the simulator, its restart overlay sits in a Compose popup layer above the
  navigation view, and the edge swipe did not start while the overlay was open. Block Blast, Fruit Merge and
  Falling Blocks always return false.
Cause: The system pop is irreversible and runs before Kotlin is asked. The setter ignores whether Kotlin actually
  popped, and SwiftUI never re-reads the binding because no observed state changed.
Repair: Ask Kotlin before the pop starts. Gate InteractivePopEnabler.gestureRecognizerShouldBegin on a Kotlin query
  (for example, expose "would Back close the session" from RootComponent), or, after onBack, force StackView to
  re-read the Kotlin stack (bump a @State token when the stack did not change) so that SwiftUI pushes the
  destination again.
```

```text
[Low] StartAdsConsent starts a new, never-cancelled collector for every window
File: composeApp/src/iosMain/kotlin/ge/yet/game/IosRootBindings.kt:18-26 (called from iosApp/iosApp/iOSApp.swift:46 via RootHostView.swift:92-97)
Scenario: iPad (the built Info.plist has UIApplicationSupportsMultipleScenes = true and UIDeviceFamily [1, 2]) →
  the user opens a second Funfolio window, or the system discards a background scene and reconnects it → the new
  HostContainerController calls onFirstVisible → configureAdsPrivacyFlow → StartAdsConsent launches another
  MainScope() collector on root.adsEnabled. Earlier collectors are never cancelled, so each scene connection
  leaks one coroutine and its closures for the life of the process. The gate itself is a lazy singleton, so
  ATT/UMP still run once and the written value stays the same; only the leak is wrong.
Cause: The function is not idempotent and does not return a handle. The "one time" guarantee only holds per
  HostContainerController, not per process.
Repair: Make StartAdsConsent idempotent (a module-level started flag or a single app-scoped Job), or start it once
  from AppDelegate.application(_:didFinishLaunchingWithOptions:) and keep only the presenter update per window.
```

```text
[Low] Multiple windows mirror one RootComponent: one session gets several Compose controllers and the sheet is presented in every window
File: iosApp/iosApp/iOSApp.swift:11-19, iosApp/iosApp/UI/screens/root/RootView.swift:26-42
Scenario: iPad with two Funfolio windows (multiple scenes are enabled in the built Info.plist) → start 2048 in
  window A → window B's StackView also pushes MiniAppView for the same child, so a second
  MiniAppViewController composes the same session.Content → tap Settings in A → sheetSlot activates and both
  windows' RootSheetPresenter instances present a Settings overlay. This breaks the "one Compose view controller
  per running session" requirement, and the session's composition-scoped effects run twice.
Cause: WindowGroup creates one RootHostView per scene, but every scene binds to the single
  AppDelegate.root. This was already the case before the branch (the old ComposeView also rendered one
  RootContent per window), but the new host keeps it.
Repair: Set INFOPLIST_KEY_UIApplicationSceneManifest_Generation with UIApplicationSupportsMultipleScenes = NO
  (the app has one Root by design), or give each scene its own RootComponent.
```

```text
[Low] AGENTS.md does not match the shipping allowlist and module map
File: AGENTS.md:227-228, AGENTS.md:56-58
Scenario: A maintainer or agent reads AGENTS.md to decide what ships → it says that "Block Blast, 2048, and Fruit
  Merge are the current allowlist entries", but settings.gradle.kts:36-39 also ships :game:fallingblocks (its
  bundle is in the built app, and it appears on the Catalog). The repository map lists only game/blockblast and
  game/twentyfortyeight and omits game/fruitmerge and game/fallingblocks.
Cause: The guide was not updated when Fruit Merge and Falling Blocks were added. AGENTS.md is declared the
  canonical contract.
Repair: Add Falling Blocks to the allowlist sentence, and add game/fruitmerge and game/fallingblocks to the
  repository map and module table.
```

## Questions

1. **Do the status-bar style and the top/bottom edge deferral reach `HostContainerController`?** The window root is
   SwiftUI's `UIHostingController`, and `HostContainerController` (`RootHostView.swift:56-66`) is a representable
   child of it. The status-bar icons changed correctly on the simulator, but `overrideUserInterfaceStyle` would
   produce the same result, so that does not prove the child is consulted. Edge deferral (5.5.1, 5.5.2) is new on
   this branch. *Data needed:* on a physical iPhone, swipe down from the top edge in a game (the first swipe should
   show only the grabber), or evaluate
   `window.rootViewController.childForScreenEdgesDeferringSystemGestures` at runtime.
2. **iOS 26+ content pop gesture (5.3.5).** `InteractivePopEnabler` changes only `interactivePopGestureRecognizer`.
   It is unknown whether `interactiveContentPopGestureRecognizer` stays disabled under
   `navigationBarBackButtonHidden(true)`. If it does not, a right swipe on the 2048 board would pop. Injected swipes
   on the simulator were inconsistent: the same edge swipe popped once and did nothing in four later attempts.
   *Data needed:* a 2048 mid-board right swipe on a physical iOS 26+ device.
3. **Delegate replacement (5.3.3, 5.3.6).** `pop.delegate = self` is weak and never restored. After the game
   controller is deallocated, the recognizer has no delegate on the Catalog, and an edge swipe on a root
   controller with a nil delegate is a known way to corrupt `UINavigationController`. I observed one anomaly:
   edge pop → edge swipe on the Catalog → tap the Fruit Merge card → **2048** appeared, with a right move applied
   and persisted. Two later attempts did not reproduce it, so I cannot attribute it to this cause or to
   defect 1. *Data needed:* a repeatable run that logs the Kotlin stack, `navigationController.viewControllers`
   and the recognizer's delegate.
4. **Cancelled edge swipe (5.3.2, 5.5.4).** From the source, a cancelled pop does not call the path setter. It is
   not known whether SwiftUI emits `onDisappear`/`onAppear` for `MiniAppView` during a cancelled interactive pop,
   which would briefly set `gameOwnsEdges = false`. *Data needed:* device logging of `SystemChrome.update` during
   a cancelled swipe.
5. **Edge swipe and game gestures (5.3.4).** A drag that starts within about 20 pt of the left edge (a 2048 right
   swipe, or a Block Blast tray piece near the edge) goes to the pop recognizer. Whether any game target lies in
   that strip on a standard iPhone is unverified. *Data needed:* board and tray insets on the smallest supported
   iPhone.
6. **`withoutNavigationBar` with `view.window == null` (5.4.3).** `MiniAppViewController.kt:66-69` returns 0 and
   caches it under the key `viewTop`. If the safe area is already final before attachment, the value is never
   recomputed, and the game would sit one bar height too low. *Data needed:* log `viewTop`/`barHeight` on the first
   composition, in portrait and landscape, on a standard iPhone.
7. **TopBarContent alignment (5.4.2).** The Compose `CenterAlignedTopAppBar` row is 64 dp tall, while the native bar
   was 44 pt before iOS 26, so the centered content may sit about 10 pt below the native items. Only the iPhone Duo
   simulator was available, and there the items are in the side column. *Data needed:* a screenshot on a standard
   iPhone.
8. **Dynamic Type clamp (5.10.2).** `MiniAppView.swift:65-66` clamps the Compose view to `.large`. It is unknown
   whether Compose Multiplatform reads the view's trait collection or the application-wide content size.
   *Data needed:* game text at the XXXL setting.
9. **`isActive` on iOS.** `MiniAppViewController` never passes `isActive`, so `RootChildContent` reports chrome
   from the outgoing session during a pop (`RootContent.kt`, `SideEffect { if (isActive) … }`). If the game
   recomposes after `RootView.applyTheme` on the Catalog, the Catalog keeps the game's icon style. *Data needed:*
   pop Falling Blocks in the light theme on a device and check the status bar.
10. **Settings scrim tap.** A tap above the Settings sheet did not dismiss it on the simulator. A drag down did
    dismiss it. *Data needed:* the intended `ClaudeBottomSheet` behavior and whether Android dismisses on a scrim
    tap.

## Verification results

| Command | Result |
|---|---|
| `./gradlew :composeApp:allTests :composeApp:compileAndroidMain` | pass |
| `./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64` | pass (up to date) |
| `./gradlew :monetization:ads:allTests :monetization:ads:compileKotlinIosSimulatorArm64` | pass |
| `./gradlew :feature:root:allTests :feature:catalog:allTests` | pass |
| `./gradlew verifyMiniApp :miniapp:integration-test:allTests` | pass (up to date) |
| `./gradlew -p build-logic :convention:test` | pass |
| `./gradlew :androidApp:assembleDebug` | pass (up to date) |
| `./gradlew validateMiniAppResources` (extra) | pass for blockblast, twentyfortyeight, fruitmerge, fallingblocks, counter |
| `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,name=iPhone Duo' -derivedDataPath <scratch> build` | pass (`BUILD SUCCEEDED`; the only app-level warnings are a linker min-version warning for libicu and the Crashlytics script phase without outputs) |
| Locale completeness script (every non-base locale vs `base`, strings and plurals) | pass: 36 locales are complete in composeApp, feature:catalog, blockblast, fruitmerge and twentyfortyeight. fallingblocks and counter have `base` only, unchanged from before the migration |
| Simulator run (iPhone Duo, iOS 27.2) | Catalog icons and titles correct for 4 games; launch, toolbar Back, Back consumed by the 2048 overlay, Settings sheet over a game, and the theme switch (game, sheet and status bar) all correct; edge swipe inconsistent (see Questions 2–3) |

The `<device>` in the requested `xcodebuild` command was `iPhone Duo`, the only installed simulator. I added
`-derivedDataPath` to keep build output out of the repository. The working tree after all builds matches the
starting snapshot: `project.pbxproj` has no changes, and nothing was committed.

## Items not examined

- **5.4.1 (portrait and landscape on a phone), 5.4.2, 5.10.2:** only the iPhone Duo simulator is installed. I did
  not rotate the device or change Dynamic Type.
- **5.2.4 at runtime:** no iOS 16.0 runtime is installed. I checked the fallback against the source only: it
  calls `onBack` once per completed pop, from `viewDidAppear` of the lower controller, and not on a cancelled
  pop.
- **5.5.1, 5.5.2 at runtime:** the simulator cannot show whether the first edge swipe is deferred (see
  Question 1).
- **5.6.3 at runtime:** I did not measure controller release with Instruments. The source shows no retain cycle:
  `chrome` holds the container weakly; the Compose closure holds `chrome`, not the controller; and
  `ObservableValue` subscribes with `[weak self]` and cancels in `deinit`.
- **Android at runtime (5.4.6, 5.8.4):** verified by source and `assembleDebug` only. `MiniAppFrame` defaults are
  unchanged, and the Android consent effect is semantically identical to the base, where
  `trackingCompleted == adsRequested`. I did not run an emulator.

Items that I examined and that showed no defect: Kotlin owns navigation (5.1.1); no game imports
`:composeApp`, `:feature:root` or iOS code (5.1.2); a quick double tap on Back is a no-op on the second tap
(5.2.2); the Settings sheet survives a reset because it is presented from the window root and `keepSheet = true`
(5.6.4); the sheet has no system dismissal, so `onDismissSheet` is called only by Compose (5.6.5); ATT runs before
UMP, and `BasicAds.Initialize` and all ad requests stay behind `canShowAds` (5.8.1, 5.8.2); `MR`/`MR_` are used
correctly in Swift (5.9.4); the Xcode phase copies all five moko bundles (5.9.1); Back, Settings and catalog
cards have labels, and each card is a single button (5.10.1, 5.10.3); `AdsConsentGateTest` uses
`UnconfinedTestDispatcher` and no real time (5.11.2). Untested changed behavior (5.11.1): `StackView`, `RootView`,
`InteractivePopEnabler`, `RootSheetPresenter`, `withoutNavigationBar`, `MiniAppContentOnly` and
`MiniAppFrame(navigationControls = false, topBarWindowInsets)` have no tests, and there is no Swift test target.
