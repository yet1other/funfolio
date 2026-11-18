# Prompt 1: find an open-source Backgammon engine

## 1. Your task

You are a research engineer on Funfolio. Find open-source code that can give
the Backgammon MiniApp its rules, and if possible its AI, so that later
agents do not write a new engine from zero. The project is open source, so
it can port code that has a permissive licence into Kotlin.

Do not write app code in this task. Write one decision document.

## 2. Read these files first

1. `AGENTS.md`.
2. `docs/miniapp/proposals/game.backgammon/brief.md`. Read the sections
   "Rules", "AI" and "Engine tests to write".
3. The two engines that we ported before. Use them as the model for the
   port:
   - `game/chess/src/commonMain/kotlin/ge/yet/game/chess/engine/chesslib/`
     with its `LICENSE` and `NOTICE` (kchesslib, Apache-2.0);
   - the Checkers port in `game/checkers/src/commonMain/kotlin/ge/yet/game/checkers/engine/`
     (polish-draughts-java, MIT).

## 3. Licence rules (do not change these rules)

- Accept only these licences: MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause,
  ISC, zlib, Unlicense, or CC0 for data.
- Do not use, read or port GPL, LGPL, AGPL, MPL or "non-commercial" code.
  GNU Backgammon (gnubg) is GPL. Do not open its source.
- If a repository has no licence file, it is not open source. Reject it.
- A neural-network weight file is data. Its licence must allow
  redistribution in a commercial app. If the licence of the weights is not
  clear, reject the weights.
- For each candidate, read the licence file at a fixed commit. Record the
  full commit SHA. Do not trust the licence badge in a README or a package
  index.

## 4. Candidates

Examine these candidates first. Then search GitHub, GitLab and Codeberg for
more candidates ("backgammon engine", "backgammon move generator",
"backgammon AI", "TD-Gammon"). Examine at least eight candidates in total.

- DeepMind OpenSpiel, `open_spiel/games/backgammon/` (C++, reported as
  Apache-2.0). It has the full rules and tests.
- wildbg (Rust, a neural-network backgammon engine). Verify its licence and
  the licence of its weights.
- bgammon (Go, an online backgammon server). Verify its licence.
- TD-Gammon reimplementations in Python or JavaScript. Verify each licence.
- Any Kotlin, Java or Swift backgammon library.

## 5. Criteria

Score each candidate against these criteria:

| Criterion | What to check |
|---|---|
| Licence | One of the accepted licences, at a fixed commit |
| Rules | Each rule in the brief: the use-both-dice rule, the higher-die rule, bar entry, bearing off from an empty point, hits, doubles, single, gammon and backgammon |
| Tests | Upstream tests that we can port with the code |
| Port cost | The language, the size in lines, and native or platform dependencies. Our port must be pure Kotlin in `commonMain`, with no JNI and no platform API |
| AI | Does it include a player? How strong is it? What does it need: a weight file, lookup tables, its size in MB? |
| Speed | The time to generate all plays for one roll, and the AI's time to choose a move. Our limits are 100 ms (level 1) to 1500 ms (level 5) on a mid-range phone |
| Activity | The last commit, open issues about rule bugs |

## 6. What to deliver

Write `docs/miniapp/proposals/game.backgammon/engine-decision.md`. It must
contain:

1. A table of all the candidates, scored against the criteria.
2. **The decision for the rules:**
   - the candidate, its repository, the commit SHA and the licence;
   - the list of files to port, and the Kotlin package for them
     (`ge.yet.game.backgammon.engine.<name>`);
   - the upstream tests to port;
   - the text for `LICENSE` and `NOTICE`.
3. **The decision for the AI.** Use one of these three options:
   - port the candidate's AI: give the files, the weights, the size and
     the licence;
   - port only the evaluation features, and write the search as original
     code;
   - write the whole AI as original code, as the brief says.

   Say which levels (1–5) each option can supply.
4. The rules that the candidate does not have, or that differ from the
   brief. Example: the candidate uses the cube, or it has no backgammon
   (triple) score. Say how the port must change them.
5. The risks, and the open questions for the owner.

If you find no acceptable candidate for the rules, say so clearly. Then
recommend the original Kotlin engine that the brief describes, and list the
public rule sources that the tests must follow.

## 7. Delivery

- Make a branch from `main`: `docs/backgammon-engine-decision`. Commit
  only `engine-decision.md`, and commit it by its explicit path. The owner
  has staged files of their own. A plain `git commit` would include those
  files, so use `git commit -- <path>`.
- Do not push or merge.
- Report:
  - the two decisions, in two sentences;
  - the candidate table;
  - the open questions.
