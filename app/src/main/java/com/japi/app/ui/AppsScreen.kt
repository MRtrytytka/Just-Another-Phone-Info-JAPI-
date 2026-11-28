package com.japi.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.japi.app.R
import com.japi.app.data.AppEntry
import com.japi.app.ui.components.AppIcon
import com.japi.app.ui.components.InfoRow
import com.japi.app.ui.components.SearchField
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.formatDateTime
import com.japi.app.viewmodel.UiState

enum class AppFilter(@StringRes val label: Int) {
    ALL(R.string.apps_filter_all),
    USER(R.string.apps_filter_user),
    SYSTEM(R.string.apps_filter_system),
}

@Composable
fun AppsScreen(
    state: UiState<List<AppEntry>>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    StateContent(state, onRetry, contentPadding) { apps ->
        var query by rememberSaveable { mutableStateOf("") }
        var filter by rememberSaveable { mutableStateOf(AppFilter.ALL) }
        val filtered = remember(apps, query, filter) {
            val q = query.trim()
            apps.filter { app ->
                (filter == AppFilter.ALL || (filter == AppFilter.SYSTEM) == app.isSystem) &&
                    (q.isEmpty() ||
                        app.name.contains(q, ignoreCase = true) ||
                        app.packageName.contains(q, ignoreCase = true))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { SearchField(query, { query = it }) }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(stringResource(option.label)) },
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.apps_count, filtered.size), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.apps_note),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (filtered.isEmpty()) {
                item { Text(stringResource(R.string.no_results), style = MaterialTheme.typography.bodyMedium) }
            }
            items(filtered, key = { it.packageName }) { AppRow(it) }
        }
    }
}

@Composable
private fun AppRow(app: AppEntry) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.clickable { expanded = !expanded }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AppIcon(app.packageName, Modifier.size(44.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        app.packageName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${app.versionName ?: "—"} (${app.versionCode})",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (expanded) {
                InfoRow(stringResource(R.string.app_package), app.packageName)
                InfoRow(stringResource(R.string.app_version), app.versionName ?: stringResource(R.string.unavailable))
                InfoRow(stringResource(R.string.app_version_code), app.versionCode.toString())
                InfoRow(stringResource(R.string.app_target_sdk), app.targetSdk.toString())
                InfoRow(stringResource(R.string.app_min_sdk), app.minSdk.toString())
                InfoRow(
                    stringResource(R.string.app_type),
                    stringResource(if (app.isSystem) R.string.app_type_system else R.string.app_type_user),
                )
                InfoRow(stringResource(R.string.app_installed), formatDateTime(app.firstInstallTime))
                InfoRow(stringResource(R.string.app_updated), formatDateTime(app.lastUpdateTime))
            }
        }
    }
}
