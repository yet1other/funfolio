import type { Device, Orientation, SlideLayout, Theme, ThemeId } from "./types";

// ---------- Canvas dimensions (design at largest required resolution) ----------
export const CANVAS: Record<Device, { w: number; h: number; wL?: number; hL?: number }> = {
  iphone:        { w: 1320, h: 2868 },
  ipad:          { w: 2064, h: 2752 },
  // iPhone Duo, exactly as App Store Connect lists the displays. Each display
  // is its own canvas: the displays are not scalings of each other.
  "duo-outer":           { w: 1398, h: 2034 },
  "duo-outer-landscape": { w: 2034, h: 1398 },
  "duo-inner":           { w: 2007, h: 2853 },
  "duo-inner-landscape": { w: 2853, h: 2007 },
  // App Store creative assets, the size of Apple's own templates:
  // product page header (16:6.8...) and search results (3:2).
  "store-header":        { w: 3840, h: 1646 },
  "store-search":        { w: 3840, h: 2560 },
  // Universal featuring asset (16:9), used for headers, search and featuring.
  "store-universal":     { w: 5244, h: 2950 },
  android:       { w: 1080, h: 1920 },
  "android-7":   { w: 1200, h: 1920, wL: 1920, hL: 1200 },
  "android-10":  { w: 1600, h: 2560, wL: 2560, hL: 1600 },
  // Google Play foldable screenshots, one canvas per required format (3 to 8
  // images in all, each side 960 to 3840 px): the wide inner display (4:3), the
  // folded outer display (10:16) and the square inner display (1:1).
  "android-fold": { w: 2400, h: 1800 },
  "android-fold-outer": { w: 1200, h: 1920 },
  "android-fold-square": { w: 2160, h: 2160 },
  "feature-graphic": { w: 1024, h: 500 },
};

// ---------- Export sizes per device ----------
export type ExportSize = { label: string; w: number; h: number };

export const EXPORT_SIZES: Record<Device, ExportSize[]> = {
  iphone: [
    { label: '6.9"', w: 1320, h: 2868 },
    { label: '6.5"', w: 1284, h: 2778 },
    { label: '6.3"', w: 1206, h: 2622 },
    { label: '6.1"', w: 1125, h: 2436 },
  ],
  ipad: [
    { label: '13" iPad',       w: 2064, h: 2752 },
    { label: '12.9" iPad Pro', w: 2048, h: 2732 },
  ],
  // App Store Connect lists exactly one size per Duo display and orientation.
  "duo-outer":           [{ label: "Outer portrait",  w: 1398, h: 2034 }],
  "duo-outer-landscape": [{ label: "Outer landscape", w: 2034, h: 1398 }],
  "duo-inner":           [{ label: "Inner portrait",  w: 2007, h: 2853 }],
  "duo-inner-landscape": [{ label: "Inner landscape", w: 2853, h: 2007 }],
  "store-header":        [{ label: "Product page header", w: 3840, h: 1646 }],
  // Search results accept any 3:2 size from 1920x1280 to 3840x2560.
  "store-search":        [
    { label: "Search (3840 x 2560)", w: 3840, h: 2560 },
    { label: "Search (1920 x 1280)", w: 1920, h: 1280 },
  ],
  "store-universal":     [{ label: "Universal (5244 x 2950)", w: 5244, h: 2950 }],
  android:       [{ label: "Phone",          w: 1080, h: 1920 }],
  "android-7":   [{ label: '7" Portrait',    w: 1200, h: 1920 }],
  "android-10":  [{ label: '10" Portrait',   w: 1600, h: 2560 }],
  "android-fold": [{ label: "Foldable inner 4:3", w: 2400, h: 1800 }],
  "android-fold-outer": [{ label: "Foldable outer 10:16", w: 1200, h: 1920 }],
  "android-fold-square": [{ label: "Foldable inner 1:1", w: 2160, h: 2160 }],
  "feature-graphic": [{ label: "Feature Graphic", w: 1024, h: 500 }],
};

// Landscape sizes (tablets only)
export const EXPORT_SIZES_LANDSCAPE: Partial<Record<Device, ExportSize[]>> = {
  "android-7":  [{ label: '7" Landscape',  w: 1920, h: 1200 }],
  "android-10": [{ label: '10" Landscape', w: 2560, h: 1600 }],
};

export function supportsLandscape(device: Device): boolean {
  return device in EXPORT_SIZES_LANDSCAPE;
}

export function getExportSizes(device: Device, orientation: Orientation): ExportSize[] {
  if (orientation === "landscape") {
    return EXPORT_SIZES_LANDSCAPE[device] || EXPORT_SIZES[device];
  }
  return EXPORT_SIZES[device];
}

