"use client";
import * as React from "react";
import { Rnd } from "react-rnd";
import { RotateCw } from "lucide-react";
import type {
  BuiltInElementId,
  Device,
  ElementId,
  ElementTransform,
  Orientation,
  SelectedElement,
  Slide,
  TextElement,
  Theme,
} from "@/lib/types";
import {
  CANVAS,
  DUO_BEZELS,
  isCreativeDevice,
  IPAD_RATIO,
  MK_RATIO,
  frameFitW,
  ipadW,
  phoneW,
  phoneWSmall,
  tabletLW,
  tabletPW,
} from "@/lib/constants";
import { toTextElementId } from "@/lib/elements";
import { CREATIVE_SAFE_AREA, KEY_ART_DARK, KEY_ART_LIGHT, KeyArtCanvas } from "./key-art";
import { img } from "@/lib/image-cache";
import { pickText, resolveScreenshot } from "@/lib/locale";
import { directionForLocale } from "@/lib/store-locales";
import {
  AndroidPhone,
  AndroidTabletL,
  AndroidTabletP,
  DuoInner,
  DuoInnerLandscape,
  DuoOuter,
  DuoOuterLandscape,
  FoldableOpen,
  FoldableOuter,
  FoldableSquare,
  FoldableTabletop,
  IPad,
  Phone,
  foldableAspect,
} from "./device-frames";

type FrameComp = React.ComponentType<{
  src: string;
  alt?: string;
  style?: React.CSSProperties;
  hideEmpty?: boolean;
  splitSrc?: string;
}>;

// Headlines in Source Serif 4 and labels in Inter, as on the approved design
// canvas; both are loaded in app/layout.tsx so CI renders match local ones.
const MARKETING_FONT_FAMILY =
  'var(--font-marketing-serif), "Source Serif 4", Georgia, serif';
const LABEL_FONT_FAMILY =
  'var(--font-marketing-sans), Inter, -apple-system, BlinkMacSystemFont, "Roboto", sans-serif';

export function getCanvas(device: Device, orientation: Orientation) {
  const c = CANVAS[device];
  if ((device === "android-7" || device === "android-10") && orientation === "landscape") {
    return { cW: c.wL!, cH: c.hL! };
  }
  return { cW: c.w, cH: c.h };
}

// Aspect ratio (w/h) of each device frame — must match device-frames.tsx
function getFrameAspect(device: Device, orientation: Orientation) {
  switch (device) {
    case "iphone":      return MK_RATIO;
    case "android":     return 9 / 19.5;
    case "ipad":        return IPAD_RATIO;
    case "duo-outer":           return DUO_BEZELS["duo-outer-portrait"].aspect;
    case "duo-outer-landscape": return DUO_BEZELS["duo-outer-landscape"].aspect;
    case "duo-inner":           return DUO_BEZELS["duo-inner-portrait"].aspect;
    case "duo-inner-landscape": return DUO_BEZELS["duo-inner-landscape"].aspect;
    case "android-7":
    case "android-10":  return orientation === "landscape" ? 8 / 5 : 5 / 8;
    case "android-fold": return foldableAspect("inner");
    case "android-fold-outer": return foldableAspect("outer");
    case "android-fold-square": return foldableAspect("square");
    default:            return 1;
  }
}

// The other display of the same phone, for "Folded + open" slides: on the
// outer deck the secondary element is the open inner display, and on the
// inner deck it is the closed outer display.
function getSecondaryFrameFor(device: Device, slide: Slide): {
  Comp: FrameComp;
  aspect: number;
} | null {
  if (slide.layout !== "folded-open") return null;
  // The open inner display presents landscape, so the outer deck pairs with the
  // landscape inner frame and the landscape inner deck with the portrait outer.
  if (device === "duo-outer") return { Comp: DuoInnerLandscape, aspect: DUO_BEZELS["duo-inner-landscape"].aspect };
  if (device === "duo-inner") return { Comp: DuoOuter, aspect: DUO_BEZELS["duo-outer-portrait"].aspect };
  if (device === "duo-inner-landscape") return { Comp: DuoOuter, aspect: DUO_BEZELS["duo-outer-portrait"].aspect };
  if (device === "android-fold-outer") return { Comp: FoldableOpen, aspect: foldableAspect("inner") };
  if (device === "android-fold") return { Comp: FoldableOuter, aspect: foldableAspect("outer") };
  return null;
}

export function getFrameForDevice(device: Device, orientation: Orientation): {
  Comp: FrameComp;
  widthFn: (cW: number, cH: number) => number;
  smallWidthFn: (cW: number, cH: number) => number;
} {
  if (device === "duo-outer") {
    const aspect = DUO_BEZELS["duo-outer-portrait"].aspect;
    return { Comp: DuoOuter, widthFn: frameFitW(aspect, 0.72, 0.84), smallWidthFn: frameFitW(aspect, 0.52, 0.62) };
  }
  if (device === "duo-outer-landscape") {
    const aspect = DUO_BEZELS["duo-outer-landscape"].aspect;
    return { Comp: DuoOuterLandscape, widthFn: frameFitW(aspect, 0.62, 0.86), smallWidthFn: frameFitW(aspect, 0.46, 0.7) };
  }
  if (device === "duo-inner") {
    const aspect = DUO_BEZELS["duo-inner-portrait"].aspect;
    return { Comp: DuoInner, widthFn: frameFitW(aspect, 0.72, 0.84), smallWidthFn: frameFitW(aspect, 0.52, 0.62) };
  }
  if (device === "duo-inner-landscape") {
    const aspect = DUO_BEZELS["duo-inner-landscape"].aspect;
    return { Comp: DuoInnerLandscape, widthFn: frameFitW(aspect, 0.62, 0.86), smallWidthFn: frameFitW(aspect, 0.46, 0.7) };
  }
  if (device === "android-fold") {
    const aspect = foldableAspect("inner");
    return { Comp: FoldableOpen, widthFn: frameFitW(aspect, 0.56, 0.52), smallWidthFn: frameFitW(aspect, 0.46, 0.42) };
  }
  if (device === "android-fold-outer" || device === "android-fold-square") {
    const outer = device === "android-fold-outer";
    const aspect = foldableAspect(outer ? "outer" : "square");
    return { Comp: outer ? FoldableOuter : FoldableSquare, widthFn: frameFitW(aspect, 0.72, 0.84), smallWidthFn: frameFitW(aspect, 0.52, 0.62) };
  }
  switch (device) {
    case "iphone":
      return { Comp: Phone, widthFn: phoneW, smallWidthFn: phoneWSmall };
    case "ipad":
      return { Comp: IPad, widthFn: ipadW, smallWidthFn: (cW, cH) => ipadW(cW, cH, 0.6) };
    case "android":
      return { Comp: AndroidPhone, widthFn: phoneW, smallWidthFn: phoneWSmall };
    case "android-7":
    case "android-10":
      if (orientation === "landscape") {
        return { Comp: AndroidTabletL, widthFn: tabletLW, smallWidthFn: (cW, cH) => tabletLW(cW, cH, 0.5) };
      }
      return { Comp: AndroidTabletP, widthFn: tabletPW, smallWidthFn: (cW, cH) => tabletPW(cW, cH, 0.62) };
    default:
      return { Comp: Phone, widthFn: phoneW, smallWidthFn: phoneWSmall };
  }
}

type EditHandlers = {
  onLabelChange?: (v: string) => void;
  onHeadlineChange?: (v: string) => void;
  onTextElementTextChange?: (id: string, v: string) => void;
  onElementChange?: (id: ElementId, t: ElementTransform) => void;
  onSelectElement?: (id: ElementId | null) => void;
};

