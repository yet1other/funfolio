# Prompt 1: translate release 2.5.0 into every app language

## 1. Your task

You are the localization lead for Funfolio. Translate everything that is
new in release 2.5.0 into every language that the app ships. There are
three parts:

1. **In-app strings** of the five games that have no translations yet.
2. **Store text**: the app description now lists all eight games.
3. **The 2.5.0 release notes** for App Store Connect and Google Play.

You also write a glossary. The screenshot designer (prompt 2) uses it for
the screenshot captions.

## 2. Read these files first

1. `AGENTS.md`, the paragraph about moko-resources. Read these rules with
   special care:
   - On iOS, moko does **not** fall back to `base` for a key that is
     missing from a translated locale. iOS shows the raw key. So each
     locale must contain **every** base key.
   - Every key starts with the module's prefix (`chess_`, `checkers_`,
     `backgammon_`, `dominoes_`, `fallingblocks_`).
2. `.agents/skills/aso/localization/` and
   `.agents/skills/aso/metadata-optimization/`.
3. The translated modules, as the model for tone and terms:
   - `game/blockblast/src/commonMain/moko-resources/<locale>/`;
   - `game/twentyfortyeight/src/commonMain/moko-resources/<locale>/`;
   - `game/fruitmerge/src/commonMain/moko-resources/<locale>/`;
   - `composeApp/src/commonMain/moko-resources/<locale>/`.
4. `fastlane/README.md`, the section "Version bump and localized What's
   New", and `fastlane/metadata/release-notes/2.1.0.json` (the format).
5. The store text: `fastlane/metadata/android/<locale>/` and
   `fastlane/metadata/ios/<locale>/`.
6. Each game's brief in `docs/miniapp/proposals/game.<id>/brief.md`, so
   that you know what each string means on the screen.

## 3. The languages

The app ships 35 locales (the folders under
`composeApp/src/commonMain/moko-resources/`):

`ar az be bn da de el es fi fr he hi hu hy id it ja ka kk ko ky nb nl pl pt ro ru sv tg th tk tr uk uz vi zh`

- The stores do not accept `tg`, `tk` and `uz` as listing languages. These
  three get the in-app strings only.
- The store locale codes are different from the app codes (for example
  `ar-SA`, `de-DE`, `iw-IL`, `no-NO`, `pt-BR`, `zh-TW`). Use the folder
  names that already exist under `fastlane/metadata/`.

## 4. Part 1: in-app strings

Translate every key in `base/strings.xml` and `base/plurals.xml` of these
modules into all 35 locales:

| Module | Strings | Plurals |
|---|---|---|
| `game/chess` | 75 | yes |
| `game/checkers` | 74 | yes |
| `game/backgammon` | 66 | yes |
| `game/dominoes` | 83 | yes |
| `game/fallingblocks` | 18 | no |

Falling Blocks shipped in 2.1.0 without translations. Fix it now.

Rules:

- Keep each key, each placeholder (`%1$s`, `%1$d`) and its order of
  arguments. Change the order of words, not of the placeholders' numbers.
- Write each `<plural>` with every plural category that the language
  needs (for example `one`, `few`, `many`, `other` in Russian, Ukrainian,
  Belarusian and Polish; six categories in Arabic; only `other` in
  Japanese, Chinese, Korean, Thai and Vietnamese).
- **Game names.** Translate the classic games into the usual local name:
  Chess, Checkers, Backgammon, Dominoes (for example in Russian: Шахматы,
  Шашки, Нарды, Домино). For Checkers, use the local word for the game on
  the 8 × 8 board; read the Checkers brief for the rules variant. Keep the
  brand names Block Blast, 2048, Fruit Merge and Falling Blocks in English,
  as the app already does. Keep `Funfolio` in English everywhere.
- **Game terms.** Use the terms that local players use: check, checkmate,
  stalemate, castling, promotion; a king in checkers; the bar, bearing off,
  gammon and backgammon; the boneyard, a block and a domino. Do not
  translate word by word. If the language has no common term, use the
  English one and say so in the glossary.
- **Chess notation.** Do not translate the move notation (SAN, for example
  `Nf3`, `O-O`). It stays in the international form.
- **Accessibility strings** (descriptions of squares, points, tiles and
  announcements) are read by screen readers. Translate them in full,
  naturally, not as short labels.
- **Length.** The table games use a 300 dp wide screen. Keep each button and
  chip text about as short as the English one. If a translation is more than
  30% longer than the English text on a button, a chip or a tab, find a
  shorter word.
- Right-to-left languages (`ar`, `he`): translate the words only. Do not add
  direction marks unless a placeholder or a number would read in the
  wrong order.

## 5. Part 2: store text

The current English description lists only Block Blast, 2048 and Fruit
Merge. Update the English text first, then translate it.

