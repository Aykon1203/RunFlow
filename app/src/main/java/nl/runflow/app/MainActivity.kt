package nl.runflow.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import nl.runflow.app.model.RunPhase
import nl.runflow.app.ui.MainViewModel
import nl.runflow.app.ui.screens.BandConnectScreen
import nl.runflow.app.ui.screens.HistoryScreen
import nl.runflow.app.ui.screens.HomeScreen
import nl.runflow.app.ui.screens.ProfileScreen
import nl.runflow.app.ui.screens.RunDetailScreen
import nl.runflow.app.ui.screens.RunScreen
import nl.runflow.app.ui.theme.RunFlowColors
import nl.runflow.app.ui.theme.RunFlowTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RunFlowTheme {
                RunFlowRoot(viewModel = viewModel)
            }
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab("home", "Overzicht", Icons.Rounded.Home),
    BottomNavTab("run", "Hardlopen", Icons.Rounded.DirectionsRun),
    BottomNavTab("history", "Geschiedenis", Icons.Rounded.History),
    BottomNavTab("profile", "Profiel", Icons.Rounded.Person)
)

@Composable
private fun RunFlowRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()

    val profile by viewModel.profile.collectAsState()
    val bandState by viewModel.bandState.collectAsState()
    val scannedDevices by viewModel.scannedDevices.collectAsState()
    val liveRun by viewModel.liveRun.collectAsState()
    val runs by viewModel.runs.collectAsState()
    val weeklyStats by viewModel.weeklyStats.collectAsState()
    val personalRecords by viewModel.personalRecords.collectAsState()

    fun checkLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun checkBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            checkLocationPermission()
        }
    }

    var hasLocationPermission by remember { mutableStateOf(checkLocationPermission()) }
    var hasBluetoothPermission by remember { mutableStateOf(checkBluetoothPermission()) }

    val permissionsToRequest = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocationPermission = checkLocationPermission()
        hasBluetoothPermission = checkBluetoothPermission()
    }

    // Open detailscherm automatisch zodra een training is opgeslagen
    LaunchedEffect(Unit) {
        viewModel.savedRunEvents.collect { runId ->
            navController.navigate("detail/$runId") {
                launchSingleTop = true
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        containerColor = RunFlowColors.Background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = Color(0xFF0F1318),
                    tonalElevation = 0.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Box {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    if (tab.route == "run" && liveRun.phase != RunPhase.IDLE) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(RunFlowColors.HeartCoral)
                                        )
                                    }
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = RunFlowColors.ElectricLime,
                                selectedTextColor = RunFlowColors.ElectricLime,
                                unselectedIconColor = RunFlowColors.TextMuted,
                                unselectedTextColor = RunFlowColors.TextMuted,
                                indicatorColor = RunFlowColors.ElectricLime.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    profile = profile,
                    bandState = bandState,
                    liveRun = liveRun,
                    weeklyStats = weeklyStats,
                    personalRecords = personalRecords,
                    recentRuns = runs,
                    onStartRunClick = {
                        navController.navigate("run") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onBandClick = { navController.navigate("band") },
                    onRunClick = { runId -> navController.navigate("detail/$runId") },
                    onSeeAllHistoryClick = {
                        navController.navigate("history") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable("run") {
                RunScreen(
                    profile = profile,
                    bandState = bandState,
                    liveRun = liveRun,
                    hasLocationPermission = hasLocationPermission,
                    onRequestPermissions = { permissionLauncher.launch(permissionsToRequest) },
                    onStartRun = { viewModel.startRun() },
                    onPauseRun = { viewModel.pauseRun() },
                    onResumeRun = { viewModel.resumeRun() },
                    onStopAndSaveRun = { viewModel.stopAndSaveRun() },
                    onDiscardRun = { viewModel.discardRun() },
                    onBandClick = { navController.navigate("band") }
                )
            }

            composable("history") {
                HistoryScreen(
                    runs = runs,
                    onRunClick = { runId -> navController.navigate("detail/$runId") }
                )
            }

            composable("profile") {
                ProfileScreen(
                    profile = profile,
                    bandState = bandState,
                    onUpdateProfile = { viewModel.updateProfile(it) },
                    onOpenBandConnect = { navController.navigate("band") },
                    onTestAudioCoach = { viewModel.testAudioCoach() }
                )
            }

            composable("band") {
                BandConnectScreen(
                    bandState = bandState,
                    scannedDevices = scannedDevices,
                    hasBluetoothPermission = hasBluetoothPermission,
                    onRequestPermissions = { permissionLauncher.launch(permissionsToRequest) },
                    onStartScan = { viewModel.startBandScan() },
                    onStopScan = { viewModel.stopBandScan() },
                    onConnectDevice = { viewModel.connectBand(it) },
                    onDisconnect = { viewModel.disconnectBand() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "detail/{runId}",
                arguments = listOf(navArgument("runId") { type = NavType.LongType })
            ) { entry ->
                val runId = entry.arguments?.getLong("runId") ?: -1L
                val session = runs.firstOrNull { it.id == runId }
                RunDetailScreen(
                    run = session,
                    maxHr = profile.effectiveMaxHr,
                    onBack = { navController.popBackStack() },
                    onDelete = { id ->
                        viewModel.deleteRun(id)
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
