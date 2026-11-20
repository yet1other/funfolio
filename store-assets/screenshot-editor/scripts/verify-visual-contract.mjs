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

// Story shape, as on the design canvas: every phone slot uses the
// caption-top-bleed layout on paper; slot 7 pairs the light and the dark
// capture. The layout, not per-slide transforms, places every element.
for (const device of ["iphone", "ipad", "android", "duo-outer", "duo-inner-landscape", "android-fold"]) {
  const slides = state.slidesByDevice[device];
  const story = device === "duo-outer" || device === "duo-inner-landscape" ? slides.slice(0, 2) : slides;
  assert(story.every((slide) => slide.layout === "caption-top-bleed"), `${device} slides must use the caption-top-bleed layout`);
  assert(story.every((slide) => slide.exportName), `${device} slides must keep their staged export names`);
  assert(slides.every((slide) => !slide.inverted), `${device} slides are all paper`);
  assert(slides.every((slide) => !slide.transforms), `${device} slides must keep the layout geometry`);
}
for (const device of ["iphone", "ipad", "android"]) {
  assert(state.slidesByDevice[device][6].screenshotSecondary, `${device} slot 7 pairs light and dark`);
}

// Layout geometry, measured from the design canvas (docs/superpowers/specs/
// store-2.5.0-canvas/Main.dc.html).
const bleed = canvas.slice(canvas.indexOf("export const CAPTION_TOP_BLEED"), canvas.indexOf("type DeckTypeset"));
for (const token of ["margin: 0.07", "top: 0.04", "gap: 0.03", "type: 0.106", "pairGap: 0.03", "maxScreenTop: 0.22"]) {
  assert(bleed.includes(token), `caption-top-bleed is missing ${token}`);
}
assert(canvas.includes('case "caption-top-bleed"'), "getDefaultRects must lay out caption-top-bleed");
assert(canvas.includes('"rtl" ? "right" : "left"'), "right-to-left captions must be right-aligned");
assert(!constants.includes("0.64 * (cH / cW)"), "phone frames must not be capped at 64% of the canvas height");

// The exported pixels: on portrait phone decks the device frame is at least
// 0.80 W wide, starts at the same height on every slide and runs off the
// bottom edge (slot 7's light/dark pair shares the top but is two half-width
// phones, so it ends above the edge). Checks the committed English baseline,
// or `--export <dir>` holding <device>/<size>/NN-*.png folders.
const exportArg = process.argv.indexOf("--export");
const exportRoot = exportArg > 0 ? path.resolve(process.argv[exportArg + 1]) : path.join(root, "../exports/en");
const { default: sharp } = await import("sharp");

async function measureDevice(file) {
  const { data, info } = await sharp(file).removeAlpha().raw().toBuffer({ resolveWithObject: true });
  const { width: W, height: H, channels } = info;
  const dark = (x, y) => {
    const i = (y * W + x) * channels;
    return 0.2126 * data[i] + 0.7152 * data[i + 1] + 0.0722 * data[i + 2] < 70;
  };
  // The frame's top bezel is the first long dark run below the headline.
  let top = -1;
  for (let y = Math.round(H * 0.08); y < H * 0.6 && top < 0; y++) {
    let run = 0;
    for (let x = 0; x < W; x++) {
      run = dark(x, y) ? run + 1 : 0;
      if (run >= W * 0.25) {
        top = y;
        break;
      }
    }
  }
  if (top < 0) return { W, H, top: -1, left: -1, right: -1, touchesBottom: false };
  const probe = Math.min(H - 1, top + Math.round(H * 0.06));
  let left = 0;
  while (left < W && !dark(left, probe)) left++;
  let right = W - 1;
  while (right > 0 && !dark(right, probe)) right--;
  let touchesBottom = false;
  for (let x = left; x <= Math.min(W - 1, left + W * 0.03); x++) if (dark(x, H - 1)) touchesBottom = true;
  return { W, H, top, left, right, touchesBottom };
}

// The committed baseline holds Android only until the iPhone and iPad
// captures exist (its iPhone files predate 2.5.0); a fresh export also
// checks the Duo outer and iPhone decks.
const decks = exportArg > 0
  ? [["android", "1080x1920"], ["duo-outer", "1398x2034"], ["iphone", "1320x2868"]]
  : [["android", "1080x1920"]];
let checked = 0;
for (const [device, size] of decks) {
  const dir = path.join(exportRoot, device, size);
  if (!fs.existsSync(dir)) continue;
  const slides = state.slidesByDevice[device].filter((slide) => slide.layout === "caption-top-bleed");
  const files = fs.readdirSync(dir).filter((file) => file.endsWith(".png")).sort().slice(0, slides.length);
  if (files.length < slides.length) throw new Error(`${dir} has ${files.length} slides, expected ${slides.length}`);
  const tops = [];
  for (const [index, file] of files.entries()) {
    const m = await measureDevice(path.join(dir, file));
    const where = `${device}/${size}/${file}`;
    assert(m.top > 0, `${where}: no device frame found`);
    const width = (m.right - m.left + 1) / m.W;
    assert(width >= 0.8, `${where}: the device is ${width.toFixed(2)} W wide, expected at least 0.80 W`);
    assert(Math.abs(m.left / m.W - 0.07) <= 0.02, `${where}: the side margin is ${(m.left / m.W).toFixed(3)} W, expected 0.07 W`);
    if (!slides[index].screenshotSecondary) {
      assert(m.touchesBottom, `${where}: the device must run off the bottom edge`);
    }
    tops.push([file, m.top / m.H]);
  }
  const spread = Math.max(...tops.map(([, top]) => top)) - Math.min(...tops.map(([, top]) => top));
  assert(spread <= 0.005, `${device}/${size}: the device top must be the same on every slide (${tops.map(([file, top]) => `${file} ${top.toFixed(3)}`).join(", ")})`);
  checked += 1;
}
assert(checked > 0, `no portrait phone export found under ${exportRoot}`);

console.log(`Verified Pressed Paper theme, serif headlines, flat frames, text-free creatives, the 2.5.0 story shape and the caption-top-bleed geometry of ${checked} exported deck(s).`);
