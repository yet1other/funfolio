import project from "../app-store-screenshots.json" with { type: "json" };

export const SUPPORTED_DEVICES = [
  "iphone",
  "ipad",
  "android",
  "duo-outer",
  "duo-outer-landscape",
  "duo-inner",
  "duo-inner-landscape",
  "store-header",
  "store-search",
  "store-universal",
  "android-fold",
  "android-fold-outer",
  "android-fold-square",
  "feature-graphic",
];

export function shouldIgnoreConsoleError(message, url = "") {
  return message.includes("Failed to load resource") && url.endsWith("/favicon.ico");
}

const SIZES = {
  iphone: [[1320, 2868], [1284, 2778], [1206, 2622], [1125, 2436]],
  ipad: [[2064, 2752], [2048, 2732]],
  android: [[1080, 1920]],
  "duo-outer": [[1398, 2034]],
  "duo-outer-landscape": [[2034, 1398]],
  "duo-inner": [[2007, 2853]],
  "duo-inner-landscape": [[2853, 2007]],
  "store-header": [[3840, 1646]],
  "store-search": [[3840, 2560], [1920, 1280]],
  "store-universal": [[5244, 2950]],
  "android-fold": [[2400, 1800]],
  "android-fold-outer": [[1200, 1920]],
  "android-fold-square": [[2160, 2160]],
  "feature-graphic": [[1024, 500]],
};

export function validateRequest({ locale, devices }) {
  if (!project.locales.includes(locale)) throw new Error(`Unsupported locale: ${locale}`);
  for (const device of devices) {
    if (!SUPPORTED_DEVICES.includes(device)) throw new Error(`Unsupported device: ${device}`);
  }
}

export function buildExportUnits(locale, devices = SUPPORTED_DEVICES) {
  validateRequest({ locale, devices });
  const units = [];
  for (const device of devices) {
    const slides = project.slidesByDevice[device] || [];
    for (const [width, height] of SIZES[device]) {
      slides.forEach((slide, slideIndex) => {
        // `exportName` keeps the staged file name when a slide changes layout.
        const filename = `${String(slideIndex + 1).padStart(2, "0")}-${slide.exportName ?? slide.layout}.png`;
        units.push({
          locale,
          device,
          slideIndex,
          width,
          height,
          filename,
          relativePath: `${locale}/${device}/${width}x${height}/${filename}`,
        });
      });
    }
  }
  return units;
}

export function parseArguments(argv) {
  const values = {
    locale: "",
    output: "",
    baseUrl: "http://127.0.0.1:3100",
    devices: [...SUPPORTED_DEVICES],  };
  for (let index = 0; index < argv.length; index += 2) {
    const flag = argv[index];
    const value = argv[index + 1];
    if (!value) throw new Error(`Missing value for ${flag}`);
    if (flag === "--locale") values.locale = value;
    else if (flag === "--output") values.output = value;
    else if (flag === "--base-url") values.baseUrl = value.replace(/\/$/, "");
    else if (flag === "--devices") values.devices = value.split(",").filter(Boolean);
    else throw new Error(`Unknown argument: ${flag}`);
  }
  if (!values.locale) throw new Error("--locale is required");
  if (!values.output) throw new Error("--output is required");
  validateRequest(values);
  return values;
}
