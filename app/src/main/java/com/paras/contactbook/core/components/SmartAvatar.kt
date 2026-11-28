package com.paras.contactbook.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.paras.contactbook.core.designsystem.LocalAppShapes

@Composable
fun SmartAvatar(
    name: String,
    photoUri: String?,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    accentHex: String? = null,
    isFavorite: Boolean = false,
    shape: Shape = LocalAppShapes.current.avatarShape
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val resolvedTint = remember(accentHex, primaryColor) {
        accentHex?.let {
            runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
        } ?: primaryColor
    }

    val initials = remember(name) {
        name.trim()
            .split("\\s+".toRegex())
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "?" }
    }

    val ringBrush = remember(isFavorite, resolvedTint, secondaryColor) {
        if (isFavorite) {
            Brush.linearGradient(listOf(Color(0xFFFBBF24), resolvedTint, secondaryColor))
        } else {
            Brush.linearGradient(
                listOf(resolvedTint.copy(alpha = 0.65f), secondaryColor.copy(alpha = 0.35f))
            )
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .border(width = if (isFavorite) 2.dp else 1.2.dp, brush = ringBrush, shape = shape)
            .padding(3.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        resolvedTint.copy(alpha = 0.24f),
                        secondaryColor.copy(alpha = 0.14f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = "$name photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = resolvedTint,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.34f).sp
            )
        }
    }
}