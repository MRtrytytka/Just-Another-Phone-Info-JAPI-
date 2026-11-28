package com.japi.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.japi.app.data.AppEntry
import com.japi.app.data.BatteryInfo
import com.japi.app.data.DeviceRepository
import com.japi.app.data.NetworkSnapshot
import com.japi.app.data.SensorEntry
import com.japi.app.data.SettingsStore
import com.japi.app.data.StaticSnapshot
import com.japi.app.data.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String?) : UiState<Nothing>
}

fun <T> UiState<T>.dataOrNull(): T? = when (this) {
    is UiState.Success -> data
    else -> null
}

class DeviceViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = DeviceRepository(app)
    private val settings = SettingsStore(app)

    private val _snapshot = MutableStateFlow<UiState<StaticSnapshot>>(UiState.Loading)
    val snapshot: StateFlow<UiState<StaticSnapshot>> = _snapshot.asStateFlow()

    private val _sensors = MutableStateFlow<UiState<List<SensorEntry>>>(UiState.Loading)
    val sensors: StateFlow<UiState<List<SensorEntry>>> = _sensors.asStateFlow()

    private val _apps = MutableStateFlow<UiState<List<AppEntry>>>(UiState.Loading)
    val apps: StateFlow<UiState<List<AppEntry>>> = _apps.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** Live: updates whenever the system broadcasts a battery change. */
    val battery: StateFlow<UiState<BatteryInfo>> = repository.batteryFlow()
        .map<BatteryInfo, UiState<BatteryInfo>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Live: updates whenever the default network or its properties change. */
    val network: StateFlow<UiState<NetworkSnapshot>> = repository.networkFlow()
        .map<NetworkSnapshot, UiState<NetworkSnapshot>> { UiState.Success(it) }
        .catch { emit(UiState.Error(it.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private val _themeMode = MutableStateFlow(settings.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dynamicColor = MutableStateFlow(settings.dynamicColor)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_refreshing.value) return
        _refreshing.value = true
        viewModelScope.launch {
            try {
                coroutineScope {
                    launch { _snapshot.load { repository.readStatic() } }
                    launch { _sensors.load { repository.readSensors() } }
                    launch { _apps.load { repository.readApps() } }
                }
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        settings.themeMode = mode
        _themeMode.value = mode
    }

    fun setDynamicColor(enabled: Boolean) {
        settings.dynamicColor = enabled
        _dynamicColor.value = enabled
    }

    private suspend fun <T> MutableStateFlow<UiState<T>>.load(block: () -> T) {
        if (value !is UiState.Success) value = UiState.Loading
        value = try {
            UiState.Success(withContext(Dispatchers.IO) { block() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UiState.Error(e.message)
        }
    }
}
