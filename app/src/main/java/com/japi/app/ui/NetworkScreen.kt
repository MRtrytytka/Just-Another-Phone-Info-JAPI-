package com.japi.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.japi.app.R
import com.japi.app.data.NetTransport
import com.japi.app.data.NetworkSnapshot
import com.japi.app.ui.components.HeroCard
import com.japi.app.ui.components.ScrollableScreen
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.InfoSections
import com.japi.app.viewmodel.UiState

@Composable
fun NetworkScreen(
    state: UiState<NetworkSnapshot>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    StateContent(state, onRetry, contentPadding) { n ->
        val sections = remember(n, context) { InfoSections.network(context, n) }
        val icon = when {
            !n.connected -> Icons.Filled.WifiOff
            NetTransport.WIFI in n.transports -> Icons.Filled.Wifi
            NetTransport.MOBILE in n.transports -> Icons.Filled.SignalCellularAlt
            else -> Icons.Filled.Router
        }
        ScrollableScreen(contentPadding) {
            HeroCard {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp))
                    Column {
                        Text(
                            stringResource(if (n.connected) R.string.net_connected else R.string.net_disconnected),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(InfoSections.transportsText(context, n), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            SectionsList(sections)
        }
    }
}
