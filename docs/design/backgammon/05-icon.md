# Prompt 5: the Backgammon catalog icon

## 1. Your task

You are the icon designer for Funfolio. Make the catalog icon for the
Backgammon MiniApp. Replace the icon that the scaffold generated:

`game/backgammon/src/commonMain/moko-resources/images/backgammon_miniapp_icon.svg`

## 2. Read these files first

1. `AGENTS.md`: the paragraph on moko-resources and manifest icons, and
   the section "Pressed Paper Design System".
2. The other catalog icons. Your icon must look like a member of this
   family:
   - `game/chess/src/commonMain/moko-resources/images/chess_miniapp_icon.svg`
   - `game/checkers/src/commonMain/moko-resources/images/checkers_miniapp_icon.svg`
   - `game/twentyfortyeight/src/commonMain/moko-resources/images/twentyfortyeight_miniapp_icon.svg`
   - `game/fruitmerge/src/commonMain/moko-resources/images/fruitmerge_miniapp_icon.svg`
3. `docs/miniapp/proposals/game.backgammon/brief.md`: "Signature element"
   and "Visual language and tokens".
4. The catalog card specification in `AGENTS.md`: a 52 dp icon in a flat
   card with 22 dp corners.

## 3. The design

- Show the signature element: one or two **folded paper points**. Each
  point is a triangle with a crease down its middle, one half lit and one
  half in shade.
- Add one or two paper checkers and a small paper die, so that a person
  sees "backgammon" at 52 dp.
- Use the Pressed Paper colours only:
  - NearBlack #141413
  - Ivory #FAF9F5
  - WarmSand #E8E6DC
  - the StoneGray mix #BCBBB2
  - Terracotta #C96442
  - DarkSurface #30302E
  - StoneGray #87867F

  Use Terracotta as the accent, at one place only.
- Use the same frame as Chess and Checkers: a rounded square on a 100 ×
  100 viewBox, with the same corner radius.
- Keep it simple. At 52 dp, each shape must be at least 3 units wide.
  Use no text, no numbers on the die (use pips), and no thin hairlines.
- Make original art. Do not copy an existing backgammon app icon or an
  emoji.

## 4. Technical rules (do not change these rules)

The SVG becomes an Android VectorDrawable and an iOS vector asset. Android
rejects or silently drops many SVG features. An earlier icon broke the
Android build (`AAPT: url(#paper-grain) is incompatible with fillColor`).

- Use only `<svg>`, `<path>`, `<rect>`, `<circle>`, `<ellipse>`, `<line>`,
  `<polygon>` and `<g>`.
- Use only flat fills and strokes. Do not use `<pattern>`, `<filter>`,
  `<mask>`, `<clipPath>`, `<image>`, `<text>`, `<use>`, `<symbol>`,
  gradients, `url(#…)` references, CSS classes or `style` attributes.
- Opacity: use `fill-opacity` and `stroke-opacity` only.
- Do not use blur or soft shadows. A shadow is a flat shape at 0.10
  opacity.
- Keep the file under 6 KB.

## 5. Verification

1. Run these commands:
   ```bash
   ./gradlew :game:backgammon:validateMiniAppResources
   ./gradlew :androidApp:processDebugResources
   ./gradlew :game:backgammon:compileKotlinIosSimulatorArm64
   ```
   Then read the generated Android vector drawable in `build/`, and make
   sure that no shape was dropped.
2. Render the icon to PNG at 52 dp at 3× (156 px), on the light catalog
   card and on the dark catalog card. Put the PNG next to the six other
   catalog icons at the same size, and check that it belongs to the
   family. Put the PNG in your scratch folder, not in the repository.
3. Look at the icon at 1× (52 px). Make sure that you can still see the
   crease, the checker and the die.

## 6. Delivery

- Make a branch from `main`: `feat/backgammon-icon`. Commit only the SVG,
  by its explicit path (`git commit -- <path>`). Do not push or merge.
- Do not touch the owner's uncommitted files.
- Report:
  - the PNG paths (light and dark, beside the family);
  - the size of the file;
  - the commands that you ran and their exit codes.
