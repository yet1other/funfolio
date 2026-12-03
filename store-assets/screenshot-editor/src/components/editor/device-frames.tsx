"use client";
import * as React from "react";
import { DUO_BEZELS, PHONE_SCREEN, type BezelGeometry } from "@/lib/constants";
import { img } from "@/lib/image-cache";

export type DuoDisplay = "duo-outer" | "duo-outer-landscape" | "duo-inner" | "duo-inner-landscape";

type FrameProps = {
  src: string;
  alt?: string;
  style?: React.CSSProperties;
  /** When true, hide EmptySlot placeholder (so it doesn't bake into exports). */
  hideEmpty?: boolean;
  /**
   * A second capture of the same screen: the right half of the screen shows
   * the right half of this image, the left half keeps `src`. Slot 7 splits
   * the light and the dark 2048 capture down the middle of one screen.
   */
  splitSrc?: string;
};

// The right half of a split screen, drawn over the full-screen capture with
// the same fit, so both halves line up at one straight vertical edge.
function SplitHalf({ src, objectFit }: { src?: string; objectFit: "cover" | "contain" }) {
  const resolved = src ? img(src) : "";
  if (!resolved) return null;
  return (
    <img
      src={resolved}
      alt=""
      data-screen-split="right"
      style={{
        position: "absolute",
        inset: 0,
        display: "block",
        width: "100%",
        height: "100%",
        objectFit,
        objectPosition: "top",
        clipPath: "inset(0 0 0 50%)",
      }}
      draggable={false}
    />
  );
}

// iPhone — uses pre-measured mockup.png overlay
export function Phone({ src, alt = "", style, hideEmpty, splitSrc }: FrameProps) {
  const resolved = img(src);
  return (
    <div style={{ position: "relative", aspectRatio: "1022 / 2082", ...style }}>
      <img
        src={img("/mockup.png")}
        alt=""
        style={{ display: "block", width: "100%", height: "100%" }}
        draggable={false}
      />
      <div
        style={{
          position: "absolute",
          zIndex: 10,
          overflow: "hidden",
          left: `${PHONE_SCREEN.L}%`,
          top: `${PHONE_SCREEN.T}%`,
          width: `${PHONE_SCREEN.W}%`,
          height: `${PHONE_SCREEN.H}%`,
          borderRadius: `${PHONE_SCREEN.RX}% / ${PHONE_SCREEN.RY}%`,
          background: "#111",
        }}
      >
        {resolved ? (
          <>
            <img
              src={resolved}
              alt={alt}
              style={{ display: "block", width: "100%", height: "100%", objectFit: "cover", objectPosition: "top" }}
              draggable={false}
            />
            <SplitHalf src={splitSrc} objectFit="cover" />
          </>
        ) : hideEmpty ? null : (
          <EmptySlot />
        )}
      </div>
    </div>
  );
}

export function AndroidPhone({ src, alt = "", style, hideEmpty, splitSrc }: FrameProps) {
  const resolved = img(src);
  return (
    <div
      data-device-shell="camera-free"
      style={{ position: "relative", aspectRatio: "9 / 19.5", ...style }}
    >
      <div
        style={{
          width: "100%",
          height: "100%",
          borderRadius: "7% / 3.25%",
          background: "#202023",
          boxShadow: "inset 0 0 0 1px rgba(255,255,255,0.1), 0 8px 40px rgba(0,0,0,0.48)",
          position: "relative",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            position: "absolute",
            left: "1.8%",
            top: "1.1%",
            width: "96.4%",
            height: "97.8%",
            borderRadius: "5.6% / 2.65%",
            overflow: "hidden",
            background: "#000",
          }}
        >
          {resolved ? (
            <>
              <img
                src={resolved}
                alt={alt}
                style={{ display: "block", width: "100%", height: "100%", objectFit: "cover", objectPosition: "top" }}
                draggable={false}
              />
              <SplitHalf src={splitSrc} objectFit="cover" />
            </>
          ) : hideEmpty ? null : (
            <EmptySlot />
          )}
        </div>
      </div>
    </div>
  );
}

export function AndroidTabletP({ src, alt = "", style, hideEmpty }: FrameProps) {
  const resolved = img(src);
  return (
    <div style={{ position: "relative", aspectRatio: "5 / 8", ...style }}>
      <div
        style={{
          width: "100%",
          height: "100%",
          borderRadius: "4.5% / 2.8%",
          background: "linear-gradient(160deg, #2a2a2e 0%, #18181b 100%)",
          boxShadow: "inset 0 0 0 1px rgba(255,255,255,0.08), 0 8px 48px rgba(0,0,0,0.6)",
          position: "relative",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            position: "absolute",
            top: "1.2%",
            left: "50%",
            transform: "translateX(-50%)",
            width: "1.4%",
            height: "0.88%",
            borderRadius: "50%",
            background: "#0d0d0f",
            zIndex: 20,
          }}
        />
        <div
          style={{
            position: "absolute",
            left: "3.5%",
            top: "2.2%",
            width: "93%",
            height: "95.6%",
            borderRadius: "2.5% / 1.6%",
            overflow: "hidden",
            background: "#000",
          }}
        >
          {resolved ? (
            <img
              src={resolved}
              alt={alt}
              style={{ display: "block", width: "100%", height: "100%", objectFit: "cover", objectPosition: "top" }}
              draggable={false}
            />
          ) : hideEmpty ? null : (
            <EmptySlot />
          )}
        </div>
      </div>
    </div>
  );
}

