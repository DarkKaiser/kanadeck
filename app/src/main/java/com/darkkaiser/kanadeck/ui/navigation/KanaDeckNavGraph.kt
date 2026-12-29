package com.darkkaiser.kanadeck.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.ui.chart.KanaChartScreen
import com.darkkaiser.kanadeck.ui.flashcard.FlashcardScreen
import com.darkkaiser.kanadeck.ui.quiz.QuizScreen
import com.darkkaiser.kanadeck.ui.settings.SettingsScreen

enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector
) {
    FLASHCARD("flashcard", R.string.nav_flashcard, Icons.Rounded.Style),
    QUIZ("quiz", R.string.nav_quiz, Icons.Rounded.Quiz),
    CHART("chart", R.string.nav_chart, Icons.Rounded.GridView),
    SETTINGS("settings", R.string.nav_settings, Icons.Rounded.Settings)
}

@Composable
fun KanaDeckApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    var isQuizInProgress by rememberSaveable { mutableStateOf(false) }
    var quizResetTrigger by rememberSaveable { mutableIntStateOf(0) }
    var flashcardRefreshTrigger by rememberSaveable { mutableIntStateOf(0) }

    val showBottomBar = !(
        currentDestination?.route == TopLevelDestination.QUIZ.route && isQuizInProgress
        )

    val horizontalSafeInsets = WindowInsets.displayCutout
        .union(WindowInsets.navigationBars)
        .only(WindowInsetsSides.Horizontal)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    TopLevelDestination.entries.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (destination == TopLevelDestination.FLASHCARD && !selected) {
                                    flashcardRefreshTrigger++
                                }
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = stringResource(destination.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(destination.labelRes),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.FLASHCARD.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .windowInsetsPadding(horizontalSafeInsets)
        ) {
            composable(TopLevelDestination.FLASHCARD.route) {
                FlashcardScreen(
                    refreshTrigger = flashcardRefreshTrigger,
                    onRefreshTriggerConsumed = { flashcardRefreshTrigger = 0 }
                )
            }
            composable(TopLevelDestination.QUIZ.route) {
                QuizScreen(
                    resetToSetupTrigger = quizResetTrigger,
                    onResetToSetupConsumed = { quizResetTrigger = 0 },
                    onQuizInProgressChanged = { isQuizInProgress = it },
                    onNavigateToFlashcard = {
                        flashcardRefreshTrigger++
                        navController.navigate(TopLevelDestination.FLASHCARD.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(TopLevelDestination.CHART.route) {
                KanaChartScreen(
                    onNavigateToFlashcard = {
                        flashcardRefreshTrigger++
                        navController.navigate(TopLevelDestination.FLASHCARD.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToQuiz = {
                        quizResetTrigger++
                        navController.navigate(TopLevelDestination.QUIZ.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(TopLevelDestination.SETTINGS.route) {
                SettingsScreen()
            }
        }
    }
}
