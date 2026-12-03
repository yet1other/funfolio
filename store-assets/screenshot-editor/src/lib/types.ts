export type Device =
  | "iphone"
  | "ipad"
  | "duo-outer"
  | "duo-outer-landscape"
  | "duo-inner"
  | "duo-inner-landscape"
  | "store-header"
  | "store-search"
  | "store-universal"
  | "android"
  | "android-7"
  | "android-10"
  | "android-fold"
  | "android-fold-outer"
  | "android-fold-square"
  | "feature-graphic";

export type Orientation = "portrait" | "landscape";

export type Platform = "ios" | "android";

// Layouts the editor can render. Vary across slides for visual rhythm.
export type SlideLayout =
  | "hero"             // centered device, headline above
  | "device-bottom"    // headline top, device bottom-center
  | "device-top"       // device top, headline bottom (contrast)
  | "two-devices"      // back + front phones, headline above
  | "three-devices"    // three layered devices in a collection mosaic
  | "no-device"        // big headline + decorative blob, no device
  | "split-landscape"  // landscape tablets only: caption left + device right
  | "folded-open"      // foldables only: closed + open pair at equal height
  | "store-header"     // App Store creative: product page header asset
  | "search-results"   // App Store creative: search results asset
  | "feature-graphic"   // 1024×500 banner with icon + name + tagline
  | "caption-top-bleed"; // the 2.5.0 design: headline top-left, screen full width running off the bottom

// Per-element rect in canvas pixel space. Optional rotation in degrees and zIndex.
export type ElementTransform = {
  x: number;
  y: number;
  width: number;
  height: number;
  rotation?: number;
  zIndex?: number;
};

export type BuiltInElementId = "caption" | "device" | "deviceSecondary" | "deviceTertiary";
export type TextElementId = `text:${string}`;
export type ElementId = BuiltInElementId | TextElementId;

export type SelectedElement = {
  slideId: string;
  elementId: ElementId;
};

// Per-locale text keyed by locale code (e.g. "en", "de"). A locale is absent
// if the user hasn't typed anything for it; renderers fall back to en (see
// lib/locale.ts). The set of locales a project targets lives on
// ProjectState.locales.
export type LocalizedText = Partial<Record<string, string>>;

export type TextElement = {
  id: string;
  text: LocalizedText;
  transform: ElementTransform;
  fontSize?: number;
  fontWeight?: number;
  color?: string;
  align?: "left" | "center" | "right";
};

export type Slide = {
  id: string;
  layout: SlideLayout;
  label: LocalizedText;       // tiny uppercase caption above headline, per locale
  headline: LocalizedText;    // multi-line; newlines are intentional, per locale
  screenshot: string;         // path under /screenshots/ — may contain {locale}
  screenshotSecondary?: string; // for two-devices layout — may contain {locale}
  // Right half of the one screen (caption-top-bleed): the screen shows the left
  // half of `screenshot` and the right half of this capture, split at the
  // centre. Slot 7 splits light and dark 2048. May contain {locale}.
  screenshotSplit?: string;
  screenshotTertiary?: string; // for three-devices layout — may contain {locale}
  inverted?: boolean;         // dark background variant
  // Export file stem (`01-<exportName>.png`); defaults to the layout. Keeps the
  // file names the listing tools stage when a slide changes layout.
  exportName?: string;
  // Android foldable only: "portrait" draws the rotated (tabletop) frame.
  deviceOrientation?: "portrait" | "landscape";
  // Per-element overrides; when present, replaces layout default placement.
  transforms?: Partial<Record<BuiltInElementId, ElementTransform>>;
  textElements?: TextElement[];
};

export type ThemeId =
  | "clean-light"
  | "dark-bold"
  | "warm-editorial"
  | "quiet-editorial"
  | "pressed-paper"
  | "ocean-fresh"
  | "bloom-roast";

export type Theme = {
  id: string;
  name: string;
  bg: string;          // primary background
  bgAlt: string;       // inverted background
  fg: string;          // text on bg
  fgAlt: string;       // text on bgAlt
  accent: string;
  muted: string;
};

export type ProjectState = {
  schemaVersion?: number;
  appName: string;
  themeId: string;
  // v1 projects render as isolated screens until the user opts into connected crops.
  connectedCanvas: boolean;
  // Locales this project targets. Drives the toolbar dropdown and bulk export.
  // Single-locale projects ship as ["en"] and hide the locale UI.
  locales: string[];
  locale: string;
  device: Device;
  orientation: Orientation;
  // Per-device slide decks so platform switching preserves work
  slidesByDevice: Record<Device, Slide[]>;
  appIcon?: string;    // path under /public (e.g. /app-icon.png)
};
