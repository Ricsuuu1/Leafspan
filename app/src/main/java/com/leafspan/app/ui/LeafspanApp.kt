package com.leafspan.app.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.leafspan.app.data.LeafClassifier
import com.leafspan.app.data.SampleClassifier
import com.leafspan.app.data.ScanResult
import com.leafspan.app.data.prepareForModel
import com.leafspan.app.ui.screens.CropScreen
import com.leafspan.app.ui.screens.GuideScreen
import com.leafspan.app.ui.screens.HomeScreen
import com.leafspan.app.ui.screens.PlaceholderScreen
import com.leafspan.app.ui.screens.ResultScreen
import com.leafspan.app.ui.screens.SplashScreen
import com.leafspan.app.ui.theme.LeafGreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("history", "History", Icons.Filled.History),
    Tab("library", "Library", Icons.Filled.MenuBook),
    Tab("settings", "Settings", Icons.Filled.Settings),
)

@Composable
fun LeafspanApp() {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val showBar = tabs.any { it.route == route }

    // Swap SampleClassifier for the real model later. Nothing else needs to change.
    val classifier: LeafClassifier = remember { SampleClassifier() }
    var pendingPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var lastPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var lastResult by remember { mutableStateOf<ScanResult?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // The bottom bar slides up after the splash and hides on full-screen pages
            AnimatedVisibility(
                visible = showBar,
                enter = slideInVertically(tween(400)) { it } + fadeIn(tween(400)),
                exit = slideOutVertically(tween(250)) { it } + fadeOut(tween(250)),
            ) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { tab ->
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
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LeafGreen,
                                selectedTextColor = LeafGreen,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "splash",
            modifier = Modifier.padding(padding),
            // Page transitions: fade plus a small slide
            enterTransition = { fadeIn(tween(350)) + slideInHorizontally(tween(350)) { it / 8 } },
            exitTransition = { fadeOut(tween(250)) },
            popEnterTransition = { fadeIn(tween(350)) },
            popExitTransition = { fadeOut(tween(250)) + slideOutHorizontally(tween(250)) { it / 8 } },
        ) {
            composable("splash") {
                SplashScreen(onFinished = {
                    nav.navigate("home") { popUpTo("splash") { inclusive = true } }
                })
            }
            composable("home") {
                HomeScreen(
                    onPhoto = { bitmap ->
                        pendingPhoto = bitmap
                        nav.navigate("crop")
                    },
                    onOpenGuide = { nav.navigate("guide") },
                    onOpenHistory = { nav.navigate("history") },
                    onOpenLibrary = { nav.navigate("library") },
                    onOpenAlerts = { nav.navigate("alerts") },
                    onOpenCare = { nav.navigate("care") },
                )
            }
            composable("crop") {
                pendingPhoto?.let { photo ->
                    CropScreen(
                        photo = photo,
                        onCancel = { nav.popBackStack() },
                        onCropped = { cropped ->
                            lastPhoto = cropped
                            lastResult = classifier.classify(prepareForModel(cropped))
                            // Back from the result goes to Home, not to the crop screen
                            nav.navigate("result") { popUpTo("crop") { inclusive = true } }
                        },
                    )
                }
            }
            composable("guide") {
                GuideScreen(
                    onBack = { nav.popBackStack() },
                    onStart = { nav.popBackStack() },
                )
            }
            composable("result") {
                ResultScreen(
                    photo = lastPhoto,
                    result = lastResult,
                    onBack = { nav.popBackStack() },
                )
            }
            composable("history") {
                PlaceholderScreen("Scan History", "Your saved scans will appear here.")
            }
            composable("library") {
                PlaceholderScreen("Disease Library", "Disease details and treatments will appear here.")
            }
            composable("settings") {
                PlaceholderScreen("Settings", "App settings will appear here.")
            }
            composable("alerts") {
                PlaceholderScreen("Warning Alerts", "Early warnings will appear here.", onBack = { nav.popBackStack() })
            }
            composable("care") {
                PlaceholderScreen("Care Guides", "Plant care tips will appear here.", onBack = { nav.popBackStack() })
            }
        }
    }
}
