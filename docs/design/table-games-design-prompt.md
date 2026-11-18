# Prompt: design four table games for Funfolio

This prompt is written in ASD-STE100 Simplified Technical English: short
sentences, one instruction in each sentence, and active voice.

## 1. Your task

You are the product designer for Funfolio: Offline Games. Design four new
MiniApps:

| Game | MiniApp ID | Resource prefix |
|---|---|---|
| Backgammon | `game.backgammon` | `backgammon_` |
| Dominoes | `game.dominoes` | `dominoes_` |
| Solitaire (Klondike) | `game.solitaire` | `solitaire_` |
| Poker (Texas Hold'em) | `game.poker` | `poker_` |

Make one design canvas that has all four games. Write one design brief for
each game. A developer agent will build each game from your canvas and your
brief, so give exact values. Do not give approximate descriptions.

## 2. Read these files first

Read all of these files before you start to design.

1. `AGENTS.md`. Read the section "Pressed Paper Design System" with
   special care.
2. `docs/design/redesign-implementation-plan.md`.
3. The Pressed Paper tokens and components in `core/uikit/src/commonMain/`:
   - colours: `Color.kt`, `Theme.kt`, `LocalFunfolioColors`;
   - shapes, `NotchShape`, `LocalSpacing` and `MotionTokens`;
   - the components: `PaperIconButton`, `ScoreChip`, `ClaudeBottomSheet`,
     `PaperDialog`, `ResultPanel`, `TutorialOverlayScaffold`;
   - the game kit: `PieceMark`, `PopupPlacer`, `PopupTier`,
     `ParticleField`, `NewBestSequence`, `Squash`.
4. The Chess and Checkers work. It is the nearest model for your task:
   - the canvas sources in
     `docs/miniapp/proposals/game.chess/canvas/` and
     `docs/miniapp/proposals/game.checkers/canvas/`;
   - the briefs `docs/miniapp/proposals/game.chess/brief.md` and
     `docs/miniapp/proposals/game.checkers/brief.md`. Read the
     "Owner overrides" section in each brief. It records the decisions
     that the owner made after review.
5. The audio authoring guide: `docs/miniapp/audio/getting-started.md` and
   `docs/miniapp/audio/sfx-recipes.md`.

## 3. Rules from the owner (do not change these rules)

The owner made these decisions on earlier games. Apply them to all four
games.

### 3.1 Layout

- Show one table on the full screen. Do not design adaptive layouts.
  Do not design layouts for tablets, foldable book posture, tabletop
  posture or iPhone Duo.
- Stack the screen from the top in portrait. Do not centre the content
  vertically. Leave the extra height at the bottom.
- Make the table as large as possible. Keep a side margin of 6 dp.
- Landscape is a fit rule, not a second design. Put the same rows in a
  panel beside the table.
- The host owns the top bar. The host bar has Back on the left and
  Settings on the right. The game can put one centre tab in the host
  bar, for example "Club · level 3". Do not put the level or the mode
  in the game viewport.
- Each phone mockup is 300 × 620 px with a 52 px host bar. Use this size
  for all states.

### 3.2 Marks on the table

- Keep the table calm. The owner rejected busy marks on Chess: arrows,
  two last-move lines, pulsing rings and dashed lines to every target.
- Show the last move with a flat tint on the cells or slots, not with
  arrows. Use Terracotta mixed into the surface colour: about 22% on
  light surfaces and about 30% on dark surfaces.
- Show a legal target with a small solid dot or a thin ring. Do not
  animate it.
- Use a line with an arrowhead only for a hint. The next tap removes the
  hint.
- Use pulse animation only once, for example when the player tries a
  move that is not legal.

### 3.3 Dark mode

- Design every state in light and in dark mode.
- Each mark, piece, card and pip must have a contrast of at least 3:1
  against every surface it can sit on. Text must have at least 4.5:1.
  Write the contrast value for each pair in the brief.
- The dark background is true black. Do not use shadows on true black.
  Show depth with lightness steps and `edgeLight`.

### 3.4 Shared components

- Use the shared components. Do not design a local copy of a shared
  component.
- The result panel is `ResultPanel` with `ResultPanelPlacement.OverBoard`.
  It can have:
  - no score line (`score = null`);
  - a `detail` line;
  - one or two secondary actions in one row.
- A first achievement without a number (for example, "Level 3 beaten")
  uses the stamp-only `NewBestSequence` with `NewBestStampStyle.Outlined`.
- A score that can increase (for example, a Solitaire score) uses the
  count form of `NewBestSequence`.
- The tutorial is wordless and uses `TutorialOverlayScaffold`.
- Sheets use `ClaudeBottomSheet`. Confirmations use `PaperDialog`.
- Reward popups use `PopupPlacer` with a `PopupTier` (S, M, L or XL).
  Only XL can punch the table.

### 3.5 Visual rules

- Use only Pressed Paper tokens, or a named mix of tokens. Do not use a
  new hex colour without a token name.
- Colour must never be the only signal. Every suit, side and piece also
  has a shape or a mark.
- Do not use glow longer than 300 ms. Do not use blur, `RenderEffect`,
  scanlines or vignettes.
- Only two infinite animations exist in the app: the tutorial hint and
  the revive countdown. Do not add a third.
- Each motion has a reduced-motion fallback: instant, or a fade of
  150 ms or less.
- Touch targets are at least 44 × 44 dp. Leave the screen edges free for
  system gestures.

### 3.6 Originality

- Make original art. Do not copy the look of an existing app or product.
  Examples: Microsoft Solitaire, Zynga Poker, the "Backgammon Gold" style
  boards, or any casino brand.
- Do not use real casino names, real currency symbols or photos of
  chips.
- Each game must have one signature element. The signature element must
  agree with the family: the Block Blast margin rulers, the 2048 pip
  rail, the Fruit Merge crease, the Falling Blocks metronome margin, and
  the Chess and Checkers paper pieces. Describe why the element is new.

## 4. The games

For each game, define the v1 scope. Give a recommendation for each open
question. Keep v1 small.

### 4.1 Backgammon

- Standard rules: 15 checkers for each side, 24 points, the bar and
  bear-off. Use doubles. Use the rule that a player must use both dice
  when possible.
- Modes: against the AI (levels 1–5) and two players on one device.
- Recommendation for v1: no doubling cube, no match play. Write it as an
  open question.
- Design these items:
  - the dice and the dice roll;
  - the stacks of checkers on a point, including stacks of more than
    5 (show a count);
  - the bar and the bear-off tray;
  - a blocked roll ("no legal move");
  - undo of a part of a turn.
- The two sides must differ by colour and by a mark.

### 4.2 Dominoes

- Use the double-six set (28 tiles). Use the "Draw" game: a player
  takes from the boneyard when they cannot play. Play to 100 points.
- Modes: against 1 to 3 AI players. Two players on one device are not
  practical with a hidden hand. Write this as an open question.
- Design these items:
  - the hand of tiles;
  - the line of play, and how it turns when it reaches the edge of the
    table;
  - the two open ends;
  - the boneyard;
  - the count of tiles in each opponent's hand;
  - the round result and the match result.
- Pips must be easy to count at the minimum tile size. Use the paper
  tile style of `drawMarkedPiece`. Give the minimum tile size in dp.

### 4.3 Solitaire (Klondike)

- Draw 1 and Draw 3. Use a standard score (Vegas scoring is not in v1).
  Unlimited undo. Auto-complete when all cards face up.
- Each deal must be solvable. Write this rule in the brief: the
  developer will generate only deals that a solver can win.
- Design these items:
  - the card face for all 52 cards, and the card back;
  - the stock, the waste, the four foundations and the seven tableau
    columns;
  - a long tableau column that must fit the screen (show how cards
    overlap);
  - drag and tap-to-move;
  - the hint;
  - auto-complete;
  - the win moment.
- The card face is the most important item. Design it at the minimum
  size and at the normal size.
- Give an option for a four-colour deck in Settings for accessibility.
  Each suit always has its own shape.

### 4.4 Poker (Texas Hold'em)

- One table against AI players. Use No-Limit Texas Hold'em with 2 to 6
  seats. Use play chips only.
- **Important:** this is simulated gambling. Apply these rules:
  - Do not sell chips. Do not show a shop, a bonus wheel, a daily gift
    or any "buy" action.
  - Do not use real currency symbols.
  - When the player loses all chips, the game offers a free new table.
  - Write in the brief that the store age rating must declare simulated
    gambling.
- Design these items:
  - the seats and the player's position;
  - the dealer button and the blinds;
  - the hole cards and the community cards (flop, turn, river);
  - the pot and the side pots;
  - the actions: Fold, Check or Call, and Raise with a bet slider and
    preset amounts;
  - the AI "thinking" state;
  - the showdown with the winning hand named, for example "Two pair";
  - the end of a hand and the end of the session.
- Use the same card face as Solitaire. The two card games must look like
  one family.

## 5. What to deliver

### 5.1 One design canvas

Make one canvas with these files:

- `Backgammon.dc.html` and `BackgammonBoard.dc.html`
- `Dominoes.dc.html` and `DominoesTable.dc.html`
- `Solitaire.dc.html` and `SolitaireTable.dc.html`
- `Poker.dc.html` and `PokerTable.dc.html`
- `Cards.dc.html`: the shared card face and card back, all 52 faces in
  light and dark, at the minimum size and the normal size.

For each game, show these phones in light and in dark mode:

1. The first open, with the tutorial.
2. The new-game sheet (mode and level).
3. A normal turn in play.
4. A selected piece, tile or card, with its legal targets.
5. The last move shown.
6. A special state of the game:
   - Backgammon: the bar or bear-off;
   - Dominoes: a draw from the boneyard;
   - Solitaire: auto-complete;
   - Poker: a raise with the slider.
7. A blocked action or an illegal move.
8. The reward popups (each tier the game uses).
9. The result panel, with the stamp where it applies.
10. One landscape phone.

Under each phone, write one caption. The caption gives the state, the
sizes, the motion and the sound.

### 5.2 One brief for each game

Write `docs/miniapp/proposals/game.<id>/brief.md` for each game. Use the
same sections as the Chess brief:

- Product
- Evidence and provenance
- Signature element
- Rules
- Modes, undo and turn rules
- AI (what each level does)
- Screens and layout
- Visual language and tokens
- Feedback and rewards
- Tutorial (wordless)
- Moments
- Persistence
- Sound moments
- Accessibility
- Acceptance criteria
- Open questions (with recommendations)

Rules for the briefs:

- Give every size in dp and every colour as a token or a named mix.
- Give every motion with its `MotionTokens` name, its duration and its
  reduced-motion fallback.
- In "Sound moments", describe the sound character for each event. Use
  wood, felt, paper and card. Do not use arcade sounds. The table music
  must be quiet, original and without drums.
- In "Accessibility", give the content description for each cell, slot,
  tile or card. Examples: "Point 13, 3 white checkers" and "7 of hearts,
  face up".
- In "Rules", name a public rules source for each game. If an open-source
  engine or solver can help the developer, name it and its licence.
  Do not name GPL code.

## 6. How to check your work

Before you deliver, check each item:

- [ ] Each state is shown in light and in dark mode.
- [ ] No content is centred vertically in portrait.
- [ ] No level or mode text is in the viewport.
- [ ] No arrows show the last move.
- [ ] No mark relies on colour only.
- [ ] Each contrast pair is written in the brief, and each pair passes.
- [ ] Each component is a shared component, or the brief says why it is
      not.
- [ ] No poker screen shows a shop, a purchase or real currency.
- [ ] Solitaire and Poker use the same card face.
- [ ] Each game has one signature element, and the brief explains it.

## 7. Report

When you finish, give the owner:

1. The canvas link.
2. The four brief paths.
3. A short list of the open questions, with your recommendation for each.
4. The items that you could not design, and why.
