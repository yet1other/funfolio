# Prompt 3: music and sound for Dominoes

## 1. Your task

You are the sound designer and composer for the Dominoes MiniApp,
`:game:dominoes`. The game is on `main`, with a temporary audio program
made from presets. Replace that program with original music and original
sound effects.

## 2. Read these files first

1. `AGENTS.md`, the section "MiniApp Procedural Audio Authoring".
2. `.agents/skills/miniapp-procedural-audio/SKILL.md` and its references
   (`music-recipes.md`, `sfx-recipes.md`, `public-api.md`,
   `review-checklist.md`).
3. All of `docs/miniapp/audio/`, with special care for
   `performance-budgets.md`.
4. The "Sound moments" section in
   `docs/miniapp/proposals/game.dominoes/brief.md`.
5. The Backgammon audio, the newest model:
   - `game/backgammon/src/commonMain/kotlin/ge/yet/game/backgammon/audio/`;
   - its tests: `BackgammonAudioAnalysis`, `BackgammonAudioTest` and
     `BackgammonAudioPreviewTest`;
   - the `presence` control and `onAiThinking`, which thin the music while
     the AI thinks.
6. The Chess and Checkers audio, which the owner also accepted
   (`game/chess/.../audio/`, `game/checkers/.../audio/`).
7. The seam in `game/dominoes/.../audio/`: `DominoesAudioPlayer`, the
   adapter and `DominoesTension`.

## 3. What the engine can and cannot do

The earlier composers found these limits. Design around them:

- The engine cuts a music note off at the end of its slot. It does not
  let the note fade. Every music voice must fade to silence before its
  slot ends. The shared `SoftPad` and `GlassBell` presets click because of
  this. The brief asks for them; replace them with game-owned voices.
- There is no delay inside one trigger. To get a rolled arpeggio or a
  quick run of clacks, build the notes inside one voice, and give each
  later note a delayed envelope. The Backgammon dice use equal-spaced
  partial combs under a delayed attack; read how they work.
- A control change is instant, not smooth. Keep the layers that react to
  it quiet, or fade the control in small steps from the adapter, as the
  Backgammon `onAiThinking` does.

## 4. The sound we want

### 4.1 Music

The brief suggests "Kitchen table": F major, 72 BPM, sparse. The other
games already use these centres and voices. **Do not repeat them:**

| Game | Centre and tempo | Lead voice |
|---|---|---|
| Chess | D Dorian, 66 BPM | felt piano |
| Checkers | G Mixolydian, 88 BPM | wooden marimba |
| Backgammon | A Phrygian dominant, 76 BPM | oud-like pluck |

Dominoes is a sociable evening game at a kitchen table: warm, steady and a
little playful.

- Keep F major (or F Lydian), at 68–76 BPM. A gentle 3/4 or a lilting
  swing feel is welcome.
- Use voices that the other games do not use. For example: an original
  soft tine or electric-piano voice for the lead, a round low plucked bass
  line, and brushes on a soft snare at most.
- Use no drum kit and no kick drum.
- Write original material only. Do not imitate a real song, a known
  standard, a game soundtrack or commercial music.
- The loop must not become annoying in a 20-minute match. Use sections,
  seeded variation, humanization and silent bars, as Backgammon does.
- Use one `tension` control, driven by `setTension`. Map it to two or
  three quiet layers that come in when hands are small, the boneyard is
  empty, or a player is near 100.
- Use a `presence` control for `onAiThinking`, as Backgammon does: some
  layers drop out while an AI thinks.

### 4.2 SFX

The tiles are ceramic-like paper tiles. The sounds are short, dry clacks
and slides, not wood thocks. They must differ from the Checkers `step` and
the Backgammon `move`. Do not use an arcade "bleep".

| Event | Direction |
|---|---|
| `onPlay` | **The most important sound.** A firm tile set down on the table: a bright, short clack with a small body. Use five seeded variants, so that no two plays sound the same. |
| `onSelect` | A light click of a tile lifted. |
| `onDraw` | A tile slid across the mat (filtered noise, about 140 ms), then a soft click. Use three seeded variants. |
| `onPass` | One soft knuckle knock on wood. |
| `onIllegal` | A muted low two-step. It is quieter than `onPlay`. |
| `onDomino` | Three quick clacks in a run: the last tile, and the hand laid down. |
| `onRoundPoints(toPlayer)` | A soft rising arpeggio in the music's key and voice. When the points go to an opponent, make it calmer and shorter. |
| `onBlock` | All hands turned face up: a soft spread of clacks. |
| `onMatchWin` | The arpeggio, then a warm sustained chord that fades inside its length. |
| `onMatchLoss` | The same voice, a calm falling figure. |
| `onNewBest` | A paper stamp, as in Chess and Backgammon. |

Tonal SFX must sit in the music's key.

## 5. Rules (do not change these rules)

- Keep the `DominoesAudioPlayer` seam. Do not change the Store, the
  rules, the AI, persistence or the UI.
- Start from `:miniapp:audio-presets`, and tune presets only through their
  public controls. Write game-owned declarations where no preset fits.
- Do not add a shared preset in this task. If a shared preset would help
  (for example a game piece set down), say so in the report.
- Do not depend on another game module. Copy an idea, not a dependency.
- Do not import audio `internal` packages, `MiniAppAudioEngine`, platform
  sinks or native players. Do not use audio files.
- Stay inside the budgets in `performance-budgets.md`. The Backgammon
  owner had to halve its music render cost after the merge; measure the
  render cost of your music, and report it.
- Use stable seeds for each role.
- Mix: a play must be at least 8 dB louder than the loudest music. The
  SFX peak must stay well under the SFX-bus limiter.

## 6. Verification

1. Write acoustic tests for each new voice and each SFX, in the same way
   as Backgammon:
   - peak, the first 60 ms, brightness and length;
   - the pitch direction of the arpeggios;
   - all score notes are in the key;
   - no clicks in the music, also with `presence` at 0;
   - the music gets louder with tension, and thinner with `presence` at 0;
   - the control values pass through the adapter.
2. Make the WAV preview writer (an env-gated `iosTest`, as Backgammon
   has). Render these files to your scratch folder, not to the repository:
   - 60 s of music at tension 0, 0.5 and 1;
   - each SFX alone, and the five play variants in sequence;
   - one 30 s game mix.
3. Run:
   ```bash
   ./gradlew :game:dominoes:allTests :game:dominoes:verifyMiniApp
   ./gradlew :miniapp:audio:allTests :miniapp:audio-presets:allTests
   ./gradlew :androidApp:assembleDebug
   ```
4. Check on the Android emulator. Use the emulator, not the owner's
   connected phone. If Dominoes is not on the allowlist, add a temporary
   entry and revert it before you commit; if `settings.gradle.kts` has the
   owner's uncommitted changes, do not touch it. The music starts. It
   pauses in the background and resumes. A round with a draw, a pass and a
   domino plays with no errors.

## 7. Delivery

- Make a branch from `main`: `feat/dominoes-audio`.
- Commit only with `git commit -- <paths>`. Do **not** use
  `git commit --amend`, and do not run `git commit` without paths.
- The brief may have the owner's uncommitted changes. If it has, do not
  commit the whole file. Put your "Sound moments" text in your report, and
  the owner merges it.
- Do not push or merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/`, `app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.github/`, `.swiftpm-locks/`, the Xcode `Package.resolved`).
- Report:
  - the musical idea (key, tempo, voices, form);
  - the tension and presence mapping;
  - the SFX table as built;
  - the render cost of the music;
  - the WAV paths;
  - the commands that you ran and their exit codes;
  - what you could not check.
