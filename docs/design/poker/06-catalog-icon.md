# Stage 6: the Poker catalog icon

## 1. Your task

You are the icon designer for Funfolio. Make the catalog icon for Poker and
replace the scaffold's icon:

`game/poker/src/commonMain/moko-resources/images/poker_miniapp_icon.svg`

If `:game:poker` is not on `main` yet, stop and report it.

## 2. Read these files first

1. `AGENTS.md`: the moko-resources paragraph (manifest icons) and "Pressed
   Paper Design System".
2. The other catalog icons in `game/*/src/commonMain/moko-resources/images/*_miniapp_icon.svg`.
   The nearest family are the table games: `backgammon`, `dominoes`,
   `chess`, `checkers`.
3. "Signature element" and "Visual language and tokens" in the brief.
4. The catalog card: a 52 dp icon in a flat card with 22 dp corners.

## 3. The design

- Show the game's signature element and one or two of its pieces, so that a
  person sees the game at 52 dp. **Game-specific:** name them here.
- Pressed Paper colours only (NearBlack `#141413`, Ivory `#FAF9F5`, WarmSand
  `#E8E6DC`, the StoneGray mix `#BCBBB2`, DarkSurface `#30302E`, OliveGray
  `#5E5D59`, StoneGray `#87867F`), and Terracotta `#C96442` at one place only.
- The frame of the Backgammon and Dominoes icons: a 100 × 100 viewBox, a
  rounded square `x="2" y="2" width="96" height="96" rx="22"` in WarmSand with
  a 3-unit `#BCBBB2` stroke.
- Each shape at least 3 units wide; pips at least 3.4 units across. No text,
  no hairlines. Original art only.

## 4. Technical rules (do not change these rules)

The SVG becomes an Android VectorDrawable and an iOS vector asset.

- Only `<svg>`, `<path>`, `<rect>`, `<circle>`, `<ellipse>`, `<line>`,
  `<polygon>` and `<g>`.
- Flat fills and strokes only. No `<pattern>`, `<filter>`, `<mask>`,
  `<clipPath>`, `<image>`, `<text>`, `<use>`, `<symbol>`, gradients,
  `url(#…)`, CSS classes or `style` attributes. Opacity only with
  `fill-opacity` and `stroke-opacity`. A shadow is a flat shape at 0.10.
- Under 6 KB. No "TODO" or "verify" comments.

## 5. Verification

1. Run:
   ```bash
   ./gradlew :game:poker:validateMiniAppResources
   ./gradlew :game:poker:compileAndroidMain
   ./gradlew :game:poker:compileKotlinIosSimulatorArm64
   ```
   Then count the `<path>` elements in the generated drawable in
   `game/poker/build/generated/moko-resources/androidMain/res/drawable/` and
   make sure that no shape was dropped.
2. Render the icon at 156 px on the light card (`#F0EEE6`) and the dark card
   (`#1E1E1C`), next to the other catalog icons. A small SVG renders at its
   native size in Quick Look; set `width` and `height` to 1024 on a scratch
   copy first.
3. Look at it at 52 px.

## 6. Delivery

- Work in a worktree on `feat/poker-icon` from `main`. **Commit** the SVG on
  that branch, by its path. Do not leave it uncommitted. Do not use
  `--amend`. Do not push or merge.
- Report: the branch and commit, the render (send it), the file size and the
  shape count, and the commands with exit codes. Delete your scratch images
  after the report.
