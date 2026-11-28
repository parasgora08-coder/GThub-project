package com.paras.contactbook.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class AppAccent(
    val displayName: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color
) {
    CYBER_CYAN(
        displayName = "Cyber Cyan",
        primaryDark = Color(0xFF38BDF8),
        secondaryDark = Color(0xFF818CF8),
        primaryLight = Color(0xFF0284C7),
        secondaryLight = Color(0xFF4F46E5)
    ),
    NEBULA_VIOLET(
        displayName = "Nebula Violet",
        primaryDark = Color(0xFFC084FC),
        secondaryDark = Color(0xFFF472B6),
        primaryLight = Color(0xFF7E22CE),
        secondaryLight = Color(0xFFDB2777)
    ),
    EMERALD_PULSE(
        displayName = "Emerald Pulse",
        primaryDark = Color(0xFF34D399),
        secondaryDark = Color(0xFF22D3EE),
        primaryLight = Color(0xFF059669),
        secondaryLight = Color(0xFF0891B2)
    ),
    SOLAR_AMBER(
        displayName = "Solar Amber",
        primaryDark = Color(0xFFFBBF24),
        secondaryDark = Color(0xFFFB7185),
        primaryLight = Color(0xFFD97706),
        secondaryLight = Color(0xFFE11D48)
    )
}

@Immutable
data class ExtendedColors(
    val glassFill: Color,
    val glassBorder: Color,
    val glowTint: Color,
    val heroGradient: Brush,
    val favoriteStar: Color
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        glassFill = Color.Unspecified,
        glassBorder = Color.Unspecified,
        glowTint = Color.Unspecified,
        heroGradient = Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
        favoriteStar = Color(0xFFFBBF24)
    )
}

object ThemeTokens {
    fun buildColorScheme(
        accent: AppAccent,
        darkTheme: Boolean,
        amoledBlack: Boolean
    ): ColorScheme {
        return if (darkTheme) {
            val bg = if (amoledBlack) Color(0xFF000000) else Color(0xFF090D16)
            val surface = if (amoledBlack) Color(0xFF07090E) else Color(0xFF111827)
            val container = if (amoledBlack) Color(0xFF0F141F) else Color(0xFF1E293B)

            darkColorScheme(
                primary = accent.primaryDark,
                onPrimary = Color(0xFF04101A),
                primaryContainer = accent.primaryDark.copy(alpha = 0.20f),
                onPrimaryContainer = accent.primaryDark,
                secondary = accent.secondaryDark,
                onSecondary = Color(0xFF090D16),
                secondaryContainer = accent.secondaryDark.copy(alpha = 0.18f),
                onSecondaryContainer = accent.secondaryDark,
                background = bg,
                onBackground = Color(0xFFF1F5F9),
                surface = surface,
                onSurface = Color(0xFFF1F5F9),
                surfaceVariant = container,
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0xFF334155),
                outlineVariant = Color(0xFF1E293B)
            )
        } else {
            lightColorScheme(
                primary = accent.primaryLight,
                onPrimary = Color.White,
                primaryContainer = accent.primaryLight.copy(alpha = 0.14f),
                onPrimaryContainer = accent.primaryLight,
                secondary = accent.secondaryLight,
                onSecondary = Color.White,
                secondaryContainer = accent.secondaryLight.copy(alpha = 0.14f),
                onSecondaryContainer = accent.secondaryLight,
                background = Color(0xFFF8FAFC),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFE2E8F0),
                onSurfaceVariant = Color(0xFF475569),
                outline = Color(0xFFCBD5E1),
                outlineVariant = Color(0xFFE2E8F0)
            )
        }
    }

    fun buildExtendedColors(
        accent: AppAccent,
        darkTheme: Boolean,
        amoledBlack: Boolean
    ): ExtendedColors {
        return if (darkTheme) {
            val fill = if (amoledBlack) Color(0xFF0D111A).copy(alpha = 0.88f)
            else Color(0xFF162033).copy(alpha = 0.78f)
            ExtendedColors(
                glassFill = fill,
                glassBorder = accent.primaryDark.copy(alpha = 0.28f),
                glowTint = accent.primaryDark.copy(alpha = 0.16f),
                heroGradient = Brush.linearGradient(
                    colors = listOf(
                        accent.primaryDark.copy(alpha = 0.35f),
                        accent.secondaryDark.copy(alpha = 0.25f),
                        Color.Transparent
                    )
                ),
                favoriteStar = Color(0xFFFBBF24)
            )
        } else {
            ExtendedColors(
                glassFill = Color.White.copy(alpha = 0.88f),
                glassBorder = accent.primaryLight.copy(alpha = 0.22f),
                glowTint = accent.primaryLight.copy(alpha = 0.10f),
                heroGradient = Brush.linearGradient(
                    colors = listOf(
                        accent.primaryLight.copy(alpha = 0.22f),
                        accent.secondaryLight.copy(alpha = 0.15f),
                        Color.Transparent
                    )
                ),
                favoriteStar = Color(0xFFF59E0B)
            )
        }
    }
}