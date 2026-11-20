# Prompt 5: iPhone and iPad captures, then clean up

## 1. Your task

You are the store designer for Funfolio. The 2.5.0 store art is on the
branch `feat/release-2.5.0-store-art`. Every deck is done except iPhone and
iPad: their 2.5.0 UI captures do not exist, so `verify:project` fails and the
iPhone and iPad decks cannot export.

1. Capture the iPhone and iPad UI.
2. Put the captures in the iPhone and iPad decks, and export.
3. Put the App Store **cover** (the creative assets) into the repository, so
   that the owner can upload it to App Store Connect by hand (section 7a).
4. When everything passes, **delete the simulators that you created and the
   screenshots that the agents left behind** (section 8).

Do not change the layout, the type, the captions, the translations or the
covers. They are approved.

## 2. Work in a worktree

Do **not** switch the owner's checkout to another branch.

```bash
git worktree add ../funfolio-store-art feat/release-2.5.0-store-art
```

Work and commit only in that worktree. Copy `local.properties` from the
owner's checkout if a Gradle command needs it. Remove the worktree at the
end.

## 3. Read these files first

1. `docs/superpowers/specs/2026-11-20-store-screenshot-design-2.5.0.md`: the
   story, the slide table and the captures for each slot.
2. `store-assets/screenshot-editor/README.md` and `app-store-screenshots.json`
   (the `iphone` and `ipad` decks, and the paths that they reference).
3. The Android captures in `store-assets/screenshot-editor/public/screenshots/android/phone/en/`.
   Your iPhone and iPad captures show the same states.
4. `AGENTS.md`, the iOS host section (the SwiftUI catalog, the native toolbar,
   ATT and ads).

## 4. The simulators

The machine has the iOS 27.2 runtime (`com.apple.CoreSimulator.SimRuntime.iOS-27-2`).
It supports the devices that you need. **Do not download a runtime.** Only
the iPhone Duo simulator exists now; create the two that you need:

```bash
xcrun simctl create "Store iPhone 17 Pro Max" com.apple.CoreSimulator.SimDeviceType.iPhone-17-Pro-Max com.apple.CoreSimulator.SimRuntime.iOS-27-2
xcrun simctl create "Store iPad Pro 13" "iPad Pro 13-inch (M5)" com.apple.CoreSimulator.SimRuntime.iOS-27-2
```

- The "Store" prefix marks them as yours, so that you delete only them.
- Write down their UDIDs.
- The iPhone 17 Pro Max screen is 1320 × 2868 and the iPad Pro 13-inch is
  2064 × 2752. These are the largest sizes that App Store Connect requires;
  it scales them down for smaller devices.
- **Do not touch the "iPhone Duo" simulator.**

## 5. Captures

Build and install the iOS app on both simulators.

- An iOS build can rewrite the owner's linkage-package files. Checksum
  `app/iosApp/KotlinMultiplatformLinkedPackage/`, `.swiftpm-locks/` and the
  Xcode `Package.resolved` in the **owner's checkout and your worktree**
  before and after each build. Restore them if they change.
- Switch off ads for the captures, in the same way as for the Android
  captures (read how the earlier agent did it in the spec or the Git log).
  There must be no ad banner and no test or debug overlay.
- Set the status bar to a clean state: `xcrun simctl status_bar <udid>
  override --time 9:41 --batteryState charged --batteryLevel 100
  --cellularBars 4 --wifiBars 3`.
- Use the English system language.
- On the simulator, wait about 300 ms after a tap before a screenshot. Do not
  tap during the push animation of a new screen. UIKit drops those taps.

Capture each of these on the iPhone and on the iPad, in portrait, with
`xcrun simctl io <udid> screenshot`:

| Slot | State (the same as the Android capture) |
|---|---|
| 1 | The catalog with all eight games |
| 2 | Chess mid-game, with the last-move tint |
| 3 | Checkers, two-player mode, with a capture to make |
| 4 | Backgammon, the folded-point board with dice |
| 5 | Dominoes, a long line with the tally rail |
| 6 | Block Blast, a line about to clear |
| 7 | 2048 in the light theme **and** in the dark theme, from **the same game state** (the split slide shows the left half of one and the right half of the other) |

- To reach a state quickly, you may edit the app's saved game on the
  simulator, as the earlier agents did on the emulator. Do not change app
  code for the captures.
- On the iPad, check how each game uses the large screen. If a game shows a
  layout bug on the iPad (cut-off content, a wrong pane split, overlapping
  controls), do not hide it: capture the best state that shows no bug, and
  report the bug.
- Put the captures where the decks expect them
  (`public/screenshots/apple/iphone/en/` and
  `public/screenshots/apple/ipad/en/`), with the file names that the decks
  reference. Replace the old 2.1 captures.

## 6. Decks and export

- The iPhone and iPad decks already use `caption-top-bleed` and the split
  slide 7. Change only the screenshot paths, if needed.
- Check the iPad frame: the device must be at the side margins and run off
  the bottom edge, as on the phone slides. If the iPad frame needs a different
  width to do this, change only the iPad's width rule and say so.
- Export English, Georgian and Arabic with `bun run export:ci`, with all
  devices this time. If port 3100 is busy, use another port, and stop every
  server that you start.
- Refresh the committed English iPhone baseline (as the pipeline README says)
  and remove the temporary rule that checks only the Android baseline
  (commit `7e217108`), so that `verify:visual` checks the iPhone too.

## 7. Verification

