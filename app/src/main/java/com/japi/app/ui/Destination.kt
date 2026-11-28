package com.japi.app.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.japi.app.R

const val SEARCH_ROUTE = "search"

enum class Destination(val route: String, @StringRes val title: Int, val icon: ImageVector) {
    Dashboard("dashboard", R.string.nav_dashboard, Icons.Filled.Dashboard),
    Hardware("hardware", R.string.nav_hardware, Icons.Filled.Memory),
    Battery("battery", R.string.nav_battery, Icons.Filled.BatteryFull),
    Display("display", R.string.nav_display, Icons.Filled.Smartphone),
    Sensors("sensors", R.string.nav_sensors, Icons.Filled.Sensors),
    Network("network", R.string.nav_network, Icons.Filled.Wifi),
    System("system", R.string.nav_system, Icons.Filled.Android),
    Apps("apps", R.string.nav_apps, Icons.Filled.Apps),
}
