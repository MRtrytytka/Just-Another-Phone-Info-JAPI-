package com.japi.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.japi.app.R
import com.japi.app.data.DeviceData
import com.japi.app.utils.LocaleManager
import com.japi.app.utils.ReportBuilder
import com.japi.app.viewmodel.DeviceViewModel
import com.japi.app.viewmodel.dataOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JapiApp(viewModel: DeviceViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHost = remember { SnackbarHostState() }

    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val battery by viewModel.battery.collectAsStateWithLifecycle()
    val network by viewModel.network.collectAsStateWithLifecycle()
    val sensors by viewModel.sensors.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    val data = DeviceData(
        snapshot = snapshot.dataOrNull(),
        battery = battery.dataOrNull(),
        network = network.dataOrNull(),
        sensors = sensors.dataOrNull(),
        apps = apps.dataOrNull(),
    )

    fun notify(@StringRes message: Int) {
        scope.launch { snackbarHost.showSnackbar(context.getString(message)) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = ReportBuilder.build(context, data)
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(text) }
                    }.isSuccess
                }
                notify(if (ok) R.string.export_done else R.string.export_failed)
            }
        }
    }

    fun copyReport() {
        if (data.snapshot == null) {
            notify(R.string.report_not_ready)
            return
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("JAPI", ReportBuilder.build(context, data)))
        notify(R.string.copied)
    }

    fun exportReport() {
        if (data.snapshot == null) {
            notify(R.string.report_not_ready)
            return
        }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        exportLauncher.launch("japi-report-$stamp.txt")
    }

    fun navigateTo(target: String) {
        navController.navigate(target) {
            popUpTo(Destination.Dashboard.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val titleRes = Destination.entries.firstOrNull { it.route == route }?.title ?: R.string.nav_search

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Column(Modifier.padding(horizontal = 28.dp, vertical = 24.dp)) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(R.string.app_full_name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Destination.entries.forEach { dest ->
                        NavigationDrawerItem(
                            label = { Text(stringResource(dest.title)) },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            selected = route == dest.route,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTo(dest.route)
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                        )
                    }
                }
            }
        },
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHost) },
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(titleRes)) },
                    navigationIcon = {
                        if (route == SEARCH_ROUTE) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        } else {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.open_menu))
                            }
                        }
                    },
                    actions = {
                        if (route != SEARCH_ROUTE) {
                            IconButton(onClick = { navController.navigate(SEARCH_ROUTE) { launchSingleTop = true } }) {
                                Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.nav_search))
                            }
                        }
                        IconButton(onClick = viewModel::refresh) {
                            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh))
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.copy_all)) },
                                    leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        copyReport()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.export_file)) },
                                    leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        exportReport()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.settings)) },
                                    leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showSettings = true
                                    },
                                )
                            }
                        }
                    },
                )
            },
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = Destination.Dashboard.route,
                    enterTransition = { fadeIn(tween(220)) },
                    exitTransition = { fadeOut(tween(220)) },
                ) {
                    composable(Destination.Dashboard.route) {
                        DashboardScreen(snapshot, battery, viewModel::refresh, padding)
                    }
                    composable(Destination.Hardware.route) {
                        HardwareScreen(snapshot, viewModel::refresh, padding)
                    }
                    composable(Destination.Battery.route) {
                        BatteryScreen(battery, viewModel::refresh, padding)
                    }
                    composable(Destination.Display.route) {
                        DisplayScreen(snapshot, viewModel::refresh, padding)
                    }
                    composable(Destination.Sensors.route) {
                        SensorsScreen(sensors, viewModel::refresh, padding)
                    }
                    composable(Destination.Network.route) {
                        NetworkScreen(network, viewModel::refresh, padding)
                    }
                    composable(Destination.System.route) {
                        SystemScreen(snapshot, viewModel::refresh, padding)
                    }
                    composable(Destination.Apps.route) {
                        AppsScreen(apps, viewModel::refresh, padding)
                    }
                    composable(SEARCH_ROUTE) {
                        SearchScreen(data, padding)
                    }
                }
                if (refreshing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(top = padding.calculateTopPadding()),
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            onThemeChange = viewModel::setThemeMode,
            onDynamicColorChange = viewModel::setDynamicColor,
            onLanguageChange = LocaleManager::setLanguage,
            onDismiss = { showSettings = false },
        )
    }
}
