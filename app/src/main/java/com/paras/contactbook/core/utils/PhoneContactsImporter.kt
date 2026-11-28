package com.paras.contactbook.core.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.paras.contactbook.data.local.ContactEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PhoneContactsImporter {

    fun hasReadContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun fetchDeviceContacts(context: Context): List<ContactEntity> =
        withContext(Dispatchers.IO) {
            if (!hasReadContactsPermission(context)) return@withContext emptyList()

            val seenPhones = mutableSetOf<String>()
            val result = mutableListOf<ContactEntity>()

            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )

            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val rawNumber = cursor.getString(numIdx)?.trim().orEmpty()
                    val normalized = rawNumber.filter { it.isDigit() }.takeLast(10)

                    if (name.isNotBlank() && normalized.length >= 4 && seenPhones.add(normalized)) {
                        result.add(
                            ContactEntity(
                                fullName = name,
                                primaryPhone = rawNumber,
                                tag = "Personal"
                            )
                        )
                    }
                }
            }
            result
        }
}