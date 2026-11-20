# Stage 8: ship <Game> in the app

Start this stage only when the owner has played the game on a device and says
that it can ship.

## 1. Your task

You are a Funfolio maintainer. Put <Game> into the production app and update
the documents that list the shipped games.

## 2. Read these files first

1. `AGENTS.md`: the MiniApp shipping rules (the `miniApps` allowlist and
   `verifyMiniAppBundle`).
2. `settings.gradle.kts`, the `miniApps { … }` block.
3. `docs/miniapp/proposals/game.<id>/brief.md` and `acceptance.md`.
4. `fastlane/metadata/android/en-US/full_description.txt` and
   `fastlane/metadata/ios/en-US/description.txt`.

## 3. What to do

1. **Allowlist.** Add one entry at the end of `miniApps { … }`:
   ```kotlin
   include(
       projectPath = ":game:<id>",
       expectedId = "game.<id>",
   )
   ```
   If `settings.gradle.kts` has the owner's uncommitted changes, stop and
   ask.
2. **Documents.** In `AGENTS.md`, add <Game> to the sentence that lists the
   current allowlist entries, and to the module table if it lists games. In
   the brief and in `acceptance.md`, set "Shipping status: Allowlisted by
   the owner on <date>".
3. **Store text.** Add one line for <Game> to "PLAY YOUR WAY" in the English
   descriptions, in the catalog order, and change the number of games where
   the text names it. Do not translate here; the next release's translation
   prompt does it. List the changed English lines in your report.
4. **Acceptance.** Check every criterion in `acceptance.md`. Each one is
   passed, not run (with the reason) or blocked. Do not mark a criterion as
   passed without evidence.
5. **Open items.** Copy the open items from `acceptance.md` (iPad, foldable,
   native-speaker checks, shared-component gaps) to your report.

## 4. Verification

```bash
./gradlew :miniapp:bundle:verifyMiniAppBundle
./gradlew verifyMiniApp
./gradlew :miniapp:bundle:compileAndroidMain :miniapp:bundle:compileKotlinIosSimulatorArm64
./gradlew :androidApp:assembleDebug
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
```

Checksum the owner's iOS linkage files before and after the iOS link, and
restore them if they change. Then open the app on the Android emulator and
on an iOS simulator, and check that <Game> is in the catalog with its icon
and name, and that it opens.

## 5. Delivery

- Work in a worktree on `feat/<id>-ship` from `main`. One commit for the
  allowlist and the documents; one for the store text.
- Commit only with `git commit -- <paths>`. Do not use `--amend`. Do not push
  or merge.
- Report: the commits, the commands with exit codes, the catalog check, the
  changed store lines and the open items.
