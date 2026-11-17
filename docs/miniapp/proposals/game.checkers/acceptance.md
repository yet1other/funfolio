# Checkers acceptance record

**MiniApp:** `game.checkers` (`:game:checkers`) · **Branch:** `feat/game-checkers` · **Shipping status:** NOT ALLOWLISTED

Statuses: passed, failed, blocked-by-environment, not-run.

## Brief engine tests (through the port and the adapter)

| Requirement | Evidence | Status |
|---|---|---|
| Forced capture | `CheckersRulesTest.capture_is_forced_and_marks_the_capturing_pieces`; ported `RulesTest.captureIsCompulsoryAndMenCaptureBackwards` | passed |
| Choosing among sequences (Russian: not only the longest) | `CheckersRulesTest.any_capture_sequence_may_be_chosen_not_only_the_longest`; `RulesTest.russianHasNoMaximumCaptureRule` | passed |
| A king's long capture with several landings | `CheckersRulesTest.a_flying_king_captures_from_a_distance_with_several_landings`, `a_king_must_land_where_the_capture_continues` | passed |
| Turkish strike | `CheckersRulesTest.turkish_strike_blocks_and_no_piece_is_jumped_twice`; `RulesTest.turkishStrike` | passed |
| Promotion during a capture that continues | `CheckersRulesTest.promotion_during_a_capture_continues_as_a_king`; `RulesTest.russianPromotesDuringCaptureAndContinuesAsKing` | passed |
| No legal move = loss | `CheckersRulesTest.no_legal_move_or_no_pieces_loses`; `RulesTest.winsAndLosses` | passed |
| Both draw rules | `CheckersRulesTest.threefold_repetition_draws`, `fifteen_king_moves_each_without_capture_draw`; `RulesTest.threefoldRepetition`, `kingMoveLimit` | passed |
| English and International flags | Not applicable: override 3 ships Russian only; the port keeps `Rules.BRAZILIAN` (tested by the ported tests) | n/a |
| Perft | Ported `PerftTest`, depths 1–7 for Russian and Brazilian | passed |
| Oracle (pydraughts) | Ported `OracleTest` on the upstream sample: 633 Brazilian and 609 Russian positions, 0 mismatches. The full run of 46 000+ positions cited in the upstream README needs pydraughts to regenerate the fixtures; it was not run | passed (sample); full corpus not-run |

## Owner-override requirements