type Props = {
  slide: Slide;
  device: Device;
  orientation: Orientation;
  theme: Theme;
  locale: string;
  appName?: string;
  appIcon?: string;
  editable?: boolean;
  edit?: EditHandlers;
  selectedElementId?: ElementId | null;
  // Preview scale (1.0 = full size). Used so react-rnd maps drag deltas correctly
  // when the canvas is rendered inside a CSS-transformed container.
  previewScale?: number;
  /** When true, suppress the "Drop a screenshot here" placeholder. Used for export. */
  hideEmpty?: boolean;
};

type DeckEditHandlers = {
  onLabelChange?: (slideId: string, v: string) => void;
  onHeadlineChange?: (slideId: string, v: string) => void;
  onTextElementTextChange?: (slideId: string, id: string, v: string) => void;
  onElementChange?: (slideId: string, id: ElementId, t: ElementTransform) => void;
  onSelectElement?: (element: SelectedElement | null) => void;
  onSelectScreen?: (slideId: string) => void;
};

type DeckCanvasProps = {
  slides: Slide[];
  device: Device;
  orientation: Orientation;
  theme: Theme;
  locale: string;
  appName?: string;
  appIcon?: string;
  connectedCanvas?: boolean;
  editable?: boolean;
  edit?: DeckEditHandlers;
  selectedElement?: SelectedElement | null;
  activeSlideId?: string | null;
  previewScale?: number;
  hideEmpty?: boolean;
  showGuides?: boolean;
};

// ---------- Editable text helpers ----------

function EditableText({
  value,
  editable,
  onChange,
  style,
  multiline = false,
  placeholder,
  onFocus,
}: {
  value: string;
  editable?: boolean;
  onChange?: (v: string) => void;
  style?: React.CSSProperties;
  multiline?: boolean;
  placeholder?: string;
  onFocus?: () => void;
}) {
  const ref = React.useRef<HTMLDivElement>(null);
  React.useEffect(() => {
    const el = ref.current;
    if (!el) return;
    const incoming = value || "";
    if (el.textContent !== incoming && document.activeElement !== el) {
      el.textContent = incoming;
    }
  }, [value]);

  const handleInput = (e: React.FormEvent<HTMLDivElement>) => {
    if (!onChange) return;
    const text = (e.currentTarget.innerText || "").replace(/\u00a0/g, " ");
    onChange(multiline ? text : text.replace(/\n/g, ""));
  };

  return (
    <div
      ref={ref}
      contentEditable={editable}
      suppressContentEditableWarning
      data-placeholder={placeholder}
      onInput={handleInput}
      onFocus={() => onFocus?.()}
      onKeyDown={(e) => {
        if (!multiline && e.key === "Enter") {
          e.preventDefault();
          e.currentTarget.blur();
        }
      }}
      onMouseDown={(e) => {
        // Allow text editing without starting an Rnd drag.
        if (editable) {
          e.stopPropagation();
          onFocus?.();
        }
      }}
      onPointerDown={(e) => {
        if (editable) e.stopPropagation();
      }}
      style={{
        outline: "none",
        whiteSpace: multiline ? "pre-wrap" : "nowrap",
        cursor: editable ? "text" : "default",
        ...style,
      }}
    />
  );
}

// ---------- Caption (label + headline) ----------

const LABEL_SIZE = 0.028; // of the shorter canvas side
const LABEL_GAP = 0.018;
const LABEL_MIN_HEIGHT = 0.03;
const HEADLINE_LINE_HEIGHT = 1.12;

// Height of the uppercase label line and its gap, as the Caption draws it.
function labelBlockHeight(unit: number) {
  return unit * (Math.max(LABEL_MIN_HEIGHT, LABEL_SIZE * 1.21) + LABEL_GAP);
}

// ---------- Caption-top-bleed: the approved 2.5.0 design canvas ----------

// Measured from docs/superpowers/specs/store-2.5.0-canvas/Main.dc.html, where
// each slot is a 206.86 x 440 px card: 14 px side margins, the headline 18 px
// below the top in a 22 px serif (line height 1.12), a 14 px gap, then the
// screen across the full content width, running off the bottom edge.
export const CAPTION_TOP_BLEED = {
  margin: 0.07, // of W, left and right
  top: 0.04, // of H, to the headline
  gap: 0.03, // of H, headline to screen
  type: 0.106, // headline size, of W, fixed: the screen moves instead
  // The headline keeps `type` on every slide; one slide (never the deck) takes
  // a smaller size only when a word is wider than the 0.86 W column, the
  // caption needs more than `maxLines`, or the screen's top would fall below
  // `maxScreenTop` (of H). It then takes the largest size that removes the
  // problem, no smaller than `minScale` of `type`.
  maxLines: 3,
  maxScreenTop: 0.36,
  minScale: 0.6,
  // Landscape canvases: the caption in a left column, the device in the right part.
  landscape: {
    columnLeft: 0.07, // of W
    columnRight: 0.36, // of W
    top: 0.08, // of H
    type: 0.068, // headline size, of H
    deviceLeft: 0.38, // of W
    deviceRight: 0.97, // of W
    bleed: 0.06, // of H, below the bottom edge
  },
} as const;

// Why a slide's headline is smaller than the design size, if it is.
type ShrinkReason = "word" | "lines" | "screen-top";
type DeckTypeset = {
  fontPx: number;
  lines: number;
  showLabel: boolean;
  labelH: number;
  shrink?: ShrinkReason;
};

// Source Serif 4 loads with its optical-size axis; the headline always uses
// the cut the design canvas shows at its own 22 px headline size, whatever
// the export size, so large exports keep the canvas's stroke contrast.
const HEADLINE_OPTICAL_SIZE = '"opsz" 22';

let measureNode: HTMLSpanElement | null = null;
// Off until the page has mounted and its fonts have loaded: the server render
// and the hydration render use the same estimate, then the canvas re-renders
// with real measurements (see useMeasuredHeadlines).
let measureHeadlines = false;

function useMeasuredHeadlines() {
  const [, setMeasured] = React.useState(measureHeadlines);
  React.useEffect(() => {
    let live = true;
    (document.fonts?.ready ?? Promise.resolve()).then(() => {
      measureHeadlines = true;
      if (live) setMeasured(true);
    });
    return () => {
      live = false;
    };
  }, []);
}

// Advance width of one headline line, measured in the DOM with the caption's
// own font stack, so scripts the serif does not cover fall back to the same
// system faces as the rendered caption.
function headlineWidth(text: string, fontPx: number): number {
  if (!measureHeadlines || typeof document === "undefined" || !document.body) {
    return Array.from(text).length * fontPx * 0.5;
  }
  if (!measureNode || !measureNode.isConnected) {
    measureNode = document.createElement("span");
    measureNode.setAttribute("aria-hidden", "true");
    Object.assign(measureNode.style, {
      position: "absolute",
      left: "-100000px",
      top: "0",
      visibility: "hidden",
      whiteSpace: "pre",
      fontFamily: MARKETING_FONT_FAMILY,
      fontWeight: "400",
      letterSpacing: "-0.01em",
      lineHeight: String(HEADLINE_LINE_HEIGHT),
      fontVariationSettings: HEADLINE_OPTICAL_SIZE,
    });
    document.body.appendChild(measureNode);
  }
  measureNode.style.fontSize = `${fontPx}px`;
  measureNode.textContent = text;
  return measureNode.getBoundingClientRect().width;
}

