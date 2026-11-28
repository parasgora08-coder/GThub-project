package com.paras.contactbook.feature.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paras.contactbook.core.components.GlassCard
import com.paras.contactbook.core.components.SectionHeader
import com.paras.contactbook.core.components.SmartAvatar
import com.paras.contactbook.core.designsystem.LocalAppShapes
import com.paras.contactbook.core.utils.ImageStorage
import com.paras.contactbook.data.local.ContactEntity
import com.paras.contactbook.data.repository.ContactRepository
import kotlinx.coroutines.launch

// Replace the AddEditScreen header and initial LaunchedEffect with this:
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    contactId: Long?,
    prefillPhone: String? = null,
    repository: ContactRepository,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var primaryPhone by remember { mutableStateOf(prefillPhone.orEmpty()) }
    var secondaryPhone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var companyOrRole by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Personal") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var bannerUri by remember { mutableStateOf<String?>(null) }
    var accentHex by remember { mutableStateOf<String?>(null) }
    var birthday by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }
    var isEmergencyIce by remember { mutableStateOf(false) }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }

    val customFields = remember { mutableStateListOf<Pair<String, String>>() }

    LaunchedEffect(contactId) {
        if (contactId != null && contactId > 0L) {
            repository.getContact(contactId)?.let { existing ->
                fullName = existing.fullName
                nickname = existing.nickname
                primaryPhone = existing.primaryPhone
                secondaryPhone = existing.secondaryPhone
                email = existing.email
                companyOrRole = existing.companyOrRole
                selectedTag = existing.tag
                photoUri = existing.photoUri
                bannerUri = existing.bannerUri
                accentHex = existing.accentHex
                birthday = existing.birthday
                bloodGroup = existing.bloodGroup
                notes = existing.notes
                isFavorite = existing.isFavorite
                isEmergencyIce = existing.isEmergencyIce
                createdAt = existing.createdAt
                customFields.clear()
                customFields.addAll(existing.parsedCustomFields())
            }
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageStorage.persistPickedImage(context, uri)?.let { photoUri = it }
            }
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                ImageStorage.persistPickedImage(context, uri)?.let { bannerUri = it }
            }
        }
    }

    val tags = listOf("Personal", "Family", "Work", "VIP", "Emergency")
    val glowSwatches = listOf("#38BDF8", "#C084FC", "#34D399", "#FBBF24", "#F472B6", "#FB7185")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (contactId == null || contactId == 0L) "New Contact" else "Edit Contact",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (fullName.isNotBlank() && primaryPhone.isNotBlank()) {
                                val serializedCustom = customFields
                                    .filter { it.first.isNotBlank() && it.second.isNotBlank() }
                                    .joinToString("||") { "${it.first.trim()}::${it.second.trim()}" }

                                scope.launch {
                                    repository.saveContact(
                                        ContactEntity(
                                            id = contactId ?: 0L,
                                            fullName = fullName.trim(),
                                            nickname = nickname.trim(),
                                            primaryPhone = primaryPhone.trim(),
                                            secondaryPhone = secondaryPhone.trim(),
                                            email = email.trim(),
                                            companyOrRole = companyOrRole.trim(),
                                            tag = selectedTag,
                                            photoUri = photoUri,
                                            bannerUri = bannerUri,
                                            accentHex = accentHex,
                                            birthday = birthday.trim(),
                                            bloodGroup = bloodGroup.trim(),
                                            customFieldsRaw = serializedCustom,
                                            notes = notes.trim(),
                                            isFavorite = isFavorite,
                                            isEmergencyIce = isEmergencyIce,
                                            createdAt = createdAt
                                        )
                                    )
                                    onDone()
                                }
                            }
                        },
                        enabled = fullName.isNotBlank() && primaryPhone.isNotBlank(),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Photo & Cover Banner Studio Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SmartAvatar(
                        name = fullName.ifBlank { "New" },
                        photoUri = photoUri,
                        size = 86.dp,
                        accentHex = accentHex,
                        isFavorite = isFavorite
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoUri == null) "Stick Photo" else "Change Photo")
                        }
                        OutlinedButton(
                            onClick = {
                                bannerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (bannerUri == null) "Cover Banner" else "Banner Set ✓")
                        }
                    }

                    // Per-Contact Glow Ring Color
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Personal Glow Ring",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        glowSwatches.forEach { hex ->
                            val color = Color(android.graphics.Color.parseColor(hex))
                            val selected = accentHex == hex
                            Surface(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { accentHex = if (selected) null else hex },
                                shape = CircleShape,
                                color = color,
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            ) {}
                        }
                    }
                }
            }

            // Core Identity
            SectionHeader(title = "Identity & Numbers")
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name *") },
                shape = LocalAppShapes.current.chipShape,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = primaryPhone,
                onValueChange = { primaryPhone = it },
                label = { Text("Primary Phone *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = LocalAppShapes.current.chipShape,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = secondaryPhone,
                onValueChange = { secondaryPhone = it },
                label = { Text("Secondary Phone") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = LocalAppShapes.current.chipShape,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email Address") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = LocalAppShapes.current.chipShape,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Nickname") },
                    shape = LocalAppShapes.current.chipShape,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = companyOrRole,
                    onValueChange = { companyOrRole = it },
                    label = { Text("Role / Company") },
                    shape = LocalAppShapes.current.chipShape,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            // Category Tag
            SectionHeader(title = "Relationship Tag")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tags) { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = { selectedTag = tag },
                        label = { Text(tag) }
                    )
                }
            }

            // Dynamic Custom Fields (UPI, Instagram, Gaming ID, Blood Group, Birthday)
            SectionHeader(
                title = "Custom Fields",
                trailing = {
                    OutlinedButton(onClick = { customFields.add("" to "") }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Field")
                    }
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = birthday,
                    onValueChange = { birthday = it },
                    label = { Text("Birthday (e.g. 14 Aug)") },
                    shape = LocalAppShapes.current.chipShape,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it },
                    label = { Text("Blood Group") },
                    shape = LocalAppShapes.current.chipShape,
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            customFields.forEachIndexed { index, pair ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = pair.first,
                        onValueChange = { customFields[index] = it to pair.second },
                        label = { Text("Label (e.g. UPI)") },
                        shape = LocalAppShapes.current.chipShape,
                        modifier = Modifier.weight(0.45f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pair.second,
                        onValueChange = { customFields[index] = pair.first to it },
                        label = { Text("Value") },
                        shape = LocalAppShapes.current.chipShape,
                        modifier = Modifier.weight(0.55f),
                        singleLine = true
                    )
                    IconButton(onClick = { customFields.removeAt(index) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove field")
                    }
                }
            }

            // Notes & Toggles
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Private Notes") },
                shape = LocalAppShapes.current.chipShape,
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pin to Favorites Strip", fontWeight = FontWeight.Medium)
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("🚨 Mark as ICE Emergency Contact", fontWeight = FontWeight.Medium)
                    Switch(checked = isEmergencyIce, onCheckedChange = { isEmergencyIce = it })
                }
            }

            Spacer(Modifier.height(36.dp))
        }
    }
}