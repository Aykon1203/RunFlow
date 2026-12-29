package nl.runflow.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object RunFlowColors {
    val Background = Color(0xFF090B0E)
    val Surface = Color(0xFF12161C)
    val SurfaceElevated = Color(0xFF1A2029)
    val Border = Color(0xFF26303D)

    val ElectricLime = Color(0xFFC6FF00)
    val LimeDark = Color(0xFF8DB800)
    val HeartCoral = Color(0xFFFF5252)
    val SportOrange = Color(0xFFFF9100)
    val InfoBlue = Color(0xFF40C4FF)
    val SuccessGreen = Color(0xFF00E676)

    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFF93A0B0)
    val TextMuted = Color(0xFF626F80)
}

private val RunFlowDarkScheme = darkColorScheme(
    primary = RunFlowColors.ElectricLime,
    onPrimary = Color(0xFF090B0E),
    primaryContainer = Color(0xFF233008),
    onPrimaryContainer = RunFlowColors.ElectricLime,
    secondary = RunFlowColors.SportOrange,
    onSecondary = Color(0xFF090B0E),
    secondaryContainer = Color(0xFF331E06),
    onSecondaryContainer = RunFlowColors.SportOrange,
    tertiary = RunFlowColors.HeartCoral,
    onTertiary = Color.White,
    background = RunFlowColors.Background,
    onBackground = RunFlowColors.TextPrimary,
    surface = RunFlowColors.Surface,
    onSurface = RunFlowColors.TextPrimary,
    surfaceVariant = RunFlowColors.SurfaceElevated,
    onSurfaceVariant = RunFlowColors.TextSecondary,
    outline = RunFlowColors.Border,
    error = RunFlowColors.HeartCoral,
    onError = Color.White
)

private val RunFlowTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 52.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-1.5).sp
    ),
    displayMedium = TextStyle(
        fontSize = 36.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun RunFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RunFlowDarkScheme,
        typography = RunFlowTypography,
        content = content
    )
}
