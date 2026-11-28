package com.japi.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.japi.app.R
import com.japi.app.data.StaticSnapshot
import com.japi.app.ui.components.ScrollableScreen
import com.japi.app.ui.components.SectionCard
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.ui.components.UsageBar
import com.japi.app.utils.InfoSections
import com.japi.app.utils.formatBytes
import com.japi.app.viewmodel.UiState

@Composable
fun HardwareScreen(
    state: UiState<StaticSnapshot>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    StateContent(state, onRetry, contentPadding) { snap ->
        val hw = snap.hardware
        val sections = remember(hw, context) { InfoSections.hardware(context, hw) }
        ScrollableScreen(contentPadding) {
            SectionCard(stringResource(R.string.section_usage), Icons.Filled.Speed) {
                UsageBar(
                    label = stringResource(R.string.ram_label),
                    detail = stringResource(R.string.storage_used_of, formatBytes(hw.ram.usedBytes), formatBytes(hw.ram.totalBytes)),
                    fraction = hw.ram.usedFraction,
                )
                UsageBar(
                    label = stringResource(R.string.section_storage),
                    detail = stringResource(R.string.storage_used_of, formatBytes(hw.storage.usedBytes), formatBytes(hw.storage.totalBytes)),
                    fraction = hw.storage.usedFraction,
                )
            }
            SectionsList(sections)
        }
    }
}
