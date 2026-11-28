package com.paras.contactbook.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.paras.contactbook.core.designsystem.AppAccent
import com.paras.contactbook.core.designsystem.AvatarFrameStyle
import com.paras.contactbook.data.local.ContactEntity
import com.paras.contactbook.data.preferences.AppThemeMode
import com.paras.contactbook.data.preferences.ContactViewMode
import com.paras.contactbook.data.preferences.UserCustomization
import com.paras.contactbook.data.repository.ContactRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val contacts: List<ContactEntity> = emptyList(),
    val favorites: List<ContactEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedTag: String = "All",
    val t9Digits: String = "",
    val customization: UserCustomization = UserCustomization()
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    val repository = ContactRepository(application)

    private val searchQuery = MutableStateFlow("")
    private val selectedTag = MutableStateFlow("All")
    private val t9Digits = MutableStateFlow("")

    init {
        viewModelScope.launch {
            repository.seedInitialContactsIfEmpty()
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.allContacts,
        searchQuery,
        selectedTag,
        t9Digits,
        repository.customizationStore.customizationFlow
    ) { all, query, tag, t9, custom ->
        val favorites = all.filter { it.isFavorite }

        val filtered = all.filter { contact ->
            val matchesTag = when (tag) {
                "All" -> true
                "ICE" -> contact.isEmergencyIce
                else -> contact.tag.equals(tag, ignoreCase = true)
            }
            val matchesQuery = query.isBlank() ||
                    contact.fullName.contains(query, ignoreCase = true) ||
                    contact.nickname.contains(query, ignoreCase = true) ||
                    contact.primaryPhone.contains(query) ||
                    contact.companyOrRole.contains(query, ignoreCase = true) ||
                    contact.customFieldsRaw.contains(query, ignoreCase = true)

            val matchesT9 = t9.isBlank() ||
                    contact.primaryPhone.filter { it.isDigit() }.contains(t9) ||
                    nameToT9(contact.fullName).contains(t9)

            matchesTag && matchesQuery && matchesT9
        }

        HomeUiState(
            contacts = filtered,
            favorites = favorites,
            searchQuery = query,
            selectedTag = tag,
            t9Digits = t9,
            customization = custom
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun onSearchChange(value: String) { searchQuery.value = value }
    fun onTagSelect(tag: String) { selectedTag.value = tag }
    fun onT9Digit(digit: String) { t9Digits.value += digit }
    fun onT9Backspace() { t9Digits.value = t9Digits.value.dropLast(1) }
    fun onT9Clear() { t9Digits.value = "" }

    fun toggleFavorite(contact: ContactEntity) = viewModelScope.launch {
        repository.toggleFavorite(contact.id, contact.isFavorite)
    }

    fun markContacted(id: Long) = viewModelScope.launch {
        repository.markContacted(id)
    }

    fun updateAccent(accent: AppAccent) = viewModelScope.launch {
        repository.customizationStore.setAccent(accent)
    }

    fun updateAvatarStyle(style: AvatarFrameStyle) = viewModelScope.launch {
        repository.customizationStore.setAvatarStyle(style)
    }

    fun updateViewMode(mode: ContactViewMode) = viewModelScope.launch {
        repository.customizationStore.setViewMode(mode)
    }

    fun updateThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        repository.customizationStore.setThemeMode(mode)
    }

    fun updateAmoled(enabled: Boolean) = viewModelScope.launch {
        repository.customizationStore.setAmoledBlack(enabled)
    }

    fun updateFontScale(scale: Float) = viewModelScope.launch {
        repository.customizationStore.setFontScale(scale)
    }

    fun updateConfirmBeforeCall(enabled: Boolean) = viewModelScope.launch {
        repository.customizationStore.setConfirmBeforeCall(enabled)
    }

    fun updateShowPhoneInList(enabled: Boolean) = viewModelScope.launch {
        repository.customizationStore.setShowPhoneInList(enabled)
    }

    private fun nameToT9(name: String): String = name.lowercase().map { ch ->
        when (ch) {
            in "abc" -> '2'
            in "def" -> '3'
            in "ghi" -> '4'
            in "jkl" -> '5'
            in "mno" -> '6'
            in "pqrs" -> '7'
            in "tuv" -> '8'
            in "wxyz" -> '9'
            else -> ' '
        }
    }.filter { it != ' ' }.joinToString("")
}