// Lines one headline line takes at `maxW`: greedy breaks at spaces, or between
// characters for scripts written without spaces.
function wrappedLineCount(line: string, fontPx: number, maxW: number): number {
  const text = line.trim();
  if (!text || headlineWidth(text, fontPx) <= maxW) return 1;
  const tokens = /\s/.test(text) ? text.split(/(?<=\s)/) : Array.from(text);
  let count = 1;
  let current = "";
  for (const token of tokens) {
    const next = current + token;
    if (current && headlineWidth(next.trimEnd(), fontPx) > maxW) {
      count += 1;
      current = token.trimStart();
    } else {
      current = next;
    }
  }
  return count;
}

function deckLineCount(headlines: string[], fontPx: number, maxW: number) {
  return Math.max(
    1,
    ...headlines.map((headline) =>
      headline.split("\n").reduce((sum, line) => sum + wrappedLineCount(line, fontPx, maxW), 0),
    ),
  );
}

// One headline size for every slide of a deck in a locale: the largest, from
// `baseFontPx` down to `minScale` of it, for which `fits(fontPx, lines)` holds.
// Lines wrap where they must; the deck takes its longest headline's count.
// In a landscape column a single word must also fit its width.
function deckTypeset(
  headlines: string[],
  baseFontPx: number,
  maxW: number,
  fits: (fontPx: number, lines: number) => boolean,
): { fontPx: number; lines: number } {
  const words = headlines.flatMap((headline) => headline.split(/\s+/)).filter(Boolean);
  const widestWord = Math.max(1, ...words.map((word) => headlineWidth(word, baseFontPx)));
  const wordScale = Math.min(1, (maxW * 0.99) / widestWord);
  let fontPx = baseFontPx * Math.max(CAPTION_TOP_BLEED.minScale, wordScale);
  for (let scale = Math.min(1, wordScale); scale >= CAPTION_TOP_BLEED.minScale; scale -= 0.01) {
    const candidate = baseFontPx * scale;
    if (fits(candidate, deckLineCount(headlines, candidate, maxW))) {
      fontPx = candidate;
      break;
    }
  }
  return { fontPx, lines: deckLineCount(headlines, fontPx, maxW) };
}

// The problem, if any, that keeps a portrait headline from its size `fontPx`.
function portraitHeadlineProblem(headline: string, fontPx: number, cW: number, cH: number): ShrinkReason | undefined {
  const B = CAPTION_TOP_BLEED;
  const maxW = cW * (1 - 2 * B.margin);
  // CJK text wraps between characters (as the browser and wrappedLineCount
  // do), so a run of it is not one unbreakable word.
  const words = headline
    .split(/\s+/)
    .filter((word) => word && !/[\u3040-\u30ff\u3400-\u9fff\uac00-\ud7af\uf900-\ufaff]/.test(word));
  if (words.some((word) => headlineWidth(word, fontPx) > maxW)) return "word";
  const lines = deckLineCount([headline], fontPx, maxW);
  if (lines > B.maxLines) return "lines";
  if (cH * B.top + lines * fontPx * HEADLINE_LINE_HEIGHT + cH * B.gap > cH * B.maxScreenTop) return "screen-top";
  return undefined;
}

function captionTopBleedTypeset(slide: Slide, deck: Slide[], locale: string, cW: number, cH: number): DeckTypeset {
  const L = CAPTION_TOP_BLEED.landscape;
  const B = CAPTION_TOP_BLEED;
  if (cW > cH) {
    // Landscape column: one size per deck, a single word must fit the column.
    const headlines = deck
      .filter((s) => s.layout === "caption-top-bleed")
      .map((s) => pickText(s.headline, locale));
    const { fontPx, lines } = deckTypeset(headlines, cH * L.type, cW * (L.columnRight - L.columnLeft), () => true);
    return { fontPx, lines, showLabel: true, labelH: labelBlockHeight(Math.min(cW, cH)) };
  }
  // Portrait: the design's fixed size on every slide, the screen below it.
  // The design has no label above the headline, so portrait slides drop it.
  const headline = pickText(slide.headline, locale);
  const maxW = cW * (1 - 2 * B.margin);
  const baseFontPx = cW * B.type;
  const shrink = portraitHeadlineProblem(headline, baseFontPx, cW, cH);
  let fontPx = baseFontPx;
  if (shrink) {
    fontPx = baseFontPx * B.minScale;
    for (let scale = 0.995; scale >= B.minScale; scale -= 0.005) {
      if (!portraitHeadlineProblem(headline, baseFontPx * scale, cW, cH)) {
        fontPx = baseFontPx * scale;
        break;
      }
    }
  }
  return { fontPx, lines: deckLineCount([headline], fontPx, maxW), showLabel: false, labelH: 0, shrink };
}

// Height the default (preset) caption takes, for layouts that place devices
// below it.
function presetCaptionHeight(slide: Slide, locale: string, cW: number, cH: number, width: number) {
  const unit = Math.min(cW, cH);
  const headline = pickText(slide.headline, locale);
  const fontPx = unit * 0.076 * marketingHeadlineScale(headline) * (cW > cH ? 0.6 : 1);
  const lines = headline.split("\n").reduce((sum, line) => sum + wrappedLineCount(line, fontPx, width), 0);
  return labelBlockHeight(unit) + lines * fontPx * HEADLINE_LINE_HEIGHT;
}

function marketingHeadlineScale(headline: string): number {
  const longestLine = Math.max(
    1,
    ...headline.split("\n").map((line) => Array.from(line.trim()).length),
  );
  // One headline size across the deck, as on the design canvas; only lines
  // longer than 22 characters (mostly translations) shrink.
  return Math.max(0.6, Math.min(1, 22 / longestLine));
}

// The last headline line carries the one Terracotta accent; earlier lines are ink.
function AccentHeadline({ headline, ink, accent }: { headline: string; ink: string; accent: string }) {
  const lines = headline.split("\n");
  return (
    <>
      {lines.map((line, index) => (
        <span
          key={index}
          style={{ display: "block", color: lines.length > 1 && index === lines.length - 1 ? accent : ink }}
        >
          {line}
        </span>
      ))}
    </>
  );
}

function Caption({
  cW,
  cH,
  slide,
  theme,
  locale,
  editable,
  edit,
  align = "center",
  fontPx,
  showLabel = true,
  shrink,
  inverted,
  onFocus,
}: {
  cW: number;
  cH: number;
  slide: Slide;
  theme: Theme;
  locale: string;
  editable?: boolean;
  edit?: EditHandlers;
  align?: CaptionAlign;
  /** Headline size from the layout; overrides the per-slide scale. */
  fontPx?: number;
  /** Why the layout made this headline smaller than the design size. */
  shrink?: ShrinkReason;
  showLabel?: boolean;
  inverted?: boolean;
  onFocus?: () => void;
}) {
  const fg = inverted ? theme.fgAlt : theme.fg;
  const accent = theme.accent;
  const headline = pickText(slide.headline, locale);
  // Scale typography off the *shorter* dimension so landscape layouts don't
  // produce headlines so tall they overlap the device frame.
  const unit = Math.min(cW, cH);
  const headlineStyle: React.CSSProperties = {
    // Landscape canvases set the caption in a narrow column beside the device.
    fontSize: fontPx ?? unit * 0.076 * marketingHeadlineScale(headline) * (cW > cH ? 0.6 : 1),
    fontWeight: 400,
    lineHeight: HEADLINE_LINE_HEIGHT,
    letterSpacing: "-0.01em",
    fontVariationSettings: HEADLINE_OPTICAL_SIZE,
  };
  return (
    <div
      dir={directionForLocale(locale)}
      data-headline-px={headlineStyle.fontSize as number}
      data-headline-shrink={shrink}
      style={{
        textAlign: align,
        position: "relative",
        width: "100%",
        fontFamily: MARKETING_FONT_FAMILY,
      }}
    >
      {showLabel && (
        <EditableText
          value={pickText(slide.label, locale)}
          editable={editable}
          onChange={edit?.onLabelChange}
          onFocus={onFocus}
          placeholder="LABEL"
          style={{
            fontFamily: LABEL_FONT_FAMILY,
            fontSize: unit * LABEL_SIZE,
            fontWeight: 500,
            letterSpacing: "0.08em",
            color: accent,
            textTransform: "uppercase",
            marginBottom: unit * LABEL_GAP,
            minHeight: unit * LABEL_MIN_HEIGHT,
          }}
        />
      )}
      {editable ? (
        <EditableText
          value={headline}
          editable={editable}
          multiline
          onChange={edit?.onHeadlineChange}
          onFocus={onFocus}
          placeholder="Headline goes here"
          style={{ ...headlineStyle, color: fg }}
        />
      ) : (
        <div style={headlineStyle}>
          <AccentHeadline headline={headline} ink={fg} accent={accent} />
        </div>
      )}
    </div>
  );
}

