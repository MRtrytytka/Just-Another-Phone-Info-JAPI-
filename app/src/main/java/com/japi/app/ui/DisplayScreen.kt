package com.japi.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.japi.app.data.StaticSnapshot
import com.japi.app.ui.components.HeroCard
import com.japi.app.ui.components.ScrollableScreen
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.InfoSections
import com.japi.app.utils.fmt
import com.japi.app.viewmodel.UiState

@Composable
fun DisplayScreen(
    state: UiState<StaticSnapshot>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    StateContent(state, onRetry, contentPadding) { snap ->
        val d = snap.display
        val sections = remember(d, context) { InfoSections.display(context, d) }
        ScrollableScreen(contentPadding) {
            HeroCard {
                Text("${d.widthPx} × ${d.heightPx}", style = MaterialTheme.typography.headlineMedium)
                val hz = if (d.refreshRate > 0f) " · ${fmt(d.refreshRate.toDouble(), 0)} Hz" else ""
                Text("${d.densityDpi} dpi$hz", style = MaterialTheme.typography.bodyMedium)
            }
            SectionsList(sections)
        }
    }
}
