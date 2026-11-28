package com.paras.contactbook.feature.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paras.contactbook.core.components.SectionHeader
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.AppAccent
import com.paras.contactbook.core.designsystem.AvatarFrameStyle
import com.paras.contactbook.core.designsystem.LocalAppShapes
import com.paras.contactbook.core.designsystem.ShapeTokens
import com.paras.contactbook.data.preferences.AppThemeMode
import com.paras.contactbook.data.preferences.ContactViewMode
import com.paras.contactbook.data.preferences.UserCustomization

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationSheet(
    customization: UserCustomization,
    isDarkActive: Boolean,
    onDismiss: () -> Unit,
    onAccentChange: (AppAccent) -> Unit,
    onAvatarStyleChange: (AvatarFrameStyle) -> Unit,
    onViewModeChange: (ContactViewMode) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onAmoledChange: (Boolean) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = LocalAppShapes.current.bottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Quick Style Studio",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            SectionHeader(title = "Accent Neon")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AppAccent.entries.forEach { accent ->
                    val swatch = if (isDarkActive) accent.primaryDark else accent.primaryLight
                    val selected = customization.accent == accent
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .clickable { onAccentChange(accent) },
                        shape = CircleShape,
                        color = swatch.copy(alpha = 0.2f),
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) swatch else swatch.copy(alpha = 0.4f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(swatch),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = accent.displayName,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SectionHeader(title = "Global Avatar Frame")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarFrameStyle.entries.forEach { style ->
                    val selected = customization.avatarStyle == style
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(LocalAppShapes.current.chipShape)
                            .clickable { onAvatarStyleChange(style) },
                        shape = LocalAppShapes.current.chipShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SmartAvatar(
                                name = "CB",
                                photoUri = null,
                                size = 34.dp,
                                shape = ShapeTokens.resolveAvatarShape(style)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                style.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            SectionHeader(title = "Directory Layout")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ContactViewMode.entries.forEach { mode ->
                    FilterChip(
                        selected = customization.viewMode == mode,
                        onClick = { onViewModeChange(mode) },
                        label = { Text(mode.displayName, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionHeader(title = "Theme Mode")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = customization.themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(mode.displayName) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isDarkActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("AMOLED Pure Black", fontWeight = FontWeight.Medium)
                        Text(
                            "True #000000 background for OLED screens",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = customization.amoledBlack,
                        onCheckedChange = onAmoledChange
                    )
                }
            }
        }
    }
}