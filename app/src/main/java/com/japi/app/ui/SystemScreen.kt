package com.japi.app.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.japi.app.data.StaticSnapshot
import com.japi.app.ui.components.ScrollableScreen
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.InfoSections
import com.japi.app.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun SystemScreen(
    state: UiState<StaticSnapshot>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    // Ticks every second so the uptime stays live.
    val uptime by produceState(SystemClock.elapsedRealtime()) {
        while (true) {
            value = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    StateContent(state, onRetry, contentPadding) { snap ->
        ScrollableScreen(contentPadding) {
            SectionsList(InfoSections.system(context, snap.system, uptime))
        }
    }
}
