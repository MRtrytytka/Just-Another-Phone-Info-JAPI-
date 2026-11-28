package com.japi.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.japi.app.data.BatteryInfo
import com.japi.app.ui.components.CircularGauge
import com.japi.app.ui.components.ScrollableScreen
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.InfoSections
import com.japi.app.viewmodel.UiState

@Composable
fun BatteryScreen(
    state: UiState<BatteryInfo>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    StateContent(state, onRetry, contentPadding) { b ->
        val sections = remember(b, context) { InfoSections.battery(context, b) }
        ScrollableScreen(contentPadding) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularGauge(
                        fraction = b.levelPercent?.div(100f),
                        valueText = b.levelPercent?.let { "$it%" } ?: "—",
                        label = null,
                        size = 112.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(InfoSections.chargeStatusText(context, b.status), style = MaterialTheme.typography.titleLarge)
                        Text(InfoSections.plugText(context, b.plug), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            SectionsList(sections)
        }
    }
}
