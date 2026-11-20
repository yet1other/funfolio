import fs from "node:fs";
import path from "node:path";
import process from "node:process";

// Release 2.5.0 visual contract: the Pressed Paper look (docs/design/
// redesign-implementation-plan.md and the 2.5.0 store spec).
const root = process.cwd();
const read = (file) => fs.readFileSync(path.join(root, file), "utf8");
const frames = read("src/components/editor/device-frames.tsx");
const canvas = read("src/components/editor/slide-canvas.tsx");
const keyArt = read("src/components/editor/key-art.tsx");
const constants = read("src/lib/constants.ts");
const state = JSON.parse(read("app-store-screenshots.json"));

function assert(condition, message) {
  if (!condition) throw new Error(message);
}

// Theme: Ivory paper, NearBlack ink, one Terracotta accent, true-black dark.
assert(state.themeId === "pressed-paper", "the project must use the Pressed Paper theme");
const theme = constants.slice(constants.indexOf('"pressed-paper": {'), constants.indexOf('"clean-light": {'));
for (const token of ['bg: "#FAF9F5"', 'bgAlt: "#000000"', 'fg: "#141413"', 'fgAlt: "#FAF9F5"', 'accent: "#C96442"']) {
  assert(theme.includes(token), `Pressed Paper theme is missing ${token}`);
}

// Type: platform serif headlines at a regular weight, sans labels.
assert(canvas.includes("var(--font-marketing-serif)"), "headlines must use the loaded platform serif");
const layout = read("src/app/layout.tsx");
assert(layout.includes("Source_Serif_4") && layout.includes("--font-marketing-serif"), "Source Serif 4 must be loaded for CI renders");
assert(canvas.includes("fontWeight: 400"), "display headlines stay at a regular weight");
assert(!canvas.includes("fontWeight: 900"), "headlines must not use the old 900 weight");
assert(canvas.includes("marketingHeadlineScale(headline)"), "localized headlines must shrink to keep two lines");
assert(canvas.includes("AccentHeadline"), "the last headline line carries the Terracotta accent");

// No glow, blur, gradients or heavy shadows on the marketing canvas.
const exported = canvas.slice(canvas.indexOf("function FeatureGraphicCanvas"), canvas.indexOf("function SlideElements"));
for (const source of [canvas, keyArt]) {
  assert(!/filter:\s*`?blur|linear-gradient|radial-gradient/.test(source), "marketing art must have no blur or gradient");
}
assert(!/boxShadow/.test(exported + keyArt), "creatives and the feature graphic must have no shadow");
assert(!canvas.includes("#862B18"), "the old orange feature graphic must be gone");

// Frames: camera-free Android phone; original flat foldable frame.
const androidPhone = frames.slice(
  frames.indexOf("export function AndroidPhone"),
  frames.indexOf("export function AndroidTabletP"),
);
assert(androidPhone.includes('data-device-shell="camera-free"'), "Android phone shell must be camera-free");
const foldable = frames.slice(frames.indexOf("export const FOLDABLE_SCREEN"));
assert(foldable && !/boxShadow|gradient/.test(foldable), "the foldable frame must be flat");

// Creatives carry no screenshots (Apple overlays its own text).
for (const device of ["store-header", "store-universal", "store-search"]) {
  for (const slide of state.slidesByDevice[device]) {
    assert(!slide.screenshot && !slide.screenshotSecondary, `${device} must not contain screenshots`);
  }
}

// Story shape, as on the design canvas: caption on top and screen below in
// every slot, all on paper; slot 7 pairs the light and the dark capture.
for (const device of ["iphone", "ipad", "android"]) {
  const slides = state.slidesByDevice[device];
  assert(slides.every((slide) => ["hero", "device-bottom", "two-devices"].includes(slide.layout)), `${device} slides must keep the caption on top`);
  assert(slides.every((slide) => !slide.inverted), `${device} slides are all paper`);
  assert(slides[6].layout === "two-devices" && slides[6].screenshotSecondary, `${device} slot 7 pairs light and dark`);
  assert(slides.every((slide) => !slide.transforms), `${device} slides must keep the layout geometry`);
}

console.log("Verified Pressed Paper theme, serif headlines, flat frames, text-free creatives and the 2.5.0 story shape.");