// ---------- Frame aspect ratios ----------
export const MK_RATIO    = 1022 / 2082; // iPhone PNG mockup
export const TAB_P_RATIO = 0.667;        // tablet portrait
export const TAB_L_RATIO = 1.5;          // tablet landscape
export const IPAD_RATIO  = 0.770;        // iPad

// Width that makes a frame of `aspect` take `heightFrac` of the canvas height.
export function frameFitW(aspect: number, heightFrac: number, clamp: number) {
  return (cW: number, cH: number) => Math.min(clamp, heightFrac * (cH / cW) * aspect);
}

// iPhone mockup screen overlay (pre-measured)
export const PHONE_SCREEN = {
  L: (52 / 1022) * 100,
  T: (46 / 2082) * 100,
  W: (918 / 1022) * 100,
  H: (1990 / 2082) * 100,
  RX: (126 / 918) * 100,
  RY: (126 / 1990) * 100,
};

// iPhone Duo bezels (Apple's own, pre-measured with scripts/measure-duo-frames.mjs):
// bezel image size, the screen cutout rect in bezel pixels, and the cutout's
// corner radii (outer display is square on the hinge side).
export type BezelGeometry = {
  file: string;
  aspect: number; // bezel width / height
  rect: { x: number; y: number; w: number; h: number }; // screen cutout in bezel pixels
  screen: { L: number; T: number; W: number; H: number };
  radii: [number, number, number, number]; // topLeft, topRight, bottomRight, bottomLeft
};

function bezel(file: string, width: number, height: number, rect: { x: number; y: number; w: number; h: number }, radii: [number, number, number, number]): BezelGeometry {
  return {
    file,
    aspect: width / height,
    rect,
    screen: {
      L: (rect.x / width) * 100,
      T: (rect.y / height) * 100,
      W: (rect.w / width) * 100,
      H: (rect.h / height) * 100,
    },
    radii,
  };
}

export const DUO_BEZELS: Record<string, BezelGeometry> = {
  "duo-outer-portrait":   bezel("/frames/duo-outer-portrait.png",   1574, 2194, { x: 88, y: 80, w: 1398, h: 2034 }, [24, 178, 178, 24]),
  "duo-outer-landscape":  bezel("/frames/duo-outer-landscape.png",  2194, 1574, { x: 80, y: 88, w: 2034, h: 1398 }, [178, 178, 24, 24]),
  "duo-inner-portrait":   bezel("/frames/duo-inner-portrait.png",   2247, 3093, { x: 120, y: 120, w: 2007, h: 2853 }, [164, 160, 164, 164]),
  "duo-inner-landscape":  bezel("/frames/duo-inner-landscape.png",  3093, 2247, { x: 120, y: 120, w: 2853, h: 2007 }, [164, 164, 160, 164]),
};

// ---------- Width formula helpers ----------
export function phoneW(cW: number, cH: number, clamp = 0.84) {
  return Math.min(clamp, 0.72 * (cH / cW) * MK_RATIO);
}
export function phoneWSmall(cW: number, cH: number) {
  return phoneW(cW, cH, 0.66);
}
export function tabletPW(cW: number, cH: number, clamp = 0.80) {
  return Math.min(clamp, 0.72 * (cH / cW) * TAB_P_RATIO);
}
export function tabletLW(cW: number, cH: number, clamp = 0.62) {
  return Math.min(clamp, 0.75 * (cH / cW) * TAB_L_RATIO);
}
export function ipadW(cW: number, cH: number, clamp = 0.75) {
  return Math.min(clamp, 0.72 * (cH / cW) * IPAD_RATIO);
}

// ---------- Themes ----------
export const DEFAULT_THEME_ID: ThemeId = "clean-light";

