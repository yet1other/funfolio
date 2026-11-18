# Prompt: compose new music and sound for Chess and Checkers

You are the sound designer and composer for two Funfolio MiniApps: `:game:chess`
and `:game:checkers`. Both games ship on `main`, but they are not on the
allowlist yet. The owner played them and said that the current music and sound
effects do not fit the games at all. Replace both audio programs.

## Read first

1. `AGENTS.md`. Read the section "MiniApp Procedural Audio Authoring" with care.
2. `.agents/skills/miniapp-procedural-audio/SKILL.md` and every reference that it
   routes to (`music-recipes.md`, `sfx-recipes.md`, `public-api.md`,
   `review-checklist.md`).
3. `docs/miniapp/audio/` (all files), and pay special attention to
   `adaptive-music.md`, `patterns.md`, `instruments.md` and
   `performance-budgets.md`.
4. The current programs and their seams. Keep the seams and change the sound:
   - `game/chess/src/commonMain/kotlin/ge/yet/game/chess/audio/` (`ChessProgram`,
     `ChessAudio`, `ChessAudioAdapter`, `ChessAudioPlayer`);
   - `game/checkers/src/commonMain/kotlin/ge/yet/game/checkers/audio/` (the same
     set for Checkers).
5. The "Sound moments" tables in `docs/miniapp/proposals/game.chess/brief.md` and
   `docs/miniapp/proposals/game.checkers/brief.md`. These tables describe the
   events. They do not set the sound. You can replace every "Source" column.

## What is wrong now

- **Ambience.** Chess plays `ForestNight` (crickets and wind). Checkers plays
  `SoftRain`. Nature noise does not fit a board game in a quiet room. There is
  no tonal music.
- **SFX.** Most effects are generic presets (`PlacementClick`, `PowerUp`,
  `SuccessSweep`). They sound like an arcade game, not like wooden pieces on a
  board. The capture "slap" is white noise. The checkers landing notes are a
  triangle plus a saw, so they sound like a synth and not like a disc on wood.
- The two games sound almost the same.

## The sound we want

The visual style is Pressed Paper: warm paper, ink, terracotta, calm and
adult. The sound must match it.

### Music (one track per game, Music setting on by default)

- **Chess:** slow and thoughtful, like a study or a library at night. Use
  sparse, soft piano-like or felt struck voices (an original `GlassBell` or
  `SoftPad` voice, or a new game-owned struck voice) over a very quiet pad.
  Use 60–72 BPM, a minor or modal tonal centre, long rests, and no drums. It
  must not pull the player's attention while the player thinks.
- **Checkers:** lighter and warmer than Chess, like a café or a summer porch.
  Use plucked or marimba-like wooden voices with a gentle walking bass. Use
  80–96 BPM, a major or mixolydian centre, and very light percussion at most
  (a soft wood tick, no kick drum).
- **Adaptive layer.** Each game declares one `control("intensity", …)`. The
  game updates it only on meaningful state changes, never every frame:
  - Chess: higher in check and in the endgame (few pieces left), lower in
    the opening.
  - Checkers: higher when a capture chain is available or when there are few
    pieces left.
  - Map intensity to two or three layers (`reference.map`). Do not swap or
    rebuild programs.
- **Length and variation.** The loop must not become annoying in a 20-minute
  game. Use arrangement sections, seeded degradation and bounded humanization
  (see `music-recipes.md`). A listener must not hear the same 4-bar phrase
  more than about twice in a row.
- **Originality.** Write original material only. Do not transcribe or imitate
  existing pieces (classical works included), game soundtracks, Strudel/Klang
  demos or commercial music.

### SFX

Pieces are wood or heavy paper on a wooden board. Each SFX must be short,
dry and low in pitch, with no "UI bleep" character.

