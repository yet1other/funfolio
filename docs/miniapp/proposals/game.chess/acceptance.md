# Chess acceptance record

**MiniApp:** `game.chess` (`:game:chess`) · **Branch:** `feat/game-chess` · **Shipping status:** NOT ALLOWLISTED

Statuses: passed, failed, blocked-by-environment, not-run. Automated correctness is kept apart from aesthetic approval.

## Brief acceptance criteria

| # | Criterion | Evidence | Status |
|---|---|---|---|
| 1 | Perft matches at depth 1–4 from the start position and from the positions in the tests | Ported upstream `engine/chesslib/PerftTest` (15 positions at upstream depths, start position at depth 5 = 4 865 609); `ChessRulesTest.perft_through_the_adapter_matches_published_counts` (start depth 3, two published positions) | passed |
| 2 | All draw rules and special moves are covered | `ChessRulesTest`: castling (both sides, both colours, through/into/out of check, after moving), en passant (next ply only, pinned), promotion to all four pieces, pins, check evasions, SAN (disambiguation, captures, checks, mate, round trip), checkmate, stalemate, threefold (with castling-rights difference), fifty-move rule (and mate on the 100th ply), insufficient material (exactly the brief's list) | passed |
| 3 | The AI never blocks the main thread: no frame over 32 ms during a search on a mid-range device | The search runs on `Dispatchers.Default` (`DefaultChessAiRunner`); the store only collects its result. No frame profile was taken | not-run (needs a device profile) |
| 4 | Each level stays within its max think time | `ChessSearchTest.each_level_stays_within_its_max_think_time` (Kiwipete, 60 ms slack for the 2048-node check); full games: max 3002 ms at Expert (limit 3000), 1503 ms at Strong (limit 1500) | passed |
| 5 | Save and resume restore the same ply | `ChessStoreTest.every_ply_is_saved_and_a_saved_game_resumes_at_the_same_ply`, `a_resumed_game_on_the_ais_turn_restarts_the_search`; `ChessPersistenceTest` | passed |
| 6 | Pieces meet 3:1 on both cells in both modes | `ChessBoardColorsTest.pieces_meet_three_to_one_on_both_cells_in_both_modes` | passed |
| 7 | Every board state has a shape signal | Selection: corner ticks; legal move: dot; capture: corner wedges; last move: overlay + straightedge; check: ring + hatch; drag: lifted piece + dashed target; illegal drop: snap-back + shake. Seen in the rendered screenshots (light/dark) | passed (visual) |

## Owner-override requirements

| Requirement | Evidence | Status |
|---|---|---|
| Rules ported from kchesslib, upstream tests green | 86 ported tests (`engine/chesslib/*`) | passed |
| AI: mate in 1 and mate in 2 at levels 4 and 5 | `ChessSearchTest.finds_mate_in_one_at_levels_4_and_5`, `finds_mate_in_two_at_levels_4_and_5` | passed |
| AI never plays an illegal move | `ChessSearchTest.never_plays_an_illegal_move_from_random_positions`, `strong_levels_play_only_legal_moves_in_a_sharp_position` | passed |
| Cancellation stops the search in under 50 ms | `ChessSearchTest.cancellation_stops_the_search_within_fifty_milliseconds` | passed |
| Level 1 noise is seeded and deterministic | `ChessSearchTest.level_one_noise_is_seeded_and_deterministic` | passed |
| AI reply waits at least 250 ms | `ChessStoreTest.tap_tap_moves_and_the_ai_replies_no_sooner_than_250_ms` | passed |
| One layout: canvas stack from the top in portrait, side panel in landscape | `ChessScreenTest.portrait_stacks_from_the_top_with_a_full_width_board`, `landscape_puts_the_strip_beside_the_board`; screenshots | passed |
| Canvas presentation: turn tabs, check label, move strip, actions, overflow, Flip | `ChessScreenTest.rows_name_the_sides_and_mark_check`, `the_strip_shows_the_last_pairs_and_opens_all_moves`, `an_empty_game_shows_the_strip_with_an_empty_line`, `vs_ai_the_overflow_holds_new_game_and_resign`, `two_players_offer_undo_and_flip_and_flip_turns_the_rows`, `hint_is_offered_only_at_levels_one_to_three`; side-by-side renders against the canvas at 300 × 620 dp | passed |
| Canvas result panel | Bottom-anchored over the final board with the host bar and the XL label visible. The shared `ResultPanel` now draws no score line (`score = null`), the outcome as its `detail` line ("White wins · 34 moves"), the `OverBoard` surface (#1E1E1C in dark, Ivory in light), New game and Review (Take back stays absent: undo ends with the game, owner override); the first win at a level runs the stamp-only `NewBestSequence` with the `Outlined` stamp ("LEVEL 3 BEATEN", no count). `ChessResultPanelTest.the_panel_has_no_score_line_a_detail_line_and_the_outlined_level_stamp`, `ChessResultPanelTest.no_stamp_without_a_new_best_level`; `:core:uikit` `ResultPanelTest` and `NewBestSequenceTest` (no score node, paired actions stack at 2×, stamp-only semantics, contrast in both themes); iOS before/after renders in light and dark. Accepted token differences from the canvas: the title is `headlineMedium` (28 sp) instead of 26 sp, the detail is `bodyMedium` instead of 13 sp, the stamp label is `labelSmall` bold (12 sp) instead of 11 sp, the panel gap is 12 dp instead of 10 dp, and secondary buttons keep the 52 dp Pressed Paper height and the `secondary` fill instead of 44 dp #252523 | passed |
| Undo: 2 plies vs AI, 1 between players, disabled after the end | `ChessStoreTest.undo_*`, `beating_a_level_…` | passed |
| Hint at levels 1–3 only | `ChessStoreTest.hint_…`, `ChessScreenTest.hint_is_offered_only_at_levels_one_to_three` | passed |
| Tutorial on the first game only, wordless, skippable | `ChessStoreTest.the_tutorial_walks_knight_then_rook_and_opens_the_sheet`, `skip_ends_the_tutorial`, `ChessTutorialOverlayTest` | passed |
| Corrupt save falls back with the note | `ChessStoreTest.a_corrupt_save_falls_back_to_a_new_game_with_the_note`, `ChessPersistenceTest` | passed |
| Sound through a semantic seam; declarations rendered | `ChessAudioTest` (6 tests) | passed (numeric only) |
| Accessibility: cell descriptions, polite announcements, tap-tap, 200% type | `ChessScreenTest.cells_…`, `the_selected_piece_…`, `check_is_announced…`; `ChessAccessibilityTest` (3) | passed |
| Back on Result returns false | `RootComponentTest.checkmate_pushes_the_result_and_back_there_goes_to_the_host` | passed |

## Playable experience

- **Screens:** rendered in the iOS simulator test runtime (Compose UI test captured to PNG) at phone portrait 390 × 844, phone landscape 844 × 390 and tablet 834 × 1194, light and dark: new-game sheet, selection with legal moves, check, promotion picker, AI thinking, checkmate and the result panel. Not taken inside the full app: no Android AVD exists on this machine and the games are not allowlisted, so no app build includes them.
- **Full games:** through `ChessRules` and `ChessSearch` (a Strong-level player as White): against level 1, checkmate for White in 41 plies (level 1 hung its queen); against level 5, the 240-ply cap was reached with level 5 (Black) a queen up and winning.
- **Not verified:** 60 fps profile and the 32 ms frame budget on a device; audio by ear (only render assertions); a real device; Settings → Licences on screen (the JSON entry parses and follows the existing entries' shape); motion recordings.

## Provenance

- Rules: kchesslib `06e174023e4bcbf5a5ebb4c1ad4a32c3093d1149`, Apache-2.0; `LICENSE` and `NOTICE` beside the port; a header on every ported file; listed in `aboutlibraries.json`.
- AI, UI, pieces, sounds: original to this module.
- Catalog icon: the scaffold placeholder; the owner supplies the final icon.
