# Prompt 8: Google Play foldable screenshots

## 1. Your task

You are the store designer and CI engineer for Funfolio. Google Play has a
listing section "Screenshots from Android foldable devices". The 2.5.0
listing has no screenshots in it. Make a complete foldable set for every
store locale, export it in CI and deliver it so that the owner can upload it.

Google Play's rules for this section:

- Upload between three and eight screenshots.
- These three are required:
  1. the **inner (unfolded) display, 1:1**;
  2. the **inner (unfolded) display, 4:3**;
  3. the **outer (folded) display, portrait, 10:16**.
- Each extra screenshot uses one of these ratios: 4:3, 3:4, 16:10, 10:16, 1:1,
  16:9, 9:16.
- PNG or JPEG, at most 8 MB, each side from 960 px to 3840 px.
- Google's capture guide is stricter. Follow it, so that both texts are
  satisfied: the ratio is **exact**; the foldable section takes only 1:1,
  4:3, 10:16 and 16:10; the outer 10:16 image is at most 2400 px wide. Its
  reference sizes are 2106 × 2106, 2688 × 2016 and 1260 × 2016. The sizes in
  section 5 obey all of these rules.

Today the editor has only the `android-fold` deck: three 4:3 slides
(2400 × 1800). The 1:1 inner slide and the 10:16 outer slide do not exist.

Do not change the approved layout, type, captions, translations, covers or
the other decks.

## 2. Important: the Play API cannot upload these screenshots

The owner asked for upload through CI and fastlane. That is not possible
today. Do not try to work around it.

- The Google Play Developer API `AppImageType` has only these values:
  `phoneScreenshots`, `sevenInchScreenshots`, `tenInchScreenshots`,
  `tvScreenshots`, `wearScreenshots`, `icon`, `featureGraphic`, `tvBanner`.
  There is no foldable type.
- fastlane `supply` uploads only those folders. The repository already uses
  fastlane 2.242.0, the newest release; no version adds a foldable folder.
