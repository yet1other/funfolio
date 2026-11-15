package ge.yet.game.fallingblocks.ui.motion

import androidx.compose.runtime.Composable
import ge.yet.game.uikit.motion.rememberReducedMotion

internal data class FallingBlocksMotionPolicy(
    val spatialMotionEnabled: Boolean,
    val moveDurationMillis: Int,
    val rotateDurationMillis: Int,
    val lockDurationMillis: Int,
    val lineClearDurationMillis: Int,
    val levelDurationMillis: Int,
    val scoreDurationMillis: Int,
    val gameOverDurationMillis: Int,
    val opacityDurationMillis: Int,
    val hardDropBeamDurationMillis: Int,
    val hardDropImpactDurationMillis: Int,
    val lineClearFlashDurationMillis: Int,
    val lineClearCollapseDurationMillis: Int,
)

internal fun fallingBlocksMotionPolicy(reducedMotion: Boolean): FallingBlocksMotionPolicy =
    if (reducedMotion) {
        FallingBlocksMotionPolicy(
            spatialMotionEnabled = false,
            moveDurationMillis = 0,
            rotateDurationMillis = 0,
            lockDurationMillis = 0,
            lineClearDurationMillis = 0,
            levelDurationMillis = 0,
            scoreDurationMillis = 0,
            gameOverDurationMillis = 0,
            opacityDurationMillis = 72,
            hardDropBeamDurationMillis = 0,
            hardDropImpactDurationMillis = 80,
            lineClearFlashDurationMillis = 90,
            lineClearCollapseDurationMillis = 0,
        )
    } else {
        // Pressed Paper Motion board: snap 60 · lock 60 · hard drop 150 · row fold
        // 280 (cascading 90 ms a row) · level page-turn 600 · top out 1200.
        FallingBlocksMotionPolicy(
            spatialMotionEnabled = true,
            moveDurationMillis = 60,
            rotateDurationMillis = 60,
            lockDurationMillis = 60,
            lineClearDurationMillis = 280,
            levelDurationMillis = 600,
            scoreDurationMillis = 160,
            gameOverDurationMillis = 1_200,
            opacityDurationMillis = 90,
            hardDropBeamDurationMillis = 150,
            hardDropImpactDurationMillis = 150,
            lineClearFlashDurationMillis = 180,
            lineClearCollapseDurationMillis = 280,
        )
    }

@Composable
internal fun rememberFallingBlocksMotionPolicy(): FallingBlocksMotionPolicy =
    fallingBlocksMotionPolicy(rememberReducedMotion())