// ---------- Background ----------

// Flat paper: Pressed Paper has no gradients, glow or blur. Inverted slides are
// the dark theme (true black in the Pressed Paper theme).
function backgroundFor(theme: Theme, inverted?: boolean) {
  return inverted ? theme.bgAlt : theme.bg;
}

// ---------- Default element rects per layout ----------

type Rect = { x: number; y: number; width: number; height: number };
type CaptionAlign = "center" | "left" | "right";
type CaptionRect = Rect & { align?: CaptionAlign; fontPx?: number; showLabel?: boolean; shrink?: ShrinkReason };
type LayoutRects = {
  caption?: CaptionRect;
  device?: Rect;
  deviceSecondary?: Rect;
  deviceTertiary?: Rect;
};

function getDefaultRects(
  layout: Slide["layout"],
  cW: number,
  cH: number,
  frameAspect: number,
  fwFrac: number,
  fwSmallFrac: number,
  secondaryAspect?: number,
  typeset?: DeckTypeset,
  captionAlign?: CaptionAlign,
  presetCaptionH?: number,
): LayoutRects {
  const deviceW = fwFrac * cW;
  const deviceH = deviceW / frameAspect;
  const smallW = fwSmallFrac * cW;
  const smallH = smallW / frameAspect;
  const capW = cW * 0.84;
  const capH = cH * 0.28;

  switch (layout) {
    case "caption-top-bleed": {
      const t = typeset ?? { fontPx: cW * CAPTION_TOP_BLEED.type, lines: 2, showLabel: false, labelH: 0 };
      const align = captionAlign ?? "left";
      const headlineH = t.lines * t.fontPx * HEADLINE_LINE_HEIGHT + t.labelH;
      if (cW > cH) {
        const L = CAPTION_TOP_BLEED.landscape;
        const maxW = cW * (L.deviceRight - L.deviceLeft);
        const maxH = cH * (1 - L.top + L.bleed);
        const width = Math.min(maxW, maxH * frameAspect);
        const height = width / frameAspect;
        return {
          caption: {
            x: cW * L.columnLeft,
            y: cH * L.top,
            width: cW * (L.columnRight - L.columnLeft),
            height: headlineH,
            align,
            fontPx: t.fontPx,
            showLabel: t.showLabel,
          },
          device: { x: cW * L.deviceRight - width, y: cH * (1 + L.bleed) - height, width, height },
        };
      }
      const x = cW * CAPTION_TOP_BLEED.margin;
      const contentW = cW - 2 * x;
      const captionY = cH * CAPTION_TOP_BLEED.top;
      const top = captionY + headlineH + cH * CAPTION_TOP_BLEED.gap;
      const caption: CaptionRect = {
        x,
        y: captionY,
        width: contentW,
        height: headlineH,
        align,
        fontPx: t.fontPx,
        showLabel: t.showLabel,
        shrink: t.shrink,
      };
      // A frame that would stop short of the bottom edge (wider canvases such
      // as the iPhone Duo outer display) grows, centred, until it runs off it.
      const reach = (cH * (1 + CAPTION_TOP_BLEED.gap) - top) * frameAspect;
      const width = Math.min(cW * 0.94, Math.max(contentW, reach));
      return {
        caption,
        device: { x: (cW - width) / 2, y: top, width, height: width / frameAspect },
      };
    }
    case "hero":
      return {
        caption: { x: cW * 0.08, y: cH * 0.09, width: capW, height: capH, align: "center" },
        device: {
          x: (cW - deviceW) / 2,
          y: cH - deviceH + deviceH * 0.15,
          width: deviceW,
          height: deviceH,
        },
      };
    case "device-bottom":
      return {
        caption: { x: cW * 0.08, y: cH * 0.08, width: capW, height: capH, align: "center" },
        device: {
          x: (cW - deviceW) / 2,
          y: cH - deviceH - cH * 0.02,
          width: deviceW,
          height: deviceH,
        },
      };
    case "device-top":
      return {
        caption: { x: cW * 0.08, y: cH * 0.65, width: capW, height: capH, align: "center" },
        device: {
          x: (cW - deviceW) / 2,
          y: -cH * 0.1,
          width: deviceW,
          height: deviceH,
        },
      };
    case "two-devices": {
      // Caption on top, two equal phones side by side below it, inside the
      // screen (light on the left, dark on the right for the themes slot).
      const pairW = Math.min(cW * 0.42, cH * 0.6 * frameAspect);
      const pairH = pairW / frameAspect;
      const gap = cW * 0.04;
      const left = (cW - pairW * 2 - gap) / 2;
      const top = cH - pairH - cH * 0.03;
      return {
        caption: { x: cW * 0.08, y: cH * 0.08, width: capW, height: capH, align: "center" },
        device: { x: left, y: top, width: pairW, height: pairH },
        deviceSecondary: { x: left + pairW + gap, y: top, width: pairW, height: pairH },
      };
    }
    case "three-devices": {
      const mosaicW = Math.min(smallW, cW * 0.48);
      const mosaicH = mosaicW / frameAspect;
      return {
        caption: { x: cW * 0.08, y: cH * 0.055, width: capW, height: cH * 0.22, align: "center" },
        deviceSecondary: {
          x: -mosaicW * 0.18,
          y: cH - mosaicH * 0.86,
          width: mosaicW,
          height: mosaicH,
        },
        device: {
          x: (cW - mosaicW) / 2,
          y: cH - mosaicH * 0.96,
          width: mosaicW,
          height: mosaicH,
        },
        deviceTertiary: {
          x: cW - mosaicW * 0.82,
          y: cH - mosaicH * 0.86,
          width: mosaicW,
          height: mosaicH,
        },
      };
    }
    case "no-device":
      return {
        caption: {
          x: cW * 0.1,
          y: cH * 0.35,
          width: cW * 0.8,
          height: cH * 0.3,
          align: "center",
        },
      };
    case "split-landscape":
      return {
        caption: {
          x: cW * 0.05,
          y: cH * 0.25,
          width: cW * 0.4,
          height: cH * 0.5,
          align: "left",
        },
        device: {
          // Inside the screen: a bleed would cross into the next connected screen.
          x: cW - deviceW - cW * 0.05,
          y: (cH - deviceH) / 2,
          width: deviceW,
          height: deviceH,
        },
      };
    case "folded-open": {
      // The closed and the open phone at equal height, side by side, as large
      // as the slide allows below the caption, bleeding off the bottom edge.
      // `secondaryAspect` is the other display's frame aspect, passed by
      // getSlideGeometry.
      const captionY = cH * 0.06;
      const captionH = presetCaptionH ?? cH * 0.2;
      const bottom = cH * 1.04;
      const gap = cW * 0.02;
      const aspectSum = frameAspect + (secondaryAspect ?? frameAspect);
      const maxH = bottom - (captionY + captionH + cH * 0.03);
      const pairH = Math.min(maxH, (cW * 0.96 - gap) / aspectSum);
      const primaryW = pairH * frameAspect;
      const secondaryW = pairH * (secondaryAspect ?? frameAspect);
      const y = bottom - pairH;
      const x0 = (cW - (primaryW + secondaryW + gap)) / 2;
      return {
        caption: { x: cW * 0.06, y: captionY, width: cW * 0.88, height: captionH, align: "center" },
        device: { x: x0 + secondaryW + gap, y, width: primaryW, height: pairH },
        deviceSecondary: { x: x0, y, width: secondaryW, height: pairH },
      };
    }
    default:
      return {};
  }
}

