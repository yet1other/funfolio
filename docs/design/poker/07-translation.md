# Stage 7: translate Poker into every app language

## 1. Your task

You are the localization lead for Funfolio. Translate every string of
`:game:poker` into every language that the app ships. Do this after the UI and
audio stages, when the strings are final.

## 2. Read these files first

1. `AGENTS.md`, the moko-resources paragraph. Two rules matter most:
   - on iOS, moko does **not** fall back to `base` for a missing key; iOS
     shows the raw key, so every locale has every base key;
   - every key starts with `poker_`.
2. `.agents/skills/aso/localization/`.
3. `docs/design/release-2.5.0/glossary.md`: the game names and terms that the
   app already uses in each language. Follow it.
4. Translated games, as the model for tone: `game/chess/`, `game/dominoes/`
   (`src/commonMain/moko-resources/<locale>/`).
5. The brief, so that you know what each string means on the screen.

## 3. The languages

All locale folders under `composeApp/src/commonMain/moko-resources/` (36 app
locales today). Translate `base/strings.xml` and `base/plurals.xml` into each.

## 4. Rules

- Keep every key and placeholder (`%1$s`, `%1$d`). Change the order of words,
  not the placeholder numbers.
- Every plural category that the language needs (`one`/`few`/`many`/`other`
  in Russian, Ukrainian, Belarusian and Polish; six in Arabic; only `other` in
  Japanese, Chinese, Korean, Thai and Vietnamese).
- **The game name.** A classic game gets its usual local name (as Chess,
  Checkers, Backgammon and Dominoes do). A brand name stays in English (as
  Block Blast, 2048, Fruit Merge, Falling Blocks). `Funfolio` is always
  English. **Game-specific:** say which applies.
- Use the terms that local players use; do not translate word by word. Keep
  standard notation (for example chess SAN) untranslated.
- Translate accessibility strings in full, naturally.
- Keep buttons, chips and tabs about as short as the English text (the table
  is 300 dp wide).
- Arabic and Hebrew: translate the words. Add a left-to-right mark only to a
  string that is symbols and numbers (for example "+3" or "17–21") and reads
  in the wrong order.

## 5. Verification

1. ```bash
   python3 tools/l10n/check_moko_locales.py
   ./gradlew :game:poker:validateMiniAppResources :game:poker:allTests
   ./gradlew :androidApp:assembleDebug
   ```
2. On the Android emulator (not the owner's phone), with a temporary
   allowlist entry if the game is not shipped yet: open the game in Russian,
   German, Arabic and Japanese. Look for cut-off text, wrapped buttons and raw
   keys. Reset the emulator's language afterwards.
3. Add the game's terms to `docs/design/release-2.5.0/glossary.md` (or the
   current release's glossary).
4. Mark each locale "checked" or "needs a native speaker".

## 6. Delivery

- Work in a worktree on `feat/poker-l10n` from `main`.
- Commits: the strings; the glossary rows.
- Commit only with `git commit -- <paths>` (with many files, use
  `--pathspec-from-file`). Do not use `--amend`. Do not push or merge.
- Report: the key counts from the check script, the strings that you made
  shorter, what text was cut off, the locales that need a native speaker, and
  the commands with exit codes. Delete your scratch screenshots after the
  report.
