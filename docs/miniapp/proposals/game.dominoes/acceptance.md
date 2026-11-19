# Dominoes acceptance record

**MiniApp:** `game.dominoes` (`:game:dominoes`) · **Branch:** `feat/game-dominoes` · **Shipping status:** Allowlisted by the owner on 2026-11-19

**Scope of this record:** the business logic (rules, `RuleSet` seam, AI, store, components,
persistence, audio seam, placeholder screen) on `feat/game-dominoes`, and the presentation (the
canvas design replacing the placeholder screen) on `feat/dominoes-ui`. The presentation rows are
under "Presentation" below. The music comes in a later step of `docs/design/dominoes/README.md`.

Statuses: passed, failed, blocked, not-run.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | All rule tests pass | `DominoesRulesTest` (22): deal sizes, seat order, the round 1 lead (highest double, else highest tile with the higher-end tie-break), later leads and the lead after a tied block, end matching, a crosswise double as one end, the choice of end, refused wrong ends, the draw-until-playable loop, the pass, domino scoring, block scoring, a block caused by a play, the tied block, the match end and the tie at the top, seeded determinism. `DominoesFullMatchTest`: 200 seeded AI matches (see below) | passed |
| 2 | Every contrast pair passes in `DominoesColorsTest` | `DominoesColorsTest.every_contrast_pair_of_the_brief_holds` (all 20 ratios of the table with the shared `contrastRatio`, each within 0.01 of the brief), `the_named_mixes_match_their_recipes` (Dark150, TileLast, TileLastDark, MarkInkLight, MarkInkDark, RefusedLight, RefusedDark in sRGB) | passed |
| 3 | The line of play never leaves the mat (28 tiles; 2, 3 and 4 players) | `DominoesLineLayoutTest`: all 28 tiles in one chain, led from the start, the end, the middle and tile 7; every position of 36 seeded AI matches (2, 3 and 4 players, 12 seeds each); on the 300 × 568 mat (288 × 324), the same with a two-row hand (288 × 292) and two landscape phones (568 × 248, 620 × 248). Every tile and end dot inside the mat, no two tiles overlapping | passed |
| 4 | Pips are countable at 40 × 20 dp | iOS renders of the 28-tile line at 40 × 20 at 1× and 3× (pip 3.6 dp, 1.2 dp apart at the closest); countable in both. Not checked on a physical device | passed (simulator renders only) |
| 5 | Resume restores the same table | `DominoesPersistenceTest` (8): mid-round with draws and voids, the RNG (same later deals), round 1's required lead, finished rounds and matches, corrupt saves; `DominoesStoreTest.aResumedMatchKeepsItsTableAndAResumedAiTurnStartsTheAiAgain`, `aResumedFinishedRoundGoesStraightToItsResult` | passed |

## Task requirements

