package com.japi.app.utils

import android.content.Context
import android.hardware.Sensor
import android.os.SystemClock
import android.telephony.TelephonyManager
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.japi.app.R
import com.japi.app.data.AppEntry
import com.japi.app.data.BatteryHealth
import com.japi.app.data.BatteryInfo
import com.japi.app.data.ChargeStatus
import com.japi.app.data.DeviceData
import com.japi.app.data.DeviceIdentity
import com.japi.app.data.DisplayInfo
import com.japi.app.data.HardwareInfo
import com.japi.app.data.NetTransport
import com.japi.app.data.NetworkSnapshot
import com.japi.app.data.PlugType
import com.japi.app.data.SensorEntry
import com.japi.app.data.SystemInfo
import com.japi.app.ui.Destination
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class InfoItem(val label: String, val value: String)
data class InfoSection(val title: String, val icon: ImageVector, val items: List<InfoItem>)
data class ModuleSections(val destination: Destination, val sections: List<InfoSection>)

private class Rows(private val c: Context) {
    val items = mutableListOf<InfoItem>()

    /** Adds a row; null or blank values are shown as "Unavailable". */
    fun row(@StringRes label: Int, value: String?) {
        items += InfoItem(
            c.getString(label),
            value?.takeIf { it.isNotBlank() } ?: c.getString(R.string.unavailable),
        )
    }

    /** Adds a row only when a value exists. */
    fun rowIf(@StringRes label: Int, value: String?) {
        if (!value.isNullOrBlank()) items += InfoItem(c.getString(label), value)
    }

    fun raw(label: String, value: String) {
        items += InfoItem(label, value)
    }

    fun yesNo(@StringRes label: Int, value: Boolean?) =
        row(label, value?.let { c.getString(if (it) R.string.yes else R.string.no) })
}

private fun Context.section(@StringRes title: Int, icon: ImageVector, build: Rows.() -> Unit) =
    InfoSection(getString(title), icon, Rows(this).apply(build).items)

private fun percent(fraction: Float) = "${(fraction * 100f).roundToInt()}%"

/** Builds localized, generic key/value sections. Used for screens, search, copy and export. */
object InfoSections {

    // ---------------------------------------------------------------- Dashboard
    fun dashboard(c: Context, d: DeviceIdentity, h: HardwareInfo): List<InfoSection> = listOf(
        c.section(R.string.section_device, Icons.Filled.PhoneAndroid) {
            row(R.string.manufacturer, d.manufacturer)
            row(R.string.model, d.model)
            row(R.string.device_name, d.deviceName)
            row(R.string.codename, d.codename)
        },
        c.section(R.string.section_software, Icons.Filled.Android) {
            row(R.string.android_version, d.androidVersion)
            row(R.string.sdk_version, "API ${d.sdkInt}")
        },
        c.section(R.string.section_hardware, Icons.Filled.Memory) {
            row(R.string.cpu_architecture, h.cpu.abis.joinToString())
            row(R.string.cpu_cores, h.cpu.cores.toString())
            row(R.string.ram_total, formatBytes(h.ram.totalBytes))
            row(R.string.storage_total, formatBytes(h.storage.totalBytes))
        },
    )

