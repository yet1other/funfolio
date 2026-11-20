# Release 2.5.0: the agent prompts

Release 2.5.0 ships these changes since v2.1.0:

- four new games: Chess, Checkers, Backgammon and Dominoes;
- the Pressed Paper redesign of the app and every game;
- support for iPhone Duo and Android foldables (book and tabletop
  postures).

Give each prompt to a different agent, in this order:

| Step | Prompt | Output | Starts after |
|---|---|---|---|
| 1 | [01-translation.md](01-translation.md) | Branch `feat/release-2.5.0-l10n`: in-app strings, store text, the 2.5.0 release notes and a glossary | — |
| 2 | [02-store-screenshots.md](02-store-screenshots.md) | Branch `feat/release-2.5.0-store-art`: new screenshots (iPhone, iPad, iPhone Duo, Android phone, Android foldable), the App Store header and featuring art, and the Play feature graphic | Step 1 merged, and the owner's work in progress in `store-assets/` committed |
| 3 | [03-store-art-layout-fix.md](03-store-art-layout-fix.md) | The same branch: the slide layout made to match the approved design canvas | Step 2 delivered; the owner found that the layout did not match |
| 4 | [04-store-art-type-and-split.md](04-store-art-type-and-split.md) | The same branch: headline type as on the canvas, and slide 7 as one split screen | Step 3 delivered; replaces step 3's one-screen-height rule |
| 5 | [05-store-art-iphone-ipad.md](05-store-art-iphone-ipad.md) | The same branch: the iPhone and iPad captures, then removal of the agents' simulators and screenshots | Step 4 delivered |
| 6 | [06-app-icon.md](06-app-icon.md) | Three icon concepts, then branch `feat/app-icon-2.5.0`: the new app icon for iOS (Icon Composer) and Android (adaptive, themed, legacy), the Play icon and the refreshed feature graphic | Any time; stage 2 starts after the owner chooses a concept |
| 7 | [07-release.md](07-release.md) | The release: version 2.5.0, local verification, push, CI, store listing drafts, the `v2.5.0` tag (Play internal, TestFlight) and the owner's manual checklist | Every earlier step merged, and the owner's confirmations in its section 3 |
| 8 | [08-android-foldable.md](08-android-foldable.md) | Branch `feat/play-foldable-screenshots`: the Play foldable set (inner 1:1, inner 4:3, outer 10:16) for every locale, rendered in CI and packaged as one artifact for manual upload, because the Play API has no foldable image type | Step 7 done |

## Before step 2

The owner has uncommitted work in `store-assets/screenshot-editor/` and
`tools/store_screenshots/` (the iPhone Duo decks, the Duo bezels, the
export contract and the listing tools). Three of these files are staged.
An agent in a worktree sees only committed files. Commit this work first,
so that the designer builds on it and does not make it again.