export const THEMES: Record<string, Theme> = {
  // The app's own Pressed Paper tokens (core/uikit theme/Color.kt): Ivory
  // paper, NearBlack ink, one Terracotta accent. Inverted slides are the dark
  // theme: true black with Ivory ink.
  "pressed-paper": {
    id: "pressed-paper",
    name: "Pressed Paper",
    bg: "#FAF9F5", // Ivory, the card paper of the approved design canvas
    bgAlt: "#000000",
    fg: "#141413",
    fgAlt: "#FAF9F5",
    accent: "#C96442",
    muted: "#87867F",
  },
  "clean-light": {
    id: "clean-light",
    name: "Clean Light",
    bg: "#F6F1EA",
    bgAlt: "#171717",
    fg: "#171717",
    fgAlt: "#F6F1EA",
    accent: "#5B7CFA",
    muted: "#6B7280",
  },
  "dark-bold": {
    id: "dark-bold",
    name: "Dark Bold",
    bg: "#0B1020",
    bgAlt: "#F8FAFC",
    fg: "#F8FAFC",
    fgAlt: "#0B1020",
    accent: "#8B5CF6",
    muted: "#94A3B8",
  },
  "warm-editorial": {
    id: "warm-editorial",
    name: "Warm Editorial",
    bg: "#F7E8DA",
    bgAlt: "#2B1D17",
    fg: "#2B1D17",
    fgAlt: "#F7E8DA",
    accent: "#D97706",
    muted: "#7C5A47",
  },
  "quiet-editorial": {
    id: "quiet-editorial",
    name: "Quiet Editorial",
    bg: "#171715",
    bgAlt: "#F3EADF",
    fg: "#F8F5EE",
    fgAlt: "#171715",
    accent: "#D36643",
    muted: "#7A8D69",
  },
  "ocean-fresh": {
    id: "ocean-fresh",
    name: "Ocean Fresh",
    bg: "#E0F2FE",
    bgAlt: "#0C4A6E",
    fg: "#0C4A6E",
    fgAlt: "#E0F2FE",
    accent: "#0284C7",
    muted: "#475569",
  },
  "bloom-roast": {
    id: "bloom-roast",
    name: "Bloom Roast",
    bg: "#F2ECE2",
    bgAlt: "#24352F",
    fg: "#1D2420",
    fgAlt: "#FFF7EA",
    accent: "#B8794A",
    muted: "#65736B",
  },
};

export function themeById(themeId: string | undefined): Theme {
  return THEMES[themeId || ""] || THEMES[DEFAULT_THEME_ID];
}

export function hasTheme(themeId: string | undefined): boolean {
  return !!themeId && !!THEMES[themeId];
}

export const STORAGE_KEY = "app-store-screenshots:project:v1";
export const PROJECT_SCHEMA_VERSION = 2;

export const DEVICE_LABEL: Record<Device, string> = {
  iphone: "iPhone",
  ipad: "iPad",
  "duo-outer": "iPhone Duo outer",
  "duo-outer-landscape": "iPhone Duo outer (landscape)",
  "duo-inner": "iPhone Duo inner",
  "duo-inner-landscape": "iPhone Duo inner (landscape)",
  "store-header": "Store page header",
  "store-search": "Store search results",
  "store-universal": "Store universal (featuring)",
  android: "Android Phone",
  "android-7": 'Android 7" Tablet',
  "android-10": 'Android 10" Tablet',
  "android-fold": "Android foldable inner 4:3",
  "android-fold-outer": "Android foldable outer 10:16",
  "android-fold-square": "Android foldable inner 1:1",
  "feature-graphic": "Feature Graphic",
};

// Friendly labels for slide layouts (used in dropdowns)
export const LAYOUT_LABEL: Record<SlideLayout, string> = {
  hero: "Hero",
  "device-bottom": "Device bottom",
  "device-top": "Device top",
  "two-devices": "Two devices",
  "three-devices": "Three-device mosaic",
  "no-device": "No device",
  "split-landscape": "Split (landscape)",
  "folded-open": "Folded + open",
  "store-header": "Store page header",
  "search-results": "Store search results",
  "feature-graphic": "Feature graphic",
  "caption-top-bleed": "Caption top, screen bleeds",
};

// Short description shown under each layout name
export const LAYOUT_HINT: Record<SlideLayout, string> = {
  hero: "Headline above, device at bottom",
  "device-bottom": "Headline top, device anchored below",
  "device-top": "Flipped — device on top",
  "two-devices": "Layered back + front phones",
  "three-devices": "Three real app screens in a restrained collection mosaic",
  "no-device": "Big standalone headline",
  "split-landscape": "Caption left, device right",
  "folded-open": "iPhone Duo — closed + open pair, second capture from the other display",
  "store-header": "3840×1646 App Store product page header asset",
  "search-results": "3:2 App Store search results asset",
  "feature-graphic": "1024×500 Play Store banner",
  "caption-top-bleed": "2.5.0 design: headline top-left, full-width screen running off the bottom",
};

export function isDuoDevice(device: Device): device is DuoDevice {
  return device.startsWith("duo-");
}

export type DuoDevice =
  | "duo-outer"
  | "duo-outer-landscape"
  | "duo-inner"
  | "duo-inner-landscape";

export function isCreativeDevice(
  device: Device,
): device is "store-header" | "store-search" | "store-universal" {
  return device === "store-header" || device === "store-search" || device === "store-universal";
}
