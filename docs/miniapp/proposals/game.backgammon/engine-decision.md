# Backgammon Engine Decision

**Date:** 2026-11-18
**Status:** Accepted by the owner on 2026-11-18. All six open questions use the recommendations: port wildbg's rules under Apache-2.0; use the CC0 nets #21 and #22 for levels 4–5; use the level mapping below, subject to the R3 benchmark; store the weights as float16 if the golden test holds.
**Scope:** Rules engine and AI for `:game:backgammon` (`game.backgammon`)
**Reads with:** [`brief.md`](brief.md), sections "Rules", "AI" and "Engine tests to write"

## Summary

- **Rules:** port the cubeless position engine of **wildbg**
  (`carsten-wenderdel/wildbg`, commit `d000b0e3c9b143640636882a657f27e67c89361f`,
  Apache-2.0 OR MIT; Funfolio elects Apache-2.0) to common Kotlin in
  `ge.yet.game.backgammon.engine.wildbg`, together with its upstream tests.
- **AI:** option 1 of the task, **port the candidate's AI**. Port wildbg's
  evaluator layer (inputs, probabilities, evaluator, composite and multi-ply)
  with the contact and race networks from `carsten-wenderdel/wildbg-training`
  (commit `3c9f2655bd7ca26e4991af24732004a2a425a061`, CC0-1.0). Replace the
  ONNX runtime with original Kotlin code for the forward pass. Levels 1–3 stay
  original Kotlin, as the brief says. Levels 4–5 use the network.

This changes the brief. The brief says "no open-source engine with a
permissive licence is known to fit" and "write the move generator and the AI
as original Kotlin". This research found one that fits. The owner must approve
the change (open questions 1 and 2).

## Method

- Every licence below was read from the licence file in a clone at the
  recorded commit, not from a README badge or a package index. Where a
  repository has no licence file, the GitHub contents API was checked at the
  recorded commit.
- GPL, AGPL and unlicensed repositories were rejected from the licence file
  or the repository description alone. Their source was not read. GNU
  Backgammon was not opened. `tslocum/bgammon` was cloned, found to be
  AGPL-3.0 from its `LICENSE`, and deleted without reading any source.
- Searches: GitHub `backgammon` in Kotlin, Java, Swift, TypeScript and Rust;
  "backgammon engine", "backgammon move generator", "backgammon AI" and
  "TD-Gammon"; Codeberg for bgammon. GitLab gave no candidate that the GitHub
  results did not already include.
- **Speed was not measured.** No candidate was built or benchmarked in this
  session. The speed column gives estimates from the code structure and the
  network sizes. A benchmark gate is part of the port plan (Risks, R3).

## Candidates

Legend: ✓ present and matches the brief · ~ partial or different · ✗ missing.
Rules columns: **2D** = use both dice; **HD** = the higher-die rule; **Bar**
= bar entry and a closed board; **BO** = bearing off, including from an empty
point; **Hit**; **Dbl** = doubles play four, and as many as possible;
**Score** = single, gammon and backgammon.

