import { COPY, localizedHeadlines, localizedLabels } from "./marketing-copy.mjs";

const labels = localizedLabels();
const headlines = localizedHeadlines();
const outerShot = "/screenshots/apple/duo-outer/en/01-catalog.png";
const innerShot = "/screenshots/apple/duo-inner/en/01-catalog.png";

// iPhone Duo decks: portrait-up only, because the app is portrait-locked. The
// folded-open slide pairs the closed outer display with the open inner display.
export function buildDuoDecks() {
  return {
    "duo-outer": [
      { id: "duo-outer-01-closed", layout: "hero", label: labels[0], headline: headlines[5], screenshot: outerShot },
      { id: "duo-outer-02-catalog", layout: "device-bottom", label: labels[1], headline: headlines[1], screenshot: outerShot },
      {
        id: "duo-outer-03-folded",
        layout: "folded-open",
        label: labels[0],
        headline: duoCopy("duoPair"),
        screenshot: outerShot,
        screenshotSecondary: innerShot,
      },
    ],
    "duo-inner": [
      { id: "duo-inner-01-open", layout: "hero", label: labels[0], headline: duoCopy("duoOpen"), screenshot: innerShot },
      { id: "duo-inner-02-game", layout: "device-top", label: labels[5], headline: headlines[6], screenshot: innerShot, inverted: true },
      {
        id: "duo-inner-03-folded",
        layout: "folded-open",
        label: labels[0],
        headline: duoCopy("duoPair"),
        screenshot: innerShot,
        screenshotSecondary: outerShot,
      },
    ],
  };
}

export function buildCreativeDecks(tagline) {
  return {
    "store-header": [
      {
        id: "store-header-01",
        layout: "store-header",
        label: labels[0],
        headline: tagline,
        screenshot: "/screenshots/apple/iphone/en/01-catalog.png",
      },
    ],
    "store-search": [
      {
        id: "store-search-01",
        layout: "search-results",
        label: labels[0],
        headline: tagline,
        screenshot: "/screenshots/apple/iphone/en/01-catalog.png",
        screenshotSecondary: "/screenshots/apple/iphone/en/02-blockblast.png",
      },
    ],
  };
}

function duoCopy(field) {
  return Object.fromEntries(
    Object.keys(COPY).map((locale) => [locale, COPY[locale][field]]),
  );
}
