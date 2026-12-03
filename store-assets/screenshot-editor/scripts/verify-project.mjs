import fs from "node:fs";
import path from "node:path";
import process from "node:process";

const root = process.cwd();
const state = JSON.parse(fs.readFileSync(path.join(root, "app-store-screenshots.json"), "utf8"));
const expectedLocales = [
  "ar", "az", "be", "bn", "da", "de", "el", "en", "es", "fi",
  "fr", "he", "hi", "hu", "hy", "id", "it", "ja", "ka", "kk",
  "ko", "ky", "nb", "nl", "pl", "pt", "ro", "ru", "sv", "th",
  "tr", "uk", "vi", "zh",
];
const expectedHeadlines = [
  "Eight relaxing games.\nOne app, offline.",
  "Chess and more.\nFive AI levels.",
  "Play with a friend\non one device.",
  "Backgammon,\nmade from folded paper.",
  "Dominoes,\nend to end.",
  "The puzzles\nyou know.",
  "Light or dark.\nAlways paper.",
];
// Every slot uses the design-canvas layout; exportName keeps the staged names.
const expectedExportNames = [
  "hero",
  "device-bottom",
  "device-bottom",
  "hero",
  "device-bottom",
  "device-bottom",
  "two-devices",
];
const imageDecks = ["iphone", "ipad", "android"];

function assert(condition, message) {
  if (!condition) throw new Error(message);
}

assert(state.schemaVersion === 2, "schemaVersion must be 2");
assert(state.appName === "Funfolio", "appName must be Funfolio");
assert(state.themeId === "pressed-paper", "Pressed Paper theme must be active");
assert(state.connectedCanvas === true, "new decks must use connected canvas");
assert(JSON.stringify(state.locales) === JSON.stringify(expectedLocales), "all store-supported locales must be in scope");
assert(state.locale === "en", "active locale must be en");
assert(state.appIcon === "/app-icon.png", "production icon path is required");

for (const device of imageDecks) {
  const slides = state.slidesByDevice[device];
  assert(Array.isArray(slides) && slides.length === 7, `${device} must have seven slides`);
  assert(slides.every((slide) => slide.layout === "caption-top-bleed"), `${device} must use the caption-top-bleed layout`);
  assert(
    JSON.stringify(slides.map((slide) => slide.exportName)) === JSON.stringify(expectedExportNames),
    `${device} export names are wrong`,
  );
  assert(
    JSON.stringify(slides.map((slide) => slide.headline.en)) === JSON.stringify(expectedHeadlines),
    `${device} narrative copy is wrong`,
  );
  const themes = slides[6];
  assert(themes.screenshot && themes.screenshotSplit, `${device} slot 7 needs the light and the dark capture`);
  assert(!themes.screenshotSecondary, `${device} slot 7 is one split screen, not two devices`);
}

const feature = state.slidesByDevice["feature-graphic"];
assert(Array.isArray(feature) && feature.length === 1, "feature graphic deck must have one slide");
assert(feature[0].layout === "feature-graphic", "feature graphic layout is required");
assert(feature[0].headline.en === "Eight relaxing games. One app, offline.", "feature graphic copy is wrong");

const captureDecks = [...imageDecks, "duo-outer", "duo-inner-landscape", "android-fold", "android-fold-outer", "android-fold-square"];
const referenced = new Set();
for (const device of captureDecks) {
  for (const slide of state.slidesByDevice[device]) {
    for (const key of ["screenshot", "screenshotSecondary", "screenshotTertiary", "screenshotSplit"]) {
      const value = slide[key];
      if (value) referenced.add(value.replace("{locale}", "en"));
    }
  }
}
for (const publicPath of referenced) {
  const diskPath = path.join(root, "public", publicPath.replace(/^\//, ""));
  assert(fs.existsSync(diskPath), `missing referenced screenshot: ${publicPath}`);
}

console.log(`Verified ${imageDecks.length} seven-slide decks, ${captureDecks.length} capture decks and ${referenced.size} source paths.`);
