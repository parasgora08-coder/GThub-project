package com.paras.contactbook.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.paras.contactbook.feature.detail.ContactDetailScreen
import com.paras.contactbook.feature.editor.ContactEditorScreen
import com.paras.contactbook.feature.home.HomeScreen
import com.paras.contactbook.feature.home.HomeViewModel
import com.paras.contactbook.feature.recents.RecentsScreen
import com.paras.contactbook.feature.settings.SettingsScreen

object Routes {
    const val RECENTS = "recents"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val DETAIL = "detail/{contactId}?phone={phone}"
    const val EDITOR = "editor?contactId={contactId}&prefillPhone={prefillPhone}"

    fun detail(id: Long, phone: String? = null): String {
        val encodedPhone = Uri.encode(phone.orEmpty())
        return "detail/$id?phone=$encodedPhone"
    }

    fun editor(id: Long? = null, prefillPhone: String? = null): String {
        val idPart = id?.toString() ?: "-1"
        val phonePart = Uri.encode(prefillPhone.orEmpty())
        return "editor?contactId=$idPart&prefillPhone=$phonePart"
    }
}

@Composable
fun AppNavGraph(
    homeViewModel: HomeViewModel,
    isDarkActive: Boolean
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute in listOf(Routes.RECENTS, Routes.HOME, Routes.SETTINGS)

    val navigateToTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Routes.RECENTS,
                        onClick = { navigateToTab(Routes.RECENTS) },
                        icon = { Icon(Icons.Rounded.History, contentDescription = "Recents") },
                        label = { Text("Recents", fontWeight = FontWeight.SemiBold) },
                        alwaysShowLabel = true
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = { navigateToTab(Routes.HOME) },
                        icon = { Icon(Icons.Rounded.Contacts, contentDescription = "Contacts") },
                        label = { Text("Contacts", fontWeight = FontWeight.SemiBold) },
                        alwaysShowLabel = true
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SETTINGS,
                        onClick = { navigateToTab(Routes.SETTINGS) },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.RECENTS,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.RECENTS) {
                RecentsScreen(
                    viewModel = homeViewModel,
                    onOpenProfile = { id, phone ->
                        navController.navigate(Routes.detail(id, phone))
                    },
                    onAddContact = { phone ->
                        navController.navigate(Routes.editor(null, phone))
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenContact = { id -> navController.navigate(Routes.detail(id)) },
                    onAddContact = { phone -> navController.navigate(Routes.editor(null, phone)) }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    viewModel = homeViewModel,
                    isDarkActive = isDarkActive
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(
                    navArgument("contactId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("phone") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val id = entry.arguments?.getLong("contactId") ?: -1L
                val phone = entry.arguments?.getString("phone").orEmpty()
                ContactDetailScreen(
                    contactId = id,
                    phoneNumber = phone.ifBlank { null },
                    repository = homeViewModel.repository,
                    onBack = { navController.popBackStack() },
                    onEdit = { editId -> navController.navigate(Routes.editor(editId)) },
                    onSaveNew = { rawPhone -> navController.navigate(Routes.editor(null, rawPhone)) }
                )
            }

            composable(
                route = Routes.EDITOR,
                arguments = listOf(
                    navArgument("contactId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                    navArgument("prefillPhone") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val rawId = entry.arguments?.getLong("contactId") ?: -1L
                val prefillPhone = entry.arguments?.getString("prefillPhone").orEmpty()
                ContactEditorScreen(
                    contactId = if (rawId > 0L) rawId else null,
                    prefillPhone = prefillPhone.ifBlank { null },
                    repository = homeViewModel.repository,
                    onDone = { navController.popBackStack() }
                )
            }
        }
    }
}