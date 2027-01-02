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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.leafspan.app.data.DataSource
import com.leafspan.app.data.DiseaseLibrary
import com.leafspan.app.data.GuardedLeafClassifier
import com.leafspan.app.data.LeafClassifier
import com.leafspan.app.data.OnlinePlantClassifier
import com.leafspan.app.data.PlantChoice
import com.leafspan.app.data.ResultKind
import com.leafspan.app.data.ScanMode
import com.leafspan.app.data.ScanRepository
import com.leafspan.app.data.ScanResult
import com.leafspan.app.data.TfliteLeafClassifier
import com.leafspan.app.data.db.ScanEntity
import com.leafspan.app.data.prepareForModel
import com.leafspan.app.ui.screens.CropScreen
import com.leafspan.app.ui.screens.DiseaseDetailScreen
import com.leafspan.app.ui.screens.GuideScreen
import com.leafspan.app.ui.screens.HistoryScreen
import com.leafspan.app.ui.screens.HomeScreen
import com.leafspan.app.ui.screens.LibraryScreen
import com.leafspan.app.ui.screens.PlaceholderScreen
import com.leafspan.app.ui.screens.ResultScreen
import com.leafspan.app.ui.screens.SettingsScreen
import com.leafspan.app.ui.screens.SplashScreen
import com.leafspan.app.ui.theme.LeafGreen
import kotlinx.coroutines.launch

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

    val appContext = LocalContext.current.applicationContext

    val library = remember {
        try {
            DiseaseLibrary.load(appContext)
        } catch (e: Exception) {
            android.util.Log.e("Leafspan", "Could not load the disease library", e)
            DiseaseLibrary.empty()
        }
    }

    var classifierError by remember { mutableStateOf<String?>(null) }
    val classifier: LeafClassifier? = remember {
        try {
            GuardedLeafClassifier(TfliteLeafClassifier(appContext, library))
        } catch (e: Exception) {
            android.util.Log.e("Leafspan", "Could not load the classifier model", e)
            classifierError = e.localizedMessage ?: "Could not load plant disease model"
            null
        }
    }

    val repo = remember { ScanRepository(appContext) }
    val scans by repo.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var pendingPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var lastPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var lastResult by remember { mutableStateOf<ScanResult?>(null) }

    val offlineClassifier = classifier ?: TfliteLeafClassifier(appContext, library)
    val onlineClassifier = remember {
        OnlinePlantClassifier(appContext, offlineClassifier, library)
    }

    var showConsentDialog by remember { mutableStateOf(false) }
    var pendingCroppedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val performClassification: (Bitmap, Boolean) -> Unit = { cropped, useOnline ->
        scope.launch {
            val result = if (useOnline) {
                onlineClassifier.classify(cropped, PlantChoice.selected)
            } else {
                val raw = offlineClassifier.classify(prepareForModel(cropped))
                library.find(raw.labelId)?.let { raw.copy(severity = it.severity) } ?: raw
            }
            lastResult = result
            if (result.dataSource == DataSource.Online || (result.kind != ResultKind.NotALeaf && result.kind != ResultKind.LowConfidence)) {
                repo.save(cropped, result)
            }
            nav.navigate("result") { popUpTo("crop") { inclusive = true } }
        }
    }

    val openScan: (ScanEntity) -> Unit = { scan ->
        scope.launch {
            lastPhoto = repo.loadPhoto(scan.photoPath)
            lastResult = scan.toResult()
            nav.navigate("result")
        }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = {
                showConsentDialog = false
                pendingCroppedBitmap?.let { performClassification(it, false) }
            },
            title = { Text("Enable Online AI Identification?") },
            text = { Text("Leafspan can send leaf photos to Google Gemini for advanced online identification. Online photos are sent to Google and may be reviewed or used to improve its services. Online mode is for ages 18 and up. You can change this any time in Settings.") },
            confirmButton = {
                TextButton(onClick = {
                    showConsentDialog = false
                    ScanMode.set(appContext, true)
                    pendingCroppedBitmap?.let { performClassification(it, true) }
                }) { Text("Use Online AI") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConsentDialog = false
                    ScanMode.set(appContext, false)
                    pendingCroppedBitmap?.let { performClassification(it, false) }
                }) { Text("Offline Only") }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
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
                    latest = scans.firstOrNull(),
                    onOpenLatest = { scans.firstOrNull()?.let(openScan) },
                    classifierError = classifierError,
                )
            }
            composable("crop") {
                pendingPhoto?.let { photo ->
                    CropScreen(
                        photo = photo,
                        onCancel = { nav.popBackStack() },
                        onCropped = { cropped ->
                            lastPhoto = cropped
                            val online = ScanMode.get(appContext)
                            if (online != null) {
                                performClassification(cropped, online)
                            } else {
                                pendingCroppedBitmap = cropped
                                showConsentDialog = true
                            }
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
                    info = lastResult?.let { library.find(it.labelId) },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("history") {
                HistoryScreen(
                    title = "Scan History",
                    emptyMessage = "No scans yet. Your saved scans will appear here.",
                    scans = scans,
                    onOpen = openScan,
                    onDelete = { scope.launch { repo.delete(it) } },
                )
            }
            composable("library") {
                LibraryScreen(library, onOpen = { nav.navigate("disease/${it.id}") })
            }
            composable(
                "disease/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { entry ->
                DiseaseDetailScreen(
                    info = entry.arguments?.getString("id")?.let { library.byId(it) },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("settings") {
                SettingsScreen(
                    scanCount = scans.size,
                    onClearHistory = { scope.launch { repo.clear() } },
                )
            }
            composable("alerts") {
                HistoryScreen(
                    title = "Warning Alerts",
                    emptyMessage = "No early warnings. Scans that find a disease will be listed here.",
                    scans = scans.filter { it.toResult().kind == ResultKind.EarlyWarning },
                    onOpen = openScan,
                    onDelete = { scope.launch { repo.delete(it) } },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("care") {
                PlaceholderScreen("Care Guides", "Plant care tips will appear here.", onBack = { nav.popBackStack() })
            }
        }
    }
}