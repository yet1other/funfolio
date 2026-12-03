import { COPY, localizedField, localizedHeadlines, localizedLabels } from "./marketing-copy.mjs";

const labels = localizedLabels();
const headlines = localizedHeadlines();
const outer = (shot) => `/screenshots/apple/duo-outer/en/${shot}`;
const inner = (shot) => `/screenshots/apple/duo-inner-landscape/en/${shot}`;
const foldInner = (shot) => `/screenshots/android/fold-inner/en/${shot}`;
const foldOuter = (shot) => `/screenshots/android/fold-outer/en/${shot}`;
const foldSquare = (shot) => `/screenshots/android/fold-square/en/${shot}`;
const same = (value) => Object.fromEntries(Object.keys(COPY).map((locale) => [locale, value]));

// iPhone Duo decks, in the caption-top-bleed layout of the phone deck (portrait
// on the outer display, the landscape column on the inner one); `exportName`
// keeps the staged file names. The closed outer display is portrait; the open inner
// display presents landscape (board on one side, panel on the other), so its
// deck uses the 2853 x 2007 landscape canvas. The folded-open slide pairs the
// closed and the open capture.
export function buildDuoDecks() {
  return {
    "duo-outer": [
      { id: "duo-outer-01-closed", layout: "caption-top-bleed", exportName: "hero", label: labels[0], headline: headlines[0], screenshot: outer("01-catalog.png") },
      { id: "duo-outer-02-backgammon", layout: "caption-top-bleed", exportName: "device-bottom", label: labels[3], headline: headlines[3], screenshot: outer("02-backgammon.png") },
      {
        id: "duo-outer-03-folded",
        layout: "folded-open",
        label: labels[0],
        headline: localizedField("duoPair"),
        screenshot: outer("01-catalog.png"),
        screenshotSecondary: inner("04-chess.png"),
      },
    ],
    "duo-inner-landscape": [
      { id: "duo-inner-01-open", layout: "caption-top-bleed", exportName: "hero", label: labels[3], headline: localizedField("duoOpen"), screenshot: inner("01-backgammon.png") },
      { id: "duo-inner-02-levels", layout: "caption-top-bleed", exportName: "device-bottom", label: labels[1], headline: headlines[1], screenshot: inner("03-chess-levels.png") },
      {
        id: "duo-inner-03-folded",
        layout: "folded-open",
        label: labels[0],
        headline: localizedField("duoPair"),
        screenshot: inner("04-chess.png"),
        screenshotSecondary: outer("01-catalog.png"),
      },
    ],
  };
}

// Google Play foldable screenshots: the iPhone Duo decks with Android captures,
// in the three formats Play requires of games. Play takes at most eight images
// per listing, so the square deck has no folded-open slide.
export function buildFoldableDeck() {
  const duo = buildDuoDecks();
  const deck = (slides, prefix, shots) =>
    slides.map((slide, index) => ({ ...slide, id: slide.id.replace(/^duo-(outer|inner)/, prefix), ...shots[index] }));
  return {
    "android-fold": deck(duo["duo-inner-landscape"], "fold-inner", [
      { screenshot: foldInner("01-backgammon.png") },
      { screenshot: foldInner("02-chess-levels.png") },
      { screenshot: foldInner("03-chess.png"), screenshotSecondary: foldOuter("01-catalog.png") },
    ]),
    "android-fold-outer": deck(duo["duo-outer"], "fold-outer", [
      { screenshot: foldOuter("01-catalog.png") },
      { screenshot: foldOuter("02-backgammon.png") },
      { screenshot: foldOuter("01-catalog.png"), screenshotSecondary: foldInner("03-chess.png") },
    ]),
    "android-fold-square": deck(duo["duo-inner-landscape"].slice(0, 2), "fold-square", [
      { screenshot: foldSquare("01-backgammon.png") },
      { screenshot: foldSquare("02-chess-levels.png") },
    ]),
  };
}

// App Store creative assets carry no text and no screenshots (Apple overlays
// its own); label and headline stay as metadata only. `inverted` selects the
// dark proposal.
export function buildCreativeDecks(tagline, inverted = false) {
  const slide = (id, layout) => ({ id, layout, label: same("FUNFOLIO"), headline: tagline, screenshot: "", ...(inverted ? { inverted: true } : {}) });
  return {
    "store-header": [slide("store-header-01", "store-header")],
    "store-universal": [slide("store-universal-01", "store-header")],
    "store-search": [slide("store-search-01", "search-results")],
  };
}
