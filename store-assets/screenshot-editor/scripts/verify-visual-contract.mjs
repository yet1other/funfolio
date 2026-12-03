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
assert(/axes:\s*\[\s*"opsz"\s*\]/.test(layout), "Source Serif 4 must load its optical-size axis, as the design canvas does");
assert(canvas.includes(`'"opsz" 22'`), "headlines must use the optical cut the canvas shows at 22 px");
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
const foldable = frames.slice(frames.indexOf("export const FOLDABLE_SCREENS"));
assert(foldable && !/boxShadow|gradient/.test(foldable), "the foldable frame must be flat");

// Creatives carry no screenshots (Apple overlays its own text).
for (const device of ["store-header", "store-universal", "store-search"]) {
  for (const slide of state.slidesByDevice[device]) {
    assert(!slide.screenshot && !slide.screenshotSecondary, `${device} must not contain screenshots`);
  }
}

// Story shape, as on the design canvas: every phone slot uses the
// caption-top-bleed layout on paper; slot 7 is one screen split down the
// middle, light on the left and dark on the right. The layout, not per-slide
// transforms, places every element.
for (const device of ["iphone", "ipad", "android", "duo-outer", "duo-inner-landscape", "android-fold", "android-fold-outer", "android-fold-square"]) {
  const slides = state.slidesByDevice[device];
  const foldable = device.startsWith("duo-") || device.startsWith("android-fold");
  const story = foldable ? slides.slice(0, 2) : slides;
  assert(story.every((slide) => slide.layout === "caption-top-bleed"), `${device} slides must use the caption-top-bleed layout`);
  assert(story.every((slide) => slide.exportName), `${device} slides must keep their staged export names`);
  assert(slides.every((slide) => !slide.inverted), `${device} slides are all paper`);
  assert(slides.every((slide) => !slide.transforms), `${device} slides must keep the layout geometry`);
}
for (const device of ["iphone", "ipad", "android"]) {
  const themes = state.slidesByDevice[device][6];
  assert(themes.screenshot && themes.screenshotSplit, `${device} slot 7 splits one screen light and dark`);
  assert(!themes.screenshotSecondary, `${device} slot 7 has one device, not two`);
}

// Layout geometry, measured from the design canvas (docs/superpowers/specs/
// store-2.5.0-canvas/Main.dc.html).
const bleed = canvas.slice(canvas.indexOf("export const CAPTION_TOP_BLEED"), canvas.indexOf("type DeckTypeset"));
for (const token of ["margin: 0.07", "top: 0.04", "gap: 0.03", "type: 0.106", "maxLines: 3", "maxScreenTop: 0.36"]) {
  assert(bleed.includes(token), `caption-top-bleed is missing ${token}`);
}
assert(canvas.includes('case "caption-top-bleed"'), "getDefaultRects must lay out caption-top-bleed");
assert(canvas.includes('"rtl" ? "right" : "left"'), "right-to-left captions must be right-aligned");
assert(!constants.includes("0.64 * (cH / cW)"), "phone frames must not be capped at 64% of the canvas height");

// The exported pixels, on portrait phone decks: one device frame at least
// 0.80 W wide with a 0.07 W margin, running off the bottom edge; its top is
// the bottom of the caption plus 0.03 H on every slide (the headline keeps
// its size and the screen moves, as on the design canvas); slot 7's one
// screen is light left of its centre line and dark right of it. Checks the
// committed English baseline, or `--export <dir>` holding
// <device>/<size>/NN-*.png folders.
const exportArg = process.argv.indexOf("--export");
const exportRoot = exportArg > 0 ? path.resolve(process.argv[exportArg + 1]) : path.join(root, "../exports/en");
const { default: sharp } = await import("sharp");

const luminance = (data, i) => 0.2126 * data[i] + 0.7152 * data[i + 1] + 0.0722 * data[i + 2];