function rectFor(
  id: BuiltInElementId,
  slide: Slide,
  defaults: LayoutRects,
): CaptionRect | undefined {
  const saved = slide.transforms?.[id];
  const def = defaults[id] as CaptionRect | undefined;
  if (!def && !saved) return undefined;
  if (!saved) return def;
  return {
    x: saved.x,
    y: saved.y,
    width: saved.width,
    height: saved.height,
    align: def?.align,
    fontPx: def?.fontPx,
    showLabel: def?.showLabel,
    shrink: def?.shrink,
  };
}

function getSlideGeometry(
  slide: Slide,
  device: Device,
  orientation: Orientation,
  locale = "en",
  deck: Slide[] = [slide],
) {
  const { cW, cH } = getCanvas(device, orientation);
  const base = getFrameForDevice(device, orientation);
  const tabletop = device === "android-fold" && slide.deviceOrientation === "portrait";
  const Frame = tabletop ? FoldableTabletop : base.Comp;
  const frameAspect = tabletop ? foldableAspect("inner", true) : getFrameAspect(device, orientation);
  const widthFn = tabletop ? frameFitW(frameAspect, 0.72, 0.5) : base.widthFn;
  const smallWidthFn = tabletop ? frameFitW(frameAspect, 0.5, 0.4) : base.smallWidthFn;
  const secondary = getSecondaryFrameFor(device, slide);
  const fwFrac = widthFn(cW, cH);
  const fwSmallFrac = smallWidthFn(cW, cH);
  const bleed = slide.layout === "caption-top-bleed";
  const defaults = getDefaultRects(
    slide.layout,
    cW,
    cH,
    frameAspect,
    fwFrac,
    fwSmallFrac,
    secondary?.aspect,
    bleed ? captionTopBleedTypeset(slide, deck, locale, cW, cH) : undefined,
    bleed ? (directionForLocale(locale) === "rtl" ? "right" : "left") : undefined,
    slide.layout === "folded-open" ? presetCaptionHeight(slide, locale, cW, cH, cW * 0.88) : undefined,
  );
  return { cW, cH, Frame, frameAspect, secondary, defaults };
}

export function getElementTransform(
  slide: Slide,
  device: Device,
  orientation: Orientation,
  id: ElementId,
  locale?: string,
  deck?: Slide[],
): ElementTransform | undefined {
  if (id.startsWith("text:")) {
    const textId = id.slice("text:".length);
    const textElement = slide.textElements?.find((element) => element.id === textId);
    return textElement?.transform;
  }
  const { defaults } = getSlideGeometry(slide, device, orientation, locale, deck);
  const rect = rectFor(id as BuiltInElementId, slide, defaults);
  if (!rect) return undefined;
  const saved = slide.transforms?.[id as BuiltInElementId];
  return {
    x: rect.x,
    y: rect.y,
    width: rect.width,
    height: rect.height,
    rotation: saved?.rotation ?? 0,
    zIndex: saved?.zIndex ?? defaultElementZ(id as BuiltInElementId),
  };
}

function defaultElementZ(id: BuiltInElementId): number {
  if (id === "deviceTertiary") return 1;
  if (id === "deviceSecondary") return 2;
  if (id === "device") return 3;
  return 4;
}

// ---------- Main single-screen canvas ----------

export function SlideCanvas({
  slide,
  device,
  orientation,
  theme,
  locale,
  appName,
  appIcon,
  editable,
  edit,
  selectedElementId = null,
  previewScale = 1,
  hideEmpty,
}: Props) {
  const { cW, cH } = getCanvas(device, orientation);

  if (slide.layout === "feature-graphic" || device === "feature-graphic") {
    return (
      <FeatureGraphicCanvas
        slide={slide}
        cW={cW}
        theme={theme}
        locale={locale}
        appName={appName}
        appIcon={appIcon}
        editable={editable}
        edit={edit}
      />
    );
  }

  if (isCreativeDevice(device)) {
    return (
      <CreativeCanvas
        slide={slide}
        device={device}
        cW={cW}
        cH={cH}
        theme={theme}
        locale={locale}
        appName={appName}
        appIcon={appIcon}
        editable={editable}
        edit={edit}
      />
    );
  }

  const handleBackgroundMouseDown = editable
    ? (e: React.MouseEvent<HTMLDivElement>) => {
        if (e.target === e.currentTarget) edit?.onSelectElement?.(null);
      }
    : undefined;

  return (
    <div
      onMouseDown={handleBackgroundMouseDown}
      style={{
        width: "100%",
        height: "100%",
        position: "relative",
        overflow: "hidden",
      }}
    >
      <SlideBackground slide={slide} cW={cW} cH={cH} theme={theme} />
      <SlideElements
        slide={slide}
        device={device}
        orientation={orientation}
        theme={theme}
        locale={locale}
        editable={editable}
        edit={edit}
        selectedElementId={selectedElementId}
        previewScale={previewScale}
        hideEmpty={hideEmpty}
        screenX={0}
        boundsW={cW}
        boundsH={cH}
        allowCrossScreen={false}
      />
    </div>
  );
}

// ---------- Connected deck canvas ----------