| Requirement | Evidence | Status |
|---|---|---|
| Scaffold with `createMiniApp … -PminiAppProfile=game`; `createGameDominoesSessionGraph`; not allowlisted | `DominoesSessionGraph`; `settings.gradle.kts` untouched | passed |
| Rules as pure functions behind one internal `DominoesRules`; a `RuleSet` interface with one `DrawGame` | `engine/DominoesRules.kt`, `engine/RuleSet.kt` | passed |
| Seeded shuffle owned by the game, its state saved | `engine/DominoesRng.kt` (SplitMix64); `DominoesMatch.rngState`; `theSameSeedDealsTheSameMatch`, `aResumedMatchDealsTheSameLaterRounds` | passed |
| Domain models (tile, hands, boneyard order, line with ends and orientation, turn and passes, round and match results, voids); no layout in the domain | `domain/model/DominoesTile.kt`, `DominoesModel.kt`, `DominoesSetup.kt` | passed |
| Five original AI levels | `ai/DominoesStrategy.kt` (levels 1–4), `ai/DominoesMonteCarlo.kt` (level 5); `DominoesAiTest` (10), `DominoesMonteCarloTest` (8) | passed |
| The AI sees only the public table | `DominoesView`; `DominoesAiTest.theAiSeesOnlyThePublicTableAtLevelsOneToFour` (60 seeded positions, hidden tiles dealt again, same choice at levels 1–4) | passed |
| Search on `Dispatchers.Default`, cancelled on Back, hide and teardown; deadline per level; level 5 returns its best so far | `DefaultDominoesAiRunner`; runner tests with a test clock (`theRunnerStopsAtTheDeadline…`, `eachLevelHasItsOwnDeadline`, `theRunnerStopsWhenItsCoroutineIsCancelled`); `DominoesMonteCarloTest.theSearchStopsWhenTheBudgetIsSpent…`; `DominoesStoreTest.hidingCancelsTheAiAndShowingStartsItAgain`; the store's jobs are cancelled in `dispose` | passed |
| Level 5 speed measured in a separate benchmark, not a gate; release times on the Android emulator and the iOS simulator | `DominoesBenchmark`, `DominoesBenchmarkTest`; table below | passed |
| Store intents (select, play on an end, drop, Draw, Pass, Next round, New match, Review) and the turn rules (second tap plays a single legal end, wrong end refused, Draw then Pass primary, AI ≥ 500 ms, AI draws 180 ms apart, "Pass" 900 ms); no Undo | `DominoesStoreTest` (19) | passed |
| Root stack Game / Round result / Match result; `ContentOnly` on results | `RootComponentTest` (4) | passed |
| Mode tab "3 opponents · level 2" in `TopBarContent` | `DominoesSession.TopBarContent` → `RootTopBarContent` | passed (not rendered in a test) |
| Visual events with ids; no replay after recreation | `DominoesVisualEvent`; `DominoesStoreTest.aPlayedEventIsNotPlayedAgainByARecreatedScreen`, `aResumedFinishedRoundGoesStraightToItsResult` | passed |
| "Thinking" per seat with its start time | `DominoesStore.DominoesThinking(seat, startedAt, minimumMillis, maxMillis)`; `anAiPlaysNoSoonerThan500MsAndShowsThinkingWithItsStartTime` | passed |
| Persistence: `match_snapshot` v1, `levels_beaten`, `tutorial_seen`; saved after every play, draw and pass | `data/DominoesPersistence.kt`, `data/DominoesSchemas.kt`; store tests check the save after each | passed |
| Audio seam with `setTension` and `onAiThinking`; `DominoesTension.of`; adapter over `SessionAudioProgram` with the three presets | `audio/`; `DominoesAudioTest` (7, numeric only, not heard) | passed |
| Placeholder screen in `ui/placeholder/` | Replaced by the canvas design on `feat/dominoes-ui` and deleted with `DominoesPlaceholderTest` | passed |
| Full-match test: 200 seeded matches, 2/3/4 players, mixed levels | `DominoesFullMatchTest`: 67 / 67 / 66 matches, 1,551 rounds, 40,318 moves; 1,378 dominoes, 169 blocks, 4 tied blocks. Every move legal, 28 tiles after every move, voids true, turn order, results and scores checked. **Level 5 is left out** (levels 1–4 only) to keep the run short | passed |

## Presentation (`feat/dominoes-ui`)