// Bezel art with a transparent margin above its visible top (the Duo outer
// frame PNG has 28 px of 1574): the visible frame starts that far, as a share
// of the frame's width, below the element's top.
async function bezelTopInset(file) {
  const { data, info } = await sharp(path.join(root, "public", file)).ensureAlpha().raw().toBuffer({ resolveWithObject: true });
  for (let y = 0; y < info.height; y++) {
    let opaque = 0;
    for (let x = 0; x < info.width; x++) if (data[(y * info.width + x) * 4 + 3] > 128) opaque += 1;
    if (opaque >= info.width * 0.25) return y / info.width;
  }
  return 0;
}
const topInset = { android: 0, iphone: 0, "duo-outer": await bezelTopInset("frames/duo-outer-portrait.png") };

async function measureSlide(file) {
  const { data, info } = await sharp(file).removeAlpha().raw().toBuffer({ resolveWithObject: true });
  const { width: W, height: H, channels } = info;
  const at = (x, y) => (y * W + x) * channels;
  const dark = (x, y) => luminance(data, at(x, y)) < 70;
  const paper = at(Math.round(W * 0.02), Math.round(H * 0.01));
  const ink = (x, y) => {
    const i = at(x, y);
    return Math.abs(data[i] - data[paper]) + Math.abs(data[i + 1] - data[paper + 1]) + Math.abs(data[i + 2] - data[paper + 2]) > 90;
  };
  const longestRun = (y, test) => {
    let run = 0;
    let best = 0;
    for (let x = 0; x < W; x++) {
      run = test(x, y) ? run + 1 : 0;
      best = Math.max(best, run);
    }
    return best;
  };
  // The frame's top is the first long unbroken run off the paper colour below
  // the headline (words break into letters, so text never makes one).
  let top = -1;
  for (let y = Math.round(H * 0.08); y < H * 0.6 && top < 0; y++) {
    if (longestRun(y, ink) >= W * 0.25) top = y;
  }
  if (top < 0) return { W, H, top: -1 };
  // One frame draws its top edge as one unbroken run; two phones draw two.
  // The iPhone bezel's rounded corners lengthen that run row by row, so take
  // the longest run in the top 0.006 W of the frame rather than one fixed row.
  let topRun = 0;
  for (let d = 0; d <= Math.round(W * 0.006); d++) {
    topRun = Math.max(topRun, longestRun(Math.min(H - 1, top + d), ink) / W);
  }
  const probe = Math.min(H - 1, top + Math.round(H * 0.06));
  let left = 0;
  while (left < W && !dark(left, probe)) left++;
  let right = W - 1;
  while (right > 0 && !dark(right, probe)) right--;
  let outerLeft = 0;
  while (outerLeft < W && !ink(outerLeft, probe)) outerLeft++;
  let outerRight = W - 1;
  while (outerRight > 0 && !ink(outerRight, probe)) outerRight--;
  let touchesBottom = false;
  for (let x = left; x <= Math.min(W - 1, left + W * 0.03); x++) if (dark(x, H - 1)) touchesBottom = true;

  // Headline: the ink per row above the frame. Lines repeat every `pitch`
  // rows (font size x 1.12), so the profile's autocorrelation peaks at the
  // pitch even where lines overlap (Arabic, Georgian). The caption's box
  // starts at 0.04 H and holds round(ink extent / pitch) lines.
  const x0 = Math.round(W * 0.05);
  const x1 = Math.round(W * 0.95);
  const profile = [];
  for (let y = 0; y < top - Math.round(H * 0.01); y++) {
    let count = 0;
    for (let x = x0; x < x1; x++) if (ink(x, y)) count += 1;
    profile.push(count);
  }
  const first = profile.findIndex((count) => count > 0);
  const last = profile.findLastIndex((count) => count > 0);
  let pitch = 0;
  let best = -1;
  // From 0.6 of the design size (the smallest a headline may take) to above it.
  for (let lag = Math.round(W * 0.06); lag <= Math.round(W * 0.13); lag++) {
    let sum = 0;
    for (let y = first; y + lag <= last; y++) sum += profile[y] * profile[y + lag];
    if (sum > best) {
      best = sum;
      pitch = lag;
    }
  }
  const lines = first < 0 ? 0 : Math.round((last - first) / pitch);
  const captionBottom = H * 0.04 + lines * pitch;

  // The screen's halves, either side of the frame's centre line, below the
  // status bar: the median brightness of each side.
  const centre = Math.round((left + right) / 2);
  const half = (from, to) => {
    const values = [];
    for (let y = top + Math.round(H * 0.05); y < H - 1; y += 4) {
      for (let x = from; x < to; x += 4) values.push(luminance(data, at(x, y)));
    }
    values.sort((a, b) => a - b);
    return values[Math.floor(values.length / 2)];
  };
  const leftHalf = half(centre - Math.round(W * 0.3), centre - Math.round(W * 0.01));
  const rightHalf = half(centre + Math.round(W * 0.01), centre + Math.round(W * 0.3));
  return {
    W, H, top, left, right, touchesBottom, topRun, lines, pitch, captionBottom, leftHalf, rightHalf,
    frameWidth: outerRight - outerLeft + 1,
  };
}

