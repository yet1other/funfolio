import fs from "node:fs";
import path from "node:path";
import process from "node:process";
import { COPY, LOCALES, localizedHeadlines, localizedLabels } from "./marketing-copy.mjs";
import { buildCreativeDecks, buildDuoDecks, buildFoldableDeck } from "./duo-decks.mjs";

// Release 2.5.0 story, laid out as on the approved design canvas
// (docs/superpowers/specs/store-2.5.0-canvas/Main.dc.html): every slot uses
// the caption-top-bleed layout: the headline sits top-left at the design's
// fixed size and the screen starts 0.03 H below it; slot 7 is one screen split
// down the middle, light on the left and dark on the right.
// `exportName` keeps the file names the listing tools stage
// (01-hero … 07-two-devices).
const story = [
  { id: "01-collection", exportName: "hero", shot: "01-catalog.png" },
  { id: "02-chess", exportName: "device-bottom", shot: "02-chess.png" },
  { id: "03-two-players", exportName: "device-bottom", shot: "03-checkers-two-players.png" },
  { id: "04-backgammon", exportName: "hero", shot: "04-backgammon.png" },
  { id: "05-dominoes", exportName: "device-bottom", shot: "05-dominoes.png" },
  { id: "06-puzzles", exportName: "device-bottom", shot: "06-blockblast.png" },
  { id: "07-themes", exportName: "two-devices", shot: "07-2048-light.png", split: "08-2048-dark.png" },
];

// The iPad shows the shared adaptive scaffold's portrait two-pane bug in
// Block Blast and 2048 (board half-size at the bottom left, controls at the
// top right), so its slot 6 shows Fruit Merge, named in that slide's label,
// and its slot 7 splits Chess, captured in one state in both themes.
const ipadShots = {
  "06-puzzles": { shot: "06-fruitmerge.png" },
  "07-themes": { shot: "07-chess-light.png", split: "08-chess-dark.png" },
};

const labels = localizedLabels();
const headlines = localizedHeadlines();

function buildDeck(basePath, device, overrides = {}) {
  return story.map((base) => ({ ...base, ...overrides[base.id] })).map((item, index) => ({
    id: `${device}-${item.id}`,
    layout: "caption-top-bleed",
    exportName: item.exportName,
    label: labels[index],
    headline: headlines[index],
    screenshot: `${basePath}${item.shot}`,
    ...(item.split ? { screenshotSplit: `${basePath}${item.split}` } : {}),
    ...(item.tertiary ? { screenshotTertiary: `${basePath}${item.tertiary}` } : {}),
    ...(item.inverted ? { inverted: true } : {}),
  }));
}

const tagline = Object.fromEntries(
  LOCALES.map((locale) => [locale, COPY[locale].headlines[0].replace("\n", " ")]),
);

const state = {
  schemaVersion: 2,
  appName: "Funfolio",
  themeId: "pressed-paper",
  connectedCanvas: true,
  locales: LOCALES,
  locale: "en",
  device: "iphone",
  orientation: "portrait",
  appIcon: "/app-icon.png",
  slidesByDevice: {
    iphone: buildDeck("/screenshots/apple/iphone/en/", "iphone"),
    ipad: buildDeck("/screenshots/apple/ipad/en/", "ipad", ipadShots),
    android: buildDeck("/screenshots/android/phone/en/", "android"),
    "android-7": [],
    "android-10": [],
    ...buildFoldableDeck(),
    ...buildDuoDecks(),
    ...buildCreativeDecks(tagline),
    "feature-graphic": [
      { id: "feature-graphic-en", layout: "feature-graphic", label: {}, headline: tagline, screenshot: "" },
    ],
  },
};

fs.writeFileSync(
  path.join(process.cwd(), "app-store-screenshots.json"),
  `${JSON.stringify(state, null, 2)}\n`,
);
console.log("Seeded app-store-screenshots.json with the 2.5.0 story.");