    // ---------------------------------------------------------------- Hardware
    fun hardware(c: Context, h: HardwareInfo): List<InfoSection> {
        val cpu = h.cpu
        return listOf(
            c.section(R.string.section_cpu, Icons.Filled.Memory) {
                rowIf(R.string.soc, listOfNotNull(cpu.socManufacturer, cpu.socModel).joinToString(" "))
                rowIf(R.string.cpu_hardware, cpu.hardware)
                rowIf(R.string.cpu_model, cpu.modelName)
                row(R.string.cpu_cores, cpu.cores.toString())
                row(R.string.cpu_abis, cpu.abis.joinToString())
                for ((range, mhz) in clockRuns(cpu.maxFreqMhz)) {
                    raw(c.getString(R.string.cpu_max_clock, range), "$mhz MHz")
                }
            },
            c.section(R.string.section_gpu, Icons.Filled.Speed) {
                row(R.string.gpu_renderer, h.gpu?.renderer)
                row(R.string.gpu_vendor, h.gpu?.vendor)
                row(R.string.gpu_version, h.gpu?.version)
                rowIf(R.string.gles_system, h.glEsVersion)
            },
            c.section(R.string.section_memory, Icons.Filled.Memory) {
                row(R.string.ram_total, formatBytes(h.ram.totalBytes))
                row(R.string.ram_available, formatBytes(h.ram.availableBytes))
                row(R.string.ram_used, "${formatBytes(h.ram.usedBytes)} (${percent(h.ram.usedFraction)})")
                yesNo(R.string.low_memory, h.ram.lowMemory)
                row(R.string.low_memory_threshold, formatBytes(h.ram.thresholdBytes))
            },
            c.section(R.string.section_storage, Icons.Filled.Storage) {
                row(R.string.storage_total, formatBytes(h.storage.totalBytes))
                row(R.string.storage_used, "${formatBytes(h.storage.usedBytes)} (${percent(h.storage.usedFraction)})")
                row(R.string.storage_free, formatBytes(h.storage.availableBytes))
            },
        )
    }

    /** Groups consecutive cores that share a max clock, e.g. "0–3" -> 1800. */
    private fun clockRuns(freqs: List<Int?>): List<Pair<String, Int>> {
        val runs = mutableListOf<Triple<Int, Int, Int>>()
        freqs.forEachIndexed { i, f ->
            if (f != null) {
                val last = runs.lastOrNull()
                if (last != null && last.third == f && last.second == i - 1) {
                    runs[runs.lastIndex] = Triple(last.first, i, f)
                } else {
                    runs += Triple(i, i, f)
                }
            }
        }
        return runs.map { (s, e, f) -> (if (s == e) "$s" else "$s–$e") to f }
    }

    // ---------------------------------------------------------------- Battery
    fun chargeStatusText(c: Context, s: ChargeStatus): String = c.getString(
        when (s) {
            ChargeStatus.CHARGING -> R.string.status_charging
            ChargeStatus.DISCHARGING -> R.string.status_discharging
            ChargeStatus.FULL -> R.string.status_full
            ChargeStatus.NOT_CHARGING -> R.string.status_not_charging
            ChargeStatus.UNKNOWN -> R.string.status_unknown
        },
    )

    fun healthText(c: Context, h: BatteryHealth): String = c.getString(
        when (h) {
            BatteryHealth.GOOD -> R.string.health_good
            BatteryHealth.OVERHEAT -> R.string.health_overheat
            BatteryHealth.DEAD -> R.string.health_dead
            BatteryHealth.OVER_VOLTAGE -> R.string.health_over_voltage
            BatteryHealth.FAILURE -> R.string.health_failure
            BatteryHealth.COLD -> R.string.health_cold
            BatteryHealth.UNKNOWN -> R.string.health_unknown
        },
    )

    fun plugText(c: Context, p: PlugType): String = c.getString(
        when (p) {
            PlugType.NONE -> R.string.plug_none
            PlugType.AC -> R.string.plug_ac
            PlugType.USB -> R.string.plug_usb
            PlugType.WIRELESS -> R.string.plug_wireless
            PlugType.DOCK -> R.string.plug_dock
        },
    )