- Google's guide
  (<https://developer.android.com/google/play/requirements/screenshots-android-cli>)
  captures the screenshots with the Android CLI and then says to upload
  them in Play Console. The blog post of 18 Nov 2026 also names only Play
  Console (Grow → Store presence → Store listings). From April 2027, new
  apps and updates need 3 foldable and 2 phone screenshots at submission.
- Do not put foldable images into `tenInchScreenshots` or another folder.
  That replaces the tablet screenshots with wrong images.
- Do not automate Play Console in a browser, and do not use the owner's
  Play credentials outside the existing workflows.

Before you start, read the current `AppImageType` page
(<https://developers.google.com/android-publisher/api-ref/rest/v3/AppImageType>)
and the fastlane `upload_to_play_store` page. If a foldable type exists now,
stop and tell the owner; the upload step then changes.

So the delivery is: CI renders the foldable set for every locale, and
packages it so that the owner can upload it in Play Console with the least
work (section 7).

## 3. Work in a worktree

Do **not** switch the owner's checkout to another branch.

```bash
git worktree add -b feat/play-foldable-screenshots ../funfolio-foldable main
```

Work and commit only in that worktree. Copy `local.properties` from the
owner's checkout if a Gradle command needs it. Remove the worktree at the
end.

## 4. Read these files first

1. `docs/superpowers/specs/2026-11-20-store-screenshot-design-2.5.0.md`: the
   story and the slide table.
2. `store-assets/screenshot-editor/README.md`.
3. `store-assets/screenshot-editor/src/lib/constants.ts`: `android-fold` in
   the device sizes, `EXPORT_SIZES` and the device labels.
4. `store-assets/screenshot-editor/app-store-screenshots.json`: the
   `android-fold` deck (`fold-01-book`, `fold-02-tabletop`, `fold-03-table`).
5. The captures in
   `store-assets/screenshot-editor/public/screenshots/android/fold/en/`.
6. `store-assets/screenshot-editor/scripts/`: `export-ci.mjs`,
   `export-contract.mjs`, `verify-project.mjs`, `verify-visual-contract.mjs`,
   `verify-localizations.mjs`, `test-export-contract.mjs`.
7. `.github/workflows/store-screenshots.yml` (the render matrix, the artifact
   and the timing summary, which says "59 PNGs").
8. `tools/store_screenshots/` and `fastlane/Fastfile`: how the Play draft is
   staged. Foldable images must never get into a folder that `supply` reads.
9. `AGENTS.md`: the iOS linkage files of the owner, and the foldable layout
   (book split at the hinge, tabletop, 8 dp keep-out).

## 5. The slides

Use the same layout as the other decks, `caption-top-bleed`: headline 0.106 W
in Source Serif 4 with `opsz` 22, the screen 0.86 W running off the bottom
edge. Use captions that already exist in the localization files where you
can, so that no new translation is necessary. If a slide needs a new caption,
add it in English and in **all** locales, and mark the new strings for the
owner in your report.

| Order | Ratio | Size (px) | Display | Content |
|---|---|---|---|---|
| 1 | 1:1 | 2200 × 2200 | inner, unfolded | **New.** A game in book posture or full inner screen. Suggestion: the catalog in two columns, or Chess. |
| 2 | 4:3 | 2400 × 1800 | inner, unfolded | The existing `fold-01-book` (2048 book). |
| 3 | 10:16 | 1200 × 1920 | outer, folded, portrait | **New.** The app on the outer screen. Suggestion: Block Blast. |
| 4 | 4:3 | 2400 × 1800 | inner | The existing `fold-02-tabletop`. |
| 5 | 4:3 | 2400 × 1800 | inner | The existing `fold-03-table` (Backgammon, two players). |

The order in Play Console is the upload order, so name the files
`01-…` to `05-…` in this order.

Add the two new sizes as their own editor devices (for example
`android-fold-square` and `android-fold-outer`) with one entry each in
`EXPORT_SIZES` and a label. Do not change the `android-fold` size.

## 6. The captures

- Use the Android **emulator** with Google's foldable profiles. Do **not**
  use the owner's connected physical phone. Check `adb devices` and pass
  `-s emulator-…` to every `adb` command. Follow
  <https://developer.android.com/google/play/requirements/screenshots-android-cli>:
  ```bash
  android emulator create foldable_1_1
  android emulator create foldable_4_3
  android emulator start foldable_1_1
  android run app/androidApp/build/outputs/apk/debug/androidApp-debug.apk
  android screen capture --output=<scratch>/foldable_1_1_unfolded.png
  adb -s emulator-… emu fold
  ```
  Do not pass `--annotate`. On a folded device, capture the active display
  with `adb shell screencap -d <display-id>` as the guide shows.
- The 1:1 capture comes from `foldable_1_1` unfolded. The 10:16 capture comes
  from `foldable_4_3` folded (the outer display), portrait. Captures for the
  4:3 slides already exist; do not take them again.
- Use the release UI from `main` (version 2.5.0), the English locale and the
  light theme, as the other captures do. The status bar must be clean (demo
  mode: full battery, full signal, the time 9:41, no notifications).
- Put the captures next to the others in
  `public/screenshots/android/fold/en/`. Do not replace existing captures.
- Check the captures at 100 %: no debug banners, no ad, no keyboard, no
  system dialog.

## 7. CI and delivery to the owner

1. `export-ci.mjs` and the export contract render the new slides for every
   locale. Update the "59 PNGs" text in the workflow summary to the new
   count, or compute it from `manifest.json`.
2. Add the new export folders to the `store-screenshots-<locale>` artifact.
3. Add one job (or one step in `publish-play-draft`) that collects the five
   foldable PNGs of every locale into **one** artifact
   `play-foldable-screenshots`, with this layout:
   ```text
   <play-locale>/01-inner-1x1.png
   <play-locale>/02-inner-4x3-book.png
   <play-locale>/03-outer-10x16.png
   <play-locale>/04-inner-4x3-tabletop.png
   <play-locale>/05-inner-4x3-table.png
   ```
   Use the Play locale codes that `fastlane/metadata/android/` uses
   (`en-US`, `de-DE`, …), so that the owner finds the language in Play
   Console. Use the existing locale mapping in `tools/store_screenshots/`; do
   not write a second one.
4. Check every PNG in the job: the exact pixel size of its ratio, each side
   from 960 to 3840 px, at most 8 MB. Fail the job if one file is wrong.
5. Add a short `README.txt` to the artifact: the Play Console path (Store
   presence → Main store listing → Screenshots from Android foldable devices,
   and the same per translation), the order of the files, and the note that
   a locale without its own foldable screenshots shows the default language
   (en-US) images.
6. Do not change the Play draft upload of the other screenshots. Prove with a
   test in `tools/store_screenshots/` that no foldable file gets into a
   `supply` image folder.

## 8. Verification

```bash
cd store-assets/screenshot-editor
bun run build
bun run verify:project
bun run verify:visual
bun run verify:localizations
bun run test:export-contract
cd ../..
python3 -m unittest discover -s tools/store_screenshots -p 'test_*.py'
```

The known local error in `test_bundled_fastlane_accepts_every_app_store_locale`
(Bundler) is acceptable. Every other failure is not.

Export the `en` foldable set locally and look at each image at 100 %: the
caption is not cut, the screen is not stretched, the hinge (on the book
slide) is not under the caption, and the 1:1 and 10:16 slides look like the
other slides. Also export `de`, `ar` and `ja` and check that the longest
captions fit.

Do **not** push and do not start a workflow. The owner merges, pushes and
starts `store-screenshots.yml`; after that the `play-foldable-screenshots`
artifact is on the run page.

## 9. Clean up

When everything passes:

- stop and delete the `foldable_1_1` and `foldable_4_3` emulators that you
  created (`android emulator stop …`, then delete the AVD);
- delete your scratch exports and screenshots outside the repository;
- remove the worktree (`git worktree remove ../funfolio-foldable`), but keep
  the branch.

Do not delete the owner's AVDs, simulators or files.

## 10. Commits and report

- Commits that each pass the checks: the captures; the editor devices and
  slides; the localization strings (only if new); CI and the packaging job;
  the tests; the documents (`store-assets/screenshot-editor/README.md` and
  the slide table in the design spec).
- Commit only with `git commit -- <paths>`. With many files, use
  `--pathspec-from-file`. Do not use `--amend`. Do not push or merge.
- Report:
  - the branch and the commits;
  - the five `en` images (send them) and the `de`, `ar`, `ja` checks;
  - the size of each image in px and MB;
  - new strings that need the owner's approval, if any;
  - the commands with exit codes;
  - the steps for the owner: merge, push, start the workflow, download
    `play-foldable-screenshots`, upload in Play Console;
  - what you could not check.
