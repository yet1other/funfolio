# Stage 5: music and sound for Poker

## 1. Your task

You are the sound designer and composer for the Poker MiniApp,
`:game:poker`. The game is on `main` with a temporary audio program made from
presets. Replace it with original music and original sound effects.

## 2. Read these files first

1. `AGENTS.md`, "MiniApp Procedural Audio Authoring".
2. `.agents/skills/miniapp-procedural-audio/SKILL.md` and its references.
3. All of `docs/miniapp/audio/`, with special care for
   `performance-budgets.md`.
4. "Sound moments" in `docs/miniapp/proposals/game.poker/brief.md`.
5. The newest audio, as the model: `game/dominoes/.../audio/` and
   `game/backgammon/.../audio/`, with their `AudioAnalysis`, `AudioTest` and
   `AudioPreviewTest`, and the `presence` control for `onAiThinking`.
6. The seam in `game/poker/.../audio/`.

## 3. What the engine can and cannot do

- A music note is cut at the end of its slot; it does not fade. Every voice
  must fade to silence inside its slot. The shared `SoftPad` and `GlassBell`
  presets click because of this.
- There is no delay inside one trigger. For a rolled chord or a run of clicks,
  build the notes inside one voice with delayed envelopes, or use
  equal-spaced partial combs (see the Backgammon dice).
- A control change is instant. Fade a control in small steps from the
  adapter, as `onAiThinking` does.
- A top-level value declared below the program in the same file can still be
  null when the program is built; this crashed the iOS test process. Keep such
  values in a private object.

## 4. The sound we want

### 4.1 Music

Do not repeat a shipped game. Read every game's `audio/` program first. Today:

| Game | Centre and tempo | Lead voice |
|---|---|---|
| Chess | D Dorian, 66 BPM | felt piano |
| Checkers | G Mixolydian, 88 BPM | wooden marimba |
| Backgammon | A Phrygian dominant, 76 BPM | oud-like pluck |
| Dominoes | F major waltz, 72 BPM | soft tine |

**Game-specific:** the mood words, a key and tempo, and voices that differ
from the table.

- No drum kit and no kick drum. Original material only; do not imitate a
  known song, a game soundtrack or commercial music.
- It must not tire the player in a 20-minute game: sections, seeded variation,
  humanization and silent bars.
- One `tension` control (from `setTension`) on two or three quiet layers, and
  a `presence` control that thins the music while an AI thinks.

### 4.2 SFX

**Game-specific:** a table with one row for each seam method and its sound.
Short, dry sounds with a material character (wood, felt, paper, card,
ceramic). No arcade "bleep". The most frequent sound has several seeded
variants that never repeat back to back. Tonal SFX sit in the music's key.

## 5. Rules (do not change these rules)

- Keep the audio seam. Do not change the Store, the rules, the AI,
  persistence or the UI.
- Presets first, tuned through public controls; game-owned declarations where
  no preset fits. Do not add a shared preset; suggest one in the report.
- Do not depend on another game module. No audio `internal` packages, no
  `MiniAppAudioEngine`, no platform sinks, no audio files.
- Stay inside the budgets. Measure the render cost of the music and compare
  it with the newest game.
- A move must be at least 8 dB louder than the loudest music; SFX peaks stay
  well under the SFX limiter.

## 6. Verification

1. Acoustic tests for each voice and SFX: peak, the first 60 ms, brightness,
   length, pitch direction of cadences, all notes in the key, no clicks
   (also with `presence` at 0), louder with tension, thinner with presence 0,
   and the control values through the adapter.
2. The env-gated WAV preview writer in `iosTest`. Render to your scratch
   folder: 60 s of music at tension 0, 0.5 and 1; each SFX; the variants in
   sequence; a 30 s game mix. Send the most important WAVs with the report.
3. Run:
   ```bash
   ./gradlew :game:poker:allTests :game:poker:verifyMiniApp
   ./gradlew :miniapp:audio:allTests :miniapp:audio-presets:allTests
   ./gradlew :androidApp:assembleDebug
   ```
4. On the Android emulator (not the owner's phone): the music starts, pauses
   in the background and resumes, and a game plays with no errors in logcat.

## 7. Delivery

- Work in a worktree on `feat/poker-audio` from `main`.
- Update "Sound moments" in the brief to what you built. If the brief has the
  owner's uncommitted changes, put the text in your report instead.
- Commit only with `git commit -- <paths>`. Do not use `--amend`. Do not push
  or merge.
- Report: the musical idea, the tension and presence mapping, the SFX table as
  built, the render cost, the WAV paths, the commands with exit codes, and
  what you could not check. Say clearly that nobody has listened yet if that
  is true.
