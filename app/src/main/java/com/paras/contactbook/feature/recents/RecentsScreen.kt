package com.paras.contactbook.feature.recents

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.paras.contactbook.core.components.GlassCard
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.LocalAppShapes
import com.paras.contactbook.core.designsystem.LocalExtendedColors
import com.paras.contactbook.core.telecom.CallManager
import com.paras.contactbook.core.utils.CallDirection
import com.paras.contactbook.core.utils.CallLogItem
import com.paras.contactbook.core.utils.CallLogReader
import com.paras.contactbook.core.utils.IntentLauncher
import com.paras.contactbook.core.utils.PhoneContactsImporter
import com.paras.contactbook.data.local.ContactEntity
import com.paras.contactbook.feature.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private val MissedRed = Color(0xFFEF4444)

private enum class RecentsFilter(val label: String) {
    ALL("All"),
    MISSED("Missed"),
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    THIS_MONTH("This Month")
}

@Composable
fun RecentsScreen(
    viewModel: HomeViewModel,
    onOpenProfile: (Long, String) -> Unit,
    onAddContact: (String?) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var callLogs by remember { mutableStateOf<List<CallLogItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(RecentsFilter.ALL) }

    var isDialerOpen by remember { mutableStateOf(true) }
    var dialerDigits by remember { mutableStateOf("") }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    var isDefaultPhoneApp by remember { mutableStateOf(CallManager.isDefaultDialer(context)) }
    var didInitialSync by remember { mutableStateOf(false) }

    val refreshLogs: () -> Unit = {
        scope.launch {
            callLogs = CallLogReader.fetchRecentCalls(context)
        }
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants[Manifest.permission.READ_CALL_LOG] == true) refreshLogs()
        if (grants[Manifest.permission.READ_CONTACTS] == true && !didInitialSync) {
            didInitialSync = true
            scope.launch { viewModel.repository.importFromDevice(context) }
        }
        pendingCallNumber?.let { number ->
            if (grants[Manifest.permission.CALL_PHONE] == true || IntentLauncher.hasCallPermission(context)) {
                IntentLauncher.placeDirectCall(context, number)
            }
            pendingCallNumber = null
        }
    }

    LaunchedEffect(Unit) {
        val needed = mutableListOf<String>()
        if (!CallLogReader.hasCallLogPermission(context)) {
            needed.add(Manifest.permission.READ_CALL_LOG)
        } else {
            refreshLogs()
        }
        if (!PhoneContactsImporter.hasReadContactsPermission(context)) {
            needed.add(Manifest.permission.READ_CONTACTS)
        } else if (!didInitialSync) {
            didInitialSync = true
            viewModel.repository.importFromDevice(context)
        }
        if (!IntentLauncher.hasCallPermission(context)) {
            needed.add(Manifest.permission.CALL_PHONE)
        }
        if (!IntentLauncher.hasPhoneStatePermission(context)) {
            needed.add(Manifest.permission.READ_PHONE_STATE)
        }
        if (needed.isNotEmpty()) {
            permissionsLauncher.launch(needed.toTypedArray())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultPhoneApp = CallManager.isDefaultDialer(context)
                if (CallLogReader.hasCallLogPermission(context)) refreshLogs()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val defaultDialerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultPhoneApp = CallManager.isDefaultDialer(context)
    }

    val executeCall: (String) -> Unit = { number ->
        val trimmed = number.trim()
        if (trimmed.isNotEmpty()) {
            val missingCallPerms = buildList {
                if (!IntentLauncher.hasCallPermission(context)) add(Manifest.permission.CALL_PHONE)
                if (!IntentLauncher.hasPhoneStatePermission(context)) add(Manifest.permission.READ_PHONE_STATE)
            }
            if (missingCallPerms.isEmpty()) {
                IntentLauncher.placeDirectCall(context, trimmed)
            } else {
                pendingCallNumber = trimmed
                permissionsLauncher.launch(missingCallPerms.toTypedArray())
            }
        }
    }

    val scrollCollapseConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && isDialerOpen && abs(available.y) > 8f) {
                    isDialerOpen = false
                }
                return Offset.Zero
            }
        }
    }

    val contactByDigits = remember(state.contacts) {
        state.contacts.associateBy { c ->
            c.primaryPhone.filter { it.isDigit() }.takeLast(10)
        }
    }

    val missedCount = remember(callLogs) { callLogs.count { it.isMissed } }

    val matchingSavedContacts by produceState(
        initialValue = emptyList<ContactEntity>(),
        key1 = searchQuery,
        key2 = state.contacts
    ) {
        if (searchQuery.isBlank()) {
            value = emptyList()
        } else {
            delay(60L)
            value = withContext(Dispatchers.Default) {
                val qDigits = searchQuery.filter { it.isDigit() }
                state.contacts.filter { c ->
                    c.fullName.contains(searchQuery, ignoreCase = true) ||
                            (qDigits.isNotEmpty() && c.primaryPhone.filter { it.isDigit() }.contains(qDigits)) ||
                            c.primaryPhone.contains(searchQuery, ignoreCase = true)
                }.take(6)
            }
        }
    }

    val groupedLogs by produceState(
        initialValue = emptyMap<String, List<CallLogItem>>(),
        key1 = callLogs,
        key2 = searchQuery,
        key3 = selectedFilter
    ) {
        if (searchQuery.isNotEmpty()) delay(60L)
        value = withContext(Dispatchers.Default) {
            callLogs.filter { item ->
                val matchesFilter = when (selectedFilter) {
                    RecentsFilter.ALL -> true
                    RecentsFilter.MISSED -> item.isMissed
                    RecentsFilter.TODAY -> item.isToday()
                    RecentsFilter.YESTERDAY -> item.isYesterday()
                    RecentsFilter.THIS_MONTH -> item.isThisMonth()
                }
                val digits = item.number.filter { it.isDigit() }.takeLast(10)
                val savedName = contactByDigits[digits]?.fullName ?: item.cachedName.orEmpty()
                val matchesSearch = searchQuery.isBlank() ||
                        savedName.contains(searchQuery, ignoreCase = true) ||
                        item.number.contains(searchQuery, ignoreCase = true) ||
                        item.dateHeaderLabel().contains(searchQuery, ignoreCase = true)
                matchesFilter && matchesSearch
            }.groupBy { it.dateHeaderLabel() }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (!isDialerOpen) {
                FloatingActionButton(
                    onClick = { isDialerOpen = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Dialpad, contentDescription = "Open Dialpad")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LocalExtendedColors.current.heroGradient)
                .statusBarsPadding()
                .padding(innerPadding)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "NEXUS CALL LOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Recent Calls",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!isDefaultPhoneApp) {
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                defaultDialerLauncher.launch(CallManager.createDefaultDialerIntent(context))
                            },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.PhoneInTalk,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Set Default",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Unified Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    dialerDigits = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '*' || ch == '#' }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = LocalAppShapes.current.cardShape,
                singleLine = true,
                placeholder = { Text("Search name, number, or date...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            dialerDigits = ""
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                }
            )

            // Filter Chips: All | Missed | Today | Yesterday | This Month
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RecentsFilter.entries, key = { it.name }) { filter ->
                    val labelText = if (filter == RecentsFilter.MISSED && missedCount > 0) {
                        "Missed ($missedCount)"
                    } else {
                        filter.label
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = labelText,
                                color = if (filter == RecentsFilter.MISSED && missedCount > 0) MissedRed else Color.Unspecified,
                                fontWeight = if (filter == RecentsFilter.MISSED && missedCount > 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }

            // Overlay Box prevents LazyColumn re-measure stutter when dialpad slides
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollCollapseConnection),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = if (isDialerOpen) 340.dp else 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (searchQuery.isNotBlank() && matchingSavedContacts.isNotEmpty()) {
                        item(key = "header_contacts", contentType = "section_header") {
                            Text(
                                text = "MATCHING CONTACTS (${matchingSavedContacts.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(
                            items = matchingSavedContacts,
                            key = { "contact_${it.id}" },
                            contentType = { "matched_contact" }
                        ) { contact ->
                            MatchedContactRow(
                                contact = contact,
                                onOpen = { onOpenProfile(contact.id, contact.primaryPhone) },
                                onCall = { executeCall(contact.primaryPhone) }
                            )
                        }
                    }

                    if (groupedLogs.isEmpty()) {
                        item(key = "empty_logs", contentType = "empty_state") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No calls found for ${selectedFilter.label}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        groupedLogs.forEach { (dateLabel, logsForDate) ->
                            item(key = "date_$dateLabel", contentType = "date_header") {
                                Text(
                                    text = dateLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(
                                items = logsForDate,
                                key = { it.id },
                                contentType = { "recent_call_row" }
                            ) { item ->
                                val digits = item.number.filter { it.isDigit() }.takeLast(10)
                                val matchedContact = contactByDigits[digits]
                                RecentCallRow(
                                    item = item,
                                    matchedContact = matchedContact,
                                    onRowClick = {
                                        onOpenProfile(matchedContact?.id ?: -1L, item.number)
                                    },
                                    onCallClick = { executeCall(item.number) }
                                )
                            }
                        }
                    }
                }

                // GPU-Accelerated Floating Dialer
                androidx.compose.animation.AnimatedVisibility(
                    visible = isDialerOpen,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        shadowElevation = 10.dp
                    ) {
                        DockedDialerPad(
                            digits = dialerDigits,
                            showSaveChip = dialerDigits.length >= 3 && matchingSavedContacts.isEmpty(),
                            onDigit = { digit ->
                                dialerDigits += digit
                                searchQuery = dialerDigits
                            },
                            onBackspace = {
                                dialerDigits = dialerDigits.dropLast(1)
                                searchQuery = dialerDigits
                            },
                            onClear = {
                                dialerDigits = ""
                                searchQuery = ""
                            },
                            onMinimize = { isDialerOpen = false },
                            onCall = {
                                val target = dialerDigits.ifEmpty {
                                    matchingSavedContacts.firstOrNull()?.primaryPhone
                                        ?: groupedLogs.values.firstOrNull()?.firstOrNull()?.number.orEmpty()
                                }
                                if (target.isNotBlank()) executeCall(target)
                            },
                            onSaveNumber = { onAddContact(dialerDigits) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchedContactRow(
    contact: ContactEntity,
    onOpen: () -> Unit,
    onCall: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 10.dp,
        onClick = onOpen
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmartAvatar(
                name = contact.fullName,
                photoUri = contact.photoUri,
                size = 42.dp,
                accentHex = contact.accentHex,
                isFavorite = contact.isFavorite
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.primaryPhone,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCall),
                shape = CircleShape,
                color = Color(0xFF10B981).copy(alpha = 0.16f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = "Call ${contact.fullName}",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentCallRow(
    item: CallLogItem,
    matchedContact: ContactEntity?,
    onRowClick: () -> Unit,
    onCallClick: () -> Unit
) {
    val isMissed = item.isMissed
    val displayTitle = matchedContact?.fullName ?: item.cachedName ?: item.number
    val titleColor = if (isMissed) MissedRed else MaterialTheme.colorScheme.onSurface
    val subColor = if (isMissed) MissedRed.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    val directionIcon = when (item.direction) {
        CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
        CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
        CallDirection.MISSED, CallDirection.REJECTED -> Icons.AutoMirrored.Rounded.CallMissed
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 12.dp,
        onClick = onRowClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmartAvatar(
                name = displayTitle,
                photoUri = matchedContact?.photoUri,
                size = 48.dp,
                accentHex = matchedContact?.accentHex,
                isFavorite = matchedContact?.isFavorite ?: false
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = directionIcon,
                        contentDescription = null,
                        tint = if (isMissed) MissedRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${item.formattedDuration()} • ${item.formattedDateAndTime()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        fontWeight = if (isMissed) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCallClick),
                shape = CircleShape,
                color = if (isMissed) MissedRed.copy(alpha = 0.14f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = "Call Back",
                        tint = if (isMissed) MissedRed else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockedDialerPad(
    digits: String,
    showSaveChip: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onMinimize: () -> Unit,
    onCall: () -> Unit,
    onSaveNumber: () -> Unit
) {
    val keys = remember {
        listOf(
            listOf("1" to "", "2" to "ABC", "3" to "DEF"),
            listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
            listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            listOf("*" to "", "0" to "+", "#" to "")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showSaveChip) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(LocalAppShapes.current.chipShape)
                    .clickable(onClick = onSaveNumber),
                shape = LocalAppShapes.current.chipShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Save \"$digits\"", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onMinimize) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Hide Dialpad")
            }

            Text(
                text = digits.ifEmpty { "Dialpad" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = if (digits.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )

            Row {
                if (digits.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
                IconButton(onClick = onBackspace) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                }
            }
        }

        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (num, letters) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onDigit(num) },
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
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

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onCall),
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