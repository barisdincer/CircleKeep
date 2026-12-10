package com.barisdincer.circlekeep.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.barisdincer.circlekeep.NetworkApplication
import com.barisdincer.circlekeep.data.UserPreferences
import com.barisdincer.circlekeep.preferences.UserPreferencesStore
import com.barisdincer.circlekeep.ui.dashboard.DashboardScreen
import com.barisdincer.circlekeep.ui.dashboard.EventLogScreen
import com.barisdincer.circlekeep.ui.logs.LogsScreen
import com.barisdincer.circlekeep.ui.people.AddPersonScreen
import com.barisdincer.circlekeep.ui.people.PeopleScreen
import com.barisdincer.circlekeep.ui.people.PersonDetailScreen
import com.barisdincer.circlekeep.ui.profile.ProfileScreen
import com.barisdincer.circlekeep.ui.reports.ReportsScreen
import com.barisdincer.circlekeep.ui.waves.GroupDetailScreen
import com.barisdincer.circlekeep.ui.waves.WavesScreen

@Composable
fun AppNavigation(
    userPreferences: UserPreferences,
    preferencesStore: UserPreferencesStore,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as NetworkApplication
    val viewModel: NetworkViewModel = viewModel(
        factory = NetworkViewModelFactory(application.repository)
    )

    // Keep reminder & report day calculations fresh whenever returning to the app.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshTime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelChrome = isTopLevelRoute(currentRoute)

    val peopleForSearch by viewModel.people.collectAsState()
    val wavesForSearch by viewModel.waves.collectAsState()
    var showQuickSearch by remember { mutableStateOf(false) }
    val quickSearchAction: (() -> Unit)? = if (userPreferences.searchButtonEnabled) {
        { showQuickSearch = true }
    } else {
        null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val expandedNavigation = maxWidth >= 720.dp
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                if (!expandedNavigation && showTopLevelChrome) {
                    AppBottomBar(
                        currentRoute = currentRoute,
                        onSelectRoute = { route -> navigateTopLevel(navController, route) },
                    )
                }
            },
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                if (expandedNavigation && showTopLevelChrome) {
                    AppNavigationRail(
                        currentRoute = currentRoute,
                        searchEnabled = userPreferences.searchButtonEnabled,
                        onQuickSearch = { showQuickSearch = true },
                        onSelectRoute = { route -> navigateTopLevel(navController, route) },
                    )
                }
                AppNavHost(
                    navController = navController,
                    viewModel = viewModel,
                    userPreferences = userPreferences,
                    preferencesStore = preferencesStore,
                    onQuickSearch = quickSearchAction,
                    paddingValues = paddingValues,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (showQuickSearch) {
            QuickSearchDialog(
                people = peopleForSearch,
                waves = wavesForSearch,
                onDismiss = { showQuickSearch = false },
                onPersonClick = { personId ->
                    showQuickSearch = false
                    navController.navigate("person_detail/$personId")
                },
                onWaveClick = { waveId ->
                    showQuickSearch = false
                    navController.navigate("group_detail/$waveId")
                },
            )
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    viewModel: NetworkViewModel,
    userPreferences: UserPreferences,
    preferencesStore: UserPreferencesStore,
    onQuickSearch: (() -> Unit)?,
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = "dashboard",
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(paddingValues),
        enterTransition = { fadeIn(tween(180)) },
        exitTransition = { fadeOut(tween(140)) },
        popEnterTransition = { fadeIn(tween(180)) },
        popExitTransition = { fadeOut(tween(140)) },
    ) {
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                onQuickSearch = onQuickSearch,
                onAddEventClick = { navController.navigate("event_log") },
                onAddPersonClick = { navController.navigate("add_person") },
                onPersonClick = { personId -> navController.navigate("person_detail/$personId") },
            )
        }
        composable("event_log") {
            EventLogScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable("people") {
            PeopleScreen(
                viewModel = viewModel,
                onQuickSearch = onQuickSearch,
                onAddPersonClick = { navController.navigate("add_person") },
                onPersonClick = { personId -> navController.navigate("person_detail/$personId") },
            )
        }
        composable(
            route = "add_person?waveId={waveId}",
            arguments = listOf(
                navArgument("waveId") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            ),
        ) { backStackEntry ->
            val rawWaveId = backStackEntry.arguments?.getInt("waveId") ?: -1
            AddPersonScreen(
                viewModel = viewModel,
                initialWaveId = rawWaveId.takeIf { it > 0 },
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(
            route = "person_detail/{personId}",
            arguments = listOf(navArgument("personId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val personId = backStackEntry.arguments?.getInt("personId") ?: -1
            PersonDetailScreen(
                personId = personId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable("waves") {
            WavesScreen(
                viewModel = viewModel,
                onQuickSearch = onQuickSearch,
                onGroupClick = { waveId -> navController.navigate("group_detail/$waveId") },
            )
        }
        composable(
            route = "group_detail/{waveId}",
            arguments = listOf(navArgument("waveId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val waveId = backStackEntry.arguments?.getInt("waveId") ?: -1
            GroupDetailScreen(
                waveId = waveId,
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
                onAddNewPerson = { navController.navigate("add_person?waveId=$waveId") },
                onPersonClick = { personId -> navController.navigate("person_detail/$personId") },
            )
        }
        composable("reports") {
            ReportsScreen(
                viewModel = viewModel,
                onQuickSearch = onQuickSearch,
                onOpenPeople = { navigateTopLevel(navController, "people") },
                onOpenGroup = { waveId -> navController.navigate("group_detail/$waveId") },
                onOpenLogs = { navController.navigate("logs") },
            )
        }
        composable("profile") {
            ProfileScreen(
                viewModel = viewModel,
                userPreferences = userPreferences,
                preferencesStore = preferencesStore,
                onOpenLogs = { navController.navigate("logs") },
            )
        }
        composable("logs") {
            LogsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
