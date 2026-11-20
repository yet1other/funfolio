import { createRequire } from "node:module";
const sharp = createRequire(process.cwd() + "/")("sharp");
const W = new URL("../../../", import.meta.url).pathname.replace(/\/$/, ""), SRC = W + "/app/icon-source";
const R = 3072, CROP = R * 72 / 108;
const bg = await sharp(SRC + "/background.svg", { density: 72 * R / 1024 }).resize(R, R).png().toBuffer();
const fg = await sharp(SRC + "/foreground.svg", { density: 72 * R / 1024 }).resize(R, R).png().toBuffer();
const full = await sharp(bg).composite([{ input: fg }]).png().toBuffer();
// The visible 72 of 108 dp: what launchers show, used for every flat copy.
const off = Math.round((R - CROP) / 2);
const face = await sharp(full).extract({ left: off, top: off, width: CROP, height: CROP }).png().toBuffer();
const mask = (s, kind) => Buffer.from(kind === "circle"
  ? `<svg width="${s}" height="${s}"><circle cx="${s/2}" cy="${s/2}" r="${s/2}"/></svg>`
  : `<svg width="${s}" height="${s}"><rect width="${s}" height="${s}" rx="${s*kind}"/></svg>`);
const masked = (s, kind) => sharp(face).resize(s, s).ensureAlpha().composite([{ input: mask(s, kind), blend: "dest-in" }]).png();
const dens = { mdpi: 48, hdpi: 72, xhdpi: 96, xxhdpi: 144, xxxhdpi: 192 };
for (const [d, s] of Object.entries(dens)) {
  const dir = W + "/app/androidApp/src/main/res/mipmap-" + d;
  await masked(s, 0.16).toFile(dir + "/ic_launcher.png");
  await masked(s, "circle").toFile(dir + "/ic_launcher_round.png");
}
// Google Play: 512 x 512, 32-bit (RGBA, opaque), full square; Play applies the mask.
await sharp(face).resize(512, 512).ensureAlpha(1).png({ compressionLevel: 9 }).toFile(W + "/store-assets/app-store-cover/play/play-app-icon-512.png");
// README image: rounded like the iOS mask, transparent corners.
await masked(1024, 0.2237).toFile(W + "/picture/app_icon.png");
// Store editor copy: full square, no alpha (the editor rounds it).
await sharp(face).resize(1024, 1024).removeAlpha().png().toFile(W + "/store-assets/screenshot-editor/public/app-icon.png");
console.log("rasters ok");
