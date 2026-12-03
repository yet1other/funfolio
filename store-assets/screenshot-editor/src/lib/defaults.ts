import { DEFAULT_LOCALE } from "./locale";
import { DEFAULT_THEME_ID, PROJECT_SCHEMA_VERSION } from "./constants";
import type { Device, ProjectState, Slide } from "./types";

let _id = 0;
export const nid = () => `s_${Date.now().toString(36)}_${(_id++).toString(36)}`;

const en = (s: string) => ({ [DEFAULT_LOCALE]: s });

function makeStarterSlides(): Slide[] {
  return [
    {
      id: nid(),
      layout: "hero",
      label: en("MEET YOUR APP"),
      headline: en("Sell one\nidea per slide."),
      screenshot: "",
    },
    {
      id: nid(),
      layout: "device-bottom",
      label: en("FEATURE 01"),
      headline: en("Your headline\nlives here."),
      screenshot: "",
    },
    {
      id: nid(),
      layout: "two-devices",
      label: en("FEATURE 02"),
      headline: en("Show two\nscreens at once."),
      screenshot: "",
      screenshotSecondary: "",
    },
    {
      id: nid(),
      layout: "device-top",
      label: en("FEATURE 03"),
      headline: en("Flip the contrast\nfor visual rhythm."),
      screenshot: "",
      inverted: true,
    },
    {
      id: nid(),
      layout: "no-device",
      label: en("MORE"),
      headline: en("And so\nmuch more."),
      screenshot: "",
    },
  ];
}

function ipadStarter(): Slide[] {
  return [
    {
      id: nid(),
      layout: "hero",
      label: en("MEET YOUR APP"),
      headline: en("Made for\nthe big screen."),
      screenshot: "",
    },
    {
      id: nid(),
      layout: "device-bottom",
      label: en("FEATURE 01"),
      headline: en("Built for\nfocus."),
      screenshot: "",
    },
    {
      id: nid(),
      layout: "device-top",
      label: en("FEATURE 02"),
      headline: en("Always within reach."),
      screenshot: "",
      inverted: true,
    },
  ];
}

function tabletStarter(kind: "7" | "10"): Slide[] {
  return [
    {
      id: nid(),
      layout: "hero",
      label: en("MEET YOUR APP"),
      headline: en(kind === "7" ? "Pocket-sized\npower." : "Made for\nthe big screen."),
      screenshot: "",
    },
    {
      id: nid(),
      layout: "split-landscape",
      label: en("FEATURE 01"),
      headline: en("Wide canvas,\nbigger ideas."),
      screenshot: "",
    },
  ];
}

function fgStarter(): Slide[] {
  return [
    {
      id: nid(),
      layout: "feature-graphic",
      label: {},
      headline: en("Your tagline goes here."),
      screenshot: "",
    },
  ];
}

function creativeStarter(): Slide[] {
  return [
    {
      id: nid(),
      layout: "store-header",
      label: en("FUNFOLIO"),
      headline: en("Every game.\nOne tiny app."),
      screenshot: "",
    },
  ];
}

function duoDeckStarter(display: "duo-outer" | "duo-inner"): Slide[] {
  const folded: Slide = {
    id: nid(),
    layout: "folded-open",
    label: en("FUNFOLIO"),
    headline: en("Small enough to carry.\nOpen to play."),
    screenshot: "",
    screenshotSecondary: "",
  };
  return [
    {
      id: nid(),
      layout: "hero",
      label: en("MEET YOUR APP"),
      headline: en(
        display === "duo-outer" ? "Two short lines\nfit this screen." : "Open for twice\nthe board.",
      ),
      screenshot: "",
    },
    {
      id: nid(),
      layout: display === "duo-inner" ? "device-top" : "device-bottom",
      label: en("FEATURE 01"),
      headline: display === "duo-outer" ? en("Glance and play.") : en("Large type,\nno fine detail."),
      screenshot: "",
      ...(display === "duo-inner" ? { inverted: true } : {}),
    },
    folded,
    {
      id: nid(),
      layout: "no-device",
      label: en("MORE"),
      headline: en(display === "duo-outer" ? "Made for\nthe pocket." : "Big enough\nfor two panes."),
      screenshot: "",
    },
  ];
}

export const DEFAULT_PROJECT: ProjectState = {
  schemaVersion: PROJECT_SCHEMA_VERSION,
  appName: "My App",
  themeId: DEFAULT_THEME_ID,
  connectedCanvas: true,
  locales: [DEFAULT_LOCALE],
  locale: DEFAULT_LOCALE,
  device: "iphone",
  orientation: "portrait",
  appIcon: "",
  slidesByDevice: {
    iphone: makeStarterSlides(),
    android: makeStarterSlides(),
    ipad: ipadStarter(),
    "duo-outer": duoDeckStarter("duo-outer"),
    "duo-outer-landscape": [],
    "duo-inner": duoDeckStarter("duo-inner"),
    "duo-inner-landscape": [],
    "store-header": creativeStarter(),
    "store-search": creativeStarter().map((slide, index) => ({
      ...slide,
      id: `${slide.id}-search-${index}`,
      layout: "search-results" as const,
    })),
    "store-universal": creativeStarter(),
    "android-7": tabletStarter("7"),
    "android-10": tabletStarter("10"),
    "android-fold": [],
    "android-fold-outer": [],
    "android-fold-square": [],
    "feature-graphic": fgStarter(),
  },
};

export function newSlide(layout: Slide["layout"] = "device-bottom"): Slide {
  return {
    id: nid(),
    layout,
    label: en("NEW"),
    headline: en("Edit this\nheadline."),
    screenshot: "",
  };
}

export function detectPlatform(device: Device): "ios" | "android" {
  switch (device) {
    case "iphone":
    case "ipad":
    case "duo-outer":
    case "duo-outer-landscape":
    case "duo-inner":
    case "duo-inner-landscape":
    case "store-header":
    case "store-search":
    case "store-universal":
      return "ios";
    default:
      return "android";
  }
}
