package com.paras.contactbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewmodel.compose.viewModel
import com.paras.contactbook.core.designsystem.ContactBookTheme
import com.paras.contactbook.core.telecom.CallManager
import com.paras.contactbook.data.preferences.AppThemeMode
import com.paras.contactbook.feature.call.ActiveCallScreen
import com.paras.contactbook.feature.home.HomeViewModel
import com.paras.contactbook.navigation.AppNavGraph

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val homeViewModel: HomeViewModel = viewModel()
            val state by homeViewModel.uiState.collectAsState()
            val activeCall by CallManager.callState.collectAsState()
            val custom = state.customization

            val systemDark = isSystemInDarkTheme()
            val isDark = when (custom.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, custom.fontScale) {
                Density(
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale * custom.fontScale
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                ContactBookTheme(
                    accent = custom.accent,
                    avatarStyle = custom.avatarStyle,
                    darkTheme = isDark,
                    amoledBlack = custom.amoledBlack
                ) {
                    val call = activeCall
                    if (call != null) {
                        val matched = remember(call.number, state.contacts) {
                            val digits = call.number.filter { it.isDigit() }.takeLast(10)
                            if (digits.isNotEmpty()) {
                                state.contacts.firstOrNull {
                                    it.primaryPhone.filter { ch -> ch.isDigit() }.endsWith(digits)
                                }
                            } else {
                                null
                            }
                        }
                        ActiveCallScreen(
                            callState = call,
                            matchedContact = matched
                        )
                    } else {
                        AppNavGraph(
                            homeViewModel = homeViewModel,
                            isDarkActive = isDark
                        )
                    }
                }
            }
        }
    }
}