package com.japi.app.data

data class DeviceIdentity(
    val manufacturer: String,
    val model: String,
    val deviceName: String,
    val codename: String,
    val androidVersion: String,
    val sdkInt: Int,
)

data class CpuInfo(
    val hardware: String?,
    val modelName: String?,
    val socManufacturer: String?,
    val socModel: String?,
    val cores: Int,
    val abis: List<String>,
    val maxFreqMhz: List<Int?>,
)

data class GpuInfo(val renderer: String?, val vendor: String?, val version: String?)

data class RamInfo(
    val totalBytes: Long,
    val availableBytes: Long,
    val lowMemory: Boolean,
    val thresholdBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

data class StorageInfo(val totalBytes: Long, val availableBytes: Long) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

data class HardwareInfo(
    val cpu: CpuInfo,
    val gpu: GpuInfo?,
    val glEsVersion: String?,
    val ram: RamInfo,
    val storage: StorageInfo,
)

data class DisplayInfo(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val density: Float,
    val xdpi: Float,
    val ydpi: Float,
    val refreshRate: Float,
    val refreshRates: List<Float>,
    val brightness: Int?,
    val autoBrightness: Boolean?,
    val wideColorGamut: Boolean,
    val fontScale: Float,
    val smallestWidthDp: Int,
)

data class SystemInfo(
    val release: String?,
    val sdkInt: Int,
    val codename: String?,
    val incremental: String?,
    val kernel: String?,
    val securityPatch: String?,
    val javaVm: String?,
    val buildId: String?,
    val buildDisplay: String?,
    val fingerprint: String?,
    val type: String?,
    val tags: String?,
    val buildTimeMs: Long,
    val board: String?,
    val brand: String?,
    val hardware: String?,
    val product: String?,
    val bootloader: String?,
    val radio: String?,
    val socManufacturer: String?,
    val socModel: String?,
)

/** Information that is read once per refresh. */
data class StaticSnapshot(
    val identity: DeviceIdentity,
    val hardware: HardwareInfo,
    val display: DisplayInfo,
    val system: SystemInfo,
)

enum class ChargeStatus { CHARGING, DISCHARGING, FULL, NOT_CHARGING, UNKNOWN }
enum class BatteryHealth { GOOD, OVERHEAT, DEAD, OVER_VOLTAGE, FAILURE, COLD, UNKNOWN }
enum class PlugType { NONE, AC, USB, WIRELESS, DOCK }

data class BatteryInfo(
    val levelPercent: Int?,
    val temperatureC: Float?,
    val voltageMv: Int?,
    val status: ChargeStatus,
    val health: BatteryHealth,
    val plug: PlugType,
    val technology: String?,
    val present: Boolean,
    val chargeCounterMah: Int?,
    val currentMa: Int?,
    val cycleCount: Int?,
)

enum class NetTransport { WIFI, MOBILE, ETHERNET, VPN, BLUETOOTH }

data class WifiDetails(
    val enabled: Boolean?,
    val rssiDbm: Int?,
    val linkSpeedMbps: Int?,
    val frequencyMhz: Int?,
    val standard: Int?,
)

data class MobileDetails(
    val operatorName: String?,
    val simState: Int,
    val simCountry: String?,
    val networkCountry: String?,
    val roaming: Boolean,
    val phoneType: Int,
)

data class NetworkSnapshot(
    val connected: Boolean,
    val transports: List<NetTransport>,
    val validated: Boolean,
    val metered: Boolean,
    val downKbps: Int?,
    val upKbps: Int?,
    val interfaceName: String?,
    val ipv4: List<String>,
    val ipv6: List<String>,
    val dns: List<String>,
    val wifi: WifiDetails?,
    val mobile: MobileDetails?,
)

data class SensorEntry(
    val name: String,
    val vendor: String,
    val type: Int,
    val typeName: String,
    val version: Int,
    val maxRange: Float,
    val resolution: Float,
    val powerMa: Float,
    val minDelayUs: Int,
)

data class AppEntry(
    val name: String,
    val packageName: String,
    val versionName: String?,
    val versionCode: Long,
    val isSystem: Boolean,
    val targetSdk: Int,
    val minSdk: Int,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
)

/** Everything that may be exported, copied or searched. Parts that are not loaded yet are null. */
data class DeviceData(
    val snapshot: StaticSnapshot?,
    val battery: BatteryInfo?,
    val network: NetworkSnapshot?,
    val sensors: List<SensorEntry>?,
    val apps: List<AppEntry>?,
)
