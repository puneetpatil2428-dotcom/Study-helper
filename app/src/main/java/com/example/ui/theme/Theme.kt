package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StudySyncExtendedColors(
    val background: Color = StudyBackground,
    val surface: Color = StudySurface,
    val surfaceSubtle: Color = StudySurfaceSubtle,
    val surfaceHover: Color = StudySurfaceHover,
    val onSurface: Color = StudyOnSurface,
    val onSurfaceMuted: Color = StudyOnSurfaceMuted,
    val sidebar: Color = SidebarBg,
    val onSidebar: Color = OnSidebar,
    val onSidebarMuted: Color = OnSidebarMuted,
    val sidebarHover: Color = SidebarHover,
    val sidebarActive: Color = SidebarActive,
    val primaryAccent: Color = StudyPrimaryAccent,
    val secondaryAccent: Color = StudySecondaryAccent,
    val success: Color = StudySuccess,
    val successText: Color = StudySuccessText,
    val successTint: Color = StudySuccessTint,
    val warning: Color = StudyWarning,
    val warningText: Color = StudyWarningText,
    val warningTint: Color = StudyWarningTint,
    val danger: Color = StudyDanger,
    val dangerText: Color = StudyDangerText,
    val dangerTint: Color = StudyDangerTint,
    val outline: Color = StudyOutline,
    val outlineStrong: Color = StudyOutlineStrong
)

val LocalStudySyncColors = staticCompositionLocalOf { StudySyncExtendedColors() }

private val StudySyncLightColorScheme = lightColorScheme(
    primary = StudyPrimary,
    onPrimary = StudyOnPrimary,
    primaryContainer = StudyPrimaryContainer,
    onPrimaryContainer = StudyOnPrimaryContainer,
    secondary = StudySecondary,
    onSecondary = StudyOnSecondary,
    secondaryContainer = StudySecondaryContainer,
    onSecondaryContainer = StudyOnSecondaryContainer,
    tertiary = StudyPrimaryAccent,
    onTertiary = StudyOnPrimary,
    background = StudyBackground,
    onBackground = StudyOnBackground,
    surface = StudySurface,
    onSurface = StudyOnSurface,
    surfaceVariant = StudySurfaceSubtle,
    onSurfaceVariant = StudyOnSurfaceMuted,
    outline = StudyOutline,
    outlineVariant = StudyOutlineStrong,
    error = StudyDanger,
    onError = StudyOnPrimary,
    errorContainer = StudyDangerTint,
    onErrorContainer = StudyDangerText
)

val StudySyncShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun StudySyncTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalStudySyncColors provides StudySyncExtendedColors()) {
        MaterialTheme(
            colorScheme = StudySyncLightColorScheme,
            typography = StudySyncTypography,
            shapes = StudySyncShapes,
            content = content
        )
    }
}

object StudySyncTheme {
    val colors: StudySyncExtendedColors
        @Composable
        get() = LocalStudySyncColors.current
}
