package ge.yet.game.chess.audio

import ge.yet.game.miniapp.audio.NoiseColor
import ge.yet.game.miniapp.audio.OscillatorShape
import ge.yet.game.miniapp.audio.audioProgram
import ge.yet.game.miniapp.audio.hz
import ge.yet.game.miniapp.audio.ms
import ge.yet.game.miniapp.audio.presets.ForestNight
import ge.yet.game.miniapp.audio.presets.PlacementClick
import ge.yet.game.miniapp.audio.presets.PowerUp
import ge.yet.game.miniapp.audio.presets.SuccessSweep
import ge.yet.game.miniapp.audio.presets.WoodenPlacementThock

/**
 * Chess's original program. Presets first (the brief's sound table), renamed
 * to their roles and tuned only through public controls; game declarations
 * only where no preset fits: the capture slap, the rook's second thock, the
 * check bell, the blocked tone, the mate bell, the draw chords and the stamp.
 *
 * The ambience is a quiet room: ForestNight at low density and gain. The host's
 * Music setting decides whether it plays.
 */
internal val ChessProgram = audioProgram {
    tempo(72f)
    include(ForestNight(name = "chess_room", seed = 0xC4E55L, gain = 0.22f, density = 0.10f, stereo = 0.6f))

    include(PlacementClick(name = ChessAudio.Select.value, gain = 0.22f))
    include(WoodenPlacementThock(name = ChessAudio.Move.value, gain = 0.9f))
    include(PowerUp(name = ChessAudio.Promote.value, gain = 0.26f))
    include(SuccessSweep(name = ChessAudio.MateSweep.value, gain = 0.34f))

    // Paper slap layered on the thock when a piece is taken.
    sfx(ChessAudio.CaptureSlap.value) {
        noise(NoiseColor.WHITE, seed = 0xC4A7L, gain = 0.16f)
        noise(NoiseColor.PINK, seed = 0xC4A8L, gain = 0.10f)
        envelope(attack = 1.ms, decay = 28.ms, sustain = 0.05f, release = 40.ms)
        bandPass(center = 2_400.hz, resonance = 0.22f)
    }
    // The rook's thock in a castle: lower and drier than the king's.
    sfx(ChessAudio.CastleRook.value) {
        oscillator(OscillatorShape.SINE, gain = 0.18f)
        noise(NoiseColor.BROWN, seed = 0xC4A9L, gain = 0.05f)
        pitch(140.hz, 70.hz, 60.ms)
        envelope(attack = 6.ms, decay = 44.ms, sustain = 0.08f, release = 50.ms)
        lowPass(700.hz, resonance = 0.06f)
    }
    // A single glass-bell note in the middle register: an alert, not an error.
    sfx(ChessAudio.Check.value) {
        partial(1f, gain = 0.20f)
        partial(2.76f, gain = 0.07f) { envelope(attack = 1.ms, decay = 180.ms, sustain = 0f, release = 120.ms) }
        partial(5.40f, gain = 0.03f) { envelope(attack = 1.ms, decay = 90.ms, sustain = 0f, release = 60.ms) }
        pitch(660.hz, 660.hz, 1.ms)
        envelope(attack = 2.ms, decay = 260.ms, sustain = 0.12f, release = 320.ms)
    }
    // A low, muted two-step: a quick drop of a fifth, dull and short.
    sfx(ChessAudio.Blocked.value) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.16f)
        oscillator(OscillatorShape.SQUARE, gain = 0.04f)
        pitch(196.hz, 131.hz, 90.ms)
        envelope(attack = 2.ms, decay = 60.ms, sustain = 0.25f, release = 70.ms)
        lowPass(600.hz, resonance = 0.10f)
    }
    // The bell that resolves the mate cadence, a fourth above the check bell's note.
    sfx(ChessAudio.MateBell.value) {
        partial(1f, gain = 0.22f)
        partial(2.0f, gain = 0.08f) { envelope(attack = 1.ms, decay = 320.ms, sustain = 0f, release = 260.ms) }
        partial(3.01f, gain = 0.04f) { envelope(attack = 1.ms, decay = 200.ms, sustain = 0f, release = 160.ms) }
        pitch(880.hz, 880.hz, 1.ms)
        envelope(attack = 3.ms, decay = 420.ms, sustain = 0.18f, release = 520.ms)
    }
    // Two soft chord tones for a draw.
    sfx(ChessAudio.Draw.value) {
        oscillator(OscillatorShape.TRIANGLE, gain = 0.12f)
        oscillator(OscillatorShape.SINE, gain = 0.08f, detuneCents = 386f)
        oscillator(OscillatorShape.SINE, gain = 0.06f, detuneCents = 702f)
        pitch(262.hz, 294.hz, 260.ms)
        envelope(attack = 40.ms, decay = 200.ms, sustain = 0.45f, release = 420.ms)
        lowPass(1_800.hz, resonance = 0.08f)
    }
    // The new-best stamp: a firm pressed thump with a papery top.
    sfx(ChessAudio.Stamp.value) {
        oscillator(OscillatorShape.SINE, gain = 0.24f)
        noise(NoiseColor.PINK, seed = 0xC45EL, gain = 0.08f)
        pitch(120.hz, 60.hz, 90.ms)
        envelope(attack = 1.ms, decay = 70.ms, sustain = 0.10f, release = 90.ms)
        lowPass(1_400.hz, resonance = 0.12f)
    }

    musicBus {
        compressor(threshold = 0.6f, ratio = 2f, attack = 10.ms, release = 120.ms, makeupGain = 1f)
        limiter(ceiling = 0.85f, release = 80.ms)
    }
    sfxBus {
        limiter(ceiling = 0.95f, release = 55.ms)
    }
}