1. Update `fastlane/metadata/android/en-US/full_description.txt` and the
   iOS `en-US/description.txt`. In "PLAY YOUR WAY", list all eight games, one
   short line each, in the catalog order: Block Blast, 2048, Fruit Merge,
   Falling Blocks, Chess, Checkers, Backgammon, Dominoes. Say that the four
   classics have five AI levels and that Chess, Checkers and Backgammon also
   have a two-player mode on one device. Keep "Play offline". Keep the calm
   tone. Do not claim things that are not in the app.
2. Check the other English fields (`short_description.txt`, `subtitle.txt`,
   `promotional_text.txt`, `keywords.txt`). Change them only if they no
   longer fit the app with eight games. Add classic-game keywords to the iOS
   keywords if they fit in 100 characters.
3. Translate every changed field into every store locale.
4. Keep the store limits: title and subtitle 30 characters, Play short
   description 80, promotional text 170, iOS keywords 100 (comma-separated,
   no spaces after the commas), descriptions 4000.
5. Do not put prices, "free", other platforms or awards in the text.

## 6. Part 3: the 2.5.0 release notes

1. Write `fastlane/metadata/release-notes/2.5.0.json` with the same keys as
   `2.1.0.json` (every iOS locale key).
2. The content, in at most about 350 characters per language (the Play
   limit is 500):
   - four classic games join the collection: Chess, Checkers, Backgammon
     and Dominoes, each with five AI levels;
   - a new calm paper design across the app and every game;
   - better layouts on iPhone Duo and Android foldables;
   - smaller fixes.
3. Generate the per-store files with the command in `fastlane/README.md`
   (`tools/store_screenshots/release_metadata.py`). Do not edit generated
   files by hand.

## 7. Part 4: the glossary

Write `docs/design/release-2.5.0/glossary.md`. It is a table with one row
for each locale and these columns:

- the eight game names, as the app shows them;
- "AI level" and the five level names;
- "Two players";
- a short note for each term where you kept English.

The screenshot designer copies the game names from this file.

## 8. Verification

1. Write a small check, `tools/l10n/check_moko_locales.py`, outside every
   source set. It must:
   - compare every locale with `base` in every module under `game/`,
     `composeApp/` and `core/`;
   - fail on a missing key, an extra key, a placeholder that is missing or
     different, and a plural without the `other` category;
   - print a table of modules and locales.

   Run it, and make it pass.
2. Run:
   ```bash
   ./gradlew :game:chess:validateMiniAppResources :game:checkers:validateMiniAppResources :game:backgammon:validateMiniAppResources :game:dominoes:validateMiniAppResources :game:fallingblocks:validateMiniAppResources
   ./gradlew :game:chess:allTests :game:checkers:allTests :game:backgammon:allTests :game:dominoes:allTests :game:fallingblocks:allTests
   ./gradlew :androidApp:assembleDebug
   ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
   python3 -m unittest tools.store_screenshots.test_app_store_listing tools.store_screenshots.test_ios_release tools.store_screenshots.test_play_listing tools.store_screenshots.test_readme_docs tools.store_screenshots.test_verify_exports
   ```
   `test_bundled_fastlane_accepts_every_app_store_locale` runs fastlane through
   Bundler. If `bundle exec fastlane` is not set up on this machine, that one
   test errors; report it as an environment gap, and do not install gems
   without the owner.
   An iOS build can rewrite the owner's linkage-package files. Checksum
   `app/iosApp/KotlinMultiplatformLinkedPackage/`, `.swiftpm-locks/` and the
   Xcode `Package.resolved` before and after, and restore them if they
   change.
3. **Visual check.** On the Android emulator (not the owner's phone),
   switch the system language and open each new game in Russian, German,
   Arabic and Japanese. Look for text that is cut off, buttons that wrap,
   and raw keys. Take screenshots into your scratch folder, not into the
   repository.
4. Ask a second reviewer pass for each language family where you are less
   sure. Mark each locale in your report as "checked" or "needs a native
   speaker".

## 9. Delivery

- Make a branch from `main`: `feat/release-2.5.0-l10n`. Use one commit for
  each part: the in-app strings (one commit for each module), the check
  script, the store text, the release notes, the glossary.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths. The owner
  has staged files of their own.
- Do not push or merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/` except to run its tests,
  `app/iosApp/KotlinMultiplatformLinkedPackage/`, `.github/`,
  `.swiftpm-locks/`, the Xcode `Package.resolved`).
- Do not change Kotlin code, layouts or base English strings in the games.
  If a string cannot fit in any language, report it.
- Report:
  - the commits;
  - the key counts for each module and locale (from the check script);
  - the new English store text, in full, for the owner to approve;
  - the strings that you made shorter, and where text was cut off;
  - the locales that need a native speaker;
  - the commands that you ran and their exit codes.
