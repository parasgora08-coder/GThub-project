package com.paras.contactbook.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AvatarFrameStyle(val displayName: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    HEXAGON("Hexagon"),
    ROUNDED_SQUARE("Rounded")
}

class HexagonShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val radius = minOf(size.width, size.height) / 2f
        val centerX = size.width / 2f
        val centerY = size.height / 2f

        for (i in 0 until 6) {
            val angleRad = (PI / 180.0) * (60.0 * i - 30.0)
            val x = centerX + radius * cos(angleRad).toFloat()
            val y = centerY + radius * sin(angleRad).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

@Immutable
data class AppShapeTokens(
    val avatarShape: Shape = RoundedCornerShape(32),
    val cardShape: Shape = RoundedCornerShape(22.dp),
    val chipShape: Shape = RoundedCornerShape(14.dp),
    val bottomSheetShape: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
)

val LocalAppShapes = staticCompositionLocalOf { AppShapeTokens() }

object ShapeTokens {
    val MaterialShapes = Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )

    fun resolveAvatarShape(style: AvatarFrameStyle): Shape = when (style) {
        AvatarFrameStyle.CIRCLE -> CircleShape
        AvatarFrameStyle.SQUIRCLE -> RoundedCornerShape(32)
        AvatarFrameStyle.HEXAGON -> HexagonShape()
        AvatarFrameStyle.ROUNDED_SQUARE -> RoundedCornerShape(16.dp)
    }
}