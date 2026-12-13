package dev.soundbox.local.core.model

data class UpiApp(
    val name: String,
    val packages: List<String>
)

data class CustomUpiApp(
    val packageName: String,
    val name: String
)

object DefaultUpiApps {
    val apps: List<UpiApp> = listOf(
        UpiApp("PhonePe", listOf("com.phonepe.app")),
        UpiApp("Google Pay", listOf("com.google.android.apps.nbu.paisa.user")),
        UpiApp("Paytm", listOf("net.one97.paytm")),
        UpiApp("BHIM", listOf("in.org.npci.upiapp")),
        UpiApp("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b")),
        UpiApp("Amazon Pay", listOf("in.amazon.mShop.android.shopping")),
        UpiApp("CRED", listOf("com.dreamplug.androidapp")),
        UpiApp("MobiKwik", listOf("com.mobikwik_new")),
        UpiApp("Freecharge", listOf("com.freecharge.android")),
        UpiApp("Airtel Payments Bank", listOf("com.airtel.airtelpaymentsbank"))
    )

    fun nameFor(packageName: String): String? =
        apps.firstOrNull { packageName in it.packages }?.name
}