| Requirement | Evidence | Status |
|---|---|---|
| Canvas sources in the repository | `canvas/Dominoes.dc.html`, `DominoesTable.dc.html`, `Main.dc.html` | passed |
| One full-screen table, rows stacked from the top, board `B = W − 12`, mat `H − 48 − 28 − 24 − 92 − 52` (324 at 568) | `DominoesPortraitLayout` (the mat takes what the rows leave), `matSize`; `DominoesLineLayoutTest.the_portrait_mat_is_the_brief_formula`; renders | passed |
| Landscape is the fit rule, not a second layout; no `AdaptiveGameScaffold`; the panel keeps 280 dp and the mat shrinks | `DominoesLandscapeLayout`; render 11 | passed (see differences) |
| Opponent count and level only in the host-bar tab | `RootTopBarContent` ("3 opponents · level 2"); nothing in the viewport | passed |
| Mat in one Canvas; pip paths cached per tile size; lane layout a pure function | `DominoesMat`, `TilePathCache`, `DominoesLineLayout`; tiles are `drawPaperTile` (the `drawMarkedPiece` tile style) with the 1.5 dp DarkWarm outline, divider and 3 × 3 pips | passed |
| Lanes, turns at the 8 dp margin, crosswise doubles, the 44 × 22 → 40 × 20 step, open-end dots, last-tile tint | `DominoesLineLayout`; renders 03, 03b, 04, 12 | passed |
| Calm table: only the newest tile tinted, legal end a thin mark-ink outline, static end dots, one pulse only on a refusal, a determinate "Thinking" bar that fills once | `DominoesMat`, `ThinkingBar`; renders 03, 06, 07 | passed |
| Every brief colour a named local token | `ui/table/DominoesColors.kt` | passed |
| Tally rail: ticks every 5, numbered every 25, doubled at 100, `PieceMark` markers stacked 6 dp on a tie, the winner's marker travelling (`combo` 600) | `DominoesTallyRail`; renders | passed |
| Rows: seat plates (mark, name, score, mini tiles, act outline, Thinking with its bar, Pass), note line, hand with its overflow rules, action row (boneyard, Draw / Pass, ⋯ with New match and Rules) | `DominoesRows.kt`; renders 03, 06, 10 | passed |
| Input: tap-tap, second tap plays a single legal end, drag with a lifted preview onto a ringed end, 44 dp end targets, hand hit areas over the gaps | `HandRow`, `DominoesMat`, `LineLayout.hitArea`; tap-tap and drag played on the iPhone Duo | see the Duo row |
| Feedback rows with `MotionTokens` and reduced-motion fallbacks; popups through `PopupPlacer` | `DominoesTableEffects` (play `snap` + `drop`, draw `drop` + flip, refusal `tap`/`snap`/`merge`, Pass `tap`, Domino M + 8 flecks, round points L on the rail, Blocked S with the hands face up (`clear`), Match XL + 24 flecks + 6 dp mat punch) | passed (still frames only) |
| Wordless tutorial, two spotlights, 44 dp Skip, first match only | `DominoesTutorialOverlay`; render 01 | passed (Skip is the shared 48 dp button) |
| Moments: new-match sheet, round result, match result with the outlined stamp, "Start a new match?" dialog | `NewMatchSheet`, `DominoesRoundResultPanel`, `DominoesMatchResultPanel`, `NewMatchDialog`; renders 02, 09a, 09b | passed |
| Accessibility: hand, table tiles, ends, boneyard, seats and the rail as one node; polite play announcements; 200% type | `DominoesAccessibilityTest` (3) | passed |
| No replay after recreation | `DominoesTableReplayTest` (a recreated table is pixel-identical to the settled one 100 ms later; it fails when `rememberFreshEvent` stops de-duplicating, checked once by hand) | passed |
| Real host on the iPhone Duo | See "Real-host check" below | passed (one landscape bug found and fixed after the build; see below) |

**Real-host check (iPhone Duo simulator)**

- A temporary allowlist entry in `settings.gradle.kts` (reverted after the build, never committed);
  `xcodebuild` Debug for the simulator; the owner's linkage-package, `.swiftpm-locks` and Xcode
  `Package.resolved` files had identical checksums before and after.
- Open (landscape inner display): the new-match sheet over a dealt table; Deal; Kip "Thinking"
  with its bar and the acting outline; the first-match tutorial (tile and end spotlights, finger,
  Skip); a drag of 6|4 onto the ringed right end; Kip's reply tinted; tap-tap of 6|3 (lift, ticks,
  ring) onto the right end. The mat fills the height and the panel keeps 280 dp.
- Closed (outer display, portrait): the same table, rows stacked from the top, state kept.
- Found there: in landscape the tally rail had no height inside the panel, so the note line drew
  over it. Fixed (the rail is 28 dp in the panel too) and checked in the landscape renders; the app
  was not rebuilt for the Duo after the fix.

**Remaining differences from the canvas**

- The lanes are centred in the mat (the canvas starts them 8 dp from its top), and a tile stays in
  its lane only while an upright turn tile still fits after it, so the line turns one tile earlier
  than the canvas mock and the turn tile touches the last tile instead of sitting at the margin.
- The boneyard shows the brief's count ("14"), not the canvas's "12 left".
- When neither Draw nor Pass is due, the primary shows a disabled Draw (Pass when the boneyard is
  empty) in the shared disabled Terracotta; the canvas draws a 38% WarmSand "Pass".
