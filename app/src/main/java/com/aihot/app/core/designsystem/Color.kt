package com.aihot.app.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val SkyPrimary = Color(0xFF0EA5E9)
private val SkyOnPrimary = Color(0xFFFFFFFF)
private val SkyPrimaryContainer = Color(0xFFDCF1FB)
private val SkyOnPrimaryContainer = Color(0xFF06506E)

private val SkyDarkPrimary = Color(0xFF7CD2F5)
private val SkyDarkOnPrimary = Color(0xFF00344A)
private val SkyDarkPrimaryContainer = Color(0xFF0B4A66)
private val SkyDarkOnPrimaryContainer = Color(0xFFC9EBFB)

private val TealSecondary = Color(0xFF0E9C8A)
private val TealSecondaryContainer = Color(0xFFCFF3EC)
private val IndigoTertiary = Color(0xFF4F5BD5)
private val IndigoTertiaryContainer = Color(0xFFE2E3FB)

private val TealDarkSecondary = Color(0xFF66D7C6)
private val TealDarkSecondaryContainer = Color(0xFF0B4C44)
private val IndigoDarkTertiary = Color(0xFFB7BDF6)
private val IndigoDarkTertiaryContainer = Color(0xFF363B9C)

internal val AiHotLightColorScheme = lightColorScheme(
    primary = SkyPrimary,
    onPrimary = SkyOnPrimary,
    primaryContainer = SkyPrimaryContainer,
    onPrimaryContainer = SkyOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = Color(0xFF0A4D44),
    tertiary = IndigoTertiary,
    onTertiary = Color.White,
    tertiaryContainer = IndigoTertiaryContainer,
    onTertiaryContainer = Color(0xFF2A2F8A),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF0F2F3),
    onSurfaceVariant = Color(0xFF5A6066),
    outline = Color(0xFFE6E6E6),
    outlineVariant = Color(0xFFEEEEEE),
    inverseSurface = Color(0xFF2F3133),
    inverseOnSurface = Color(0xFFF1F3F4),
    inversePrimary = SkyDarkPrimary,
    surfaceTint = SkyPrimary,
    scrim = Color(0x52000000),
)

internal val AiHotDarkColorScheme = darkColorScheme(
    primary = SkyDarkPrimary,
    onPrimary = SkyDarkOnPrimary,
    primaryContainer = SkyDarkPrimaryContainer,
    onPrimaryContainer = SkyDarkOnPrimaryContainer,
    secondary = TealDarkSecondary,
    onSecondary = Color(0xFF003730),
    secondaryContainer = TealDarkSecondaryContainer,
    onSecondaryContainer = Color(0xFFC3F1E8),
    tertiary = IndigoDarkTertiary,
    onTertiary = Color(0xFF1B2080),
    tertiaryContainer = IndigoDarkTertiaryContainer,
    onTertiaryContainer = Color(0xFFE3E4FF),
    background = Color(0xFF101315),
    onBackground = Color(0xFFE7E9EA),
    surface = Color(0xFF181B1D),
    onSurface = Color(0xFFE7E9EA),
    surfaceVariant = Color(0xFF22262A),
    onSurfaceVariant = Color(0xFFC3C8CC),
    outline = Color(0x1FFFFFFF),
    outlineVariant = Color(0x12FFFFFF),
    inverseSurface = Color(0xFFE7E9EA),
    inverseOnSurface = Color(0xFF181B1D),
    inversePrimary = SkyPrimary,
    surfaceTint = SkyDarkPrimary,
    scrim = Color(0x8C000000),
)
