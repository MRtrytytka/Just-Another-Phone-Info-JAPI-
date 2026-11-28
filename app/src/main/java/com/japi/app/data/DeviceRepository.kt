package com.japi.app.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.telephony.TelephonyManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import java.io.File
import java.net.Inet4Address
import kotlin.math.abs
import kotlin.math.roundToInt

/** Reads real device data through public Android APIs. Blocking functions must be called off the main thread. */
class DeviceRepository(context: Context) {

    private val appContext = context.applicationContext

    // ------------------------------------------------------------------ static data

    fun readStatic(): StaticSnapshot = StaticSnapshot(
        identity = readIdentity(),
        hardware = readHardware(),
        display = readDisplay(),
        system = readSystem(),
    )

    private fun readIdentity() = DeviceIdentity(
        manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
        model = Build.MODEL.orEmpty(),
        deviceName = userDeviceName(),
        codename = Build.DEVICE.orEmpty(),
        androidVersion = Build.VERSION.RELEASE.orEmpty(),
        sdkInt = Build.VERSION.SDK_INT,
    )

    /** User-set device name; falls back to the model if the system does not expose it. */
    private fun userDeviceName(): String {
        val name = runCatching {
            Settings.Global.getString(appContext.contentResolver, Settings.Global.DEVICE_NAME)
        }.getOrNull()
        return name?.takeIf { it.isNotBlank() } ?: Build.MODEL.orEmpty()
    }

    private fun readHardware(): HardwareInfo {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val stat = StatFs(Environment.getDataDirectory().path)
        return HardwareInfo(
            cpu = readCpu(),
            gpu = GpuInfoReader.read(),
            glEsVersion = runCatching { am.deviceConfigurationInfo.glEsVersion }.getOrNull(),
            ram = RamInfo(mem.totalMem, mem.availMem, mem.lowMemory, mem.threshold),
            storage = StorageInfo(stat.totalBytes, stat.availableBytes),
        )
    }