| # | Candidate | Lang | Licence (file, commit) | Last commit | 2D | HD | Bar | BO | Hit | Dbl | Score | Upstream tests | Port cost | AI | Verdict |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | [carsten-wenderdel/wildbg](https://github.com/carsten-wenderdel/wildbg) | Rust | Apache-2.0 OR MIT (`LICENSE-APACHE`, `LICENSE-MIT`, `Cargo.toml` `license = "Apache-2.0 OR MIT"`), `d000b0e3c9b143640636882a657f27e67c89361f` | 2026-11-09 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ (tries 4, 3, 2, 1 dice) | ✓ `GameResult` Win/Lose × Normal/Gammon/Bg | Rules: 84 (`position` 41, `mixed_moves` 29, `double_moves` 7, `conversion` 3, `dice` 3, pip count 3 incl. 167), moves 14, AI 33 | Rules ≈ 1,060 code lines; AI ≈ 730 lines. No native dependency apart from `tract-onnx` (not ported) and `fastrand`/`base64` (replaced by stdlib or our RNG) | Yes: two MLPs (contact 202→300→250→200→6, HardSigmoid; race 186→300→250→200→6, ReLU), softmax over 6 outcomes, 0-ply and 1-ply-ahead search. README: "error rate of roughly 5.9" vs GnuBG 2-ply (Jan 2024, not verified by us) | **Chosen for rules and AI** |
| 2 | [carsten-wenderdel/wildbg-training](https://github.com/carsten-wenderdel/wildbg-training) | data | **CC0-1.0** (`LICENSE`), `3c9f2655bd7ca26e4991af24732004a2a425a061` | 2026-01-18 | — | — | — | — | — | — | — | — | Data only | Networks `data/0021/contact.onnx` (751,989 B) and `data/0022/race.onnx` (732,651 B); rollouts start from random play and then the project's own nets (README) | **Chosen for weights** |
| 3 | [google-deepmind/open_spiel](https://github.com/google-deepmind/open_spiel) `open_spiel/games/backgammon/` | C++ | Apache-2.0 (`LICENSE`; file headers "Copyright 2019 DeepMind Technologies Limited"), `4956843d7375e29a4c986425c66f897d7ac15340` | 2026-11-13 | ✓ | ✓ | ✓ | ✓ | ✓ | ~ a double is split into two decisions of two checker moves; the first half does not look ahead, so it cannot enforce "as many as possible" across all four | ✓ with `scoring_type=full_scoring` | 13 functions, 623 lines (bear-off cases, hits, scoring, hyper-backgammon) | 1,348 + 331 lines; absl and the OpenSpiel `State`/action-encoding framework woven through; action space is two-move encoded actions | No backgammon player or weights; generic algorithms only | Runner-up for rules; rejected (doubles gap, framework coupling, no AI) |
| 4 | [dellalibera/gym-backgammon](https://github.com/dellalibera/gym-backgammon) | Python | MIT (`LICENSE`), `cdeee45b73779809f938ae95a80d409fd6bfba7e` | 2019-09-16 | ✓ (longest plays kept) | ✓ (comment quotes the rule) | ✓ | ✓ | ✓ | ✓ | ✗ win/loss reward only | Observation-space tests only (202 lines); no rule tests | 1,526 lines in one file, written for gym | ✗ | Rejected (no scoring, no rule tests, stale) |
| 5 | [dellalibera/td-gammon](https://github.com/dellalibera/td-gammon) | Python / PyTorch | MIT (`LICENSE`), `5c79c6a6d27ab08828b754c6e5de2d704eae3b57` | 2019-09-12 | uses #4 | | | | | | ✗ | ✗ | PyTorch | TD(λ) training code; **no trained weights in the repo**; a bridge to an external GNU Backgammon process (not opened, not portable) | Rejected (no weights, no rules of its own) |
| 6 | [fomorians/td-gammon](https://github.com/fomorians/td-gammon) | Python / TF1 | Apache-2.0 (`LICENSE`), `b9471f40321fc86a937e5d2b74b4dc086ff47aa8`; its `backgammon/` is a fork of `awni/backgammon` (MIT) | 2019-06-11 | ✓ | ✗ if both dice cannot be played, either single die is accepted | ✓ | ~ | ✓ | ✓ | ✗ win/loss only | ✗ | ~350 lines | TF1 checkpoint (120 KB), 294→50→1 network, TD-Gammon "compact" inputs; weak | Rejected (higher-die rule broken, weak AI) |
| 7 | [quasoft/backgammonjs](https://github.com/quasoft/backgammonjs) | JavaScript | MIT (`LICENSE`), `f85f6ff0b0af9efcc5ef98a6d7bf7fc140090782` | 2025-06-09 | ~ maximises the pip sum of the moves played | ~ follows from the pip-sum rule; untested | ✓ | ✓ | ✓ | ~ | ✗ | ✗ none | `rule.js` 887 + `RuleBgCasual.js` 398, bound to its client/server model | ✗ | Rejected (no tests, no scoring) |
| 8 | [mrlhumphreys/just_backgammon](https://github.com/mrlhumphreys/just_backgammon) | Ruby | MIT (`LICENSE`), `867423078966378451cd0d14e1fab3b127123f41` | 2021-06-08 | ✗ `MovesPossibleError` is defined but never raised | ✗ | ✓ | ✓ | ✓ | ~ | ✗ winner only | 181 tests (validation) | Validator only, no move generator | ✗ | Rejected (does not enforce forced-move rules) |
| 9 | [joris68/backgammon_engine](https://github.com/joris68/backgammon_engine) | Rust | MIT (`LICENSE`), `5a59963b48487a6def889d4aee3ed407d021c08c` | 2025-11-09 | ~ | not found | ✓ | ✓ | ✓ | ~ | ✗ "ended" flag only | 40 | ~1,460 lines | ✗ | Rejected (no scoring, unproven forced-move rules, weaker than #1 on every criterion) |
| 10 | [lassehjorthmadsen/raccoon](https://github.com/lassehjorthmadsen/raccoon) | Python | MIT (`LICENSE`), `9f855881e656faad4a9df1063cd2ab5c113f418e` | 2026-09-11 | | | | | | | | Python | Python + MCTS | 10-block, 256-channel ResNet trained on 40M positions **distilled from GNU Backgammon 2-ply**; no weight file in the repo; several tests import `gnubg` | Rejected (GPL-engine-derived training targets, large network, no weights) |
| 11 | [pmackinney/LeptonBackgammon](https://github.com/pmackinney/LeptonBackgammon) | Java (Android) | Apache-2.0 (`LICENSE`), `67848d6e043ec54f9c01198c189e66c4acf2d5ab` | 2024-07-02 | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | — | ✗ | Rejected (FIBS client; the server enforced rules; marked obsolete) |
| 12 | tslocum/bgammon ([Codeberg](https://codeberg.org/tslocum/bgammon)) | Go | **AGPL-3.0** (`LICENSE`), `cc5b63f34be588ef26aa2cb972147afe9d328814` | 2026-11-08 | not read | | | | | | | | | | Rejected by licence; source not read |
| 13 | [alcacoop/it.alcacoop.backgammon](https://github.com/alcacoop/it.alcacoop.backgammon) | Java | "GnuBackgammon port for Android" (GPL-derived; GitHub reports NOASSERTION), `bd8ab309f15e7dae8ecb3d50b51addd1e99fcdae` | 2020-04-23 | not opened | | | | | | | | | | Rejected; not opened |
| 14 | [kaseyb002/BackgammonModel](https://github.com/kaseyb002/BackgammonModel) | Swift | **no licence file**, `60b42d01f1e5f90a0333042c7a898252ce551c76` | 2026-06-09 | not read | | | | | | | | | | Rejected (not open source) |
| 15 | [Nick-qsv/BackgammonCore](https://github.com/Nick-qsv/BackgammonCore) | Swift | **no licence file**, `1d0ea113dd950ad12a1f490a79d854809550e22f` | 2025-06-02 | not read | | | | | | | | | | Rejected (not open source) |
| — | GNU Backgammon (gnubg) | C | GPL-3.0 | — | not opened | | | | | | | | | | Rejected by rule |

No Kotlin repository found by the search (for example `VIN0GR4D/mobile-backgammon`
and `datotoda/backgammon-app`) has a licence, so none qualifies.

**Speed estimates (not measured).**
- *Move generation (wildbg):* typical rolls give 10–50 resulting positions,
  and a pathological 1-1 has 2,220 (upstream test
  `number_of_moves_for_various_positions_and_dice`). The algorithm is
  allocation-light array work, so it should stay well under 1 ms for typical
  rolls on a phone.
- *Network:* one evaluation is ≈ 187k multiply-adds (contact net). Expect
  roughly 0.2–1 ms per position in common Kotlin on a mid-range phone.
  - 0-ply (evaluate each play) costs about 10–50 evaluations, so about 50 ms.
  - Reply averaging over 21 rolls for the top 6 plays costs about 6 × 21 × 20
    ≈ 2,500 evaluations, which could reach 0.5–2.5 s. Level 5 therefore needs
    a deadline and batching (R3).
- *OpenSpiel:* it builds a `std::set` of move sequences per call and keeps a
  framework clone per legal-action query. It is slower than wildbg, but fast
  enough for one roll.

**Activity.**
- wildbg has 10 open issues and none is a rule bug: they cover a cache, XGID,
  ONNX metadata, linting, inference libraries, mat files, learning rate, input
  documentation and bear-off databases.
- OpenSpiel has no open backgammon rule issue. Its closed backgammon issues are
  about the observation tensor and string.

## Decision for the rules

**Candidate:** wildbg, <https://github.com/carsten-wenderdel/wildbg>
**Commit:** `d000b0e3c9b143640636882a657f27e67c89361f` (2026-11-09)
**Licence:** dual Apache-2.0 OR MIT. Funfolio elects **Apache-2.0**, for its
explicit patent grant and to match the Chess port.

**Why wildbg over OpenSpiel.**
- wildbg enforces "as many dice as possible" over the whole double.
- Its engine has no framework coupling: plain arrays and a single
  side-relative `Position`.
- It has about six times as many targeted rule tests, and their names map
  directly to the brief's test list.
- It also ships the AI and permissively licensed weights.

### Files to port

Rules files go into package `ge.yet.game.backgammon.engine.wildbg`, under
`game/backgammon/src/commonMain/kotlin/ge/yet/game/backgammon/engine/wildbg/`.
Every declaration is `internal`.

| Upstream file (at the commit) | Code / tests | Kotlin file | Notes |
|---|---|---|---|
| `crates/engine/src/position.rs` | 363 / 41 | `Position.kt` | `Position`, `STARTING`, `GameResult`, `GameState`, `OngoingPhase`, `GamePhase`, `X_BAR`/`O_BAR`, `all_positions_after_moving`, `sides_switched`, `try_move_single_checker`, private helpers |
| `crates/engine/src/position/mixed_moves.rs` | 209 / 29 | `MixedMoves.kt` | Extension functions on `Position` |
| `crates/engine/src/position/double_moves.rs` | 86 / 7 | `DoubleMoves.kt` | Extension functions on `Position` |
| `crates/engine/src/position/conversion.rs` | 119 / 3 | `PositionConversion.kt` | `from_hash_maps`, the `pos!` macro as a `pos(x = …, o = …)` test helper, and GnuBG position-ID decoding (a public text format; wildbg's own MIT/Apache code) through `kotlin.io.encoding.Base64` |
| `crates/engine/src/dice.rs` | 158 / 3 | `Dice.kt` | `Dice`, `MixedDice`, `ALL_36`, `ALL_21`, `all_6_double`, `all_15_mixed`. Not `dice_gen.rs` |
| `crates/engine/src/inputs/expert.rs` | 23 / 3 | `PipCount.kt` | `pip_count` (the 167 test) |
| `crates/logic/src/bg_move.rs` | 77 / 4 | `BgMove.kt` | Turns an old/new position pair into ordered checker steps, for AI animation and announcements |
| `crates/logic/src/bg_move/mixed.rs` | 99 / 7 | `BgMoveMixed.kt` | |
| `crates/logic/src/bg_move/double.rs` | 23 / 3 | `BgMoveDouble.kt` | |

That is ≈ 1,160 lines of code plus ≈ 100 tests.

**Not ported:**
- `dice_gen.rs` (fastrand): the game uses its own persisted, seeded RNG.
- `crates/logic/src/cube.rs`: v1 has no cube.
- `wildbg_api.rs`, and the `web`, `ubgi`, `wildbg-c`, `wildbg-wasm`, `coach`
  and `benchmarks` crates.
- The `serde`/`utoipa` attributes.

**Original Kotlin around the port** (package `ge.yet.game.backgammon.engine`,
not under `wildbg/`):
- `BackgammonRules`: per-die legality for the UI, Undo and tap-tap. See
  "Rules the candidate lacks".
- The absolute White/Black board, game flow and persistence mapping.

### Upstream tests to port

Port them to `commonTest` in the same package, one Kotlin test class per
upstream file, keeping the upstream test names in camelCase:

- `position.rs`, 41 tests: game state and phase, the side switch,
  `try_from`, single-checker moves, bear-off legality and move counts. The
  move-count test uses GnuBG position IDs and covers 22 positions and dice.
- `mixed_moves.rs`, 29 tests: bar entry with 1 or 2 checkers, the
  bigger/smaller-die rules, hits that change outcomes, and bear-off
  orderings.
- `double_moves.rs`, 7 tests: entry and blocked entry, and bearing off 4 or
  fewer.
- `conversion.rs`, 3 tests; `dice.rs`, 3 tests; `expert.rs`, 3 tests.
- `bg_move.rs` with `mixed.rs` and `double.rs`, 14 tests.

**Brief test → upstream coverage.** Rows marked *new* are original tests
that must be added:

| Brief test | Upstream tests |
|---|---|
| Move generation per die and for doubles | `all_positions_after_moving_mixed`, `all_positions_after_moving_double`, `number_of_moves_for_various_positions_and_dice`, `two_bear_offs_from_same_pip`, `bearoff_4_or_bearoff_less` |
| Both-dice and higher-die rule | `could_enter_with_either_die_but_must_use_bigger_one`, `forced_only_smaller_die`, `bigger_die_cannot_move_initially`, `only_entering_with_smaller_die_allows_two_checkers_to_move`; *new*: higher die forced with no checker on the bar (a position where either die alone is playable but not both) |
| Entry from the bar, including a closed board | `cannot_enter_with_two_checkers_on_bar`, `cannot_enter_with_one_checker_on_bar`, `cannot_enter_from_the_bar`, `enter_all_four_from_the_bar`, `can_enter_both_with_three_on_the_bar`; *new*: a fully closed board for each of the 21 rolls returns the identical position |
| Bear-off with an empty point | `can_move_will_bear_off_skipping`, `cannot_move_bear_off_skipping_illegal_because_other_checkers`, `use_smaller_die_from_bigger_pip_case_*`, `forced_bearoff` |
| Hit and re-entry | `move_single_checker_hit_opponent`, `final_position_but_different_move_because_die1_hits_opponent` / `die2`, `hits_opponent_when_entering_and_cannot_move_afterwards`; *new*: hit then re-entry across one side switch |
| Single, gammon and backgammon | `game_state_normal`, `game_state_gammon`, `game_state_bg_when_on_bar`, `game_state_bg_when_not_on_bar`, `game_phase_win_or_lose_*` |
| Pip count 167 at the start | `pip_count_starting_pos`, `starting_position_is_correct_and_symmetric` |
| No-legal-move pass | `cannot_user_either_die`, `cannot_enter_from_the_bar`; *new*: `BackgammonRules` reports zero playable dice |

### LICENSE and NOTICE

`engine/wildbg/LICENSE` holds the verbatim text of upstream `LICENSE-APACHE`
at the commit (11,357 bytes, blob `261eeb9e9f8b2b4b0d119366dda99c6fd7d35c64`).
The Chess port's `LICENSE` file has the same Apache-2.0 text and can be
copied.

`engine/wildbg/NOTICE`:

```text
Backgammon rules engine and evaluator (this directory)

Ported from wildbg, https://github.com/carsten-wenderdel/wildbg
at commit d000b0e3c9b143640636882a657f27e67c89361f.
Copyright (c) 2023 Carsten Wenderdel and the wildbg contributors.
wildbg is dual-licensed under the Apache License, Version 2.0 or the MIT
License, at the licensee's option. Funfolio uses it under the Apache License,
Version 2.0 (see LICENSE in this directory).

Modified for Funfolio (Apache-2.0 section 4(b)):
- translated from Rust to common Kotlin; package ge.yet.game.backgammon.engine.wildbg;
- every top-level declaration made `internal`, so the engine stays inside
  the :game:backgammon module;
- the pos! test macro became a Kotlin test helper; the base64 crate was
  replaced by kotlin.io.encoding.Base64;
- not ported: dice_gen.rs, onnx.rs (the tract runtime; replaced by an original
  Kotlin forward pass), logic/cube.rs, wildbg_api.rs, and the web, ubgi,
  wildbg-c, wildbg-wasm, coach and benchmarks crates.
No move-generation, scoring, input-encoding or search algorithm was changed.

Neural-network weights (resource files backgammon_contact.bin and
backgammon_race.bin) were converted from data/0021/contact.onnx and
data/0022/race.onnx of https://github.com/carsten-wenderdel/wildbg-training
at commit 3c9f2655bd7ca26e4991af24732004a2a425a061, dedicated to the public
domain under CC0 1.0 Universal by Carsten Wenderdel.
SHA-256 of the source files:
  contact.onnx 571ec42718fb8292a1839488b5c725c3e14d181d5ff7095b83f196c77ef2235a
  race.onnx    38cd62273dd4815641daf88c3e3bec5cc23dacf8e2f2706faf3860dbf2af7ab1
```

Each ported Kotlin file starts with a header in the Chess style:

```kotlin
// Ported from https://github.com/carsten-wenderdel/wildbg at commit d000b0e3c9b143640636882a657f27e67c89361f,
// file crates/engine/src/position/mixed_moves.rs.
// Licensed under the Apache License, Version 2.0 (wildbg: Apache-2.0 OR MIT); see LICENSE and NOTICE in this directory.
// Modified: translated from Rust to common Kotlin, package renamed, declarations made internal.
```

## Decision for the AI

**Chosen: option 1, port the candidate's AI.** The network serves levels 4
and 5. Levels 1–3 are original Kotlin from the brief.

**Files**, in package `ge.yet.game.backgammon.engine.wildbg.eval`, all
`internal`:

| Upstream file | Code / tests | Kotlin file |
|---|---|---|
| `crates/engine/src/inputs.rs` | 183 / 3 | `Inputs.kt` (TD-style 4-units-per-point encoding; `ContactInputs` 202, `RaceInputs` 186) |
| `crates/engine/src/probabilities.rs` | 186 / 12 | `Probabilities.kt` (6 outcomes, `equity()` = 1/2/3-weighted, normalisation) |
| `crates/engine/src/evaluator.rs` | 196 / 7 | `Evaluator.kt` (`Evaluator`, `BatchEvaluator`, `best_position_by_equity`, `positions_and_probabilities_by_equity`, `RandomEvaluator`, the test fake) |
| `crates/engine/src/composite.rs` | 104 / 9 | `CompositeEvaluator.kt` (contact vs race selection; file loading replaced by resource loading) |
| `crates/engine/src/multiply.rs` | 60 / 2 | `MultiPlyEvaluator.kt` (1-ply-ahead average over the 21 rolls) |
| `crates/engine/src/onnx.rs` | — | **not ported.** It wraps the `tract` runtime. Replace it with an original `MlpEvaluator.kt` (`ge.yet.game.backgammon.engine`): Gemm → activation × 3 → Gemm → softmax over flat `FloatArray` weights, batched as a matrix–matrix product |

**Weights:**
- Contact net: `data/0021/contact.onnx` (751,989 B), 202→300→250→200→6,
  HardSigmoid, ≈ 187.6k parameters.
- Race net: `data/0022/race.onnx` (732,651 B), 186→300→250→200→6, ReLU,
  ≈ 182.8k parameters.
- Both come from wildbg-training at `3c9f2655…`, CC0-1.0. The op lists were
  checked by string scan: each file has only `Gemm`, the activation and
  `Softmax`.
- They are newer than the copies on wildbg's `nets` branch (race #16 and
  contact #17, commit `8c42b06f2ff4868431fc0372b2787e612537317d`, MIT/Apache),
  and CC0 is the cleanest licence for data.

**Format:**
- A one-off conversion script turns each ONNX file into a flat little-endian
  `float32` file with a small header (layer sizes, activation). Store it as a
  moko file resource `backgammon_contact.bin` / `backgammon_race.bin`.
- The script is a maintainer tool kept outside the app. It must assert the
  exact op list and shapes.
- Size: ≈ 1.48 MB in float32, ≈ 0.74 MB if float16 is allowed (open
  question 6).
- A golden test pins the network output for the starting position and a few
  race positions against values recorded once with upstream wildbg at the
  pinned commit, run with the same nets.

**Levels (recommended mapping):**

| Level | Source | Method | Budget |
|---|---|---|---|
| 1 Novice | original | Random legal play, but takes a direct bear-off (brief) | 100 ms |
| 2 Casual | original | Greedy: hit, make a point, then safety (brief) | 200 ms |
| 3 Club | original | 1-ply over the brief's hand-weighted features (pip count, blots in reach over 36 rolls, made points, primes, anchors, bar, home points, race/contact) | 400 ms |
| 4 Strong | wildbg port | Network evaluation of every full play (`best_position_by_equity`, wildbg's 0-ply) | 900 ms |
| 5 Expert | wildbg port | Level 4, then `MultiPlyEvaluator` on the top 6 plays (opponent's best reply averaged over 21 rolls). If the deadline is near, it returns the best play evaluated so far | 1500 ms |

The race network replaces the brief's level-5 "race table".

**What each option could supply:**

| Option | Levels | Notes |
|---|---|---|
| 1. Port the AI (chosen) | 1–5 (1–3 original, 4–5 network) | Strongest. Adds ≈ 0.75–1.5 MB of weights and an original MLP runner |
| 2. Port only the evaluation features, write the search | 1–3 only | wildbg has **no expert features**: `inputs/expert.rs` holds only `pip_count`, and its README says it uses none. Its raw TD encoding is useless without the network. So option 2 gives nothing beyond option 3 except the pip count |
| 3. All original (the brief) | 1–5, with 4–5 limited by hand-tuned weights | No size cost. Levels 4–5 will play clearly weaker than the network |

## Rules the candidate lacks, or does differently

1. **The engine sees only the side to move.**
   - `Position` is always from "x"'s point of view: x moves 24 → 1, its bar
     is index 25, and o's bar is 0.
   - `all_positions_after_moving` returns positions that are already
     side-switched.
   - The port keeps this. The original game layer stores the absolute
     board: the brief's 26 slot counts per side, with White = x when White
     moves and `sides_switched()` when Black moves.
   - White's numbering already matches the brief (White 24 → 1, entry point
     25 − n). Black's mirror is `sides_switched`.
2. **There is no move type and no per-die legality.**
   - wildbg generates *final positions* for a whole roll. The UI needs
     single-die steps, tap targets, per-die Undo and the hint's "best next
     single move".
   - Original `BackgammonRules` code adds this:
     - At the roll, compute the set of legal final positions.
     - A single step (`try_move_single_checker` with one unused die) is
       legal if and only if some ordering of the remaining dice leads from
       the result to a position in that set.
     - Depth is at most 4 and the node count is small.
   - Because of this, the both-dice, higher-die and doubles rules hold step
     by step without being coded a second time.
   - `BgMove` gives the AI's chosen play as ordered steps for animation.
3. **No opening roll and no turn flow.** The opening roll (one die each,
   rerolled on a tie, the higher die moves first using both dice), Roll,
   Done, the No-legal-move pass and Resign (a single game) are original game
   code.
4. **Dice RNG.** wildbg uses `fastrand` in `dice_gen.rs`, which is not
   ported. Use the module's seeded RNG and save its state (brief
   persistence).
5. **Doubling cube.** The engine is cubeless. `logic/cube.rs` exists and is
   not ported (v1 has no cube). Network equities are cubeless money
   equities, which is the right objective for single games.
6. **Scoring.** wildbg's backgammon test is "the loser has borne off none and
   has a checker on its bar or in the winner's home board". This matches the
   brief exactly. Points 1/2/3 come from `GameResult`. No change is needed.
7. **Rust `debug_assert!`.** Map to `require` or `check` only where cheap.
   Otherwise drop it in release, as upstream does.
8. **Wording.** wildbg says "pip" for a board point. Keep the upstream names
   inside `wildbg/` for traceability. The original layer uses the brief's
   "point".

## Risks

- **R1. The brief changes.** The brief and its "Evidence" line say that no
  permissive engine fits, and that the AI is original. Both statements must
  be amended once the owner approves.
- **R2. Upstream maturity.**
  - wildbg calls itself "alpha" and has a single main maintainer. We pin a
    commit and own the port, so upstream churn cannot break us.
  - The rules engine has strong tests and no open rule bugs.
  - Its strength claim (error rate ≈ 5.9 against GnuBG 2-ply) is from the
    README and is not verified here.
- **R3. Think-time budget (unmeasured).**
  - Level 5's reply averaging may exceed 1500 ms on a mid-range phone, above
    all on Kotlin/Native and for doubles with very many plays.
  - Required gate before the level table is fixed: a benchmark of
    `MlpEvaluator` and move generation on a mid-range Android phone and an
    iPhone, run on `Dispatchers.Default`.
  - Mitigations: batched matrix–matrix inference, top-N pruning (6 → 4),
    an anytime deadline, and a fallback to level 4's choice.
- **R4. App size:** +0.75 MB (float16) to +1.5 MB (float32) of resources.
- **R5. Weight provenance.**
  - The wildbg-training README says the first rollouts used random moves and
    later ones used the project's own nets. GnuBG appears only as a
    measuring stick.
  - We did not audit every rollout CSV. The CC0 dedication covers the files
    as published.
  - Contrast `raccoon` (#10), whose nets are trained on GnuBG outputs. It
    was rejected for that reason.
- **R6. Conversion fidelity.** The ONNX → `.bin` conversion and the HardSigmoid
  definition (`max(0, min(1, x/6 + 0.5))`, PyTorch's) must match. The golden
  test against upstream outputs guards this.
- **R7. Difficulty gap.** Level 3 (original features) and level 4 (network)
  may differ in strength more than the names suggest. Tune level 3 against
  level 4 in self-play duels. If level 4 is too strong for "Strong", add
  equity noise.

## Open questions for the owner

1. **Port the rules from wildbg** (Apache-2.0, elected from Apache-2.0 OR MIT)
   instead of writing an original move generator? *Recommend:* yes.
2. **Ship the CC0 wildbg networks** for levels 4–5 (option 1), or keep the
   whole AI original (option 3)? *Recommend:* option 1.
3. **Accept the level mapping above**: 1–3 original, 4 = network 0-ply,
   5 = network plus reply averaging, with the race network replacing the
   "race table". *Recommend:* yes, subject to the R3 benchmark.
4. **Licence election:** Apache-2.0 (patent grant, same as Chess) or MIT
   (shorter, same as Checkers)? *Recommend:* Apache-2.0.
5. **Which nets:** the newest CC0 nets from wildbg-training (#21 contact,
   #22 race), or the `nets`-branch copies (#17, #16) under MIT/Apache?
   *Recommend:* the CC0 #21/#22.
6. **Float16 weights** (0.74 MB, a tiny accuracy loss) or float32 (1.48 MB)?
   *Recommend:* float16 if the golden test's equity tolerance (≤ 0.005) holds.