export function AndroidTabletL({ src, alt = "", style, hideEmpty }: FrameProps) {
  const resolved = img(src);
  return (
    <div style={{ position: "relative", aspectRatio: "8 / 5", ...style }}>
      <div
        style={{
          width: "100%",
          height: "100%",
          borderRadius: "2.8% / 4.5%",
          background: "linear-gradient(160deg, #2a2a2e 0%, #18181b 100%)",
          boxShadow: "inset 0 0 0 1px rgba(255,255,255,0.08), 0 8px 48px rgba(0,0,0,0.6)",
          position: "relative",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            position: "absolute",
            left: "1.2%",
            top: "50%",
            transform: "translateY(-50%)",
            width: "0.88%",
            height: "1.4%",
            borderRadius: "50%",
            background: "#0d0d0f",
            zIndex: 20,
          }}
        />
        <div
          style={{
            position: "absolute",
            left: "2.2%",
            top: "3.5%",
            width: "95.6%",
            height: "93%",
            borderRadius: "1.6% / 2.5%",
            overflow: "hidden",
            background: "#000",
          }}
        >
          {resolved ? (
            <img
              src={resolved}
              alt={alt}
              style={{ display: "block", width: "100%", height: "100%", objectFit: "cover", objectPosition: "top" }}
              draggable={false}
            />
          ) : hideEmpty ? null : (
            <EmptySlot />
          )}
        </div>
      </div>
    </div>
  );
}

export function IPad({ src, alt = "", style, hideEmpty, splitSrc }: FrameProps) {
  const resolved = img(src);
  return (
    <div style={{ position: "relative", aspectRatio: "770 / 1000", ...style }}>
      <div
        style={{
          width: "100%",
          height: "100%",
          borderRadius: "5% / 3.6%",
          background: "linear-gradient(180deg, #2C2C2E 0%, #1C1C1E 100%)",
          position: "relative",
          overflow: "hidden",
          boxShadow: "inset 0 0 0 1px rgba(255,255,255,0.1), 0 8px 40px rgba(0,0,0,0.6)",
        }}
      >
        <div
          style={{
            position: "absolute",
            top: "1.2%",
            left: "50%",
            transform: "translateX(-50%)",
            width: "0.9%",
            height: "0.65%",
            borderRadius: "50%",
            background: "#111113",
            zIndex: 20,
          }}
        />
        <div
          style={{
            position: "absolute",
            left: "4%",
            top: "2.8%",
            width: "92%",
            height: "94.4%",
            borderRadius: "2.2% / 1.6%",
            overflow: "hidden",
            background: "#000",
          }}
        >
          {resolved ? (
            <>
              <img
                src={resolved}
                alt={alt}
                style={{ display: "block", width: "100%", height: "100%", objectFit: "cover", objectPosition: "top" }}
                draggable={false}
              />
              <SplitHalf src={splitSrc} objectFit="cover" />
            </>
          ) : hideEmpty ? null : (
            <EmptySlot />
          )}
        </div>
      </div>
    </div>
  );
}

function EmptySlot() {
  return (
    <div
      style={{
        width: "100%",
        height: "100%",
        display: "flex",
        alignItems: "center",
        justifyContent: "center",
        color: "rgba(255,255,255,0.4)",
        fontSize: "min(2vw, 14px)",
        background: "linear-gradient(135deg, #1a1a1a 0%, #0a0a0a 100%)",
        textAlign: "center",
        padding: "4%",
      }}
    >
      Drop a screenshot here
    </div>
  );
}

// ---------- iPhone Duo (Apple's own bezels) ----------

// Draws the capture inside Apple's bezel cutout. Captures that are not the
// exact size of the cutout are letterboxed, never cropped or stretched: a
// capture from another Duo display or iPhone must stay readable.
function DuoBezel({
  display,
  src,
  alt = "",
  style,
  hideEmpty,
}: FrameProps & { display: DuoDisplay }) {
  const key = display.endsWith("-landscape") ? display : `${display}-portrait`;
  const bezel = DUO_BEZELS[key];
  return <BezelShell bezel={bezel} src={src} alt={alt} style={style} hideEmpty={hideEmpty} />;
}

export function DuoOuter({ src, alt = "", style, hideEmpty }: FrameProps) {
  return <DuoBezel display="duo-outer" src={src} alt={alt} style={style} hideEmpty={hideEmpty} />;
}

export function DuoOuterLandscape({ src, alt = "", style, hideEmpty }: FrameProps) {
  return <DuoBezel display="duo-outer-landscape" src={src} alt={alt} style={style} hideEmpty={hideEmpty} />;
}

export function DuoInner({ src, alt = "", style, hideEmpty }: FrameProps) {
  return <DuoBezel display="duo-inner" src={src} alt={alt} style={style} hideEmpty={hideEmpty} />;
}

