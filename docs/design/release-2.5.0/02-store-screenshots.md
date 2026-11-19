# Prompt 2: store screenshots and featuring art for release 2.5.0

## 1. Your task

You are the store designer for Funfolio. Make the store art for release
2.5.0:

1. A new screenshot story for **iPhone**, **iPad** and **Android phone**.
2. Screenshots for **iPhone Duo** (the outer display and the inner
   display).
3. Screenshots for **Android foldables** (the open inner display, in the
   Play Store large-screen slots).
4. The **App Store "cover"**: the product page header and the featuring
   art, from Apple's
   [asset best practices](https://developer.apple.com/app-store/asset-best-practices/).
5. A new **Google Play feature graphic** (1024 × 500).

The app has changed a lot since the last screenshots. It is no longer one
block puzzle. It is a collection of eight offline games in a calm paper
design.

## 2. Before you start

- The owner must commit their work in progress in `store-assets/` and
  `tools/store_screenshots/` first (the iPhone Duo decks and bezels, the
  export contract, the listing tools). If `git log` does not show it, or
  `git status` shows these files as changed, stop and report it. Do not
  make the Duo work again, and do not overwrite it.
- Step 1 (translation) must be on `main`, with
  `docs/design/release-2.5.0/glossary.md`.

## 3. Read these files first

1. `AGENTS.md`: "Pressed Paper Design System", the catalog description and
   the iOS host (iPhone Duo).
2. `docs/design/redesign-implementation-plan.md`, for the Pressed Paper
   look.
3. `store-assets/screenshot-editor/README.md`, all of it. This is the
   editor and the export pipeline. Use it. Do not make a second tool.
4. `store-assets/screenshot-editor/src/lib/constants.ts` (sizes, Duo bezels,
   locales), `scripts/duo-decks.mjs`, `scripts/marketing-copy.mjs`,
   `scripts/export-contract.mjs` and `scripts/verify-*.mjs`.
5. `docs/superpowers/specs/2026-07-29-store-screenshot-design.md`, the old
   story. It sold one block puzzle in a dark "Quiet Editorial" style. Keep
   what still works; replace the rest.
6. `fastlane/README.md`: the "Store screenshots" workflow and the staging
   counts for each store.
7. `.agents/skills/aso/screenshot-optimization/`,
   `.agents/skills/aso/app-store-featured/` and
   `.agents/skills/aso/android-aso/`.
8. The glossary from step 1, for the game names in each language.

## 4. The story

Write the English captions first, and show them to the owner in your
report before you translate them. Use 7 slots (the pipeline stages seven
phone screenshots for each locale). This is a proposal; improve it:

| Slot | Message | Real screen |
|---|---|---|
| 1 | Eight calm games, one app, offline | The catalog with all eight games |
| 2 | Classic games, five AI levels | Chess mid-game, with the last-move tint |
| 3 | Play a friend on one device | Checkers or Backgammon in two-player mode |
| 4 | Backgammon | The folded-point board with dice |
| 5 | Dominoes | The table with the tally rail and a long line |
| 6 | The puzzles you know | Block Blast or 2048 |
| 7 | Light and dark, made of paper | One game in dark mode beside light |

Rules for the story:

- Show **real app UI only**. Capture it from the app. Do not draw, redraw or
  generate game UI. Generated art is allowed only for a quiet paper
  background texture.
- Use the Pressed Paper look in the frames: Ivory and Parchment paper,
  NearBlack ink, one Terracotta accent, the platform serif for headlines,
  no glow, no blur, no heavy shadows. The old near-black "Quiet Editorial"
  background does not match the app any more.
- Hide the ad banner and every test or debug overlay.
- Keep each headline readable at store-thumbnail size: at most about six
  words, and large type.
- Apple and Google rules: no prices, no "free", no discounts, no URLs, no
  awards (Editor's Choice, App of the Day), no other platforms, no claims
  that you cannot prove. All art must fit a 4+ age rating.

## 5. Device sets

### 5.1 iPhone, iPad and Android phone

- Use the sizes in `constants.ts`. App Store Connect requires the iPhone
  "Dynamic Island, medium" class (1179 × 2556 or 1206 × 2622) and the 13-inch
  iPad class (2064 × 2752 or 2048 × 2732). App Store Connect scales the
  largest set down for smaller devices.
- Capture the iPhone and iPad UI on the iOS simulator, and the Android UI
  on the Android emulator. Do not use the owner's connected phone.

### 5.2 iPhone Duo

- App Store Connect lists two Duo displays: the outer display 1398 × 2034,
  and the inner display 2007 × 2853 (portrait; landscape is the reverse).
  Apple requires Duo screenshots from April 2027 for apps that build with
  the iOS 27.1 SDK or later. They allow the "made for iPhone Duo" badge.
- The Duo decks and the measured Duo bezels already exist
  (`scripts/duo-decks.mjs`, `DUO_BEZELS`). Use them, and give them the new
  story.
- Capture on the iPhone Duo simulator:
  - closed: the outer display, portrait;
  - open: the inner display, in the landscape pose that the open device
    presents; a table game with the board on one side and the panel on the
    other is the best example.
  - The "folded-open" layout pairs the closed and the open captures. Use it
    for one slot.
- An iOS app build can rewrite the owner's linkage-package files. Checksum
  `app/iosApp/KotlinMultiplatformLinkedPackage/`, `.swiftpm-locks/` and the
  Xcode `Package.resolved` before and after each build, and restore them if
  they change.
- On the simulator, wait about 300 ms after a tap before a screenshot. Do
  not tap during the push animation of a new screen.

### 5.3 Android foldables

- Google Play has no separate foldable slot. A foldable listing uses the
  **large-screen** screenshots (the 7-inch and 10-inch tablet slots in
  `constants.ts`). Read the current Play Console help for the size limits,
  and keep inside them.
- Capture on a foldable Android emulator profile (for example the 7.6-inch
  foldable or the resizable emulator), open, with a hinge:
  - **book posture**: a vertical hinge with the two-pane split (for example
    2048 or Block Blast with the board on one pane and the controls on the
    other);
  - **tabletop posture**: a half-open horizontal hinge, with the board on
    top and the controls below;
  - one table game in the landscape fit rule.
- If the editor needs a foldable frame, add one in `device-frames.tsx` in
  the same way as the Duo bezels: an original flat frame or a measured
  frame from the device maker's public marketing kit. Do not use a frame
  whose licence does not allow store use. If you are not sure, use a plain
  frameless crop with rounded corners.

## 6. The App Store cover and featuring art

Apple calls these "creative assets". They appear on the product page, in
search, and when Apple features the app (on iOS 27 and iPadOS 27 or later).
Read the
[creative assets specification](https://developer.apple.com/help/app-store-connect/reference/app-information/creative-assets-specifications)
again before you export. The numbers below come from a summary of that
page, so check each one:

| Asset | Size | Ratio | Safe area | Format |
|---|---|---|---|---|
| Product page header | 3840 × 1646 | 21:9 | 1646 × 661 at x 1097, y 493 | PNG, no alpha |
| Universal (header and search, featuring) | 5244 × 2950 | 16:9 | 1402 × 962 at x 1921, y 660 | PNG only |
| Search results (optional) | 1920 × 1280 to 3840 × 2560 | 3:2 | 2168 × 1030 at x 836, y 765 (max size) | PNG or JPEG, no alpha |

- Put the key art (the logo mark and the main subject) inside the safe
  area. Outside it, use only atmospheric background, because each placement
  crops differently.
- Make the art from the app's own material: paper tiles, a folded
  backgammon point, a chess piece, domino tiles and the Funfolio paper
  texture. Do not put screenshots or text in the featuring art. Apple
  overlays its own title and text on featured art.
- No text in the art, except the app name if Apple's guidance allows it.
  If it does, do not translate it.
- Export a light and a dark proposal for each asset. The owner chooses one.
- Write a crop check: render each asset with its safe-area rectangle drawn
  over it, and with a 16:9, 21:9 and 3:2 crop, into your scratch folder.

## 7. Google Play feature graphic

Make a new 1024 × 500 feature graphic in the same style as the App Store
cover. Keep the important content away from the edges, because Play can
crop it and can put a play button over the centre if a promo video is set.

## 8. Localization

- Add the English captions and every translation to
  `scripts/marketing-copy.mjs`, in the same way as the existing copy.
  Translate each caption into every store locale. Take the game names from
  the glossary. If you are not sure of a translation, mark it in your
  report.
- Keep one set of English UI captures for all locales, as the pipeline does
  now. If localized UI captures are possible in reasonable time (the app now
  has every string translated), report the cost; do not do it in this task.
- `verify-localizations.mjs` and `verify-visual-contract.mjs` must pass for
  every locale.
- Check the right-to-left locales (`ar`, `he`): captions read from the
  right, and nothing overlaps the device frame.

## 9. Verification

1. Run the editor's checks and the pipeline tests:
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
   `test_bundled_fastlane_accepts_every_app_store_locale` runs fastlane through
   Bundler. If `bundle exec fastlane` is not set up on this machine, that one
   test errors; report it as an environment gap, and do not install gems
   without the owner.
2. Export English, Georgian and Arabic with `bun run export:ci` (see the
   README), and check each PNG size against the export contract.
3. Make a contact sheet for each device set (light and dark), in your
   scratch folder. Look at it at thumbnail size (about 200 px wide for each
   phone).
4. Update the English visual-regression baseline and the Georgian README
   gallery only if the pipeline README says that they are kept in Git.

## 10. Delivery

- Make a branch from `main`: `feat/release-2.5.0-store-art`. Use these
  commits:
  1. the new UI captures;
  2. the story and the English captions;
  3. the iPhone Duo decks;
  4. the foldable decks (and a frame, if you made one);
  5. the App Store creative assets and the Play feature graphic;
  6. the translated captions;
  7. the docs: a new spec next to
     `docs/superpowers/specs/2026-07-29-store-screenshot-design.md`.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths.
- Do not push, merge, or upload anything to App Store Connect or Google
  Play. Do not run the store workflows.
- Do not commit exports of every size and locale. Keep only what the
  pipeline README says to keep.
- Report:
  - the English captions, for the owner to approve;
  - the contact-sheet paths, and the light and dark cover proposals;
  - each Apple and Google size that you exported, and each one that you
    could not make;
  - the commands that you ran and their exit codes;
  - what you could not check.
