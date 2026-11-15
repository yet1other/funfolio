package ge.yet.game.uikit.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// The owner chose the platform fonts over bundled Source Serif 4 and Inter, so
// the serif and sans roles resolve to the system faces.
val AnthropicSans = FontFamily.SansSerif
val AnthropicSerif = FontFamily.Serif
val AnthropicMono = FontFamily.Monospace

/** Tabular figures, so changing scores do not shift sideways. */
const val TabularFigures = "tnum"

/**
 * Pressed Paper type scale (Tokens board, section 2).
 *
 * Board styles map to Material roles as follows. Roles the board does not name
 * (displayMedium, displaySmall, headlineSmall, titleSmall, bodySmall) fill the
 * gaps of the same ladders so graded callers keep a sensible step.
 *
 * | Board style   | Role           | Spec                         |
 * |---------------|----------------|------------------------------|
 * | score display | displayLarge   | Serif 400 56/60, −1.5%, tnum |
 * | display       | headlineLarge  | Serif 400 34/40, −1%         |
 * | headline      | headlineMedium | Serif 400 28/34              |
 * | title-serif   | titleLarge     | Serif 400 22/28              |
 * | title         | titleMedium    | Sans 600 17/24               |
 * | body-lg       | bodyLarge      | Sans 400 17/26               |
 * | body          | bodyMedium     | Sans 400 15/22               |
 * | label         | labelLarge     | Sans 500 15/20               |
 * | overline      | labelMedium    | Sans 500 13/18, +6%          |
 * | caption       | labelSmall     | Sans 400 12/16               |
 */
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-0.015).em,
        fontFeatureSettings = TabularFigures,
    ),
    displayMedium = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.015).em,
        fontFeatureSettings = TabularFigures,
    ),
    displaySmall = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.01).em,
    ),
    headlineLarge = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.01).em,
    ),
    headlineMedium = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = AnthropicSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 26.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.06.em,
    ),
    labelSmall = TextStyle(
        fontFamily = AnthropicSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)