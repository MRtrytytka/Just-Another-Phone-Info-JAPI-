package com.japi.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.japi.app.R
import com.japi.app.data.DeviceData
import com.japi.app.ui.components.SearchField
import com.japi.app.utils.InfoItem
import com.japi.app.utils.InfoSections

private data class SearchHit(val destination: Destination, val section: String, val item: InfoItem)

/** Searches every label and value of every module (plus sensor and app lists). */
@Composable
fun SearchScreen(data: DeviceData, contentPadding: PaddingValues) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val index = remember(data, context) { InfoSections.buildAll(context, data) }
    val q = query.trim()
    val hits = remember(index, q) {
        if (q.isEmpty()) {
            emptyList()
        } else {
            val out = ArrayList<SearchHit>()
            for (module in index) {
                for (section in module.sections) {
                    for (item in section.items) {
                        if (item.label.contains(q, ignoreCase = true) || item.value.contains(q, ignoreCase = true)) {
                            out += SearchHit(module.destination, section.title, item)
                        }
                    }
                }
            }
            out.take(300)
        }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        SearchField(query, { query = it }, Modifier.padding(16.dp).focusRequester(focus))
        when {
            q.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.search_all_hint), style = MaterialTheme.typography.bodyMedium)
            }
            hits.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.no_results), style = MaterialTheme.typography.bodyMedium)
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = contentPadding.calculateBottomPadding() + 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(hits) { hit -> HitCard(hit) }
            }
        }
    }
}

@Composable
private fun HitCard(hit: SearchHit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${stringResource(hit.destination.title)} › ${hit.section}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(hit.item.label, style = MaterialTheme.typography.bodyLarge)
            Text(hit.item.value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