export function DeckCanvas({
  slides,
  device,
  orientation,
  theme,
  locale,
  appName,
  appIcon,
  connectedCanvas = true,
  editable,
  edit,
  selectedElement = null,
  activeSlideId = null,
  previewScale = 1,
  hideEmpty,
  showGuides = false,
}: DeckCanvasProps) {
  const { cW, cH } = getCanvas(device, orientation);
  const totalW = Math.max(1, slides.length) * cW;

  return (
    <div
      style={{
        width: totalW,
        height: cH,
        position: "relative",
        overflow: "hidden",
      }}
    >
      {slides.map((slide, index) => {
        const screenX = index * cW;
        const active = activeSlideId === slide.id;
        if (slide.layout === "feature-graphic" || device === "feature-graphic") {
          return (
            <div
              key={`${slide.id}-feature`}
              onMouseDown={(e) => {
                if (!editable || e.defaultPrevented) return;
                edit?.onSelectScreen?.(slide.id);
                edit?.onSelectElement?.(null);
              }}
              style={{
                position: "absolute",
                left: screenX,
                top: 0,
                width: cW,
                height: cH,
                overflow: "hidden",
              }}
            >
              <FeatureGraphicCanvas
                slide={slide}
                cW={cW}
                theme={theme}
                locale={locale}
                appName={appName}
                appIcon={appIcon}
                editable={editable}
                edit={{
                  onHeadlineChange: (v) => edit?.onHeadlineChange?.(slide.id, v),
                }}
              />
              {showGuides && <ScreenGuide cW={cW} cH={cH} index={index} active={active} />}
            </div>
          );
        }
        if (isCreativeDevice(device)) {
          return (
            <div
              key={`${slide.id}-creative`}
              onMouseDown={(e) => {
                if (!editable || e.defaultPrevented) return;
                edit?.onSelectScreen?.(slide.id);
                edit?.onSelectElement?.(null);
              }}
              style={{
                position: "absolute",
                left: screenX,
                top: 0,
                width: cW,
                height: cH,
                overflow: "hidden",
              }}
            >
              <CreativeCanvas
                slide={slide}
                device={device}
                cW={cW}
                cH={cH}
                theme={theme}
                locale={locale}
                appName={appName}
                appIcon={appIcon}
                editable={editable}
                edit={{
                  onLabelChange: (v) => edit?.onLabelChange?.(slide.id, v),
                  onHeadlineChange: (v) => edit?.onHeadlineChange?.(slide.id, v),
                }}
              />
              {showGuides && <ScreenGuide cW={cW} cH={cH} index={index} active={active} />}
            </div>
          );
        }
        return (
          <div
            key={`${slide.id}-bg`}
            onMouseDown={(e) => {
              if (!editable || e.defaultPrevented) return;
              edit?.onSelectScreen?.(slide.id);
              edit?.onSelectElement?.(null);
            }}
            style={{
              position: "absolute",
              left: screenX,
              top: 0,
              width: cW,
              height: cH,
              overflow: "hidden",
            }}
          >
            <SlideBackground slide={slide} cW={cW} cH={cH} theme={theme} />
            {showGuides && <ScreenGuide cW={cW} cH={cH} index={index} active={active} />}
          </div>
        );
      })}

      {slides.map((slide, index) => {
        if (slide.layout === "feature-graphic" || device === "feature-graphic") return null;
        if (isCreativeDevice(device)) return null;
        const selectedElementId =
          selectedElement?.slideId === slide.id ? selectedElement.elementId : null;
        const perSlideEdit: EditHandlers | undefined = editable
          ? {
              onLabelChange: (v) => edit?.onLabelChange?.(slide.id, v),
              onHeadlineChange: (v) => edit?.onHeadlineChange?.(slide.id, v),
              onTextElementTextChange: (id, v) => edit?.onTextElementTextChange?.(slide.id, id, v),
              onElementChange: (id, t) => edit?.onElementChange?.(slide.id, id, t),
              onSelectElement: (id) => {
                edit?.onSelectScreen?.(slide.id);
                edit?.onSelectElement?.(id ? { slideId: slide.id, elementId: id } : null);
              },
            }
          : undefined;

        const elements = (
          <SlideElements
            key={`${slide.id}-elements`}
            slide={slide}
            device={device}
            orientation={orientation}
            theme={theme}
            locale={locale}
            editable={editable}
            edit={perSlideEdit}
            selectedElementId={selectedElementId}
            previewScale={previewScale}
            hideEmpty={hideEmpty}
            screenX={connectedCanvas ? index * cW : 0}
            boundsW={connectedCanvas ? totalW : cW}
            boundsH={cH}
            allowCrossScreen={connectedCanvas}
            deck={slides}
          />
        );
        if (connectedCanvas) return elements;
        return (
          <div
            key={`${slide.id}-elements-isolated`}
            style={{
              position: "absolute",
              left: index * cW,
              top: 0,
              width: cW,
              height: cH,
              overflow: "hidden",
            }}
          >
            {elements}
          </div>
        );
      })}
    </div>
  );
}

function SlideBackground({
  slide,
  cW,
  cH,
  theme,
}: {
  slide: Slide;
  cW: number;
  cH: number;
  theme: Theme;
}) {
  const inverted = !!slide.inverted;
  return (
    <div
      style={{
        position: "absolute",
        inset: 0,
        overflow: "hidden",
        background: backgroundFor(theme, inverted),
        color: inverted ? theme.fgAlt : theme.fg,
      }}
    >
    </div>
  );
}

function ScreenGuide({
  cW,
  cH,
  index,
  active,
}: {
  cW: number;
  cH: number;
  index: number;
  active: boolean;
}) {
  return (
    <div
      aria-hidden
      style={{
        position: "absolute",
        inset: 0,
        pointerEvents: "none",
        outline: `${active ? Math.max(4, cW * 0.003) : Math.max(2, cW * 0.0015)}px solid ${
          active ? "rgba(91, 124, 250, 0.95)" : "rgba(15, 23, 42, 0.22)"
        }`,
        outlineOffset: active ? -Math.max(4, cW * 0.003) : -Math.max(2, cW * 0.0015),
        boxShadow: active
          ? "inset 0 0 0 9999px rgba(91, 124, 250, 0.03)"
          : "inset 0 0 0 1px rgba(255, 255, 255, 0.22)",
      }}
    >
      <div
        style={{
          position: "absolute",
          left: cW * 0.035,
          top: cH * 0.024,
          borderRadius: cW * 0.018,
          padding: `${cH * 0.006}px ${cW * 0.018}px`,
          background: active ? "rgba(91, 124, 250, 0.92)" : "rgba(15, 23, 42, 0.72)",
          color: "white",
          fontSize: Math.max(24, cW * 0.022),
          lineHeight: 1,
          fontWeight: 700,
          letterSpacing: 0,
        }}
      >
        {index + 1}
      </div>
    </div>
  );
}

function FeatureGraphicCanvas({
  slide,
  cW,
  theme,
  locale,
  appName,
  appIcon,
  editable,
  edit,
}: {
  slide: Slide;
  cW: number;
  theme: Theme;
  locale: string;
  appName?: string;
  appIcon?: string;
  editable?: boolean;
  edit?: EditHandlers;
}) {
  // 1024 x 500, the same paper and key art as the App Store creatives. Play can
  // crop the edges and may put a play button in the centre, so the brand block
  // and the art sit in the outer thirds with 6% margins and the middle stays quiet.
  const cH = cW * (500 / 1024);
  const rtl = directionForLocale(locale) === "rtl";
  const inverted = !!slide.inverted;
  const palette = inverted ? KEY_ART_DARK : KEY_ART_LIGHT;
  const artSafe = rtl
    ? { x: cW * 0.06, y: cH * 0.2, w: cW * 0.36, h: cH * 0.6 }
    : { x: cW * 0.58, y: cH * 0.2, w: cW * 0.36, h: cH * 0.6 };
  const ink = inverted ? theme.fgAlt : theme.fg;
  return (
    <div
      style={{
        width: "100%",
        height: "100%",
        position: "relative",
        overflow: "hidden",
        background: palette.ground,
        color: ink,
      }}
    >
      <KeyArtCanvas cW={cW} cH={cH} safe={artSafe} palette={palette} mirrored={rtl} inset={0} />
      <div
        dir={rtl ? "rtl" : "ltr"}
        style={{
          position: "absolute",
          top: cH * 0.2,
          bottom: cH * 0.2,
          left: rtl ? undefined : cW * 0.06,
          right: rtl ? cW * 0.06 : undefined,
          width: cW * 0.36,
          display: "flex",
          flexDirection: "column",
          justifyContent: "center",
          alignItems: "flex-start",
          gap: cH * 0.035,
        }}
      >
        {appIcon && img(appIcon) ? (
          <img
            src={img(appIcon)}
            alt=""
            style={{ width: cH * 0.2, height: cH * 0.2, borderRadius: cH * 0.045 }}
            draggable={false}
          />
        ) : null}
        <div style={{ fontFamily: MARKETING_FONT_FAMILY, fontSize: cH * 0.13, fontWeight: 400, letterSpacing: "-0.02em", lineHeight: 1 }}>
          {appName || "Funfolio"}
        </div>
        <EditableText
          value={pickText(slide.headline, locale)}
          editable={editable}
          multiline
          onChange={edit?.onHeadlineChange}
          style={{
            fontFamily: LABEL_FONT_FAMILY,
            fontSize: cH * 0.052,
            fontWeight: 500,
            lineHeight: 1.3,
            color: inverted ? "#B0AEA5" : "#5E5D59",
          }}
        />
      </div>
    </div>
  );
}

