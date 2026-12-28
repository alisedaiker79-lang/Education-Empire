package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = EmpireNavy950,
    primaryContainer = EmpireNavy700,
    onPrimaryContainer = ImperialGoldLight,
    secondary = CampusEmerald,
    onSecondary = EmpireNavy950,
    secondaryContainer = EmpireNavy800,
    onSecondaryContainer = CampusEmeraldSoft,
    tertiary = AcademicSky,
    onTertiary = EmpireNavy950,
    background = EmpireNavy950,
    onBackground = EmpireIvory50,
    surface = EmpireNavy900,
    onSurface = EmpireIvory50,
    surfaceVariant = EmpireNavy800,
    onSurfaceVariant = EmpireSlate200,
    outline = EmpireSlate600,
    outlineVariant = EmpireNavy700,
    error = AlertCoral,
    onError = EmpireIvory50
)

private val LightColorScheme = lightColorScheme(
    primary = EmpireNavy900,
    onPrimary = EmpireIvory50,
    primaryContainer = EmpireIvory100,
    onPrimaryContainer = EmpireNavy900,
    secondary = CampusEmeraldDark,
    onSecondary = EmpireIvory50,
    secondaryContainer = CampusEmeraldSoft,
    onSecondaryContainer = EmpireNavy900,
    tertiary = AcademicSkyDark,
    onTertiary = EmpireIvory50,
    background = EmpireIvory50,
    onBackground = EmpireNavy950,
    surface = EmpireIvory50,
    onSurface = EmpireNavy950,
    surfaceVariant = EmpireIvory100,
    onSurfaceVariant = EmpireSlate600,
    outline = EmpireSlate400,
    error = AlertCoralDark,
    onError = EmpireIvory50
)

private val EmpireShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EducationEmpireTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = EmpireShapes,
        content = content
    )
}
