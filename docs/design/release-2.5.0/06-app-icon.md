# Prompt 6: a new app icon for Funfolio

## 1. Your task

You are the icon designer for Funfolio. Make a new **app icon** (the icon on
the home screen and in the stores), for Android and iOS.

The current icon is from the time when the app was one block puzzle: glossy
3D Tetris-like pieces in many colours. The app is now **Funfolio: Offline
Games**, a collection of eight calm games (Block Blast, 2048, Fruit Merge,
Falling Blocks, Chess, Checkers, Backgammon, Dominoes) in the flat **Pressed
Paper** design. The new icon must show that.

The work has two stages. **Stop after stage 1** and wait for the owner's
choice.

1. **Concepts:** three different concepts on a design canvas.
2. **Production:** the chosen concept as every platform asset.

## 2. Read these files first

1. `AGENTS.md`, the section "Pressed Paper Design System".
2. `core/uikit/src/commonMain/kotlin/ge/yet/game/uikit/theme/Color.kt` and
   `Theme.kt` (the colour tokens), and `NotchShape` in `Shape.kt` (the
   "folio notch", the app's own shape).
3. The catalog icons of the eight games, in
   `game/*/src/commonMain/moko-resources/images/*_miniapp_icon.svg`. The app
   icon is the parent of this family. It must not copy one game's icon.
4. `docs/superpowers/specs/2026-11-20-store-screenshot-design-2.5.0.md` and
   `store-assets/app-store-cover/`: the store art that the icon sits next to.
5. The current icon:
   - iOS: `app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/`
     (`app-icon-1024.png`; the dark and tinted slots are empty);
   - Android: `app/androidApp/src/main/res/mipmap-*/` (`ic_launcher`,
     `ic_launcher_round`, `ic_launcher_foreground` PNGs),
     `mipmap-anydpi-v26/ic_launcher*.xml` (adaptive icon, no monochrome
     layer) and `drawable/ic_launcher_background.xml` (Parchment `#F5F4ED`);
   - the copies: `picture/app_icon.png` (root `README.md`) and
     `store-assets/screenshot-editor/public/app-icon.png` (the Play feature
     graphic uses it).
6. The platform rules. Read the current pages; do not work from memory:
   - Apple Human Interface Guidelines, "App icons" (light, dark, clear and
     tinted appearances; Icon Composer and Liquid Glass);
   - Android "Adaptive icons" and "Themed app icons" (the 108 dp canvas,
     the 66 dp safe zone, the monochrome layer);
   - Google Play "App icon" specification (512 × 512).

## 3. Stage 1: three concepts

Make three concepts that differ in idea, not only in colour. Some
directions to start from (improve or replace them):

- **The folio:** a sheet of pressed paper with the folio notch, folded or
  open, with one or two game marks pressed into it.
- **The collection:** a small, ordered set of the app's own pieces: a paper
  tile with a `PieceMark`, a domino half, a folded backgammon point, a pawn.
  Three or four objects at most.
- **The mark:** one strong, simple shape built from the letter F or the
  notch, in ink and one Terracotta accent.

Rules for every concept:

- Use the Pressed Paper colours only: Parchment `#F5F4ED`, Ivory `#FAF9F5`,
  WarmSand `#E8E6DC`, NearBlack `#141413`, OliveGray `#5E5D59`, StoneGray
  `#87867F`, DarkSurface `#30302E`, and **one** Terracotta `#C96442` accent.
- Flat paper. No gloss, no 3D bevel highlights, no gradients, no glow, no
  blur, no drop shadow. A paper fold may use two flat tones.
- No text. No numbers except as pips.
- It must read at **48 dp on Android and 29 pt on iOS** (the smallest
  sizes in settings and notifications), and still show its idea at 60 pt
  on the home screen.
- It must stand out on a busy home screen and in the App Store search list,
  next to other casual-game icons. Calm is not the same as weak: use a clear
  silhouette and strong contrast.
- Make original art. Do not copy another app's icon, a known logo, or an
  emoji.

Put the concepts on one design canvas (a claude.ai design artifact or an
HTML page in your scratch folder). For each concept show:

- the icon at 1024 px, in the iOS squircle mask and in the Android circle
  and squircle masks;
- a home-screen mock: the icon at real size among six neutral placeholder
  icons, in light and dark wallpaper;
- the icon at 48 dp and at 29 pt (1× and 3×);
- the iOS dark and tinted versions, and the Android themed (monochrome)
  version;
- one line on the idea.

Report the canvas link and stop. Do not make platform assets in stage 1.

## 4. Stage 2: production (after the owner chooses)

### 4.1 Source

- Draw the chosen icon as vector source: one SVG for each layer (background,
  foreground, and the monochrome glyph), on a 1024 × 1024 artboard. Put the
  sources in `app/icon-source/`, with a short `README.md` (layers, colours,
  how each platform asset is made from them).
- Keep the important art inside the Android safe zone (the centre 66 dp of
  108 dp, that is the centre 61% of the canvas) and inside the iOS mask.

### 4.2 iOS

- Make an **Icon Composer** `.icon` file from the layers (Icon Composer is in
  `/Applications/Xcode.app/Contents/Applications/`). Set the light, dark and
  tinted (and clear) appearances, and check the Liquid Glass preview.
- Add it to the Xcode project as the app icon. iOS 26 and later use the
  `.icon`; older systems (the app supports iOS 16) need the generated or
  flat 1024 image. Read Apple's current guidance on how Xcode handles the
  `.icon` file for earlier OS versions, and make sure that iOS 16–25 still
  get a correct icon. If that does not work, keep `AppIcon.appiconset` with
  the light, **dark** and **tinted** 1024 images filled in, and report it.
- The 1024 image has no alpha channel and no rounded corners (the system
  masks it).
- Do not change signing, the bundle ID, or other build settings.

### 4.3 Android

- Adaptive icon (API 26+): a **vector** foreground drawable, a background
  (a colour or a vector), and a **monochrome** layer for themed icons
  (Android 13+). Update `mipmap-anydpi-v26/ic_launcher.xml` and
  `ic_launcher_round.xml`.
- Legacy PNGs for API 24–25 (`minSdk` is 24): `ic_launcher.png` and
  `ic_launcher_round.png` in every `mipmap-*dpi` folder, made from the same
  source. Remove the old `ic_launcher_foreground.png` files if the
  foreground is now a vector.
- Android VectorDrawable limits: no SVG `pattern`, `filter`, `mask`,
  `clipPath` or `<text>`. Check the converted XML for dropped shapes.

### 4.4 Store and repository copies

- Google Play icon: 512 × 512 PNG, 32-bit, full square (Play applies the
  mask), at most 1 MB. Put it in `store-assets/app-store-cover/play/` as
  `play-app-icon-512.png`, and add a row to that folder's `README.md`.
- Replace `picture/app_icon.png` (the root README image) and
  `store-assets/screenshot-editor/public/app-icon.png` (the Play feature
  graphic uses it). Then export the Play feature graphic again, in English,
  light and dark, and replace the two files in
  `store-assets/app-store-cover/play/`. Do not change anything else in the
  store art.

## 5. Verification

1. Run:
   ```bash
   ./gradlew :androidApp:processDebugResources
   ./gradlew :androidApp:assembleDebug
   ```
   Then build the iOS app for a simulator with `xcodebuild` (the `iosApp`
   scheme).
   - An iOS build can rewrite the owner's linkage-package files. Checksum
     `app/iosApp/KotlinMultiplatformLinkedPackage/`, `.swiftpm-locks/` and
     the Xcode `Package.resolved` before and after, and restore them if they
     change.
2. On the Android emulator (not the owner's phone), install the app and
   take screenshots of the home screen and the app drawer with the default
   theme, with a dark wallpaper, and with themed icons on.
3. On an iOS simulator, take screenshots of the home screen in light, dark
   and tinted mode. Create a simulator with the installed iOS 27.2 runtime if
   none fits (`xcrun simctl create "Icon iPhone" ...`), and **delete it at the
   end**. Do not touch the "iPhone Duo" simulator. Do not download runtimes.
4. In the store editor, run `bun run build`, `bun run verify:project` and
   `bun run verify:visual`.
5. Put all screenshots in your scratch folder. Send the home-screen
   screenshots with your report, then delete the image files and the
   simulator that you created.

## 6. Delivery

- Stage 1: no commits. Report the canvas link.
- Stage 2: make a branch from `main`, `feat/app-icon-2.5.0`, in a
  **worktree** (`git worktree add`). Do not switch the owner's checkout to
  another branch. Use these commits:
  1. the vector sources and their README;
  2. the iOS icon;
  3. the Android adaptive, themed and legacy icons;
  4. the store and repository copies, and the re-exported feature graphic.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths.
- Do not push or merge. Do not upload anything to App Store Connect or Google
  Play.
- Report:
  - the commits;
  - the home-screen screenshots (Android default, dark and themed; iOS light,
    dark and tinted);
  - how iOS 16–25 get their icon;
  - the commands that you ran and their exit codes;
  - what you could not check.
