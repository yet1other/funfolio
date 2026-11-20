# Stage 2 (optional): find an open-source engine for <Game>

Use this stage when the rules or the AI are large (Chess, Checkers,
Backgammon). Skip it when the brief says that the rules are small enough to
write as original Kotlin (Dominoes).

## 1. Your task

You are a research engineer for Funfolio. Find an open-source engine for
**<Game>** that we can port to pure Kotlin, so that the developer does not
write the rules and the AI from the start. Write a decision document. Do not
write code.

## 2. Read these files first

1. `docs/miniapp/proposals/game.<id>/brief.md`: the rules, the AI levels and
   their think-time limits.
2. `docs/miniapp/proposals/game.backgammon/engine-decision.md`: the model for
   your document.
3. `game/chess/` and `game/checkers/`: how an engine port sits behind one
   adapter, with its `LICENSE`, `NOTICE` and upstream tests.

## 3. Licence rules (do not change these rules)

- Accept only MIT, Apache-2.0, BSD-2-Clause, BSD-3-Clause, ISC, zlib,
  Unlicense, or CC0 for data.
- Do not use, read or port GPL, LGPL, AGPL, MPL or "non-commercial" code. Do
  not open its source.
- A repository with no licence file is not open source. Reject it.
- Neural-network weights are data. Their licence must allow redistribution
  in a commercial app; if it is not clear, reject the weights.
- Read each licence file at a fixed commit. Record the full commit SHA. Do
  not trust a README badge.

## 4. Candidates and criteria

Examine at least eight candidates (GitHub, GitLab, Codeberg).
**Game-specific:** list the known candidates here.

| Criterion | What to check |
|---|---|
| Licence | An accepted licence, at a fixed commit |
| Rules | Each rule in the brief, one by one |
| Tests | Upstream tests that we can port with the code |
| Port cost | Language, size in lines, native or platform dependencies. The port must be pure Kotlin in `commonMain`, with no JNI and no platform API |
| AI | Is there a player? How strong? What does it need (weights, tables, their size in MB)? |
| Speed | Move generation time, and AI think time against the brief's limits on a mid-range phone |
| Activity | Last commit, open issues about rule bugs |

## 5. What to deliver

Write `docs/miniapp/proposals/game.<id>/engine-decision.md` with:

1. the candidate table;
2. **the rules decision:** the repository, the commit SHA, the licence, the
   files to port, the Kotlin package (`ge.yet.game.<id>.engine.<name>`), the
   upstream tests to port, and the exact `LICENSE` and `NOTICE` text;
3. **the AI decision:** port the candidate's AI, port only its evaluation, or
   write original code; say which levels (1–5) each option supplies;
4. the rules that the candidate lacks or does differently, and how the port
   must change them (in original code around the port, not inside it);
5. the risks, each with a mitigation, and the open questions for the owner,
   each with a recommendation.

If no candidate is acceptable, say so, and recommend original Kotlin with
public rule sources for the tests.

## 6. Delivery

- Make a branch `docs/<id>-engine-decision` in a worktree. Commit only
  `engine-decision.md`, with `git commit -- <path>`. Do not use `--amend`. Do
  not push or merge.
- Report: the two decisions in two sentences, the candidate table, and the
  open questions.
