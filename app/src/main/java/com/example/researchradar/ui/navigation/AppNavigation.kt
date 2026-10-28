package com.example.researchradar.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.researchradar.di.AppContainer
import com.example.researchradar.ui.screens.HomeScreen
import com.example.researchradar.ui.screens.LibraryScreen
import com.example.researchradar.ui.screens.PaperDetailScreen
import com.example.researchradar.ui.screens.ProfileDetailScreen
import com.example.researchradar.ui.screens.ProfilesScreen
import com.example.researchradar.ui.screens.SearchScreen
import com.example.researchradar.ui.theme.ResearchRadarTheme
import com.example.researchradar.ui.theme.ThemeMode
import com.example.researchradar.ui.theme.isDark
import com.example.researchradar.ui.theme.loadThemeMode
import com.example.researchradar.ui.theme.saveThemeMode
import com.example.researchradar.ui.viewmodel.HomeViewModel
import com.example.researchradar.ui.viewmodel.PaperDetailViewModel
import com.example.researchradar.ui.viewmodel.ProfilesViewModel
import com.example.researchradar.ui.viewmodel.SearchViewModel

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val PROFILES = "profiles"
    const val PROFILE_DETAIL = "profile/{profileId}"
    const val PAPER_DETAIL = "paper/{paperId}"

    fun paper(paperId: String) = "paper/${Uri.encode(paperId)}"
    fun profile(profileId: Long) = "profile/$profileId"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.SEARCH, "Search", Icons.Filled.Search),
    Tab(Routes.LIBRARY, "Library", Icons.Filled.Bookmark),
    Tab(Routes.PROFILES, "Profiles", Icons.Filled.Person)
)

private fun titleFor(route: String?): String = when {
    route == null -> "Research Radar"
    route.startsWith("paper/") -> "Paper"
    route.startsWith("profile/") -> "Profile"
    else -> when (route) {
        Routes.HOME -> "Research Radar"
        Routes.SEARCH -> "Search papers"
        Routes.LIBRARY -> "Library"
        Routes.PROFILES -> "Research profiles"
        else -> "Research Radar"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(container: AppContainer) {
    val context = LocalContext.current
    var themeMode by remember { mutableStateOf(loadThemeMode(context)) }
    val dark = themeMode.isDark()
    ResearchRadarTheme(darkTheme = dark) {
        AppScaffold(
            container = container,
            dark = dark,
            onToggleTheme = {
                val next = if (dark) ThemeMode.LIGHT else ThemeMode.DARK
                saveThemeMode(context, next)
                themeMode = next
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppScaffold(container: AppContainer, dark: Boolean, onToggleTheme: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleFor(route)) },
                navigationIcon = {
                    Icon(
                        Icons.Filled.TrackChanges,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (dark) "Switch to light mode" else "Switch to dark mode"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                TABS.forEach { tab ->
                    NavigationBarItem(
                        selected = route == tab.route,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                val vm = remember { HomeViewModel(container) }
                HomeScreen(
                    vm,
                    onPaperClick = { id -> nav.navigate(Routes.paper(id)) },
                    onOpenProfiles = { nav.navigate(Routes.PROFILES) },
                    onOpenSearch = { nav.navigate(Routes.SEARCH) }
                )
            }
            composable(Routes.SEARCH) {
                // Activity-scoped: query, results and filters survive tab switches,
                // paper-detail visits and rotation.
                val activity = LocalContext.current as ComponentActivity
                val vm: SearchViewModel = viewModel(
                    viewModelStoreOwner = activity,
                    factory = SearchViewModel.Factory(container)
                )
                SearchScreen(vm) { id -> nav.navigate(Routes.paper(id)) }
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(container) { id -> nav.navigate(Routes.paper(id)) }
            }
            composable(Routes.PROFILES) {
                val vm = remember { ProfilesViewModel(container) }
                ProfilesScreen(vm) { id -> nav.navigate(Routes.profile(id)) }
            }
            composable(
                Routes.PROFILE_DETAIL,
                arguments = listOf(navArgument("profileId") { type = NavType.LongType })
            ) { entry ->
                ProfileDetailScreen(
                    container,
                    entry.arguments!!.getLong("profileId"),
                    onPaperClick = { id -> nav.navigate(Routes.paper(id)) },
                    onDeleted = { nav.popBackStack() }
                )
            }
            composable(
                Routes.PAPER_DETAIL,
                arguments = listOf(navArgument("paperId") { type = NavType.StringType })
            ) { entry ->
                val paperId = entry.arguments!!.getString("paperId")!!
                val vm = remember(paperId) { PaperDetailViewModel(container, paperId) }
                PaperDetailScreen(vm)
            }
        }
    }
}
