package com.paras.contactbook.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paras.contactbook.core.designsystem.LocalAppShapes
import com.paras.contactbook.data.local.ContactEntity
import com.paras.contactbook.data.repository.ContactRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactEditorScreen(
    contactId: Long?,
    prefillPhone: String? = null,
    repository: ContactRepository,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val allContacts by repository.allContacts.collectAsState(initial = emptyList())
    val existingContact = remember(allContacts, contactId) {
        if (contactId != null && contactId > 0L) {
            allContacts.firstOrNull { it.id == contactId }
        } else null
    }

    var fullName by remember { mutableStateOf("") }
    var primaryPhone by remember { mutableStateOf(prefillPhone.orEmpty()) }
    var secondaryPhone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var companyOrRole by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Personal") }
    var notes by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }
    var isEmergencyIce by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(existingContact) {
        if (existingContact != null && !initialized) {
            fullName = existingContact.fullName
            primaryPhone = existingContact.primaryPhone
            secondaryPhone = existingContact.secondaryPhone
            email = existingContact.email
            companyOrRole = existingContact.companyOrRole
            selectedTag = existingContact.tag
            notes = existingContact.notes
            isFavorite = existingContact.isFavorite
            isEmergencyIce = existingContact.isEmergencyIce
            initialized = true
        }
    }

    val tags = listOf("Personal", "Family", "Work", "VIP")
    val canSave = fullName.isNotBlank() && primaryPhone.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingContact != null) "Edit Contact" else "New Contact",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                modifier = Modifier.fillMaxWidth(),
                shape = LocalAppShapes.current.cardShape,
                singleLine = true,
                label = { Text("Full Name *") }
            )

            OutlinedTextField(
                value = primaryPhone,
                onValueChange = { primaryPhone = it },
                modifier = Modifier.fillMaxWidth(),
                shape = LocalAppShapes.current.cardShape,
                singleLine = true,
                label = { Text("Primary Phone *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            OutlinedTextField(
                value = secondaryPhone,
                onValueChange = { secondaryPhone = it },
                modifier = Modifier.fillMaxWidth(),
                shape = LocalAppShapes.current.cardShape,
                singleLine = true,
                label = { Text("Secondary Phone") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(),
                shape = LocalAppShapes.current.cardShape,
                singleLine = true,
                label = { Text("Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            OutlinedTextField(
                value = companyOrRole,
                onValueChange = { companyOrRole = it },
                modifier = Modifier.fillMaxWidth(),
                shape = LocalAppShapes.current.cardShape,
                singleLine = true,
                label = { Text("Company or Role") }
            )

            Text(
                text = "Category Tag",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag ->
                    FilterChip(
                        selected = selectedTag.equals(tag, ignoreCase = true),
                        onClick = { selectedTag = tag },
                        label = { Text(tag) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pin to Favorites", fontWeight = FontWeight.Medium)
                Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Emergency ICE Contact", fontWeight = FontWeight.Medium)
                Switch(checked = isEmergencyIce, onCheckedChange = { isEmergencyIce = it })
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                shape = LocalAppShapes.current.cardShape,
                minLines = 3,
                label = { Text("Notes") }
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    scope.launch {
                        val updated = (existingContact ?: ContactEntity(
                            fullName = fullName.trim(),
                            primaryPhone = primaryPhone.trim()
                        )).copy(
                            fullName = fullName.trim(),
                            primaryPhone = primaryPhone.trim(),
                            secondaryPhone = secondaryPhone.trim(),
                            email = email.trim(),
                            companyOrRole = companyOrRole.trim(),
                            tag = selectedTag,
                            notes = notes.trim(),
                            isFavorite = isFavorite,
                            isEmergencyIce = isEmergencyIce
                        )
                        repository.saveContact(updated)
                        onDone()
                    }
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    text = if (existingContact != null) "Save Changes" else "Create Contact",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}