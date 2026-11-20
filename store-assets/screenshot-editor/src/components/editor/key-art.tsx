import * as React from "react";

// Pressed Paper key art for the App Store creative assets and the Play feature
// graphic. Drawn only from the app's own material: a domino tile, a folded
// backgammon point, a chess pawn and marked paper tiles. No text, no
// screenshots, no glow, blur or shadow.

export type KeyArtPalette = {
  ground: string;
  rule: string;
  ink: string;
  paper: string;
  paperEdge: string;
  accent: string;
  accentFold: string;
  stone: string;
  tileDark: string;
  mark: string;
  markOnDark: string;
};

export const KEY_ART_LIGHT: KeyArtPalette = {
  ground: "#F5F4ED", // Parchment
  rule: "#E8E6DC",
  ink: "#141413", // NearBlack
  paper: "#FAF9F5", // Ivory
  paperEdge: "#141413",
  accent: "#C96442", // Terracotta
  accentFold: "#A9502F",
  stone: "#87867F", // StoneGray
  tileDark: "#141413",
  mark: "rgba(250, 249, 245, 0.55)", // InkMark
  markOnDark: "rgba(250, 249, 245, 0.55)",
};

export const KEY_ART_DARK: KeyArtPalette = {
  ground: "#000000", // true black for OLED, as in the app
  rule: "#1E1E1C",
  ink: "#FAF9F5",
  paper: "#1E1E1C", // dark surfaceContainer
  paperEdge: "#3D3D3A", // edgeLight step
  accent: "#D97757",
  accentFold: "#C96442",
  stone: "#87867F",
  tileDark: "#3D3D3A",
  mark: "rgba(20, 20, 19, 0.45)", // InkMarkDark
  markOnDark: "rgba(250, 249, 245, 0.55)",
};

/** Art coordinates; the group is fitted inside a safe-area rectangle. */
export const KEY_ART_VIEWBOX = { w: 470, h: 220 };

const PAWN =
  "M270 202 L366 202 L358 182 L340 174 C334 146 342 126 354 114 C362 108 364 92 356 82 C366 74 366 56 352 50 C340 44 326 52 326 66 C314 66 308 82 316 92 C304 104 302 124 316 136 C322 150 314 166 300 174 L278 182 Z";

export function KeyArtGroup({ palette, mirrored = false }: { palette: KeyArtPalette; mirrored?: boolean }) {
  const p = palette;
  return (
    <g transform={mirrored ? `translate(${KEY_ART_VIEWBOX.w} 0) scale(-1 1)` : undefined}>
      {/* Domino tile: 1 | 4 */}
      <g transform="rotate(-8 65 110)">
        <rect x="20" y="24" width="90" height="170" rx="10" fill={p.paper} stroke={p.paperEdge} strokeWidth="2" />
        <line x1="28" y1="109" x2="102" y2="109" stroke={p.paperEdge} strokeWidth="2" />
        <circle cx="65" cy="66" r="7" fill={p.ink} />
        <circle cx="46" cy="134" r="6" fill={p.ink} />
        <circle cx="84" cy="134" r="6" fill={p.ink} />
        <circle cx="46" cy="166" r="6" fill={p.ink} />
        <circle cx="84" cy="166" r="6" fill={p.ink} />
      </g>
      {/* Folded backgammon point: two planes of one paper fold */}
      <path d="M150 8 L222 8 L186 214 Z" fill={p.accent} />
      <path d="M186 8 L222 8 L186 214 Z" fill={p.accentFold} />
      {/* Chess pawn */}
      <path d={PAWN} fill={p.ink} />
      {/* Paper tiles with family marks, so colour is never the only signal */}
      <rect x="402" y="24" width="54" height="54" rx="6" fill={p.accent} />
      <circle cx="429" cy="51" r="6" fill={p.mark} />
      <rect x="402" y="84" width="54" height="54" rx="6" fill={p.stone} />
      <rect x="423" y="105" width="12" height="12" fill={p.mark} />
      <rect x="402" y="144" width="54" height="54" rx="6" fill={p.tileDark} />
      <path d="M421 180 L429 160 L437 180 Z" fill={p.markOnDark} />
    </g>
  );
}

export type SafeArea = { x: number; y: number; w: number; h: number };

/**
 * Full-bleed key art: margin rulers (atmosphere only) across the whole canvas,
 * the art fitted and centred inside `safe`.
 */
export function KeyArtCanvas({
  cW,
  cH,
  safe,
  palette,
  mirrored,
  inset = 0.06,
}: {
  cW: number;
  cH: number;
  safe: SafeArea;
  palette: KeyArtPalette;
  mirrored?: boolean;
  inset?: number;
}) {
  const padX = safe.w * inset;
  const padY = safe.h * inset;
  const scale = Math.min(
    (safe.w - padX * 2) / KEY_ART_VIEWBOX.w,
    (safe.h - padY * 2) / KEY_ART_VIEWBOX.h,
  );
  const artW = KEY_ART_VIEWBOX.w * scale;
  const artH = KEY_ART_VIEWBOX.h * scale;
  const tx = safe.x + (safe.w - artW) / 2;
  const ty = safe.y + (safe.h - artH) / 2;
  const ruleStep = cH / 9;
  const stroke = Math.max(1, cH / 549);
  return (
    <svg
      aria-hidden
      width={cW}
      height={cH}
      viewBox={`0 0 ${cW} ${cH}`}
      style={{ position: "absolute", inset: 0, display: "block" }}
    >
      <rect width={cW} height={cH} fill={palette.ground} />
      <g stroke={palette.rule} strokeWidth={stroke}>
        {[1, 2, 7, 8].map((row) => (
          <line key={row} x1={0} y1={ruleStep * row} x2={cW} y2={ruleStep * row} />
        ))}
        <line x1={cW * 0.094} y1={0} x2={cW * 0.094} y2={cH} />
        <line x1={cW * 0.906} y1={0} x2={cW * 0.906} y2={cH} />
      </g>
      <g transform={`translate(${tx} ${ty}) scale(${scale})`}>
        <KeyArtGroup palette={palette} mirrored={mirrored} />
      </g>
    </svg>
  );
}

// Safe areas from App Store Connect's creative assets specifications.
export const CREATIVE_SAFE_AREA: Record<string, SafeArea> = {
  // Product page header, 21:9.
  "store-header": { x: 1097, y: 493, w: 1646, h: 661 },
  // Universal asset, 16:9. The listed rect is x 1921, y 660, 1402 x 962, which
  // is not vertically centred; the art sits in the part shared with the centred
  // reading (y 994) so it stays safe under either.
  "store-universal": { x: 1921, y: 994, w: 1402, h: 628 },
  // Search results at the maximum size, 3:2; scaled for smaller exports.
  "store-search": { x: 836, y: 765, w: 2168, h: 1030 },
};
