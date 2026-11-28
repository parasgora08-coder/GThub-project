package com.paras.contactbook.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneEnabled
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paras.contactbook.core.components.GlassCard
import com.paras.contactbook.core.components.SectionHeader
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.AppAccent
import com.paras.contactbook.core.designsystem.AvatarFrameStyle
import com.paras.contactbook.core.designsystem.LocalAppShapes
import com.paras.contactbook.core.designsystem.LocalExtendedColors
import com.paras.contactbook.core.designsystem.ShapeTokens
import com.paras.contactbook.core.utils.IntentLauncher
import com.paras.contactbook.data.preferences.AppThemeMode
import com.paras.contactbook.data.preferences.ContactViewMode
import com.paras.contactbook.feature.home.HomeViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    isDarkActive: Boolean
) {
    val state by viewModel.uiState.collectAsState()
    val custom = state.customization
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalExtendedColors.current.heroGradient)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Settings & Customization",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // 1. Live Preview Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmartAvatar(
                            name = "Nexus Preview",
                            photoUri = null,
                            size = 54.dp,
                            isFavorite = true
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                "Live Style Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${custom.accent.displayName} • ${custom.avatarStyle.displayName} • ${(custom.fontScale * 100).roundToInt()}% Text",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Default Phone App Status & Switcher
            item {
                val defaultDialerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                    contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
                ) { }
                val isDefault = com.paras.contactbook.core.telecom.CallManager.isDefaultDialer(context)

                SectionHeader(title = "Default Phone & Dialer")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDefault) "Active Default Phone App" else "Not Set as Default Phone App",
                                fontWeight = FontWeight.Bold,
                                color = if (isDefault) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = if (isDefault) "Handling all incoming & outgoing calls"
                                else "Tap to set ContactBook as your system Phone app",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = com.paras.contactbook.core.telecom.CallManager.createDefaultDialerIntent(context)
                                defaultDialerLauncher.launch(intent)
                            }
                        ) {
                            Text(if (isDefault) "Change" else "Set Default")
                        }
                    }
                }
            }

            // 2. Theme Mode (System / Light / Dark + AMOLED)
            item {
                SectionHeader(title = "Appearance & Theme")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = custom.themeMode == mode,
                                onClick = { viewModel.updateThemeMode(mode) },
                                label = { Text(mode.displayName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (isDarkActive) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AMOLED Pure Black", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "True #000000 canvas for OLED displays",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = custom.amoledBlack,
                                onCheckedChange = viewModel::updateAmoled
                            )
                        }
                    }
                }
            }

            // 3. Global Font Size Scale
            item {
                SectionHeader(title = "Typography & App Text Size")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Global Font Scale", fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = "${(custom.fontScale * 100).roundToInt()}%",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = custom.fontScale,
                        onValueChange = { viewModel.updateFontScale(it) },
                        valueRange = 0.85f..1.30f,
                        steps = 8
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Compact (85%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Default (100%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Large (130%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 4. Neon Accent & Avatar Frame Geometry
            item {
                SectionHeader(title = "Neon Palette & Geometry")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Accent Color", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppAccent.entries.forEach { accent ->
                            val swatch = if (isDarkActive) accent.primaryDark else accent.primaryLight
                            val selected = custom.accent == accent
                            Surface(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.updateAccent(accent) },
                                shape = CircleShape,
                                color = swatch.copy(alpha = 0.18f),
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) swatch else swatch.copy(alpha = 0.35f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = accent.displayName,
                                                tint = Color.Black,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Avatar Frame Shape", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarFrameStyle.entries.forEach { style ->
                            val selected = custom.avatarStyle == style
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(LocalAppShapes.current.chipShape)
                                    .clickable { viewModel.updateAvatarStyle(style) },
                                shape = LocalAppShapes.current.chipShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SmartAvatar(
                                        name = "CB",
                                        photoUri = null,
                                        size = 30.dp,
                                        shape = ShapeTokens.resolveAvatarShape(style)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        style.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("Directory Layout", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContactViewMode.entries.forEach { mode ->
                            FilterChip(
                                selected = custom.viewMode == mode,
                                onClick = { viewModel.updateViewMode(mode) },
                                label = { Text(mode.displayName, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 5. Calling & Directory Behavior
            item {
                SectionHeader(title = "Calling & Privacy")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Confirm Before Calling", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Ask confirmation before dialing from list",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = custom.confirmBeforeCall,
                            onCheckedChange = viewModel::updateConfirmBeforeCall
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PhoneEnabled, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Show Phone Numbers in List", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Display phone digits under contact names",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = custom.showPhoneInList,
                            onCheckedChange = viewModel::updateShowPhoneInList
                        )
                    }
                }
            }

            // 6. Export & Backup
            item {
                SectionHeader(title = "Data & Backup")
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export All Contacts (${state.contacts.size})", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Share complete contact directory text backup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val fullExport = state.contacts.joinToString("\n\n---\n\n") {
                                    it.toShareableSummary()
                                }
                                if (fullExport.isNotBlank()) {
                                    IntentLauncher.shareContactCard(context, fullExport)
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}