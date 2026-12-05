package com.mh.surprisebox.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mh.surprisebox.core.BoxFeedbackHelper
import com.mh.surprisebox.domain.model.BoxOpeningState
import com.mh.surprisebox.ui.screens.favorites.FavoritesScreen
import com.mh.surprisebox.ui.screens.home.HomeScreen
import com.mh.surprisebox.ui.screens.settings.SettingsScreen
import com.mh.surprisebox.ui.screens.splash.SplashScreen
import com.mh.surprisebox.ui.screens.surprise.SurpriseScreen
import com.mh.surprisebox.ui.theme.SurpriseBoxTheme
import com.mh.surprisebox.ui.viewmodel.SurpriseBoxViewModel

@Composable
fun SurpriseBoxApp(
    viewModel: SurpriseBoxViewModel = viewModel(
        factory = SurpriseBoxViewModel.provideFactory(LocalContext.current.applicationContext)
    ),
    startDestination: String = AppRoutes.ROUTE_SPLASH,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showTopLevelNav = currentRoute in setOf(
        AppRoutes.ROUTE_HOME,
        AppRoutes.ROUTE_FAVORITES,
        AppRoutes.ROUTE_SETTINGS,
    )

    SurpriseBoxTheme(themeMode = uiState.settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            val navigateToTab: (String) -> Unit = { route ->
                navController.navigate(route) {
                    popUpTo(AppRoutes.ROUTE_HOME) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showTopLevelNav && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp,
                            modifier = Modifier.testTag("bottom_navigation_bar"),
                        ) {
                            BottomNavDestination.entries.forEach { destination ->
                                val selected = currentRoute == destination.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(destination.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = stringResource(destination.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(destination.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    modifier = Modifier.testTag(destination.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (showTopLevelNav && useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("side_navigation_rail"),
                        ) {
                            BottomNavDestination.entries.forEach { destination ->
                                val selected = currentRoute == destination.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(destination.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                            contentDescription = stringResource(destination.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(destination.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    modifier = Modifier.testTag(destination.testTag),
                                )
                            }
                        }
                    }

                    SurpriseBoxNavHost(
                        navController = navController,
                        startDestination = startDestination,
                        viewModel = viewModel,
                        onNavigateToTab = navigateToTab,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SurpriseBoxNavHost(
    navController: NavHostController,
    startDestination: String,
    viewModel: SurpriseBoxViewModel,
    onNavigateToTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
    ) {
        composable(AppRoutes.ROUTE_SPLASH) {
            SplashScreen(
                reduceMotion = uiState.settings.reduceMotion,
                onTimeout = {
                    navController.navigate(AppRoutes.ROUTE_HOME) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                },
            )
        }

        composable(AppRoutes.ROUTE_HOME) {
            val context = LocalContext.current
            val view = LocalView.current

            LaunchedEffect(uiState.boxOpeningState) {
                when (uiState.boxOpeningState) {
                    is BoxOpeningState.Opening -> {
                        if (uiState.settings.soundEnabled && !uiState.settings.reduceMotion) {
                            BoxFeedbackHelper.playSoftChime(context)
                        }
                    }

                    is BoxOpeningState.Revealing -> {
                        if (uiState.settings.vibrationEnabled && !uiState.settings.reduceMotion) {
                            BoxFeedbackHelper.triggerBoxHaptic(view, isCompletion = true)
                        }
                    }

                    is BoxOpeningState.Completed -> {
                        navController.navigate(AppRoutes.ROUTE_SURPRISE) {
                            launchSingleTop = true
                        }
                        viewModel.consumeBoxOpeningCompletion()
                    }

                    else -> Unit
                }
            }

            HomeScreen(
                reduceMotion = uiState.settings.reduceMotion,
                totalSurprisesCount = uiState.totalCount,
                favoritesCount = uiState.favoriteItems.size,
                boxOpeningState = uiState.boxOpeningState,
                onOpenBoxClick = viewModel::startBoxOpening,
                onFavoritesClick = {
                    onNavigateToTab(AppRoutes.ROUTE_FAVORITES)
                },
            )
        }

        composable(AppRoutes.ROUTE_SURPRISE) {
            SurpriseScreen(
                surprise = uiState.currentSurprise,
                surpriseNumber = uiState.currentSurpriseNumber,
                totalSurprises = uiState.totalCount,
                surpriseRevealKey = uiState.surpriseRevealKey,
                selectedOptionIndex = uiState.selectedOptionIndex,
                isSolutionVisible = uiState.isSolutionVisible,
                isFavorite = uiState.isCurrentFavorite,
                reduceMotion = uiState.settings.reduceMotion,
                onBackClick = { navController.popBackStack() },
                onOptionSelected = viewModel::selectOption,
                onToggleSolution = viewModel::toggleSolutionVisibility,
                onToggleFavorite = viewModel::toggleCurrentFavorite,
                onAnotherSurprise = viewModel::requestAnotherSurprise,
                onSurpriseDisplayed = viewModel::onSurpriseDisplayed,
            )
        }

        composable(AppRoutes.ROUTE_FAVORITES) {
            FavoritesScreen(
                favorites = uiState.favoriteItems,
                historyRecords = uiState.historyRecords,
                isFavoritesLoading = uiState.isFavoritesLoading,
                isHistoryLoading = uiState.isHistoryLoading,
                storageError = uiState.storageError,
                onDismissStorageError = viewModel::dismissStorageError,
                onExploreClick = {
                    viewModel.ensureSurpriseSelected()
                    navController.navigate(AppRoutes.ROUTE_SURPRISE) {
                        launchSingleTop = true
                    }
                },
                onOpenSurprise = { item ->
                    viewModel.openSavedSurprise(item)
                    navController.navigate(AppRoutes.ROUTE_SURPRISE) {
                        launchSingleTop = true
                    }
                },
                onRemoveFavorite = viewModel::removeFavorite,
                onClearHistory = viewModel::clearHistory,
            )
        }

        composable(AppRoutes.ROUTE_SETTINGS) {
            SettingsScreen(
                settings = uiState.settings,
                onThemeModeChange = viewModel::updateThemeMode,
                onSoundToggle = viewModel::setSoundEnabled,
                onVibrationToggle = viewModel::setVibrationEnabled,
                onReduceMotionToggle = viewModel::setReduceMotion,
            )
        }
    }
}
