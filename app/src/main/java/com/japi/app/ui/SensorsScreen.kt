package com.japi.app.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.annotation.StringRes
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.japi.app.R
import com.japi.app.data.SensorEntry
import com.japi.app.ui.components.InfoRow
import com.japi.app.ui.components.SearchField
import com.japi.app.ui.components.SectionCard
import com.japi.app.ui.components.SectionsList
import com.japi.app.ui.components.StateContent
import com.japi.app.utils.InfoSections
import com.japi.app.utils.fmt
import com.japi.app.viewmodel.UiState
import kotlin.math.abs
import kotlin.math.ln

enum class LiveSensor(val type: Int, @StringRes val title: Int, val unit: String, val axes: Int) {
    ACCELEROMETER(Sensor.TYPE_ACCELEROMETER, R.string.sensor_accelerometer, "m/s²", 3),
    GYROSCOPE(Sensor.TYPE_GYROSCOPE, R.string.sensor_gyroscope, "rad/s", 3),
    MAGNETOMETER(Sensor.TYPE_MAGNETIC_FIELD, R.string.sensor_magnetometer, "µT", 3),
    LIGHT(Sensor.TYPE_LIGHT, R.string.sensor_light, "lx", 1),
    PROXIMITY(Sensor.TYPE_PROXIMITY, R.string.sensor_proximity, "cm", 1),
}

@Composable
fun SensorsScreen(
    state: UiState<List<SensorEntry>>,
    onRetry: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    StateContent(state, onRetry, contentPadding) { sensors ->
        var query by rememberSaveable { mutableStateOf("") }
        val filtered = remember(sensors, query) {
            val q = query.trim()
            sensors.filter {
                q.isEmpty() ||
                    it.name.contains(q, ignoreCase = true) ||
                    it.vendor.contains(q, ignoreCase = true) ||
                    it.typeName.contains(q, ignoreCase = true)
            }
        }
        val mainSection = remember(sensors, context) { InfoSections.sensors(context, sensors).first() }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionsList(listOf(mainSection)) }
            item { SensorLiveTest() }
            item { SearchField(query, { query = it }) }
            item {
                Text(
                    stringResource(R.string.sensors_all, filtered.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (filtered.isEmpty()) {
                item {
                    Text(
                        stringResource(if (sensors.isEmpty()) R.string.sensors_none else R.string.no_results),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(filtered) { SensorCard(it) }
        }
    }
}

@Composable
private fun SensorCard(sensor: SensorEntry) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.clickable { expanded = !expanded }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(sensor.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${sensor.vendor} · ${sensor.typeName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (expanded) {
                InfoRow(stringResource(R.string.sensor_vendor), sensor.vendor)
                InfoRow(stringResource(R.string.sensor_type), "${sensor.typeName} (${sensor.type})")
                InfoRow(stringResource(R.string.sensor_version), sensor.version.toString())
                InfoRow(stringResource(R.string.sensor_range), fmt(sensor.maxRange.toDouble(), 2))
                InfoRow(stringResource(R.string.sensor_resolution), fmt(sensor.resolution.toDouble(), 4))
                InfoRow(stringResource(R.string.sensor_power), "${fmt(sensor.powerMa.toDouble(), 2)} mA")
                InfoRow(
                    stringResource(R.string.sensor_min_delay),
                    if (sensor.minDelayUs > 0) "${sensor.minDelayUs} µs" else stringResource(R.string.unavailable),
                )
            }
        }
    }
}

@Composable
private fun SensorLiveTest() {
    val context = LocalContext.current
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    var selected by rememberSaveable { mutableStateOf(LiveSensor.ACCELEROMETER) }
    val sensor = remember(selected, sensorManager) { sensorManager?.getDefaultSensor(selected.type) }
    var values by remember(selected) { mutableStateOf<FloatArray?>(null) }

    val listener = remember(sensor, selected) {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                values = event.values.copyOf()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
    }

    // Listen only while the screen is visible.
    LifecycleResumeEffect(listener) {
        if (sensorManager != null && sensor != null) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onPauseOrDispose { sensorManager?.unregisterListener(listener) }
    }

    SectionCard(stringResource(R.string.sensors_live_test), Icons.Filled.Sensors) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LiveSensor.entries.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { selected = option },
                    label = { Text(stringResource(option.title)) },
                )
            }
        }
        val current = values
        when {
            sensor == null -> Text(stringResource(R.string.sensor_not_available), style = MaterialTheme.typography.bodyMedium)
            current == null || current.isEmpty() -> Text(stringResource(R.string.sensor_waiting), style = MaterialTheme.typography.bodyMedium)
            selected.axes == 3 && current.size >= 3 -> {
                val range = sensor.maximumRange
                listOf("X", "Y", "Z").forEachIndexed { i, axis ->
                    ReadingRow(
                        label = axis,
                        text = "${fmt(current[i].toDouble(), 2)} ${selected.unit}",
                        fraction = if (range > 0f) abs(current[i]) / range else 0f,
                    )
                }
            }
            else -> {
                val value = current[0]
                val range = sensor.maximumRange
                val fraction = when {
                    range <= 0f -> 0f
                    selected == LiveSensor.LIGHT -> ln(1f + value.coerceAtLeast(0f)) / ln(1f + range)
                    else -> value / range
                }
                val suffix = if (selected == LiveSensor.PROXIMITY) {
                    " · " + stringResource(if (value < range) R.string.proximity_near else R.string.proximity_far)
                } else {
                    ""
                }
                ReadingRow(
                    label = stringResource(selected.title),
                    text = "${fmt(value.toDouble(), 2)} ${selected.unit}$suffix",
                    fraction = fraction,
                )
            }
        }
    }
}

@Composable
private fun ReadingRow(label: String, text: String, fraction: Float) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
        }
        LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
    }
}