    private fun readCpu(): CpuInfo {
        val cores = Runtime.getRuntime().availableProcessors()
        val lines = runCatching { File("/proc/cpuinfo").readLines() }.getOrDefault(emptyList())

        fun field(vararg keys: String): String? = lines.firstNotNullOfOrNull { line ->
            val idx = line.indexOf(':')
            if (idx < 0) {
                null
            } else {
                val key = line.substring(0, idx).trim()
                if (keys.any { it.equals(key, ignoreCase = true) }) {
                    line.substring(idx + 1).trim().takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            }
        }

        val freqs = (0 until cores).map { i ->
            runCatching {
                (File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toLong() / 1000).toInt()
            }.getOrNull()
        }

        val socMaker = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MANUFACTURER.takeIf { it != Build.UNKNOWN } else null
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.takeIf { it != Build.UNKNOWN } else null

        return CpuInfo(
            hardware = field("Hardware"),
            modelName = field("model name", "Processor"),
            socManufacturer = socMaker,
            socModel = socModel,
            cores = cores,
            abis = Build.SUPPORTED_ABIS.toList(),
            maxFreqMhz = freqs,
        )
    }

    @Suppress("DEPRECATION")
    private fun readDisplay(): DisplayInfo {
        val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val display: Display? = dm.getDisplay(Display.DEFAULT_DISPLAY)
        val res = appContext.resources
        val metrics = res.displayMetrics
        val (w, h) = realSize(display, metrics)
        val resolver = appContext.contentResolver
        val brightness = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, -1).takeIf { it >= 0 }
        val mode = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)
        return DisplayInfo(
            widthPx = minOf(w, h),
            heightPx = maxOf(w, h),
            densityDpi = metrics.densityDpi,
            density = metrics.density,
            xdpi = metrics.xdpi,
            ydpi = metrics.ydpi,
            refreshRate = display?.refreshRate ?: 0f,
            refreshRates = display?.supportedModes?.map { it.refreshRate }?.distinct()?.sorted().orEmpty(),
            brightness = brightness,
            autoBrightness = when (mode) {
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC -> true
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL -> false
                else -> null
            },
            wideColorGamut = display?.isWideColorGamut ?: false,
            fontScale = res.configuration.fontScale,
            smallestWidthDp = res.configuration.smallestScreenWidthDp,
        )
    }

    @Suppress("DEPRECATION")
    private fun realSize(display: Display?, fallback: DisplayMetrics): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val bounds = wm.maximumWindowMetrics.bounds
            return bounds.width() to bounds.height()
        }
        val real = DisplayMetrics()
        display?.getRealMetrics(real)
        return if (real.widthPixels > 0) {
            real.widthPixels to real.heightPixels
        } else {
            fallback.widthPixels to fallback.heightPixels
        }
    }

    private fun readSystem() = SystemInfo(
        release = Build.VERSION.RELEASE,
        sdkInt = Build.VERSION.SDK_INT,
        codename = Build.VERSION.CODENAME?.takeIf { it != "REL" },
        incremental = Build.VERSION.INCREMENTAL,
        kernel = System.getProperty("os.version"),
        securityPatch = Build.VERSION.SECURITY_PATCH?.takeIf { it.isNotBlank() },
        javaVm = listOfNotNull(System.getProperty("java.vm.name"), System.getProperty("java.vm.version"))
            .joinToString(" ").ifBlank { null },
        buildId = Build.ID,
        buildDisplay = Build.DISPLAY,
        fingerprint = Build.FINGERPRINT,
        type = Build.TYPE,
        tags = Build.TAGS,
        buildTimeMs = Build.TIME,
        board = Build.BOARD,
        brand = Build.BRAND,
        hardware = Build.HARDWARE,
        product = Build.PRODUCT,
        bootloader = Build.BOOTLOADER,
        radio = runCatching { Build.getRadioVersion() }.getOrNull()?.takeIf { it.isNotBlank() },
        socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MANUFACTURER.takeIf { it != Build.UNKNOWN } else null,
        socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.takeIf { it != Build.UNKNOWN } else null,
    )

    // ------------------------------------------------------------------ sensors

    fun readSensors(): List<SensorEntry> {
        val sm = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return emptyList()
        return sm.getSensorList(Sensor.TYPE_ALL).map { s ->
            SensorEntry(
                name = s.name.orEmpty(),
                vendor = s.vendor.orEmpty(),
                type = s.type,
                typeName = s.stringType.orEmpty().removePrefix("android.sensor."),
                version = s.version,
                maxRange = s.maximumRange,
                resolution = s.resolution,
                powerMa = s.power,
                minDelayUs = s.minDelay,
            )
        }.sortedBy { it.name.lowercase() }
    }

    // ------------------------------------------------------------------ apps

    @Suppress("DEPRECATION")
    fun readApps(): List<AppEntry> {
        val pm = appContext.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(launcher, 0)
        }
        return resolved.asSequence()
            .map { it.activityInfo.packageName }
            .distinct()
            .mapNotNull { pkg ->
                runCatching {
                    val info = packageInfo(pm, pkg)
                    val app = info.applicationInfo ?: return@runCatching null
                    AppEntry(
                        name = app.loadLabel(pm).toString(),
                        packageName = pkg,
                        versionName = info.versionName,
                        versionCode = PackageInfoCompat.getLongVersionCode(info),
                        isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        targetSdk = app.targetSdkVersion,
                        minSdk = app.minSdkVersion,
                        firstInstallTime = info.firstInstallTime,
                        lastUpdateTime = info.lastUpdateTime,
                    )
                }.getOrNull()
            }
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    @Suppress("DEPRECATION")
    private fun packageInfo(pm: PackageManager, pkg: String): PackageInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
        } else {
            pm.getPackageInfo(pkg, 0)
        }

    // ------------------------------------------------------------------ battery (live)

    fun batteryFlow(): Flow<BatteryInfo> = callbackFlow<BatteryInfo> {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(parseBattery(intent))
            }
        }
        val sticky = ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        if (sticky != null) trySend(parseBattery(sticky))
        awaitClose { appContext.unregisterReceiver(receiver) }
    }.conflate()

    private fun parseBattery(intent: Intent): BatteryInfo {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else null

        val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            .takeIf { it != Int.MIN_VALUE }?.let { it / 10f }
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1).takeIf { it > 0 }

        val status = when (intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> ChargeStatus.CHARGING
            BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargeStatus.DISCHARGING
            BatteryManager.BATTERY_STATUS_FULL -> ChargeStatus.FULL
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargeStatus.NOT_CHARGING
            else -> ChargeStatus.UNKNOWN
        }
        val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealth.GOOD
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealth.OVERHEAT
            BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealth.DEAD
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealth.OVER_VOLTAGE
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealth.FAILURE
            BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealth.COLD
            else -> BatteryHealth.UNKNOWN
        }
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val plug = when {
            plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> PlugType.AC
            plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> PlugType.USB
            plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> PlugType.WIRELESS
            plugged and 8 != 0 -> PlugType.DOCK // BATTERY_PLUGGED_DOCK (API 33)
            else -> PlugType.NONE
        }

        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val chargeUah = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val cycles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            intent.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1).takeIf { it > 0 }
        } else {
            null
        }

        return BatteryInfo(
            levelPercent = percent,
            temperatureC = temp,
            voltageMv = voltage,
            status = status,
            health = health,
            plug = plug,
            technology = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() },
            present = intent.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true),
            chargeCounterMah = chargeUah?.takeIf { it != Int.MIN_VALUE && it > 0 }?.let { it / 1000 },
            currentMa = currentUa?.takeIf { it != Int.MIN_VALUE && it != 0 }?.let { abs(it) / 1000 },
            cycleCount = cycles,
        )
    }

    // ------------------------------------------------------------------ network (live)

    fun networkFlow(): Flow<NetworkSnapshot> = callbackFlow<NetworkSnapshot> {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(readNetwork(cm, false)) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(readNetwork(cm, false)) }
            override fun onLinkPropertiesChanged(network: Network, lp: android.net.LinkProperties) { trySend(readNetwork(cm, false)) }
            override fun onLost(network: Network) { trySend(readNetwork(cm, true)) }
        }
        trySend(readNetwork(cm, false))
        cm.registerDefaultNetworkCallback(callback)
        awaitClose { cm.unregisterNetworkCallback(callback) }
    }.conflate()

    private fun readNetwork(cm: ConnectivityManager, forceDisconnected: Boolean): NetworkSnapshot {
        val network = if (forceDisconnected) null else cm.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val lp = network?.let { cm.getLinkProperties(it) }

        val transports = buildList {
            if (caps != null) {
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add(NetTransport.WIFI)
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) add(NetTransport.MOBILE)
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add(NetTransport.ETHERNET)
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) add(NetTransport.VPN)
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) add(NetTransport.BLUETOOTH)
            }
        }

        val v4 = mutableListOf<String>()
        val v6 = mutableListOf<String>()
        lp?.linkAddresses?.forEach { la ->
            val addr = la.address
            val text = addr?.hostAddress?.substringBefore('%') ?: return@forEach
            if (addr is Inet4Address) v4 += text else v6 += text
        }

        return NetworkSnapshot(
            connected = caps != null,
            transports = transports,
            validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ?: false,
            metered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)?.not() ?: false,
            downKbps = caps?.linkDownstreamBandwidthKbps?.takeIf { it > 0 },
            upKbps = caps?.linkUpstreamBandwidthKbps?.takeIf { it > 0 },
            interfaceName = lp?.interfaceName,
            ipv4 = v4,
            ipv6 = v6,
            dns = lp?.dnsServers?.mapNotNull { it.hostAddress?.substringBefore('%') }.orEmpty(),
            wifi = readWifi(caps),
            mobile = readMobile(),
        )
    }

    @Suppress("DEPRECATION")
    private fun readWifi(caps: NetworkCapabilities?): WifiDetails? {
        val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
        var info: WifiInfo? = null
        if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info = caps.transportInfo as? WifiInfo
            }
            if (info == null) info = runCatching { wm.connectionInfo }.getOrNull()
        }
        val standard = if (info != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            info.wifiStandard.takeIf { it > 0 }
        } else {
            null
        }
        return WifiDetails(
            enabled = runCatching { wm.isWifiEnabled }.getOrNull(),
            rssiDbm = info?.rssi?.takeIf { it > -127 },
            linkSpeedMbps = info?.linkSpeed?.takeIf { it > 0 },
            frequencyMhz = info?.frequency?.takeIf { it > 0 },
            standard = standard,
        )
    }

    private fun readMobile(): MobileDetails? {
        if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) return null
        val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return null
        return runCatching {
            MobileDetails(
                operatorName = tm.networkOperatorName?.takeIf { it.isNotBlank() },
                simState = tm.simState,
                simCountry = tm.simCountryIso?.takeIf { it.isNotBlank() }?.uppercase(),
                networkCountry = tm.networkCountryIso?.takeIf { it.isNotBlank() }?.uppercase(),
                roaming = tm.isNetworkRoaming,
                phoneType = tm.phoneType,
            )
        }.getOrNull()
    }
}