- The note names the last AI play while it is your turn and nothing is selected ("Kip plays 3 and
  3 on the right end"), and "Your turn" once a tile is selected.
- The tutorial scrim is the shared 55% (the canvas: 58% light, 72% dark) without the Ivory
  spotlight ring; Skip is the shared 48 dp button.
- Tied rail markers at the same score (all at 0 at the start) stack 6 dp apart and reach above the
  rail into the plates' bottom margin.
- Rail numerals are labelSmall's face at the canvas's 9 sp, so they fit under the baseline.
- Landscape follows the canvas, by owner decision (2026-11-19): the hand is one row that fits the
  280 dp panel and the height the other rows leave, at most 36 × 72, so the actions stay on screen
  on a 248 dp phone. It wraps to a second row only below 18 dp tile width.
  `DominoesLineLayoutTest` checks every hand size from 1 to 21 tiles.
- Only the current event's popup shows (the canvas shows Domino, +23 and Match together as a demo).
- After a block the seat plates turn their 5 × 10 tiles face up; the pips are too small to count
  there (the result panel lists each hand's pips).
- The dark tile face keeps the bevel's bottom shade (see the gaps).
- The result panel stacks Change level and Review table (see the gaps).

**Shared-component gaps (reported, not forked)**

- `drawMarkedPiece` takes only a piece colour id, so the Ivory face and the OliveGray / StoneGray
  backs use its parts: `drawPaperTile` and `drawPieceMark(Slash)`.
- `drawPaperTile` always draws the NearBlack bottom edge; the brief's dark face has the highlight only.
- `ResultPanel` stacks two secondary actions below 280 dp of content, so "Change level" and
  "Review table" never share a row at 300 dp (known).
- `TutorialSkipButton` is at least 48 dp (brief: 44 dp); `TutorialOverlayScaffold` has one scrim
  alpha in both themes and no spotlight ring.
- `PaperIconButton` is 48 dp and `PrimaryTerracottaButton` 52 dp; the action row holds them to 44 dp.
- There is no shared ⋯ icon; a local `MoreDots` vector feeds `PaperIconButton`.

## Level 5 think-time benchmark (`ai/DominoesBenchmark`)

Positions: every turn with two or more legal plays in 6 seeded Club matches (2, 3 and 4
players): 622 positions; every second one for level 5. Level 5 runs all 200 deals with no
deadline, to see its raw cost. Milliseconds. Debug (unoptimized) iOS test binary for comparison:
level 5 mean 195.6 / p95 568 / max 580 ms (1 match).

| Target | Level 1 max | Level 2 max | Level 3 max | Level 4 mean / max | Level 5 mean / p95 / max |
|---|---|---|---|---|---|
| iOS simulator, release test binary | 0.01 | 0.00 | 0.01 | 0.01 / 0.10 | 18.7 / 54.4 / 114.5 |
| Android emulator (arm64, API 36), ART | 0.09 | 0.06 | 0.13 | 0.02 / 0.08 | 8.7 / 25.7 / 58.9 |

Every level is far under its limit (100 / 150 / 250 / 400 / 900 ms), so level 5 completes all
200 deals; the deadline stays as a safeguard. Level 5 was not measured on a physical device.

How it was run: iOS, `DominoesBenchmarkTest` with 6 matches from a release test binary (a
temporary, uncommitted build change). Android, the benchmark code compiled by
`compileAndroidMain` (a temporary, uncommitted copy plus a `main` driver), dexed with `d8` and
run with `dalvikvm64` on the emulator. No Gradle configuration was committed.

**Duels** (two-player matches to 100, seeded, seats alternating; iOS release binary; report only):

| Pairing | Matches | Stronger level wins |
|---|---|---|
| Level 2 vs level 1 | 200 | 67.5% |
| Level 3 vs level 2 | 200 | 68.5% |
| Level 4 vs level 3 | 200 | 67.5% |
| Level 5 vs level 3 | 60 | 90.0% |
| Level 5 vs level 4 | 60 | 78.3% |

## Deviations from the brief and the task

- **Lane layout is not saved.** The brief's Persistence list includes "lane layout"; the task
  keeps the layout out of the domain. The snapshot saves the tiles in play order with each
  tile's end, from which the UI derives the lanes again.
- **Block detection.** A round blocks as soon as no seat can play and the boneyard is empty,
  so the remaining seats do not each show a "Pass" first.
- **Voids after a draw.** A seat that draws a playable tile holds it against its voids until it
  plays it the same turn (the voids are what the table saw it could not play).
- **Level 5's score** is the seat's own round points when it wins the round and minus the
  winner's points when another seat wins (0 after a tied block).
- **The AI's draws happen while the seat shows "Thinking"**; the play comes no sooner than
  500 ms after the turn starts.
- **Commit order.** The store commit includes the repository and audio interfaces with an
  in-memory repository and a silent player; the persistence and audio commits replace them.
- **Scaffold.** The game profile's placeholder `DominoesGameState`/`DominoesGameEngine` and their
  tests were removed in the store commit; the rules are behind `DominoesRules`.
- **Placeholder text** is English literals, not resources, because the UI port deletes it.
