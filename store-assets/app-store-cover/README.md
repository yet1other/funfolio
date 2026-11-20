# Funfolio 2.5.0 store cover art

Creative assets for manual upload to App Store Connect, plus the Google Play
feature graphic, exported in English from the screenshot editor
(`store-assets/screenshot-editor`, the `store-header`, `store-universal`,
`store-search` and `feature-graphic` decks). `light/` is the Pressed Paper
proposal; `dark/` is the same art with `inverted` (true black, Ivory ink).
Choose one set; do not mix them.

The art has no text: Apple overlays its own title and copy. One set therefore
serves every locale.

Every file is an RGB PNG with no alpha channel and an embedded sRGB profile,
at the exact pixel size below. The key art (domino, folded backgammon point,
chess pawn and three marked tiles) lies inside the safe area; outside it there
are only the thin margin rulers.

| File | App Store Connect slot | Size | Safe area (x, y, w × h) |
|---|---|---|---|
| `app-store-header-3840x1646.png` | Product page header (21:9) | 3840 × 1646 | 1097, 493, 1646 × 661 |
| `app-store-universal-5244x2950.png` | Universal: header, search and featuring (16:9) | 5244 × 2950 | Apple lists 1921, 660, 1402 × 962; the art keeps to 1921, 994, 1402 × 628 |
| `app-store-search-3840x2560.png` | Search results (3:2) | 3840 × 2560 | 836, 765, 2168 × 1030 |
| `app-store-search-1920x1280.png` | Search results (3:2), smaller size | 1920 × 1280 | 418, 383, 1084 × 515 |
| `play/play-feature-graphic-light-1024x500.png` | Google Play feature graphic | 1024 × 500 | Icon and name in the left third, art in the right third, centre clear |
| `play/play-feature-graphic-dark-1024x500.png` | Google Play feature graphic (dark) | 1024 × 500 | As above |
| `play/play-app-icon-512.png` | Google Play app icon | 512 × 512 | Full square, opaque 32-bit RGBA; Play applies the mask. Made from `app/icon-source` |

**Check the universal safe area in App Store Connect before you upload.** The
listed y offset of 660 is not centred in the 2950 px height. The art stays in
the overlap with a centred reading (y 994 to 1622), so it fits either one, but
confirm the overlay in App Store Connect's preview.

To regenerate: build and start the editor, run `bun run export:ci` for the
creative devices, and for `dark/` set `inverted: true` on those slides in a
temporary copy of `app-store-screenshots.json` (the committed project keeps
them light).
