# Prompt 7: release Funfolio 2.5.0

## 1. Your task

You are the release engineer for Funfolio. Prepare and start release
**2.5.0** of "Funfolio: Offline Games" on Google Play and the App Store:

1. Check that the release is ready, and stop if it is not.
2. Set the version to 2.5.0 and generate the localized "What's New".
3. Run the full local verification.
4. Push `main`, and wait until CI passes.
5. Run the **Store screenshots** workflow for all locales (store listing
   drafts).
6. Push the tag `v2.5.0`. This starts the **Release** workflow (Android AAB
   to the Play internal track, iOS build to TestFlight) and the **Store
   metadata** workflow (iOS "What's New" draft).
7. Report what the owner must do by hand.

The owner gives you permission to push `main` and the tag `v2.5.0`, and to
dispatch the workflows in this prompt. The owner does **not** give you
permission to submit anything for review, to promote a track, to release to
production, or to change secrets. Those steps stay with the owner.

## 2. Read these files first

1. `AGENTS.md`, the section "Verification".
2. `fastlane/README.md`, all of it.
3. `fastlane/Fastfile` and the workflows in `.github/workflows/`:
   `ci.yml`, `store-screenshots.yml`, `release.yml`, `store-metadata.yml`.
4. `docs/design/release-2.5.0/README.md` and the earlier prompts in that
   folder, so that you know what changed in this release.
5. `tools/store_screenshots/release_metadata.py` and
   `tools/store_screenshots/test_ios_release.py`.
6. `fastlane/metadata/release-notes/2.5.0.json`.

## 3. Step 1: check that the release is ready

Do these checks first. If a check fails, **stop and report**. Do not fix
product code in this task.

1. **The owner's decisions.** Ask the owner to confirm each item before you
   push anything. Write the list in your first message, and wait:
   - the English store text is approved (`fastlane/metadata/*/en-US/`);
   - the open iPad issues are accepted for 2.5.0 or fixed: Backgammon's
     stretched board, Dominoes' phone-size tiles, and the dark-theme switch
     that applies only after a relaunch;
   - the translations that need a native speaker (see
     `docs/design/release-2.5.0/glossary.md`) are accepted for 2.5.0;
   - the App Store version **2.5.0** exists in App Store Connect and can be
     edited (the screenshot workflow needs it);
   - the cover and the Play icon in `store-assets/app-store-cover/` are the
     ones to use.
2. **The remote.** The GitHub account was renamed from `yet300` to
   `yet1other`. If `git remote get-url origin` still shows `yet300`, set it:
   ```bash
   git remote set-url origin https://github.com/yet1other/funfolio.git
   ```
3. **The branch.** Work on `main` in the owner's checkout. Do not switch it to
   another branch. Run `git fetch origin`. `origin/main` must be an ancestor
   of `main`. If `origin/main` has commits that `main` does not have, stop
   and report.
4. **The working tree.** The owner's checkout has uncommitted generated iOS
   linkage files (`app/iosApp/KotlinMultiplatformLinkedPackage/`,
   `.swiftpm-locks/`, the Xcode `Package.resolved`). Do not commit, stage,
   change or delete them. Any other uncommitted change: stop and report.
5. **The tag.** `v2.5.0` must not exist, locally or on `origin`.

## 4. Step 2: the version and "What's New"

1. Run the version tool from `fastlane/README.md` with the release notes
   that already exist:
   ```bash
   python3 tools/store_screenshots/release_metadata.py \
     --version-name 2.5.0 \
     --version-code 17 \
     --notes fastlane/metadata/release-notes/2.5.0.json
   ```
   The last release was 2.1.0 with code 16. CI uses the GitHub run number
   as the store build code; the code in the files is the local default.
2. `tools/store_screenshots/test_ios_release.py` pins 2.1.0 and 16. Update
   it to 2.5.0 and 17 in the same commit.
3. Check the generated files: every App Store locale has a non-empty
   `release_notes.txt`, and every Play locale has a changelog of 500
   characters or less.
4. Commit only the version files, the generated notes and the test:
   `git commit -- <paths>`.

## 5. Step 3: local verification

Run these commands from the repository root. Record each exit code.

