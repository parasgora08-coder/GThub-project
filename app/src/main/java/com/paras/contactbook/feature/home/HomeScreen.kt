package com.paras.contactbook.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paras.contactbook.core.components.GlassCard
import com.paras.contactbook.core.components.SectionHeader
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.LocalAppShapes
import com.paras.contactbook.core.designsystem.LocalExtendedColors
import com.paras.contactbook.core.telecom.CallManager
import com.paras.contactbook.core.utils.IntentLauncher
import com.paras.contactbook.core.utils.PhoneContactsImporter
import com.paras.contactbook.data.local.ContactEntity
import com.paras.contactbook.data.preferences.AppThemeMode
import com.paras.contactbook.data.preferences.ContactViewMode
import com.paras.contactbook.feature.studio.CustomizationSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenContact: (Long) -> Unit,
    onAddContact: (String?) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val systemDark = isSystemInDarkTheme()
    val isDarkActive = when (state.customization.themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    var showStudio by remember { mutableStateOf(false) }
    var showT9Dialer by remember { mutableStateOf(false) }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    var confirmDialogTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var optionsContact by remember { mutableStateOf<ContactEntity?>(null) }
    var isDefaultPhoneApp by remember { mutableStateOf(CallManager.isDefaultDialer(context)) }

    // 1. Permission launcher to import all phone contacts
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { viewModel.repository.importFromDevice(context) }
        }
    }

    LaunchedEffect(Unit) {
        if (PhoneContactsImporter.hasReadContactsPermission(context)) {
            viewModel.repository.importFromDevice(context)
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    // 2. Launcher to set ContactBook as Default Phone App (enables in-app call screen)
    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultPhoneApp = CallManager.isDefaultDialer(context)
    }

    // 3. Permission launcher for direct CALL_PHONE
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingCallNumber?.let { number ->
            IntentLauncher.placeDirectCall(context, number)
            pendingCallNumber = null
        }
    }

    val executeCall: (String) -> Unit = { number ->
        if (number.isNotBlank()) {
            if (IntentLauncher.hasCallPermission(context)) {
                IntentLauncher.placeDirectCall(context, number)
            } else {
                pendingCallNumber = number
                callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }

    val requestCall: (String, String) -> Unit = { label, number ->
        if (state.customization.confirmBeforeCall) {
            confirmDialogTarget = label to number
        } else {
            executeCall(number)
        }
    }

    val tags = listOf("All", "Personal", "Family", "Work", "VIP", "ICE")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    isDefaultPhoneApp = CallManager.isDefaultDialer(context)
                    showT9Dialer = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Dialpad, contentDescription = "Open Smart Dialer")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalExtendedColors.current.heroGradient)
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 76.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Header with "+ New" and "Studio" Pills
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "NEXUS CONTACTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.contacts.size} Connections",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onAddContact(null) },
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "New Contact",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "New",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showStudio = true },
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Palette,
                                        contentDescription = "Customize UI",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Studio",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Smart Search Bar
                item {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        modifier = Modifier.fillMaxWidth(),
                        shape = LocalAppShapes.current.cardShape,
                        singleLine = true,
                        placeholder = { Text("Search name, number, role, UPI, tags...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        }
                    )
                }

                // VIP Favorites Horizontal Strip
                if (state.favorites.isNotEmpty()) {
                    item {
                        Column {
                            SectionHeader(title = "Pinned Speed-Dial")
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(state.favorites, key = { "fav_${it.id}" }) { fav ->
                                    Column(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clickable { onOpenContact(fav.id) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        SmartAvatar(
                                            name = fav.fullName,
                                            photoUri = fav.photoUri,
                                            size = 62.dp,
                                            accentHex = fav.accentHex,
                                            isFavorite = true
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = fav.fullName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter Tag Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tags) { tag ->
                            FilterChip(
                                selected = state.selectedTag == tag,
                                onClick = { viewModel.onTagSelect(tag) },
                                label = { Text(if (tag == "ICE") "🚨 ICE Medical" else tag) }
                            )
                        }
                    }
                }

                // Directory Items
                when (state.customization.viewMode) {
                    ContactViewMode.GRID -> {
                        val rows = state.contacts.chunked(2)
                        items(rows) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { contact ->
                                    GridContactTile(
                                        contact = contact,
                                        modifier = Modifier.weight(1f),
                                        onOpen = { onOpenContact(contact.id) },
                                        onLongPress = { optionsContact = contact },
                                        onCall = {
                                            viewModel.markContacted(contact.id)
                                            requestCall(contact.fullName, contact.primaryPhone)
                                        }
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    ContactViewMode.COMPACT, ContactViewMode.CARDS -> {
                        items(state.contacts, key = { it.id }) { contact ->
                            ContactRowItem(
                                contact = contact,
                                compact = state.customization.viewMode == ContactViewMode.COMPACT,
                                showPhone = state.customization.showPhoneInList,
                                onOpen = { onOpenContact(contact.id) },
                                onLongPress = { optionsContact = contact },
                                onCall = {
                                    viewModel.markContacted(contact.id)
                                    requestCall(contact.fullName, contact.primaryPhone)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Contact Options Popup Sheet (Long-Press or Tap ⋮)
    optionsContact?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { optionsContact = null },
            shape = LocalAppShapes.current.bottomSheetShape,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmartAvatar(
                        name = target.fullName,
                        photoUri = target.photoUri,
                        size = 48.dp,
                        accentHex = target.accentHex,
                        isFavorite = target.isFavorite
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(target.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(target.primaryPhone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(6.dp))

                OptionActionRow(
                    icon = Icons.Rounded.Edit,
                    label = "Edit / View Full Profile",
                    onClick = {
                        optionsContact = null
                        onOpenContact(target.id)
                    }
                )
                OptionActionRow(
                    icon = if (target.isFavorite) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                    label = if (target.isFavorite) "Remove from Favorites" else "Pin to Favorites Strip",
                    onClick = {
                        viewModel.toggleFavorite(target)
                        optionsContact = null
                    }
                )
                OptionActionRow(
                    icon = Icons.Rounded.Block,
                    label = if (target.isBlocked) "Unblock Number" else "Block Number",
                    onClick = {
                        scope.launch { viewModel.repository.toggleBlocked(target.id, target.isBlocked) }
                        optionsContact = null
                    }
                )
                OptionActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete Contact",
                    destructive = true,
                    onClick = {
                        scope.launch { viewModel.repository.deleteContact(target) }
                        optionsContact = null
                    }
                )
            }
        }
    }

    // Confirm Before Call Dialog
    confirmDialogTarget?.let { (name, number) ->
        AlertDialog(
            onDismissRequest = { confirmDialogTarget = null },
            title = { Text("Call $name?") },
            text = { Text("Dial $number directly?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDialogTarget = null
                    executeCall(number)
                }) {
                    Text("Call Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDialogTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Quick Style Studio Bottom Sheet
    if (showStudio) {
        CustomizationSheet(
            customization = state.customization,
            isDarkActive = isDarkActive,
            onDismiss = { showStudio = false },
            onAccentChange = viewModel::updateAccent,
            onAvatarStyleChange = viewModel::updateAvatarStyle,
            onViewModeChange = viewModel::updateViewMode,
            onThemeModeChange = viewModel::updateThemeMode,
            onAmoledChange = viewModel::updateAmoled
        )
    }

    // Slide-Up Smart Dialer with Top Full Match Card, Instant Save & Default Phone App Banner
    if (showT9Dialer) {
        val dialerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            sheetState = dialerSheetState,
            onDismissRequest = {
                showT9Dialer = false
                viewModel.onT9Clear()
            },
            shape = LocalAppShapes.current.bottomSheetShape,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            T9DialerContent(
                digits = state.t9Digits,
                matches = state.contacts,
                isDefaultDialer = isDefaultPhoneApp,
                onRequestDefaultDialer = {
                    CallManager.createDefaultDialerIntent(context)?.let {
                        defaultDialerLauncher.launch(it)
                    }
                },
                onDigit = viewModel::onT9Digit,
                onBackspace = viewModel::onT9Backspace,
                onClear = viewModel::onT9Clear,
                onCallNumber = { number ->
                    if (number.isNotBlank()) {
                        showT9Dialer = false
                        viewModel.onT9Clear()
                        executeCall(number)
                    }
                },
                onSaveNumber = { number ->
                    showT9Dialer = false
                    viewModel.onT9Clear()
                    onAddContact(number)
                },
                onOpenContact = { id ->
                    showT9Dialer = false
                    viewModel.onT9Clear()
                    onOpenContact(id)
                }
            )
        }
    }
}

@Composable
private fun OptionActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (destructive) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val contentColor = if (destructive) MaterialTheme.colorScheme.error
    else MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(LocalAppShapes.current.chipShape)
            .clickable(onClick = onClick),
        shape = LocalAppShapes.current.chipShape,
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, color = contentColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRowItem(
    contact: ContactEntity,
    compact: Boolean,
    showPhone: Boolean,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onCall: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (contact.isBlocked) 0.55f else 1f)
            .clip(LocalAppShapes.current.cardShape)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongPress
            ),
        contentPadding = if (compact) 10.dp else 14.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmartAvatar(
                name = contact.fullName,
                photoUri = contact.photoUri,
                size = if (compact) 44.dp else 56.dp,
                accentHex = contact.accentHex,
                isFavorite = contact.isFavorite
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = contact.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (contact.isBlocked) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "BLOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (showPhone) {
                    Text(
                        text = contact.primaryPhone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!compact && contact.companyOrRole.isNotBlank()) {
                    Text(
                        text = contact.companyOrRole,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onLongPress) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Contact Options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCall),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = "Call ${contact.fullName}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridContactTile(
    contact: ContactEntity,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onCall: () -> Unit
) {
    GlassCard(
        modifier = modifier
            .alpha(if (contact.isBlocked) 0.55f else 1f)
            .clip(LocalAppShapes.current.cardShape)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = onLongPress
            ),
        contentPadding = 14.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SmartAvatar(
                name = contact.fullName,
                photoUri = contact.photoUri,
                size = 68.dp,
                accentHex = contact.accentHex,
                isFavorite = contact.isFavorite
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = contact.fullName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (contact.isBlocked) "BLOCKED" else contact.tag,
                style = MaterialTheme.typography.labelSmall,
                color = if (contact.isBlocked) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCall),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Call",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun T9DialerContent(
    digits: String,
    matches: List<ContactEntity>,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onCallNumber: (String) -> Unit,
    onSaveNumber: (String) -> Unit,
    onOpenContact: (Long) -> Unit
) {
    val keys = listOf(
        listOf("1" to "", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("*" to "", "0" to "+", "#" to "")
    )

    val topMatch = if (digits.isNotEmpty()) matches.firstOrNull() else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Banner to enable in-app Call UI as Default Phone App
        if (!isDefaultDialer) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(LocalAppShapes.current.chipShape)
                    .clickable(onClick = onRequestDefaultDialer),
                shape = LocalAppShapes.current.chipShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.PhoneInTalk,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Tap to use Nexus In-App Call Screen as Default",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Top Popup Full Match Card
        AnimatedVisibility(
            visible = topMatch != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            topMatch?.let { match ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 14.dp,
                    onClick = { onOpenContact(match.id) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmartAvatar(
                            name = match.fullName,
                            photoUri = match.photoUri,
                            size = 56.dp,
                            accentHex = match.accentHex,
                            isFavorite = match.isFavorite
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = match.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = match.tag,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = match.primaryPhone,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (match.companyOrRole.isNotBlank()) {
                                Text(
                                    text = match.companyOrRole,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onCallNumber(match.primaryPhone) },
                            shape = CircleShape,
                            color = Color(0xFF10B981)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Call,
                                    contentDescription = "Direct Call",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Instant "Save Number" Action Bar
        AnimatedVisibility(
            visible = digits.length >= 3,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(LocalAppShapes.current.chipShape)
                    .clickable { onSaveNumber(digits) },
                shape = LocalAppShapes.current.chipShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Save \"$digits\" as New Contact",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Number Readout + Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (digits.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                }
            } else {
                Spacer(Modifier.width(48.dp))
            }

            Text(
                text = digits.ifEmpty { "Smart Dialer" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (digits.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )

            IconButton(onClick = onBackspace) {
                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
            }
        }

        // Keypad Grid
        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { (num, letters) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDigit(num) },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(num, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (letters.isNotEmpty()) {
                                Text(
                                    letters,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Direct Call Button
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(CircleShape)
                .clickable {
                    val target = digits.ifEmpty { topMatch?.primaryPhone.orEmpty() }
                    onCallNumber(target)
                },
            color = Color(0xFF10B981),
            shape = CircleShape
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Call Now", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}