import { COPY, localizedField, localizedHeadlines, localizedLabels } from "./marketing-copy.mjs";

const labels = localizedLabels();
const headlines = localizedHeadlines();
const outer = (shot) => `/screenshots/apple/duo-outer/en/${shot}`;
const inner = (shot) => `/screenshots/apple/duo-inner-landscape/en/${shot}`;
const fold = (shot) => `/screenshots/android/fold/en/${shot}`;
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

// Google Play foldable, inner display, 4:3 landscape canvas: book posture
// (vertical hinge, two panes), tabletop posture (half-open horizontal hinge,
// board on top) and a table game in the landscape fit rule.
export function buildFoldableDeck() {
  return {
    "android-fold": [
      { id: "fold-01-book", layout: "caption-top-bleed", exportName: "split-landscape", label: same("2048"), headline: localizedField("foldBook"), screenshot: fold("02-2048-book.png") },
      {
        id: "fold-02-tabletop",
        layout: "caption-top-bleed",
        exportName: "split-landscape",
        label: same("BLOCK BLAST"),
        headline: localizedField("foldTable"),
        screenshot: fold("04-blockblast-tabletop.png"),
        deviceOrientation: "portrait",
      },
      { id: "fold-03-table", layout: "caption-top-bleed", exportName: "split-landscape", label: labels[2], headline: headlines[2], screenshot: fold("05-backgammon-two-players.png") },
    ],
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
