import fs from "node:fs";
import path from "node:path";
import process from "node:process";
import { COPY, LOCALES, localizedHeadlines, localizedLabels } from "./marketing-copy.mjs";
import { buildCreativeDecks, buildDuoDecks, buildFoldableDeck } from "./duo-decks.mjs";

// Release 2.5.0 story, laid out as on the approved design canvas: the caption
// on top and the screen below in every slot; slot 7 pairs light and dark.
// The listing tools stage these file names (01-hero … 07-two-devices).
const story = [
  { id: "01-collection", layout: "hero", shot: "01-catalog.png" },
  { id: "02-chess", layout: "device-bottom", shot: "02-chess.png" },
  { id: "03-two-players", layout: "device-bottom", shot: "03-checkers-two-players.png" },
  { id: "04-backgammon", layout: "hero", shot: "04-backgammon.png" },
  { id: "05-dominoes", layout: "device-bottom", shot: "05-dominoes.png" },
  { id: "06-puzzles", layout: "device-bottom", shot: "06-blockblast.png" },
  { id: "07-themes", layout: "two-devices", shot: "07-2048-light.png", secondary: "08-2048-dark.png" },
];

const labels = localizedLabels();
const headlines = localizedHeadlines();

function buildDeck(basePath, device) {
  return story.map((item, index) => ({
    id: `${device}-${item.id}`,
    layout: item.layout,
    label: labels[index],
    headline: headlines[index],
    screenshot: `${basePath}${item.shot}`,
    ...(item.secondary ? { screenshotSecondary: `${basePath}${item.secondary}` } : {}),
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
    ipad: buildDeck("/screenshots/apple/ipad/en/", "ipad"),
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