    fun battery(c: Context, b: BatteryInfo): List<InfoSection> = listOf(
        c.section(R.string.section_battery_status, Icons.Filled.BatteryFull) {
            row(R.string.battery_level, b.levelPercent?.let { "$it%" })
            row(R.string.battery_status, chargeStatusText(c, b.status))
            row(R.string.battery_power_source, plugText(c, b.plug))
            row(R.string.battery_health, healthText(c, b.health))
            row(R.string.battery_tech, b.technology)
            yesNo(R.string.battery_present, b.present)
        },
        c.section(R.string.section_battery_electrical, Icons.Filled.Bolt) {
            row(R.string.battery_temp, b.temperatureC?.let { "${fmt(it.toDouble(), 1)} °C" })
            row(R.string.battery_voltage, b.voltageMv?.let { "${fmt(it / 1000.0, 2)} V" })
            row(R.string.battery_current, b.currentMa?.let { "$it mA" })
            row(R.string.battery_charge_counter, b.chargeCounterMah?.let { "$it mAh" })
            row(R.string.battery_cycles, b.cycleCount?.toString())
        },
    )

    // ---------------------------------------------------------------- Display
    fun display(c: Context, d: DisplayInfo): List<InfoSection> {
        val wIn = if (d.xdpi > 0) d.widthPx / d.xdpi else 0f
        val hIn = if (d.ydpi > 0) d.heightPx / d.ydpi else 0f
        val diagonal = sqrt(wIn * wIn + hIn * hIn)
        return listOf(
            c.section(R.string.section_display, Icons.Filled.Smartphone) {
                row(R.string.display_resolution, "${d.widthPx} × ${d.heightPx} px")
                row(R.string.display_density, "${d.densityDpi} dpi")
                row(R.string.display_density_scale, "${fmt(d.density.toDouble(), 2)}x")
                if (d.xdpi > 0 && d.ydpi > 0) {
                    raw(c.getString(R.string.display_physical_dpi), "${fmt(d.xdpi.toDouble(), 0)} × ${fmt(d.ydpi.toDouble(), 0)}")
                }
                if (diagonal > 0f) {
                    raw(c.getString(R.string.display_diagonal), "${fmt(diagonal.toDouble(), 1)} in")
                    raw(c.getString(R.string.display_physical_size), "${fmt(wIn.toDouble(), 1)} × ${fmt(hIn.toDouble(), 1)} in")
                }
                row(R.string.display_refresh, if (d.refreshRate > 0f) "${fmt(d.refreshRate.toDouble(), 0)} Hz" else null)
                rowIf(
                    R.string.display_refresh_rates,
                    d.refreshRates.takeIf { it.isNotEmpty() }
                        ?.joinToString(", ") { fmt(it.toDouble(), 0) }?.plus(" Hz"),
                )
                yesNo(R.string.display_wide_gamut, d.wideColorGamut)
                row(R.string.display_smallest_width, "${d.smallestWidthDp} dp")
            },
            c.section(R.string.section_brightness, Icons.Filled.Tune) {
                row(
                    R.string.display_brightness,
                    d.brightness?.let { "${(it * 100f / 255f).roundToInt().coerceIn(0, 100)}% ($it/255)" },
                )
                row(
                    R.string.display_brightness_mode,
                    d.autoBrightness?.let { c.getString(if (it) R.string.brightness_auto else R.string.brightness_manual) },
                )
                row(R.string.display_font_scale, "${fmt(d.fontScale.toDouble(), 2)}x")
            },
        )
    }

    // ---------------------------------------------------------------- Sensors
    fun sensors(c: Context, list: List<SensorEntry>): List<InfoSection> {
        fun has(type: Int) = list.any { it.type == type }
        return listOf(
            c.section(R.string.sensors_key, Icons.Filled.Sensors) {
                yesNo(R.string.sensor_accelerometer, has(Sensor.TYPE_ACCELEROMETER))
                yesNo(R.string.sensor_gyroscope, has(Sensor.TYPE_GYROSCOPE))
                yesNo(R.string.sensor_magnetometer, has(Sensor.TYPE_MAGNETIC_FIELD))
                yesNo(R.string.sensor_light, has(Sensor.TYPE_LIGHT))
                yesNo(R.string.sensor_proximity, has(Sensor.TYPE_PROXIMITY))
            },
            InfoSection(
                c.getString(R.string.sensors_all, list.size),
                Icons.Filled.Sensors,
                list.map { InfoItem(it.name, "${it.vendor} · ${it.typeName}") },
            ),
        )
    }