```bash
./gradlew -p build-logic :convention:test
./gradlew verifyMiniApp
./gradlew :miniapp:bundle:verifyMiniAppBundle
./gradlew :core:uikit:allTests :feature:root:allTests :feature:catalog:allTests :feature:settings:allTests :feature:review:allTests
./gradlew :game:blockblast:allTests :game:twentyfortyeight:allTests :game:fruitmerge:allTests :game:fallingblocks:allTests :game:chess:allTests :game:checkers:allTests :game:backgammon:allTests :game:dominoes:allTests
./gradlew :composeApp:allTests
./gradlew :androidApp:assembleDebug
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
python3 tools/l10n/check_moko_locales.py
python3 -m unittest tools.store_screenshots.test_app_store_listing tools.store_screenshots.test_ios_release tools.store_screenshots.test_play_listing tools.store_screenshots.test_readme_docs tools.store_screenshots.test_verify_exports
```

And in `store-assets/screenshot-editor`:

```bash
bun run build
bun run verify:project
bun run verify:localizations
bun run verify:visual
bun run test:export-contract
```

Known issues:

- The Chess AI timing test can fail when many suites run at once. If only
  that test fails, run `./gradlew :game:chess:allTests` alone. If it passes
  alone, record both results and continue.
- `test_bundled_fastlane_accepts_every_app_store_locale` errors when
  Bundler is not set up on this machine. CI runs fastlane; record it and
  continue.
- An iOS build can rewrite the owner's linkage files. Checksum them before
  and after, and restore them if they change.

Any other failure: stop and report.

## 6. Step 4: push `main` and wait for CI

```bash
git push origin main
```

- Do not force-push.
- Find the **CI** run for the pushed commit (`gh run list --workflow ci.yml`)
  and wait for it (`gh run watch <id>`).
- If CI fails, read the log, and stop and report. Do not push the tag.

## 7. Step 5: store screenshots and listing drafts

The screenshots and the store text changed in this release, so run the full
matrix from `main`:

```bash
gh workflow run store-screenshots.yml --ref main -f locale=all
```

- Wait for the run. It renders 34 locales and then uploads the Google Play
  and App Store **listing drafts**. Nothing is sent for review.
- If a locale fails, read its log. You may run that locale again once. If it
  fails again, stop and report.
- Check the run summary: the counts of screenshots for each store, and the
  render times.
- The workflow stages the iPhone Duo screenshots and the App Store creative
  assets but **does not upload them** (the summary says "staged, not yet
  uploaded"). The owner uploads these by hand (section 9).

## 8. Step 6: the tag

Push the tag only when CI and the screenshot workflow passed.

```bash
git tag -a v2.5.0 -m "Funfolio 2.5.0"
git push origin v2.5.0
```

- The tag starts **Release** (`release.yml`) and **Store metadata**
  (`store-metadata.yml`). Wait for both.
- **Release:** the Android job builds a signed AAB and APK, uploads the AAB
  to the Google Play **internal** track as a draft, and creates the GitHub
  Release with the APK and generated notes. The iOS job builds a signed IPA
  and uploads it to App Store Connect / TestFlight. It does not submit it.
- **Store metadata:** it uploads the localized iOS "What's New" as a draft.
- If a job fails, **do not move, delete or push the tag again**. Read the
  log, and report the failure and the job name. The owner decides how to
  retry.

## 9. Step 7: the report

Report:

1. The commits that you made, and the pushed range (`origin/main` before →
   after).
2. Each command in sections 4–5 with its exit code.
3. Each workflow run: its name, URL, result and duration.
4. The GitHub Release URL.
5. **What the owner must do by hand**, as a checklist:
   - App Store Connect:
     - attach the new TestFlight build to version 2.5.0;
     - upload the iPhone Duo screenshots (from the screenshot workflow
       artifact) and the creative assets from `store-assets/app-store-cover/`
       (check the universal safe-area offset first; see its README);
     - review the listing draft and submit for review.
   - Google Play Console:
     - upload the app icon `store-assets/app-store-cover/play/play-app-icon-512.png`
       if it is not already set;
     - upload the foldable screenshots (they are exported for manual
       upload);
     - review the listing draft (`changes_not_sent_for_review`);
     - promote the internal build to production when ready.
6. Anything that you could not check.

## 10. Rules (do not change these rules)

- Do not submit for review, promote a track, release to production, or
  change a store setting.
- Do not read, print, change or add secrets. Do not put secret values in a
  log, a commit or a message.
- Do not force-push. Do not rewrite pushed history. Do not move or delete a
  pushed tag.
- Commit only with `git commit -- <paths>`. Do not use `git commit --amend`,
  and do not run `git commit` without paths.
- Do not change product code, layouts, translations or store art. If one of
  them blocks the release, stop and report.
- Use the Android emulator, not the owner's connected phone, if you need a
  device.
