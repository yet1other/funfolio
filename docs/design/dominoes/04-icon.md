# Prompt 4: the Dominoes catalog icon

## 1. Your task

You are the icon designer for Funfolio. Make the catalog icon for the
Dominoes MiniApp. Replace the icon that the scaffold generated:

`game/dominoes/src/commonMain/moko-resources/images/dominoes_miniapp_icon.svg`

If `:game:dominoes` is not on `main` yet, stop and report it.

## 2. Read these files first

1. `AGENTS.md`: the paragraph on moko-resources and manifest icons, and
   the section "Pressed Paper Design System".
2. The other catalog icons. Your icon must look like a member of this
   family. The nearest are the table games:
   - `game/backgammon/src/commonMain/moko-resources/images/backgammon_miniapp_icon.svg`
   - `game/checkers/src/commonMain/moko-resources/images/checkers_miniapp_icon.svg`
   - `game/chess/src/commonMain/moko-resources/images/chess_miniapp_icon.svg`
3. `docs/miniapp/proposals/game.dominoes/brief.md`: "Concept", "Signature
   element" and "Visual language and tokens".
4. The catalog card specification in `AGENTS.md`: a 52 dp icon in a flat
   card with 22 dp corners.

## 3. The design

- Show two or three Ivory paper tiles with pressed pips. One tile can be
  a double, set crosswise, as on the mat. Give each tile the 1 dp divider
  between its halves.
- You can add a short part of the tally rail (two or three ticks) as a
  quiet detail, if it stays readable at 52 dp. Leave it out if it does not.
- Use the Pressed Paper colours only:
  - NearBlack #141413
  - Ivory #FAF9F5
  - WarmSand #E8E6DC
  - the StoneGray mix #BCBBB2
  - Terracotta #C96442
  - DarkSurface #30302E
  - OliveGray #5E5D59
  - StoneGray #87867F

  Use Terracotta as the accent, at one place only (for example the
  last-tile tint on one tile).
- Use the same frame as the Backgammon icon: a 100 × 100 viewBox, a
  rounded square `x="2" y="2" width="96" height="96" rx="22"` in WarmSand
  with a 3-unit #BCBBB2 stroke.
- Keep it simple. At 52 dp, each shape must be at least 3 units wide.
  Each pip must be at least 3.4 units across. Use no text and no thin
  hairlines.
- Make original art. Do not copy an existing domino app icon or an emoji.

## 4. Technical rules (do not change these rules)

The SVG becomes an Android VectorDrawable and an iOS vector asset. Android
rejects or silently drops many SVG features.

- Use only `<svg>`, `<path>`, `<rect>`, `<circle>`, `<ellipse>`, `<line>`,
  `<polygon>` and `<g>`.
- Use only flat fills and strokes. Do not use `<pattern>`, `<filter>`,
  `<mask>`, `<clipPath>`, `<image>`, `<text>`, `<use>`, `<symbol>`,
  gradients, `url(#…)` references, CSS classes or `style` attributes.
- Opacity: use `fill-opacity` and `stroke-opacity` only.
- Do not use blur or soft shadows. A shadow is a flat shape at 0.10
  opacity.
- Keep the file under 6 KB. Remove every "TODO" or "verify" comment.

## 5. Verification

1. Run these commands:
   ```bash
   ./gradlew :game:dominoes:validateMiniAppResources
   ./gradlew :game:dominoes:compileAndroidMain
   ./gradlew :game:dominoes:compileKotlinIosSimulatorArm64
   ```
   Then read the generated Android vector drawable in
   `game/dominoes/build/generated/moko-resources/androidMain/res/drawable/`.
   Count its `<path>` elements, and make sure that no shape was dropped.
2. Render the icon to PNG at 52 dp at 3× (156 px), on the light catalog
   card (#F0EEE6) and on the dark catalog card (#1E1E1C). Put it next to
   the other catalog icons at the same size, and check that it belongs to
   the family. A small SVG renders at its native size in Quick Look; set
   `width` and `height` to 1024 on a scratch copy before you render.
3. Look at the icon at 1× (52 px). Make sure that you can still count the
   pips.
4. Put the PNGs in your scratch folder, not in the repository.

## 6. Delivery

- Make a branch from `main`: `feat/dominoes-icon`. **Commit** the SVG on
  this branch, by its explicit path:
  `git commit -- game/dominoes/src/commonMain/moko-resources/images/dominoes_miniapp_icon.svg`.
  The Backgammon icon agent left its SVG uncommitted in the owner's
  working tree. Do not do this.
- Do not use `git commit --amend`. Do not push or merge.
- Do not touch the owner's uncommitted files.
- Report:
  - the branch and the commit;
  - the PNG paths (light and dark, beside the family);
  - the size of the file and the number of shapes;
  - the commands that you ran and their exit codes.