export function DuoInnerLandscape({ src, alt = "", style, hideEmpty }: FrameProps) {
  return <DuoBezel display="duo-inner-landscape" src={src} alt={alt} style={style} hideEmpty={hideEmpty} />;
}

export function BezelShell({
  bezel,
  src,
  alt = "",
  style,
  hideEmpty,
}: {
  bezel: BezelGeometry;
  src: string;
  alt?: string;
  style?: React.CSSProperties;
  hideEmpty?: boolean;
}) {
  const resolved = img(src);
  const { L, T, W, H } = bezel.screen;
  const { rect, radii } = bezel;
  // Percent radii relative to the cutout div's own width/height (CSS uses two
  // different bases), so the corners survive every export scale exactly.
  const pct = (r: number, base: number) => (r / base) * 100;
  const rx = radii.map((r) => pct(r, rect.w));
  const ry = radii.map((r) => pct(r, rect.h));
  const radius = `${rx[0]}% ${rx[1]}% ${rx[2]}% ${rx[3]}% / ${ry[0]}% ${ry[1]}% ${ry[2]}% ${ry[3]}%`;
  return (
    <div style={{ position: "relative", aspectRatio: `${bezel.aspect}`, ...style }}>
      <img
        src={img(bezel.file)}
        alt=""
        style={{ display: "block", width: "100%", height: "100%" }}
        draggable={false}
      />
      <div
        style={{
          position: "absolute",
          zIndex: 10,
          overflow: "hidden",
          left: `${L}%`,
          top: `${T}%`,
          width: `${W}%`,
          height: `${H}%`,
          background: "#111",
          borderRadius: radius,
        }}
      >
        {resolved ? (
          <img
            src={resolved}
            alt={alt}
            style={{ display: "block", width: "100%", height: "100%", objectFit: "contain" }}
            draggable={false}
          />
        ) : hideEmpty ? (
          <div style={{ width: "100%", height: "100%", background: "#111" }} />
        ) : (
          <EmptySlot />
        )}
      </div>
    </div>
  );
}

// The secondary element of a "Folded + open" Duo slide draws the phone's other
// display: on the outer deck it is the open inner display, and on the inner
// deck it is the closed outer display. slide-canvas picks the frame.

// Android foldable displays. An original flat frame (no maker artwork, so no
// licence question): a NearBlack bezel of even width around the display, no
// shadow, as Pressed Paper allows no heavy shadows. Sizes are the captures'.
export const FOLDABLE_SCREENS = {
  inner: { w: 2400, h: 1800, bezel: 56, radius: 64 },
  outer: { w: 1200, h: 1920, bezel: 44, radius: 60 },
  square: { w: 2152, h: 2152, bezel: 56, radius: 64 },
};
type FoldableDisplay = keyof typeof FOLDABLE_SCREENS;

export function foldableAspect(display: FoldableDisplay, portrait = false) {
  const { w, h, bezel } = FOLDABLE_SCREENS[display];
  const fw = (portrait ? h : w) + bezel * 2;
  const fh = (portrait ? w : h) + bezel * 2;
  return fw / fh;
}

function FoldableShell({
  src,
  alt = "",
  style,
  hideEmpty,
  display,
  portrait = false,
}: FrameProps & { display: FoldableDisplay; portrait?: boolean }) {
  const resolved = img(src);
  const { w, h, bezel, radius } = FOLDABLE_SCREENS[display];
  const fw = (portrait ? h : w) + bezel * 2;
  const fh = (portrait ? w : h) + bezel * 2;
  return (
    <div style={{ position: "relative", aspectRatio: `${fw} / ${fh}`, ...style }}>
      <div
        style={{
          position: "absolute",
          inset: 0,
          borderRadius: `${((radius + bezel) / fw) * 100}% / ${((radius + bezel) / fh) * 100}%`,
          background: "#141413",
        }}
      />
      <div
        style={{
          position: "absolute",
          left: `${(bezel / fw) * 100}%`,
          top: `${(bezel / fh) * 100}%`,
          width: `${((fw - bezel * 2) / fw) * 100}%`,
          height: `${((fh - bezel * 2) / fh) * 100}%`,
          borderRadius: `${(radius / (fw - bezel * 2)) * 100}% / ${(radius / (fh - bezel * 2)) * 100}%`,
          overflow: "hidden",
          background: "#000",
        }}
      >
        {resolved ? (
          <img
            src={resolved}
            alt={alt}
            style={{ display: "block", width: "100%", height: "100%", objectFit: "cover" }}
            draggable={false}
          />
        ) : hideEmpty ? null : (
          <EmptySlot />
        )}
      </div>
    </div>
  );
}

export function FoldableOpen(props: FrameProps) {
  return <FoldableShell {...props} display="inner" />;
}

export function FoldableTabletop(props: FrameProps) {
  return <FoldableShell {...props} display="inner" portrait />;
}

export function FoldableOuter(props: FrameProps) {
  return <FoldableShell {...props} display="outer" />;
}

export function FoldableSquare(props: FrameProps) {
  return <FoldableShell {...props} display="square" />;
}
