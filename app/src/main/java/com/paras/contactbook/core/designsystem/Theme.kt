package com.paras.contactbook.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

@Composable
fun ContactBookTheme(
    accent: AppAccent = AppAccent.CYBER_CYAN,
    avatarStyle: AvatarFrameStyle = AvatarFrameStyle.SQUIRCLE,
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(accent, darkTheme, amoledBlack) {
        ThemeTokens.buildColorScheme(accent, darkTheme, amoledBlack)
    }
    val extendedColors = remember(accent, darkTheme, amoledBlack) {
        ThemeTokens.buildExtendedColors(accent, darkTheme, amoledBlack)
    }
    val appShapes = remember(avatarStyle) {
        AppShapeTokens(avatarShape = ShapeTokens.resolveAvatarShape(avatarStyle))
    }

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalAppShapes provides appShapes
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = ShapeTokens.MaterialShapes,
            content = content
        )
    }
}