    // ---------------------------------------------------------------- Network
    fun transportsText(c: Context, n: NetworkSnapshot): String =
        if (n.transports.isEmpty()) {
            c.getString(R.string.type_none)
        } else {
            n.transports.joinToString(", ") {
                c.getString(
                    when (it) {
                        NetTransport.WIFI -> R.string.type_wifi
                        NetTransport.MOBILE -> R.string.type_mobile
                        NetTransport.ETHERNET -> R.string.type_ethernet
                        NetTransport.VPN -> R.string.type_vpn
                        NetTransport.BLUETOOTH -> R.string.type_bluetooth
                    },
                )
            }
        }

    private fun wifiStandardName(s: Int?): String? = when (s) {
        1 -> "Legacy (802.11a/b/g)"
        4 -> "Wi-Fi 4 (802.11n)"
        5 -> "Wi-Fi 5 (802.11ac)"
        6 -> "Wi-Fi 6 (802.11ax)"
        7 -> "802.11ad"
        8 -> "Wi-Fi 7 (802.11be)"
        else -> null
    }

    private fun wifiBand(mhz: Int): String = when {
        mhz < 3000 -> "2.4 GHz"
        mhz < 5925 -> "5 GHz"
        else -> "6 GHz"
    }

    fun network(c: Context, n: NetworkSnapshot): List<InfoSection> = buildList {
        add(
            c.section(R.string.section_connection, Icons.Filled.Router) {
                row(R.string.net_status, c.getString(if (n.connected) R.string.net_connected else R.string.net_disconnected))
                row(R.string.net_type, transportsText(c, n))
                if (n.connected) {
                    yesNo(R.string.net_validated, n.validated)
                    yesNo(R.string.net_metered, n.metered)
                    rowIf(R.string.net_downlink, n.downKbps?.let { "${fmt(it / 1000.0, 1)} Mbps" })
                    rowIf(R.string.net_uplink, n.upKbps?.let { "${fmt(it / 1000.0, 1)} Mbps" })
                }
            },
        )
        if (n.connected) {
            add(
                c.section(R.string.section_ip, Icons.Filled.Router) {
                    rowIf(R.string.net_interface, n.interfaceName)
                    row(R.string.net_ipv4, n.ipv4.joinToString("\n"))
                    row(R.string.net_ipv6, n.ipv6.joinToString("\n"))
                    rowIf(R.string.net_dns, n.dns.joinToString("\n"))
                }
            )
        }
        n.wifi?.let { w ->
            add(
                c.section(R.string.section_wifi, Icons.Filled.Wifi) {
                    yesNo(R.string.wifi_enabled, w.enabled)
                    if (NetTransport.WIFI in n.transports) {
                        raw(c.getString(R.string.wifi_ssid), c.getString(R.string.wifi_ssid_restricted))
                        row(R.string.wifi_signal, w.rssiDbm?.let { "$it dBm" })
                        row(R.string.wifi_link_speed, w.linkSpeedMbps?.let { "$it Mbps" })
                        row(R.string.wifi_frequency, w.frequencyMhz?.let { "$it MHz" })
                        row(R.string.wifi_band, w.frequencyMhz?.let { wifiBand(it) })
                        rowIf(R.string.wifi_standard, wifiStandardName(w.standard))
                    }
                }
            )
        }
        n.mobile?.let { m ->
            add(
                c.section(R.string.section_mobile, Icons.Filled.SignalCellularAlt) {
                    row(R.string.mobile_operator, m.operatorName)
                    row(
                        R.string.mobile_sim_state,
                        c.getString(
                            when (m.simState) {
                                TelephonyManager.SIM_STATE_ABSENT -> R.string.sim_absent
                                TelephonyManager.SIM_STATE_READY -> R.string.sim_ready
                                TelephonyManager.SIM_STATE_PIN_REQUIRED,
                                TelephonyManager.SIM_STATE_PUK_REQUIRED,
                                TelephonyManager.SIM_STATE_NETWORK_LOCKED -> R.string.sim_locked
                                else -> R.string.sim_unknown
                            },
                        ),
                    )
                    row(R.string.mobile_sim_country, m.simCountry)
                    row(R.string.mobile_network_country, m.networkCountry)
                    yesNo(R.string.mobile_roaming, m.roaming)
                    row(
                        R.string.mobile_radio,
                        when (m.phoneType) {
                            TelephonyManager.PHONE_TYPE_GSM -> "GSM"
                            TelephonyManager.PHONE_TYPE_CDMA -> "CDMA"
                            TelephonyManager.PHONE_TYPE_SIP -> "SIP"
                            else -> c.getString(R.string.radio_none)
                        },
                    )
                }
            )
        }
    }