| Role | Chess | Checkers | Direction |
|---|---|---|---|
| select | `select` | `select` | A very quiet felt touch. Barely audible. |
| move | `move` | `step` | A wooden piece set down: a short body thump and a small high click. Chess is heavier (a weighted Staunton piece). Checkers is flatter and brighter (a disc). Each play has a small seeded pitch and gain variation, so ten moves do not sound identical. |
| capture | `capture_slap` | `hop` + `landing_n` | Chess: the captured piece taken off the board, a second, lighter wooden knock. No white noise. Checkers: the landing notes stay a rising series (two semitones per landing), but they use a wooden mallet voice, not a synth. |
| castle | `castle_rook` | – | The same family as `move`, lower, quickly after the king. |
| check | `check` | – | One soft, low bell or a wooden-block alert. It must not sound like an error. |
| promote / king | `promote` | `king` | A small two-note rise in a wooden or bell voice. Not `PowerUp`. |
| blocked | `blocked` | `blocked` | A dull, very short muted knock. It is quieter than `move`. |
| win | `mate_sweep` + `mate_bell` | `win` | A short cadence of three to five notes in the music's key and voice. Not `SuccessSweep`. |
| loss | – | `loss` | The same voice, a falling cadence. Calm, not sad-comic. |
| draw | `draw` | `draw` | Two soft chords that resolve to neither major nor minor. |
| stamp | `stamp` | `stamp` | A paper stamp pressed on a desk: a felt thump and a papery top. |

The SFX must sit in the music's key where they are tonal (check, promote,
win, loss, draw, landings). Then nothing clashes when they play over the
track.

## Rules

- Keep the existing typed `SfxName` sets and the adapter and player seams. You
  can add names, and you must update `allSfx` when you do. For intensity, add
  one semantic method to the `…AudioPlayer` seam (for example,
  `setTension(level)`). Call it from the place that already calls the player
  for game events. Do not change the rules, the AI, persistence or the UI.
- Start from `:miniapp:audio-presets`. Tune a preset only through its public
  controls (name, seed, gain, density, stereo). Write a game-owned declaration
  only when no preset can give the role. If you think that a new shared preset
  is useful to other games (for example, a wooden piece voice), say so in your
  report and stop. Do not add it to `:miniapp:audio-presets` in this task.
- Do not import audio `internal` packages, `MiniAppAudioEngine`, platform sinks
  or native players. Do not use bundled audio files.
- Stay inside the voice, polyphony and processor budgets in
  `performance-budgets.md` on both platforms.
- Use stable per-role seeds. Never derive a seed from time or recomposition.
- Mix: music sits well under the SFX. The SFX peak stays under the SFX-bus
  limiter with headroom. Music and SFX must sound good on phone speakers and
  on headphones.

## Verification

1. Every declaration compiles in `commonTest`. Add deterministic acoustic render
   assertions for each new voice and each changed SFX: peak, RMS window,
   spectral centroid range and length. Follow the existing audio tests.
2. Run these commands:
   ```bash
   ./gradlew :game:chess:allTests :game:checkers:allTests
   ./gradlew :game:chess:verifyMiniApp :game:checkers:verifyMiniApp
   ./gradlew :miniapp:audio:allTests :miniapp:audio-presets:allTests
   ```
3. Render offline previews with the shared PCM renderer in a test-only helper,
   and write WAV files to a scratch folder, not to the repo:
   - 60 s of music for each game at intensity 0, 0.5 and 1;
   - each SFX on its own;
   - one 30 s "game" mix per game: music with a realistic series of moves,
     captures, a check and a win.

   Give the owner the paths, so they can listen before review.
4. Check on a real device or simulator with a temporary allowlist entry, and
   revert the entry before you commit. Check these points: the music starts,
   the Music setting turns it off, the Sound setting turns off the SFX, the
   sound stops when the app goes to the background, and an interstitial mutes
   the game.

## Delivery

- Work on a new branch from `main` (`feat/chess-checkers-audio`). Commit by
  explicit paths. Keep Chess and Checkers in separate commits. Do not push or
  merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/`, `app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.github/`, `settings.gradle.kts`).
- Report:
  - the musical idea of each track (key, tempo, voices, form);
  - the intensity mapping;
  - the SFX table as built;
  - the preview WAV paths;
  - the exact commands that you ran and their results;
  - what you could not check.
