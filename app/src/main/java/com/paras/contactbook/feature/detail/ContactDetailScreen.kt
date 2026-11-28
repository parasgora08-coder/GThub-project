package com.paras.contactbook.feature.detail

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.paras.contactbook.core.components.GlassCard
import com.paras.contactbook.core.components.QuickActionPill
import com.paras.contactbook.core.components.SectionHeader
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.LocalExtendedColors
import com.paras.contactbook.core.utils.CallDirection
import com.paras.contactbook.core.utils.CallLogItem
import com.paras.contactbook.core.utils.CallLogReader
import com.paras.contactbook.core.utils.IntentLauncher
import com.paras.contactbook.data.repository.ContactRepository
import kotlinx.coroutines.launch

private val MissedRed = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailScreen(
    contactId: Long,
    phoneNumber: String? = null,
    repository: ContactRepository,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onSaveNew: (String) -> Unit = {}
) {
    val allContacts by repository.allContacts.collectAsState(initial = emptyList())
    val observedContact by repository.observeContact(contactId).collectAsState(initial = null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Resolve saved contact either by ID or by matching phone digits
    val current = remember(observedContact, allContacts, contactId, phoneNumber) {
        observedContact ?: if (contactId > 0L) {
            allContacts.firstOrNull { it.id == contactId }
        } else if (!phoneNumber.isNullOrBlank()) {
            val targetDigits = phoneNumber.filter { it.isDigit() }.takeLast(10)
            if (targetDigits.isNotEmpty()) {
                allContacts.firstOrNull {
                    it.primaryPhone.filter { ch -> ch.isDigit() }.endsWith(targetDigits)
                }
            } else null
        } else null
    }

    val activePhone = current?.primaryPhone ?: phoneNumber.orEmpty()
    val displayTitle = current?.fullName ?: activePhone.ifBlank { "Unknown" }

    var personCallHistory by remember { mutableStateOf<List<CallLogItem>>(emptyList()) }

    LaunchedEffect(activePhone) {
        if (activePhone.isNotBlank() && CallLogReader.hasCallLogPermission(context)) {
            val allLogs = CallLogReader.fetchRecentCalls(context, limit = 500)
            val keyDigits = activePhone.filter { it.isDigit() }.takeLast(10)
            personCallHistory = if (keyDigits.isNotEmpty()) {
                allLogs.filter { it.number.filter { ch -> ch.isDigit() }.endsWith(keyDigits) }
            } else {
                allLogs.filter { it.number == activePhone }
            }
        }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (activePhone.isNotBlank()) {
            IntentLauncher.placeDirectCall(context, activePhone)
        }
    }

    val contactTint = remember(current?.accentHex) {
        current?.accentHex?.let {
            runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull()
        }
    } ?: MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (current != null) {
                        IconButton(onClick = {
                            scope.launch { repository.toggleFavorite(current.id, current.isFavorite) }
                        }) {
                            Icon(
                                imageVector = if (current.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                contentDescription = "Pin Favorite",
                                tint = if (current.isFavorite) LocalExtendedColors.current.favoriteStar
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { onEdit(current.id) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Contact")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else if (activePhone.isNotBlank()) {
                        IconButton(onClick = { onSaveNew(activePhone) }) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = "Save Contact")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // Hero Banner + Avatar Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                if (!current?.bannerUri.isNullOrBlank()) {
                    AsyncImage(
                        model = current?.bannerUri,
                        contentDescription = "Cover Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        contactTint.copy(alpha = 0.35f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(top = innerPadding.calculateTopPadding()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SmartAvatar(
                        name = displayTitle,
                        photoUri = current?.photoUri,
                        size = 96.dp,
                        accentHex = current?.accentHex,
                        isFavorite = current?.isFavorite ?: false
                    )
                }
            }

            // Name, Role & Badges
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                if (current != null && (current.nickname.isNotBlank() || current.companyOrRole.isNotBlank())) {
                    Text(
                        text = listOf(current.nickname, current.companyOrRole)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (current == null) {
                    Text(
                        text = "Unsaved Number",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = contactTint.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = (current?.tag ?: "RECENT").uppercase(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contactTint
                        )
                    }
                    if (current?.isEmergencyIce == true) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "🚨 ICE EMERGENCY",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                // Save Contact Button if unsaved
                if (current == null && activePhone.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveNew(activePhone) },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save to Contacts", fontWeight = FontWeight.Bold)
                    }
                }

                // 4 Quick Action Pills
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        icon = Icons.Rounded.Call,
                        label = "Call",
                        tint = contactTint,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (current != null) {
                                scope.launch { repository.markContacted(current.id) }
                            }
                            if (IntentLauncher.hasCallPermission(context)) {
                                IntentLauncher.placeDirectCall(context, activePhone)
                            } else {
                                callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
                            }
                        }
                    )
                    QuickActionPill(
                        icon = Icons.Rounded.ChatBubbleOutline,
                        label = "SMS",
                        tint = contactTint,
                        modifier = Modifier.weight(1f),
                        onClick = { IntentLauncher.sendSms(context, activePhone) }
                    )
                    QuickActionPill(
                        icon = Icons.Rounded.Forum,
                        label = "WhatsApp",
                        tint = Color(0xFF25D366),
                        modifier = Modifier.weight(1f),
                        onClick = { IntentLauncher.openWhatsApp(context, activePhone) }
                    )
                    QuickActionPill(
                        icon = Icons.Rounded.Share,
                        label = "Share",
                        tint = contactTint,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val shareText = current?.toShareableSummary() ?: "$displayTitle: $activePhone"
                            IntentLauncher.shareContactCard(context, shareText)
                        }
                    )
                }

                // Phone Numbers Card
                if (activePhone.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(title = "Direct Channels")
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        InfoCopyRow(
                            label = "Primary Mobile",
                            value = activePhone,
                            onCopy = { IntentLauncher.copyToClipboard(context, "Phone", activePhone) }
                        )
                        if (current != null && current.secondaryPhone.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            InfoCopyRow(
                                label = "Secondary Phone",
                                value = current.secondaryPhone,
                                onCopy = { IntentLauncher.copyToClipboard(context, "Secondary Phone", current.secondaryPhone) }
                            )
                        }
                        if (current != null && current.email.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { IntentLauncher.sendEmail(context, current.email) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "Email",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(current.email, fontWeight = FontWeight.SemiBold)
                                }
                                Icon(Icons.Rounded.Email, contentDescription = "Send Email", tint = contactTint)
                            }
                        }
                    }
                }

                // Custom Fields, Birthday & Medical Card
                if (current != null) {
                    val customFields = current.parsedCustomFields()
                    if (customFields.isNotEmpty() || current.birthday.isNotBlank() || current.bloodGroup.isNotBlank()) {
                        Spacer(Modifier.height(16.dp))
                        SectionHeader(title = "Personal & Custom Intel")
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (current.birthday.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Cake, contentDescription = null, tint = contactTint)
                                        Spacer(Modifier.width(10.dp))
                                        Text("Birthday: ${current.birthday}", fontWeight = FontWeight.Medium)
                                    }
                                }
                                if (current.bloodGroup.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.LocalHospital,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Blood Group: ${current.bloodGroup}", fontWeight = FontWeight.Bold)
                                    }
                                }
                                customFields.forEach { (key, value) ->
                                    InfoCopyRow(
                                        label = key,
                                        value = value,
                                        onCopy = { IntentLauncher.copyToClipboard(context, key, value) }
                                    )
                                }
                            }
                        }
                    }

                    // Notes Card
                    if (current.notes.isNotBlank()) {
                        Spacer(Modifier.height(16.dp))
                        SectionHeader(title = "Private Notes")
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = current.notes,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Complete Call History at the Bottom of the Profile
                Spacer(Modifier.height(20.dp))
                SectionHeader(title = "Call History (${personCallHistory.size})")
                if (personCallHistory.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No call history recorded with this number yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        personCallHistory.forEach { entry ->
                            val isMissed = entry.isMissed
                            val dirIcon = when (entry.direction) {
                                CallDirection.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived
                                CallDirection.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade
                                CallDirection.MISSED, CallDirection.REJECTED -> Icons.AutoMirrored.Rounded.CallMissed
                            }
                            val dirLabel = when (entry.direction) {
                                CallDirection.INCOMING -> "Incoming Call"
                                CallDirection.OUTGOING -> "Outgoing Call"
                                CallDirection.MISSED -> "Missed Call"
                                CallDirection.REJECTED -> "Declined Call"
                            }

                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = 12.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = dirIcon,
                                            contentDescription = null,
                                            tint = if (isMissed) MissedRed else contactTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = dirLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isMissed) MissedRed else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = entry.formattedDateAndTime(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.formattedDuration(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isMissed) MissedRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog && current != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete ${current.fullName}?") },
            text = { Text("This permanently removes the contact and its custom fields.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.deleteContact(current)
                        showDeleteDialog = false
                        onBack()
                    }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun InfoCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Rounded.ContentCopy,
                contentDescription = "Copy $label",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}