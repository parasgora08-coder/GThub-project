package com.paras.contactbook.data.repository

import android.content.Context
import com.paras.contactbook.data.local.AppDatabase
import com.paras.contactbook.data.local.ContactEntity
import com.paras.contactbook.data.preferences.CustomizationStore
import kotlinx.coroutines.flow.Flow

class ContactRepository(context: Context) {
    private val dao = AppDatabase.getInstance(context).contactDao()
    val customizationStore = CustomizationStore(context.applicationContext)

    val allContacts: Flow<List<ContactEntity>> = dao.observeAllContacts()

    fun observeContact(id: Long): Flow<ContactEntity?> = dao.observeContactById(id)

    suspend fun getContact(id: Long): ContactEntity? = dao.getContactById(id)

    suspend fun saveContact(contact: ContactEntity): Long = dao.upsertContact(contact)

    suspend fun deleteContact(contact: ContactEntity) = dao.deleteContact(contact)

    suspend fun toggleFavorite(id: Long, current: Boolean) = dao.setFavorite(id, !current)

    suspend fun markContacted(id: Long) = dao.updateLastContacted(id)

    suspend fun toggleBlocked(id: Long, current: Boolean) = dao.setBlocked(id, !current)

    suspend fun importFromDevice(context: Context): Int {
        val deviceContacts = com.paras.contactbook.core.utils.PhoneContactsImporter.fetchDeviceContacts(context)
        if (deviceContacts.isEmpty()) return 0

        val existingNormalized = dao.getAllContactsOnce()
            .map { it.primaryPhone.filter { ch -> ch.isDigit() }.takeLast(10) }
            .toSet()

        var added = 0
        deviceContacts.forEach { contact ->
            val key = contact.primaryPhone.filter { it.isDigit() }.takeLast(10)
            if (key !in existingNormalized) {
                dao.upsertContact(contact)
                added++
            }
        }
        return added
    }

    suspend fun seedInitialContactsIfEmpty() {
        if (dao.countContacts() == 0) {
            val samples = listOf(
                ContactEntity(
                    fullName = "Aarav Verma",
                    nickname = "Design Lead",
                    primaryPhone = "+91 98112 44019",
                    email = "aarav.verma@studio.io",
                    companyOrRole = "Product Architect • NovaLabs",
                    tag = "Work",
                    accentHex = "#38BDF8",
                    birthday = "18 Oct",
                    customFieldsRaw = "UPI ID::aarav@okaxis||GitHub::@aarav-ui",
                    notes = "Collaborating on futuristic mobile UI systems.",
                    isFavorite = true
                ),
                ContactEntity(
                    fullName = "Mom",
                    nickname = "Home",
                    primaryPhone = "+91 98710 22334",
                    tag = "Family",
                    accentHex = "#F472B6",
                    birthday = "04 May",
                    bloodGroup = "O+",
                    customFieldsRaw = "Emergency Priority::1st Call",
                    isFavorite = true,
                    isEmergencyIce = true
                ),
                ContactEntity(
                    fullName = "Dr. Neha Kapoor",
                    nickname = "City Clinic",
                    primaryPhone = "+91 99100 77889",
                    companyOrRole = "General Physician",
                    tag = "Emergency",
                    accentHex = "#34D399",
                    bloodGroup = "B+",
                    notes = "Available 10 AM – 7 PM",
                    isEmergencyIce = true
                )
            )
            samples.forEach { dao.upsertContact(it) }
        }
    }
}