const decks = [
  ["android", "1080x1920"],
  ["duo-outer", "1398x2034"],
  ["iphone", "1320x2868"],
];
let checked = 0;
const report = [];
for (const [device, size] of decks) {
  const dir = path.join(exportRoot, device, size);
  if (!fs.existsSync(dir)) continue;
  const slides = state.slidesByDevice[device].filter((slide) => slide.layout === "caption-top-bleed");
  const files = fs.readdirSync(dir).filter((file) => file.endsWith(".png")).sort().slice(0, slides.length);
  if (files.length < slides.length) throw new Error(`${dir} has ${files.length} slides, expected ${slides.length}`);
  for (const [index, file] of files.entries()) {
    const m = await measureSlide(path.join(dir, file));
    const where = `${device}/${size}/${file}`;
    assert(m.top > 0, `${where}: no device frame found`);
    assert(m.topRun >= 0.6, `${where}: expected one device frame, its top bezel is ${m.topRun.toFixed(2)} W long`);
    const width = (m.right - m.left + 1) / m.W;
    assert(width >= 0.8, `${where}: the device is ${width.toFixed(2)} W wide, expected at least 0.80 W`);
    assert(Math.abs(m.left / m.W - 0.07) <= 0.02, `${where}: the side margin is ${(m.left / m.W).toFixed(3)} W, expected 0.07 W`);
    assert(m.touchesBottom, `${where}: the device must run off the bottom edge`);
    assert(m.lines >= 2, `${where}: found ${m.lines} headline line(s), expected at least two`);
    const expected = (m.captionBottom + 0.03 * m.H + topInset[device] * m.frameWidth) / m.H;
    const topH = m.top / m.H;
    assert(
      Math.abs(topH - expected) <= 0.01,
      `${where}: the screen top is ${topH.toFixed(3)} H, expected the caption bottom plus 0.03 H = ${expected.toFixed(3)} H`,
    );
    if (slides[index].screenshotSplit) {
      assert(
        m.leftHalf > 150 && m.rightHalf < 60,
        `${where}: the split screen must be light left of centre and dark right of it (median ${m.leftHalf.toFixed(0)} | ${m.rightHalf.toFixed(0)})`,
      );
    }
    report.push(
      `${where}: ${m.lines} lines, headline ${(m.pitch / 1.12 / m.W).toFixed(3)} W, screen top ${topH.toFixed(3)} H`,
    );
  }
  checked += 1;
}
assert(checked > 0, `no portrait phone export found under ${exportRoot}`);
for (const line of report) console.log(line);

console.log(`Verified Pressed Paper theme, serif headlines, flat frames, text-free creatives, the 2.5.0 story shape and the caption-top-bleed geometry of ${checked} exported deck(s).`);