// ---------- App Store creative assets (store-header / store-universal / store-search) ----------

// Apple overlays its own title and text on featured art, so the creatives carry
// no text and no screenshots: only the paper key art inside the safe area and
// margin rulers outside it. Inverted slides render the dark proposal.
function CreativeCanvas({
  slide,
  device,
  cW,
  cH,
}: {
  slide: Slide;
  device: Device;
  cW: number;
  cH: number;
  theme?: Theme;
  locale?: string;
  appName?: string;
  appIcon?: string;
  editable?: boolean;
  edit?: EditHandlers;
}) {
  const safe = CREATIVE_SAFE_AREA[device] ?? { x: cW * 0.25, y: cH * 0.25, w: cW * 0.5, h: cH * 0.5 };
  const palette = slide.inverted ? KEY_ART_DARK : KEY_ART_LIGHT;
  return (
    <div style={{ width: "100%", height: "100%", position: "relative", overflow: "hidden", background: palette.ground }}>
      <KeyArtCanvas cW={cW} cH={cH} safe={safe} palette={palette} />
    </div>
  );
}

function SlideElements({
  slide,
  device,
  orientation,
  theme,
  locale,
  editable,
  edit,
  selectedElementId,
  previewScale,
  hideEmpty,
  screenX,
  boundsW,
  boundsH,
  allowCrossScreen,
  deck,
}: {
  slide: Slide;
  device: Device;
  orientation: Orientation;
  theme: Theme;
  locale: string;
  editable?: boolean;
  edit?: EditHandlers;
  selectedElementId: ElementId | null;
  previewScale: number;
  hideEmpty?: boolean;
  screenX: number;
  boundsW: number;
  boundsH: number;
  allowCrossScreen: boolean;
  /** The slides typeset together (one headline size per deck and locale). */
  deck?: Slide[];
}) {
  useMeasuredHeadlines();
  const screenshot = resolveScreenshot(slide.screenshot, locale);
  const screenshotSecondary = resolveScreenshot(slide.screenshotSecondary, locale);
  const screenshotTertiary = resolveScreenshot(slide.screenshotTertiary, locale);
  const screenshotSplit = resolveScreenshot(slide.screenshotSplit, locale);
  const { cW, cH, Frame, frameAspect, secondary, defaults } = getSlideGeometry(
    slide,
    device,
    orientation,
    locale,
    deck,
  );
  const inverted = !!slide.inverted;
  const captionRect = rectFor("caption", slide, defaults);
  const deviceRect = rectFor("device", slide, defaults);
  const secondaryRect = rectFor("deviceSecondary", slide, defaults);
  const tertiaryRect = rectFor("deviceTertiary", slide, defaults);

  function toGlobal(rect: Rect): Rect {
    return { ...rect, x: rect.x + screenX };
  }

  function toLocal(t: ElementTransform): ElementTransform {
    return { ...t, x: t.x - screenX };
  }

  function renderCaption() {
    if (!captionRect) return null;
    const saved = slide.transforms?.caption;
    const rotation = saved?.rotation ?? 0;
    const zIndex = saved?.zIndex ?? 4;
    const inner = (
      <Caption
        cW={cW}
        cH={cH}
        slide={slide}
        theme={theme}
        locale={locale}
        editable={editable}
        edit={edit}
        align={captionRect.align || "center"}
        fontPx={captionRect.fontPx}
        showLabel={captionRect.showLabel ?? true}
        shrink={captionRect.shrink}
        inverted={inverted}
        onFocus={() => edit?.onSelectElement?.("caption")}
      />
    );
    return (
      <Movable
        rect={toGlobal(captionRect)}
        boundsW={boundsW}
        boundsH={boundsH}
        editable={editable}
        previewScale={previewScale}
        rotation={rotation}
        onChange={(t) =>
          edit?.onElementChange?.(
            "caption",
            toLocal({
              ...t,
              rotation: t.rotation ?? rotation,
              zIndex: t.zIndex ?? zIndex,
            }),
          )
        }
        zIndex={zIndex}
        selected={selectedElementId === "caption"}
        onSelect={() => edit?.onSelectElement?.("caption")}
        allowOverflow={allowCrossScreen}
      >
        <div style={{ width: "100%", height: "100%", display: "flex", alignItems: "flex-start" }}>
          {inner}
        </div>
      </Movable>
    );
  }

  function renderDevice(
    id: "device" | "deviceSecondary" | "deviceTertiary",
    rect: Rect,
    src: string,
    extraStyle?: React.CSSProperties,
    splitSrc?: string,
  ) {
    const saved = slide.transforms?.[id];
    const rotation = saved?.rotation ?? 0;
    const zIndex = saved?.zIndex ?? defaultElementZ(id);
    const SecondaryFrame = id === "deviceSecondary" ? secondary?.Comp : undefined;
    const SecondaryComp = SecondaryFrame ?? Frame;
    const aspect = id === "deviceSecondary" && secondary ? secondary.aspect : frameAspect;
    return (
      <Movable
        rect={toGlobal(rect)}
        boundsW={boundsW}
        boundsH={boundsH}
        editable={editable}
        previewScale={previewScale}
        rotation={rotation}
        onChange={(t) =>
          edit?.onElementChange?.(
            id,
            toLocal({
              ...t,
              rotation: t.rotation ?? rotation,
              zIndex: t.zIndex ?? zIndex,
            }),
          )
        }
        lockAspectRatio={aspect}
        zIndex={zIndex}
        allowOverflow
        selected={selectedElementId === id}
        onSelect={() => edit?.onSelectElement?.(id)}
      >
        <SecondaryComp
          src={src}
          splitSrc={splitSrc || undefined}
          hideEmpty={hideEmpty}
          style={{ width: "100%", height: "100%", ...extraStyle }}
        />
      </Movable>
    );
  }

  function renderTextElement(textElement: TextElement, index: number) {
    const elementId = toTextElementId(textElement.id);
    const rect = textElement.transform;
    const rotation = rect.rotation ?? 0;
    const zIndex = rect.zIndex ?? 5 + index;
    const textColor = textElement.color || (inverted ? theme.fgAlt : theme.fg);
    return (
      <Movable
        key={textElement.id}
        rect={toGlobal(rect)}
        boundsW={boundsW}
        boundsH={boundsH}
        editable={editable}
        previewScale={previewScale}
        rotation={rotation}
        onChange={(t) =>
          edit?.onElementChange?.(
            elementId,
            toLocal({
              ...t,
              rotation: t.rotation ?? rotation,
              zIndex: t.zIndex ?? zIndex,
            }),
          )
        }
        zIndex={zIndex}
        selected={selectedElementId === elementId}
        onSelect={() => edit?.onSelectElement?.(elementId)}
        allowOverflow={allowCrossScreen}
      >
        <div
          style={{
            width: "100%",
            height: "100%",
            display: "flex",
            alignItems: "center",
            justifyContent:
              textElement.align === "right"
                ? "flex-end"
                : textElement.align === "left"
                  ? "flex-start"
                  : "center",
            padding: `${Math.min(cW, cH) * 0.012}px`,
          }}
        >
          <EditableText
            value={pickText(textElement.text, locale)}
            editable={editable}
            multiline
            onChange={(value) => edit?.onTextElementTextChange?.(textElement.id, value)}
            onFocus={() => edit?.onSelectElement?.(elementId)}
            placeholder="Text"
            style={{
              width: "100%",
              color: textColor,
              fontSize: textElement.fontSize ?? Math.min(cW, cH) * 0.06,
              fontWeight: textElement.fontWeight ?? 700,
              lineHeight: 1.05,
              textAlign: textElement.align ?? "center",
              textShadow: inverted ? "0 2px 18px rgba(0,0,0,0.22)" : "0 2px 18px rgba(255,255,255,0.2)",
            }}
          />
        </div>
      </Movable>
    );
  }

  return (
    <>
      {tertiaryRect &&
        renderDevice("deviceTertiary", tertiaryRect, screenshotTertiary || screenshot, {
          opacity: 0.82,
        })}
      {secondaryRect &&
        renderDevice("deviceSecondary", secondaryRect, screenshotSecondary || screenshot, { opacity: 0.85 })}
      {deviceRect &&
        renderDevice(
          "device",
          deviceRect,
          screenshot,
          undefined,
          slide.layout === "caption-top-bleed" ? screenshotSplit : undefined,
        )}
      {renderCaption()}
      {(slide.textElements || []).map(renderTextElement)}
    </>
  );
}

