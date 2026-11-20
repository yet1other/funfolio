"""Writes the Funfolio "game F" icon sources: SVG layers and Android VectorDrawables.

Geometry is drawn on a 1024 artboard and scaled by S about the centre so the
art stays inside the Android 66/108 dp safe circle.
"""
import os, sys

ROOT = sys.argv[1]
S = 0.9
C = 512.0

INK = "#141413"
IVORY = "#FAF9F5"
TERRACOTTA = "#C96442"


def p(v):
    return round(C + S * (v - C), 2)


def r(v):
    return round(S * v, 2)


def fmt(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return s


def rrect(x, y, w, h, rad):
    x0, y0, x1, y1, k = p(x), p(y), p(x + w), p(y + h), r(rad)
    f = fmt
    return (f"M{f(x0 + k)} {f(y0)}H{f(x1 - k)}A{f(k)} {f(k)} 0 0 1 {f(x1)} {f(y0 + k)}"
            f"V{f(y1 - k)}A{f(k)} {f(k)} 0 0 1 {f(x1 - k)} {f(y1)}"
            f"H{f(x0 + k)}A{f(k)} {f(k)} 0 0 1 {f(x0)} {f(y1 - k)}"
            f"V{f(y0 + k)}A{f(k)} {f(k)} 0 0 1 {f(x0 + k)} {f(y0)}Z")


def circle(cx, cy, rad):
    x, y, k = p(cx), p(cy), r(rad)
    f = fmt
    return (f"M{f(x - k)} {f(y)}A{f(k)} {f(k)} 0 1 0 {f(x + k)} {f(y)}"
            f"A{f(k)} {f(k)} 0 1 0 {f(x - k)} {f(y)}Z")


def poly(*pts):
    f = fmt
    head = f"M{f(p(pts[0][0]))} {f(p(pts[0][1]))}"
    return head + "".join(f"L{f(p(a))} {f(p(b))}" for a, b in pts[1:]) + "Z"


def notched_tile(x, y, w, h, rad, notch):
    f = fmt
    x0, y0, x1, y1, k, n = p(x), p(y), p(x + w), p(y + h), r(rad), r(notch)
    return (f"M{f(x0 + k)} {f(y0)}H{f(x1 - n)}L{f(x1)} {f(y0 + n)}"
            f"V{f(y1 - k)}A{f(k)} {f(k)} 0 0 1 {f(x1 - k)} {f(y1)}"
            f"H{f(x0 + k)}A{f(k)} {f(k)} 0 0 1 {f(x0)} {f(y1 - k)}"
            f"V{f(y0 + k)}A{f(k)} {f(k)} 0 0 1 {f(x0 + k)} {f(y0)}Z")


T = 150   # tile size
RAD = 20  # tile corner radius

# Tiles of the F (unscaled origin of each tile).
tiles = {
    "pawn": (265, 265),
    "pips": (437, 265),
    "notch": (609, 265),
    "point": (265, 437),
    "piece": (437, 437),
    "blocks": (265, 609),
}

marks = {
    "pawn": [circle(340, 308, 19), poly((326, 334), (354, 334), (367, 362), (313, 362)),
             rrect(304, 366, 72, 14, 7)],
    "pips": [circle(478, 306, 13), circle(512, 340, 13), circle(546, 374, 13)],
    "notch": [],
    "point": [poly((300, 472), (380, 472), (340, 552))],
    "blocks": [rrect(303, 647, 33, 33, 6), rrect(344, 647, 33, 33, 6),
               rrect(303, 688, 33, 33, 6), rrect(344, 688, 33, 33, 6)],
}


def tile_path(name):
    x, y = tiles[name]
    if name == "notch":
        return notched_tile(x, y, T, T, RAD, 50)
    return rrect(x, y, T, T, RAD)


# Ivory tiles with the game marks cut out (even-odd).
ivory_tiles = "".join(tile_path(n) + "".join(marks[n]) for n in ["pawn", "pips", "notch", "point", "blocks"])
piece_tile = tile_path("piece")
checker = circle(512, 512, 42) + circle(512, 512, 26) + circle(512, 512, 18)
# Monochrome glyph: every tile, marks cut out, the checker as a ring.
mono = ivory_tiles + piece_tile + checker

SVG_HEAD = '<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">\n'


def svg(body, comment):
    return f'{SVG_HEAD}  <!-- {comment} -->\n{body}</svg>\n'


def spath(d, fill):
    return f'  <path fill="{fill}" fill-rule="evenodd" d="{d}"/>\n'


def write(rel, text):
    path = os.path.join(ROOT, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        fh.write(text)


src = "app/icon-source"
write(f"{src}/background.svg", svg(f'  <rect width="1024" height="1024" fill="{INK}"/>\n',
                                   "Background layer: NearBlack, full bleed"))
write(f"{src}/foreground.svg", svg(spath(ivory_tiles, IVORY) + spath(piece_tile, TERRACOTTA) + spath(checker, IVORY),
                                   "Foreground layer: the F of paper tiles with game marks, Terracotta piece and checker"))
write(f"{src}/monochrome.svg", svg(spath(mono, "#000000"),
                                   "Monochrome glyph: one colour, marks cut out (Android themed icon)"))
write(f"{src}/layers/01-tiles.svg", svg(spath(ivory_tiles, IVORY), "Icon Composer layer 1: Ivory tiles, marks cut out"))
write(f"{src}/layers/02-piece.svg", svg(spath(piece_tile, TERRACOTTA), "Icon Composer layer 2: Terracotta piece tile"))
write(f"{src}/layers/03-checker.svg", svg(spath(checker, IVORY), "Icon Composer layer 3: Ivory checker with a ring"))


def vd(paths, comment):
    out = ['<?xml version="1.0" encoding="utf-8"?>',
           f'<!-- {comment} Generated from app/icon-source; see its README. -->',
           '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
           '    android:width="108dp"', '    android:height="108dp"',
           '    android:viewportWidth="1024"', '    android:viewportHeight="1024">']
    for d, fill in paths:
        out += ['    <path', f'        android:fillColor="{fill}"', '        android:fillType="evenOdd"',
                f'        android:pathData="{d}" />']
    out.append('</vector>')
    return "\n".join(out) + "\n"


res = "app/androidApp/src/main/res"
write(f"{res}/drawable/ic_launcher_foreground.xml",
      vd([(ivory_tiles, IVORY), (piece_tile, TERRACOTTA), (checker, IVORY)], "Adaptive icon foreground."))
write(f"{res}/drawable/ic_launcher_monochrome.xml",
      vd([(mono, "#FF000000")], "Themed icon monochrome layer."))
write(f"{res}/drawable/ic_launcher_background.xml",
      vd([("M0 0H1024V1024H0Z", INK)], "Adaptive icon background: NearBlack."))
print("ok")
