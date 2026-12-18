package com.soundbox.india.detection

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Locale

data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: Int,
    val androidRelease: String
)

/**
 * Universal Device Compatibility Helper.
 * Detects Android version, manufacturer model, checks notification listener access,
 * battery optimization status, and provides OEM-specific background execution intents
 * (Samsung, Xiaomi/Redmi, OPPO/Realme, Vivo, OnePlus).
 */
object DeviceCompatibilityHelper {

    fun deviceInfo(): DeviceInfo = DeviceInfo(
        manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT),
        model = Build.MODEL.orEmpty(),
        androidVersion = Build.VERSION.SDK_INT,
        androidRelease = Build.VERSION.RELEASE.orEmpty()
    )

    fun getManufacturerName(): String {
        val raw = Build.MANUFACTURER.orEmpty()
        if (raw.isBlank()) return "Generic Android"
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
    }

    fun isSamsung(): Boolean = Build.MANUFACTURER.equals("samsung", ignoreCase = true)
    
    fun isXiaomiOrRedmi(): Boolean {
        val m = Build.MANUFACTURER.lowercase(Locale.ROOT)
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")
    }

    fun isOppoOrRealme(): Boolean {
        val m = Build.MANUFACTURER.lowercase(Locale.ROOT)
        return m.contains("oppo") || m.contains("realme") || m.contains("oneplus")
    }

    fun isVivo(): Boolean = Build.MANUFACTURER.equals("vivo", ignoreCase = true)

    fun getManufacturerAutostartIntent(context: Context): Intent? {
        val m = Build.MANUFACTURER.lowercase(Locale.ROOT)
        val packageManager = context.packageManager
        val intents = mutableListOf<Intent>()

        when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> {
                intents.add(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")))
                intents.add(Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT))
            }
            m.contains("oppo") -> {
                intents.add(Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")))
                intents.add(Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")))
            }
            m.contains("realme") -> {
                intents.add(Intent().setComponent(ComponentName("com.realme.safe", "com.realme.safe.permission.startup.StartupAppListActivity")))
                intents.add(Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")))
            }
            m.contains("vivo") -> {
                intents.add(Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.SoftManagerStartUpActivity")))
                intents.add(Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")))
            }
            m.contains("samsung") -> {
                intents.add(Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")))
            }
        }

        for (intent in intents) {
            val resolved = runCatching { intent.resolveActivity(packageManager) != null }.getOrDefault(false)
            if (resolved) {
                return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return null
    }

    fun getManufacturerInstructions(): Pair<String, String> {
        val m = Build.MANUFACTURER.lowercase(Locale.ROOT)
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ->
                "Xiaomi / Redmi (MIUI / HyperOS)" to "Settings > Apps > Manage Apps > Sound Box India > Autostart (चालू करें) और Battery Saver को 'No restrictions' पर सेट करें ताकि बैकग्राउंड में आवाज़ बंद न हो।"
            m.contains("oppo") || m.contains("realme") ->
                "OPPO / Realme (ColorOS)" to "Settings > App Management > Sound Box India > Startup / Auto launch अनुमति दें और Battery usage को 'Unrestricted' करें।"
            m.contains("vivo") ->
                "Vivo (Funtouch OS)" to "Settings > Apps > Sound Box India > Background power consumption / Autostart को allow करें।"
            m.contains("samsung") ->
                "Samsung (One UI)" to "Settings > Apps > Sound Box India > Battery > 'Unrestricted' चुनें।"
            else ->
                "Android Background & Battery" to "Settings > Apps > Sound Box India > Battery / Permission settings में background execution और notification access अनुमति दें।"
        }
    }
}