// ---------- Movable wrapper ----------

// Fraction of an element's width/height that must remain inside the canvas
// when overflow is allowed. Keeps a graspable handle visible so the user can
// always drag the element back onto the canvas.
const MIN_VISIBLE_FRAC = 0.1;

function clampRect(
  r: { x: number; y: number; width: number; height: number },
  boundsW: number,
  boundsH: number,
  allowOverflow = false,
) {
  if (allowOverflow) {
    const width = r.width;
    const height = r.height;
    const minVisX = Math.max(8, width * MIN_VISIBLE_FRAC);
    const minVisY = Math.max(8, height * MIN_VISIBLE_FRAC);
    const x = Math.max(-(width - minVisX), Math.min(r.x, boundsW - minVisX));
    const y = Math.max(-(height - minVisY), Math.min(r.y, boundsH - minVisY));
    return { x, y, width, height };
  }
  const width = Math.min(r.width, boundsW);
  const height = Math.min(r.height, boundsH);
  const x = Math.max(0, Math.min(r.x, boundsW - width));
  const y = Math.max(0, Math.min(r.y, boundsH - height));
  return { x, y, width, height };
}

function Movable({
  rect,
  boundsW,
  boundsH,
  editable,
  previewScale,
  onChange,
  children,
  lockAspectRatio,
  zIndex,
  rotation = 0,
  allowOverflow = false,
  selected = false,
  onSelect,
}: {
  rect: Rect;
  boundsW: number;
  boundsH: number;
  editable?: boolean;
  previewScale: number;
  onChange: (t: ElementTransform) => void;
  children: React.ReactNode;
  lockAspectRatio?: number | boolean;
  zIndex?: number;
  rotation?: number;
  allowOverflow?: boolean;
  selected?: boolean;
  onSelect?: () => void;
}) {
  const rotationRef = React.useRef(rotation);
  React.useEffect(() => {
    rotationRef.current = rotation;
  }, [rotation]);

  function startRotate(e: React.PointerEvent<HTMLButtonElement>) {
    e.preventDefault();
    e.stopPropagation();
    onSelect?.();

    const root = e.currentTarget.closest(".rnd-editable") as HTMLElement | null;
    if (!root) return;
    const box = root.getBoundingClientRect();
    const centerX = box.left + box.width / 2;
    const centerY = box.top + box.height / 2;
    const startAngle = pointerAngle(e.clientX, e.clientY, centerX, centerY);
    const startRotation = rotationRef.current;

    const handleMove = (event: PointerEvent) => {
      event.preventDefault();
      const nextRotation = normalizeRotation(
        startRotation + pointerAngle(event.clientX, event.clientY, centerX, centerY) - startAngle,
      );
      rotationRef.current = nextRotation;
      onChange({
        x: display.x,
        y: display.y,
        width: display.width,
        height: display.height,
        rotation: nextRotation,
        zIndex,
      });
    };
    const stopRotate = () => {
      window.removeEventListener("pointermove", handleMove);
      window.removeEventListener("pointerup", stopRotate);
      window.removeEventListener("pointercancel", stopRotate);
    };

    window.addEventListener("pointermove", handleMove, { passive: false });
    window.addEventListener("pointerup", stopRotate, { once: true });
    window.addEventListener("pointercancel", stopRotate, { once: true });
  }

  // Rotation lives on the inner wrapper so the Rnd's axis-aligned rect remains
  // the authoritative bounding box for drag/resize math. A bare mousedown
  // listener (no stopPropagation — that would prevent react-rnd from starting
  // a drag) marks the element as the current selection.
  const rotated = (
    <div
      onMouseDown={() => {
        if (editable) onSelect?.();
      }}
      style={{
        width: "100%",
        height: "100%",
        transform: rotation ? `rotate(${rotation}deg)` : undefined,
        transformOrigin: "center center",
      }}
    >
      {children}
    </div>
  );

  // Non-editable (export/thumb) path: plain absolute-positioned div, no Rnd.
  if (!editable) {
    return (
      <div
        style={{
          position: "absolute",
          left: rect.x,
          top: rect.y,
          width: rect.width,
          height: rect.height,
          zIndex,
        }}
      >
        {rotated}
      </div>
    );
  }

  const display = clampRect(rect, boundsW, boundsH, allowOverflow);
  const controlScale = Math.max(0.05, previewScale);

  return (
    <Rnd
      bounds={allowOverflow ? undefined : "parent"}
      scale={previewScale}
      lockAspectRatio={lockAspectRatio}
      position={{ x: display.x, y: display.y }}
      size={{ width: display.width, height: display.height }}
      onDragStart={() => onSelect?.()}
      onResizeStart={() => onSelect?.()}
      onDragStop={(_e, d) => {
        const next = clampRect(
          { x: d.x, y: d.y, width: display.width, height: display.height },
          boundsW,
          boundsH,
          allowOverflow,
        );
        onChange({ ...next, rotation, zIndex });
      }}
      onResizeStop={(_e, _dir, ref, _delta, position) => {
        const next = clampRect(
          {
            x: position.x,
            y: position.y,
            width: parseFloat(ref.style.width),
            height: parseFloat(ref.style.height),
          },
          boundsW,
          boundsH,
          allowOverflow,
        );
        onChange({ ...next, rotation, zIndex });
      }}
      style={{ zIndex }}
      resizeHandleStyles={handleStyle}
      className={selected ? "rnd-editable rnd-selected" : "rnd-editable"}
    >
      {rotated}
      <button
        type="button"
        className="rnd-rotate-handle"
        style={{
          right: -14 / controlScale,
          top: -14 / controlScale,
          width: 28 / controlScale,
          height: 28 / controlScale,
        }}
        onPointerDown={startRotate}
        title="Rotate"
        aria-label="Rotate element"
      >
        <RotateCw style={{ width: 14 / controlScale, height: 14 / controlScale }} />
      </button>
    </Rnd>
  );
}

function pointerAngle(x: number, y: number, centerX: number, centerY: number) {
  return (Math.atan2(y - centerY, x - centerX) * 180) / Math.PI;
}

function normalizeRotation(degrees: number) {
  let next = degrees;
  while (next > 180) next -= 360;
  while (next < -180) next += 360;
  return Math.round(next);
}

// Subtle resize handles (visible only on hover via globals.css).
const handleSize = 14;
const handleStyle: Record<string, React.CSSProperties> = {
  top: { height: handleSize },
  right: { width: handleSize },
  bottom: { height: handleSize },
  left: { width: handleSize },
  topRight: { width: handleSize, height: handleSize },
  bottomRight: { width: handleSize, height: handleSize },
  bottomLeft: { width: handleSize, height: handleSize },
  topLeft: { width: handleSize, height: handleSize },
};
