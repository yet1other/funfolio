# Prompt 4: music and sound for Backgammon

## 1. Your task

You are the sound designer and composer for the Backgammon MiniApp,
`:game:backgammon`. The game is on `main`, with a temporary audio program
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
   `docs/miniapp/proposals/game.backgammon/brief.md`.
5. The Chess and Checkers audio, which the owner accepted. Use it as your
   model:
   - `game/chess/src/commonMain/kotlin/ge/yet/game/chess/audio/`;
   - `game/checkers/src/commonMain/kotlin/ge/yet/game/checkers/audio/`;
   - their tests: `ChessAudioAnalysis`, `ChessAudioTest` and
     `ChessAudioPreviewTest`.
6. The seam in `game/backgammon/.../audio/`: `BackgammonAudioPlayer`,
   the adapter and `BackgammonTension`.

## 3. What the engine can and cannot do

The Chess and Checkers composer found these limits. Design around them:

- The engine cuts a music note off at the end of its slot. It does not
  let the note fade. Every music voice must fade to silence before its
  slot ends. The shared `SoftPad` and `GlassBell` presets click because of
  this.
- There is no delay inside one trigger. To get a rolled cadence, build
  the notes inside one voice, and give each later note a delayed envelope.
- A control change (`intensity`) is instant, not smooth. Keep the layers
  that react to it quiet.

## 4. The sound we want

### 4.1 Music

The brief suggests "D Dorian, 64 BPM, piano and pad". Chess already uses
D Dorian at 66 BPM with felt piano. **Do not repeat Chess.** Backgammon
must sound like its own place: a warm courtyard at dusk, an old game
between friends.

- Use plucked or hammered string voices (an original oud-like or
  dulcimer-like pluck), a soft frame-drum tap at most, and a low drone.
- Use 70–84 BPM. Choose a modal centre that is not D Dorian or G
  Mixolydian, for example A Phrygian dominant or E Aeolian.
- Use no drum kit and no kick drum.
- Write original material only. Do not imitate a real folk song, a known
  melody, a game soundtrack or commercial music.
- The loop must not become annoying in a 20-minute game. Use sections,
  seeded variation and humanization, as Chess does.
- Use one `intensity` control, driven by `setTension`. Map it to two or
  three layers. The layers come in when a checker is on the bar, when blots
  are in reach, and in a close race.
- Lower the music density while the AI thinks (see the brief).

### 4.2 SFX

Each SFX must be short and dry, with a wood, felt or paper character. Do
not use an arcade "bleep".

| Event | Direction |
|---|---|
| `onRoll` | **The most important sound.** Two dice shaken in a cup, then two or three dry clicks on felt, then they settle. Use about eight seeded variants, so that no two rolls sound the same. |
| `onSelect` | A very quiet felt touch. |
| `onMove` | A wooden disc slid onto paper, then set down: a short low thock. Use five seeded variants. It must differ from the Checkers `step` (a different pitch and body). |
| `onHit` | A brighter knock, then a short paper slap. |
| `onEnter` | `onMove`, a little higher. |
| `onBearOff` | A soft slide of a disc into the tray, a little upward. |
| `onIllegal` | A dull, very short muted knock. It is quieter than `onMove`. |
| `onNoMove` | One low felt tap. |
| `onWin(Single)` | A rolled cadence of three to five notes in the music's key and voice. |
| `onWin(Gammon / Backgammon)` | The same cadence, then one bell-like note. Gammon and Backgammon must each sound a little larger. |
| `onLoss` | The same voice, a calm falling cadence. |
| `onNewBest` | A felt and paper stamp, as in Chess. |

Tonal SFX must sit in the music's key.

## 5. Rules (do not change these rules)

- Keep the `BackgammonAudioPlayer` seam. Do not change the Store, the
  rules, the AI, persistence or the UI.
- Start from `:miniapp:audio-presets`, and tune presets only through their
  public controls. Write game-owned declarations where no preset fits.
- Do not add a shared preset in this task. If a wooden-piece preset for
  all board games is useful, say so in the report.
- Do not depend on `:game:chess` or `:game:checkers`. Copy an idea, not a
  dependency.
- Do not import audio `internal` packages, `MiniAppAudioEngine`, platform
  sinks or native players. Do not use audio files.
- Stay inside the budgets in `performance-budgets.md`.
- Use stable seeds for each role.
- Mix: a move must be at least 8 dB louder than the loudest music. The
  SFX peak must stay well under the SFX-bus limiter.

## 6. Verification

1. Write acoustic tests for each new voice and each SFX, in the same way
   as Chess:
   - peak, the first 60 ms, brightness and length;
   - the pitch direction of cadences;
   - all score notes are in the key;
   - no clicks in the music;
   - the music gets louder with intensity;
   - the tension values pass through.
2. Make the WAV preview writer (an env-gated `iosTest`, as Chess has).
   Render these files to your scratch folder, not to the repository:
   - 60 s of music at intensity 0, 0.5 and 1;
   - each SFX alone, and eight roll variants in sequence;
   - one 30 s game mix.
3. Run:
   ```bash
   ./gradlew :game:backgammon:allTests :game:backgammon:verifyMiniApp
   ./gradlew :miniapp:audio:allTests :miniapp:audio-presets:allTests
   ./gradlew :androidApp:assembleDebug
   ```
4. Check on the Android emulator with a temporary allowlist entry, and
   revert it before you commit. Use the emulator, not the owner's
   connected phone. The music starts. It pauses in the background and
   resumes. A game with a hit and a bear-off plays with no errors.

## 7. Delivery

- Make a branch from `main`: `feat/backgammon-audio`. Commit by explicit
  paths (`git commit -- <paths>`). Do not push or merge.
- Do not touch the owner's uncommitted files (`store-assets/`,
  `tools/store_screenshots/`, `app/iosApp/KotlinMultiplatformLinkedPackage/`,
  `.github/`, `.swiftpm-locks/`, the Xcode `Package.resolved`).
- Update the "Sound moments" section of the brief to describe what you
  built.
- Report:
  - the musical idea (key, tempo, voices, form);
  - the intensity mapping;
  - the SFX table as built;
  - the WAV paths;
  - the commands that you ran and their exit codes;
  - what you could not check.