    // ---------------------------------------------------------------- System
    fun system(c: Context, s: SystemInfo, uptimeMs: Long): List<InfoSection> = listOf(
        c.section(R.string.section_os, Icons.Filled.Android) {
            row(R.string.android_version, s.release)
            row(R.string.sys_api_level, s.sdkInt.toString())
            rowIf(R.string.sys_codename, s.codename)
            row(R.string.sys_security_patch, s.securityPatch)
            row(R.string.sys_kernel, s.kernel)
            row(R.string.sys_uptime, formatDuration(uptimeMs))
            row(R.string.sys_incremental, s.incremental)
            row(R.string.sys_java_vm, s.javaVm)
        },
        c.section(R.string.section_build, Icons.Filled.Build) {
            row(R.string.build_id, s.buildId)
            row(R.string.build_display, s.buildDisplay)
            row(R.string.build_fingerprint, s.fingerprint)
            row(R.string.build_type, s.type)
            row(R.string.build_tags, s.tags)
            row(R.string.build_time, if (s.buildTimeMs > 0) formatDateTime(s.buildTimeMs) else null)
            row(R.string.build_board, s.board)
            row(R.string.build_brand, s.brand)
            row(R.string.build_hardware, s.hardware)
            row(R.string.build_product, s.product)
            row(R.string.build_bootloader, s.bootloader)
            rowIf(R.string.build_radio, s.radio)
            rowIf(R.string.build_soc, listOfNotNull(s.socManufacturer, s.socModel).joinToString(" "))
        },
    )

    // ---------------------------------------------------------------- Apps
    fun apps(c: Context, list: List<AppEntry>): List<InfoSection> = listOf(
        InfoSection(
            c.getString(R.string.apps_count, list.size),
            Icons.Filled.Apps,
            list.map { InfoItem(it.name, "${it.packageName} · ${it.versionName ?: "?"} (${it.versionCode})") },
        ),
    )

    // ---------------------------------------------------------------- All modules
    fun buildAll(
        c: Context,
        data: DeviceData,
        uptimeMs: Long = SystemClock.elapsedRealtime(),
    ): List<ModuleSections> = buildList {
        val snap = data.snapshot
        if (snap != null) {
            add(ModuleSections(Destination.Dashboard, dashboard(c, snap.identity, snap.hardware)))
            add(ModuleSections(Destination.Hardware, hardware(c, snap.hardware)))
        }
        data.battery?.let { add(ModuleSections(Destination.Battery, battery(c, it))) }
        if (snap != null) add(ModuleSections(Destination.Display, display(c, snap.display)))
        data.sensors?.let { add(ModuleSections(Destination.Sensors, sensors(c, it))) }
        data.network?.let { add(ModuleSections(Destination.Network, network(c, it))) }
        if (snap != null) add(ModuleSections(Destination.System, system(c, snap.system, uptimeMs)))
        data.apps?.let { add(ModuleSections(Destination.Apps, apps(c, it))) }
    }
}
