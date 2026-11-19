import fs from "node:fs";
import path from "node:path";
import process from "node:process";
import { chromium } from "playwright";

const CLEAR_ALPHA = 24;
const FRAMES = [
  "duo-outer-portrait",
  "duo-outer-landscape",
  "duo-inner-portrait",
  "duo-inner-landscape",
];

// Flood-fills the transparent screen cutout connected to the image centre and
// reports its bounding box plus the square-corner radii in the same terms as
// skills/app-store-screenshots/src/lib/measure-frame.ts (upstream uses sharp;
// this script measures through a browser canvas so no extra dependency ships).
async function main() {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage();
  await page.goto("about:blank");
  const measured = {};
  for (const name of FRAMES) {
    const file = path.join("public/frames", `${name}.png`);
    if (!fs.existsSync(file)) throw new Error(`Missing frame: ${file}`);
    const dataUrl = fs.readFileSync(file).toString("base64");
    measured[name] = await page.evaluate(async ({ src, baseName, clearAlpha }) => {
      const image = new Image();
      await new Promise((resolve, reject) => {
        image.onload = resolve;
        image.onerror = () => reject(new Error(`decode failed: ${baseName}`));
        image.src = `data:image/png;base64,${src}`;
      });
      const width = image.width;
      const height = image.height;
      const canvas = document.createElement("canvas");
      canvas.width = width;
      canvas.height = height;
      const context = canvas.getContext("2d", { willReadFrequently: true });
      context.drawImage(image, 0, 0);
      const { data } = context.getImageData(0, 0, width, height);
      const cx = Math.floor(width / 2);
      const cy = Math.floor(height / 2);
      const alpha = (i) => data[i * 4 + 3];
      if (alpha(cy * width + cx) > clearAlpha) {
        throw new Error(`centre of ${baseName} is not transparent`);
      }
      const seen = new Uint8Array(width * height);
      const open = (i) => !seen[i] && data[i * 4 + 3] <= clearAlpha;
      let stack = new Int32Array(1024);
      let top = 0;
      const push = (i) => {
        if (top === stack.length) {
          const grown = new Int32Array(stack.length * 2);
          grown.set(stack);
          stack = grown;
        }
        stack[top++] = i;
      };
      push(cy * width + cx);
      let minX = cx, maxX = cx, minY = cy, maxY = cy;
      while (top) {
        const seed = stack[--top];
        if (!open(seed)) continue;
        const y = (seed / width) | 0;
        const row = y * width;
        let left = seed - row;
        let right = left;
        while (left > 0 && open(row + left - 1)) left--;
        while (right < width - 1 && open(row + right + 1)) right++;
        seen.fill(1, row + left, row + right + 1);
        if (left < minX) minX = left;
        if (right > maxX) maxX = right;
        if (y < minY) minY = y;
        if (y > maxY) maxY = y;
        for (const ny of [y - 1, y + 1]) {
          if (ny < 0 || ny >= height) continue;
          const nrow = ny * width;
          let inRun = false;
          for (let x = left; x <= right; x++) {
            if (open(nrow + x)) {
              if (!inRun) push(nrow + x);
              inRun = true;
            } else {
              inRun = false;
            }
          }
        }
      }
      if (minX === 0 || minY === 0 || maxX === width - 1 || maxY === height - 1) {
        throw new Error(`transparent screen of ${name} reaches the image edge`);
      }
      const screen = { x: minX, y: minY, w: maxX - minX + 1, h: maxY - minY + 1 };
      if (screen.w < width * 0.5 || screen.h < height * 0.5) {
        throw new Error(`screen cutout of ${name} is too small`);
      }
      const limit = Math.min(screen.w, screen.h) / 2;
      const cornerRadius = (x0, y0, dx, dy) => {
        let inset = 0;
        while (inset < limit && !seen[(y0 + dy * inset) * width + x0 + dx * inset]) inset++;
        return Math.round(inset / (1 - Math.SQRT1_2));
      };
      const radii = [
        cornerRadius(minX, minY, 1, 1),
        cornerRadius(maxX, minY, -1, 1),
        cornerRadius(maxX, maxY, -1, -1),
        cornerRadius(minX, maxY, 1, -1),
      ];
      return {
        file: `/${baseName}.png`,
        width,
        height,
        screen,
        radii,
        radius: Math.max(...radii),
      };
    }, { src: dataUrl, baseName: name, clearAlpha: CLEAR_ALPHA });
  }
  await browser.close();
  process.stdout.write(`${JSON.stringify(measured, null, 2)}\n`);
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
