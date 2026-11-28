package com.paras.contactbook.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fullName: String,
    val nickname: String = "",
    val primaryPhone: String,
    val secondaryPhone: String = "",
    val email: String = "",
    val companyOrRole: String = "",
    val tag: String = "Personal",
    val photoUri: String? = null,
    val bannerUri: String? = null,
    val accentHex: String? = null,
    val birthday: String = "",
    val bloodGroup: String = "",
    val customFieldsRaw: String = "",
    val notes: String = "",
    val isFavorite: Boolean = false,
    val isEmergencyIce: Boolean = false,
    val isBlocked: Boolean = false,
    val lastContactedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun parsedCustomFields(): List<Pair<String, String>> {
        if (customFieldsRaw.isBlank()) return emptyList()
        return customFieldsRaw.split("||")
            .mapNotNull { entry ->
                val parts = entry.split("::", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank()) parts[0] to parts[1] else null
            }
    }

    fun toShareableSummary(): String = buildString {
        appendLine("📇 $fullName")
        if (companyOrRole.isNotBlank()) appendLine("💼 $companyOrRole")
        appendLine("📞 $primaryPhone")
        if (secondaryPhone.isNotBlank()) appendLine("📱 $secondaryPhone")
        if (email.isNotBlank()) appendLine("✉️ $email")
        parsedCustomFields().forEach { (k, v) -> appendLine("• $k: $v") }
    }.trim()
}