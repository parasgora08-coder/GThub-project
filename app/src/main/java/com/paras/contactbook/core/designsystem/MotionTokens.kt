package com.paras.contactbook.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

object MotionTokens {
    const val FAST_MS = 180
    const val STANDARD_MS = 300
    const val EMPHASIZED_MS = 420

    val SnappySpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )

    val FluidOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow
    )

    val GentleFade = tween<Float>(durationMillis = STANDARD_MS)
}