| Requirement | Evidence | Status |
|---|---|---|
| All six upstream test classes ported and green | `engine/draughts/*Test` (32 tests) | passed |
| Five levels map to the engine and the brief's max think times | `CheckersAiTest.the_five_levels_map_to_the_engine_levels_and_the_briefs_think_times`, `every_level_plays_a_legal_move_within_its_max_think_time` | passed |
| Cancellation | `CheckersAiTest.cancelling_the_caller_stops_the_search_within_fifty_milliseconds`; ported `EngineTest.cancelledEngineReturnsNothing` | passed |
| Auto-confirm with one completion; confirm only at a real branch | `CheckersStoreTest.a_capturing_piece_shows_knots_and_a_single_completion_plays_on_the_first_knot`, `the_player_confirms_only_at_a_real_branch`, `a_drag_through_the_knots_builds_the_same_thread` | passed |
| Illegal step while a capture is mandatory | `CheckersStoreTest.an_illegal_step_while_a_capture_is_mandatory_is_blocked` | passed |
| Undo: 2 plies vs AI, 1 between players, disabled after the end | `CheckersStoreTest.undo_is_two_plies_against_the_ai_and_one_between_players`, `winning_by_capturing_the_last_piece_records_the_level` | passed |
| AI reply waits 250 ms; hide cancels; half-built path not kept | `CheckersStoreTest.tap_tap_steps_and_the_ai_replies_after_250_ms`, `hiding_cancels_the_ai_and_drops_a_half_built_path` | passed |
| Persistence and corrupt-save note | `CheckersPersistenceTest` (3), `CheckersStoreTest.saved_games_resume_and_corrupt_saves_fall_back` | passed |
| Tutorial (three steps, first game only) | `CheckersStoreTest.the_tutorial_runs_step_capture_and_double_jump`, `CheckersTutorialOverlayTest` | passed |
| One layout: canvas stack from the top with the actions at the bottom in portrait, side panel in landscape | `CheckersScreenTest.portrait_stacks_from_the_top_and_pins_the_actions_to_the_bottom`, `landscape_puts_the_strip_beside_the_board`; screenshots | passed |
| Canvas presentation: turn tabs and counts, note line, context action, overflow | `CheckersScreenTest.rows_show_the_turn_tabs_and_piece_counts`, `at_levels_four_and_five_new_game_is_the_context_action`, `a_due_capture_names_the_side_and_explains_itself`, `building_a_path_offers_clear_path`; side-by-side renders against the canvas at 300 × 620 dp | passed |
| Canvas result panel | Bottom-anchored over the final board with the host bar and the XL label visible. The shared `ResultPanel` now draws no score line (`score = null`), the outcome as its `detail` line ("White wins · 28 moves"), the `OverBoard` surface (#1E1E1C in dark, Ivory in light), New game and Review (Take back stays absent: undo ends with the game, owner override); the first win at a level runs the stamp-only `NewBestSequence` with the `Outlined` stamp ("LEVEL 3 BEATEN", no count). `CheckersResultPanelTest.the_panel_has_no_score_line_a_detail_line_and_the_outlined_level_stamp`, `CheckersResultPanelTest.no_stamp_without_a_new_best_level`; `:core:uikit` `ResultPanelTest` and `NewBestSequenceTest` (no score node, paired actions stack at 2×, stamp-only semantics, contrast in both themes); iOS before/after renders in light and dark. Accepted token differences from the canvas: the title is `headlineMedium` (28 sp) instead of 26 sp, the detail is `bodyMedium` instead of 13 sp, the stamp label is `labelSmall` bold (12 sp) instead of 11 sp, the panel gap is 12 dp instead of 10 dp, and secondary buttons keep the 52 dp Pressed Paper height and the `secondary` fill instead of 44 dp #252523 | passed |
| Accessibility | `CheckersScreenTest.cells_…`, `landings_are_numbered_…`; `CheckersAccessibilityTest` (2) | passed |
| Discs meet 3:1 on both cells in both modes | `CheckersBoardColorsTest` | passed |
| Sound through a semantic seam; declarations rendered | `CheckersAudioTest` (7) | passed (numeric only) |
| Back on Result returns false | `RootComponentTest.a_win_pushes_the_result_and_back_there_goes_to_the_host` | passed |

## Playable experience

- **Screens:** rendered in the iOS simulator test runtime (Compose UI test captured to PNG) at phone portrait, phone landscape and tablet, light and dark: new-game sheet, a selection with legal steps, must-capture rings, the stitch path being built at a branch, kings, AI thinking and the result. Not taken in the full app: no Android AVD exists on this machine and the game is not allowlisted.
- **Full games:** through `CheckersRules` and the AI runner, with a Strong-level player as White: against level 1, White won (no pieces left) in 43 plies; against level 5, level 5 (Black) won (no pieces left) in 64 plies. Every AI move stayed within its limit (level 5 max 1508 ms of 2500; it stops at its node cap first).
- **Not verified:** a 60 fps profile; audio by ear; a real device; Settings → Licences on screen; motion recordings of the capture run.

## Provenance

- Rules and AI: polish-draughts-java `fa18e8c5132a2abdc71a620e5647af5aa4a142c9`, MIT; `LICENSE` beside the port; a header on every ported file; listed in `aboutlibraries.json`.
- UI, discs, sounds: original to this module.
- Catalog icon: a placeholder of plain paths; the owner replaces it.