```bash
cd store-assets/screenshot-editor
bun run build
bun run verify:project
bun run verify:localizations
bun run verify:visual
bun run test:export-contract
cd ../..
python3 -m unittest tools.store_screenshots.test_app_store_listing tools.store_screenshots.test_ios_release tools.store_screenshots.test_play_listing tools.store_screenshots.test_readme_docs tools.store_screenshots.test_verify_exports
```

- `verify:project` **must pass** now.
- The Bundler test errors on this machine; that is known.
- Make contact sheets of the iPhone and iPad decks in English, Georgian and
  Arabic. Look at them at thumbnail size. Keep them until you write the
  report; send the English sheets with the report, then delete them in
  section 8.

## 7a. The App Store cover for manual upload

The owner uploads the creative assets to App Store Connect by hand. Put them
in a tracked folder of the repository.

1. Export the creative assets in English from the editor, in the light and in
   the dark proposal (the `inverted` flag):
   - `store-header` 3840 × 1646 (product page header, 21:9);
   - `store-universal` 5244 × 2950 (header, search and featuring, 16:9);
   - `store-search` 3840 × 2560 and 1920 × 1280 (search results, 3:2).
2. Copy them to `store-assets/app-store-cover/light/` and
   `store-assets/app-store-cover/dark/`, with names that say what each one
   is, for example `app-store-header-3840x1646.png`,
   `app-store-universal-5244x2950.png`, `app-store-search-3840x2560.png`,
   `app-store-search-1920x1280.png`. This folder is not ignored by Git.
3. Check each file before you commit it:
   - the exact pixel size;
   - PNG with **no alpha channel** (Apple rejects transparency): convert to
     RGB if the export has alpha, and check that the pixels do not change;
   - sRGB colour;
   - the key art is inside Apple's safe area (use the crop check from the
     earlier work).
4. Add `store-assets/app-store-cover/README.md`: one table with each file, its
   App Store Connect slot, its size, its safe area, and the note that the
   universal safe-area offset (y 660) must be checked in App Store Connect
   before upload. Say that the art has no text, so one set serves every
   locale, and that the owner chooses light or dark.
5. Also copy the English Google Play feature graphic (1024 × 500, light and
   dark) to `store-assets/app-store-cover/play/`, so that all cover art is in
   one place.
6. These files are deliverables. The clean-up in section 8 must **not**
   delete them.

## 8. Clean up (after everything passes and is committed)

The owner wants the disk back. Delete only what this list names.

1. **Your simulators.** Delete the two simulators that you created, by UDID:
   ```bash
   xcrun simctl shutdown <udid>
   xcrun simctl delete <udid>
   ```
   Do not delete the "iPhone Duo" simulator. Do not run
   `xcrun simctl delete all` or `erase all`.
2. **Screenshots that the agents left in their scratch folders.** Delete the
   image files (`*.png`, `*.jpg`, `*.jpeg`) in these folders and in your own
   scratch folder:
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-85W0LU/90d78772-403b-4241-9a15-0fe8fba9fd33/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-9cXVxo/188f8134-96bf-4bf2-8368-a4e34130c672/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-B0653v/c5521fc9-d826-4b65-9f0a-b6a2ee7da046/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-IVa6w2/8aa97f33-8025-4b79-bd03-0991d9e8fe7d/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-Lclvdb/8e91458e-19f7-457b-927a-426abeb78ad3/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-TkaU36/e70c8955-16cf-491f-95e0-13d3a5b122cf/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-hsxHLM/caaa4242-88d5-42be-9236-5fdf47379c36/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-j4nYU1/9193c397-b3c2-469a-aaa0-0b353510edb6/scratchpad`
   - `/private/tmp/claude-501/-Users-yet--claude-spares-spare-o4LxMd/e92f5cfc-e94a-4289-9e93-fb9896df4823/scratchpad`
   - `/private/tmp/claude-501/-Users-yet-development-Multiplatform-funfolio/9193c397-b3c2-469a-aaa0-0b353510edb6/scratchpad`

   Use `find <folder> -type f \( -iname '*.png' -o -iname '*.jpg' -o -iname '*.jpeg' \) -delete`
   with each full path written out. Do not use a variable that could be
   empty. Skip a folder that no longer exists.
   **Keep** every other file in these folders, for example
   `paper-card-wip.patch` (owner work in progress) and the `.wav` audio
   previews.
3. **Local exports.** Delete `store-assets/ci-exports/` in the owner's
   checkout and in your worktree. It is ignored by Git and holds only local
   export runs (577 MB now).
4. **Do not delete** anything in the repository that Git tracks: the captures
   in `public/screenshots/`, the committed baselines in `store-assets/exports/`,
   the cover files in `store-assets/app-store-cover/` and the canvas copies
   stay.
5. Report the disk space that you freed, and list the other large files that
   you saw in the scratch folders (for example linkage backups and
   DerivedData copies) with their sizes. Do not delete those; the owner
   decides.

## 9. Delivery

- Commit on `feat/release-2.5.0-store-art`, in the worktree:
  1. the iPhone captures;
  2. the iPad captures;
  3. any deck or iPad width change;
  4. the refreshed iPhone baseline and the full `verify:visual` check;
  5. the cover files in `store-assets/app-store-cover/` and their README;
  6. the spec update (the iPhone and iPad rows, and the cover folder).
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths.
- Do not push or merge. Do not upload anything to App Store Connect or Google
  Play.
- Report:
  - the commits;
  - the English iPhone and iPad contact sheets;
  - each iPad layout bug that you found;
  - the cover files: path, size and alpha check for each one;
  - the commands that you ran and their exit codes;
  - the clean-up: the simulators that you deleted (name and UDID), the number
    of images and the space freed in each folder, and the large files that you
    left.
