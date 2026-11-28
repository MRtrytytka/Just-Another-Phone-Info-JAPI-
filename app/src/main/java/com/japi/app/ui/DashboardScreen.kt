package com.japi.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.japi.app.R
import com.japi.app.data.BatteryInfo
import com.japi.app.data.StaticSnapshot
import com.japi.app.ui.components.CircularGauge
import com.japi.app.ui.components.HeroCard
import com.japi.app.ui.components.ScrollableScreen
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.InfoSections
import com.japi.app.viewmodel.UiState
import com.japi.app.viewmodel.dataOrNull
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    state: UiState<StaticSnapshot>,
    battery: UiState<BatteryInfo>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    StateContent(state, onRetry, contentPadding) { snap ->
        val sections = remember(snap, context) { InfoSections.dashboard(context, snap.identity, snap.hardware) }
        val batteryPercent = battery.dataOrNull()?.levelPercent
        ScrollableScreen(contentPadding) {
            HeroCard {
                Text(snap.identity.manufacturer, style = MaterialTheme.typography.titleMedium)
                Text(snap.identity.model, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Android ${snap.identity.androidVersion} · API ${snap.identity.sdkInt}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CircularGauge(
                        fraction = batteryPercent?.div(100f),
                        valueText = batteryPercent?.let { "$it%" } ?: "—",
                        label = stringResource(R.string.gauge_battery),
                    )
                    CircularGauge(
                        fraction = snap.hardware.ram.usedFraction,
                        valueText = "${(snap.hardware.ram.usedFraction * 100f).roundToInt()}%",
                        label = stringResource(R.string.gauge_ram),
                    )
                    CircularGauge(
                        fraction = snap.hardware.storage.usedFraction,
                        valueText = "${(snap.hardware.storage.usedFraction * 100f).roundToInt()}%",
                        label = stringResource(R.string.gauge_storage),
                    )
                }
            }
            SectionsList(sections)
        }
    }
}
