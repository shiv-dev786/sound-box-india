package com.soundbox.india.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class UpiApp(
    val name: String,
    val packages: List<String>
)

@Immutable
data class CustomUpiApp(
    val packageName: String,
    val name: String
)

object DefaultUpiApps {
    val apps: List<UpiApp> = listOf(
        UpiApp("PhonePe", listOf("com.phonepe.app", "com.phonepe.app.business")),
        UpiApp("Google Pay", listOf("com.google.android.apps.nbu.paisa.user", "com.google.android.apps.nbu.paisa.merchant")),
        UpiApp("Paytm", listOf("net.one97.paytm", "com.paytm.business")),
        UpiApp("BHIM", listOf("in.org.npci.upiapp")),
        UpiApp("Amazon Pay", listOf("in.amazon.mShop.android.shopping")),
        UpiApp("CRED", listOf("com.dreamplug.androidapp")),
        UpiApp("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b")),
        UpiApp("BharatPe", listOf("com.bharatpe.app")),
        UpiApp("MobiKwik", listOf("com.mobikwik_new")),
        UpiApp("Freecharge", listOf("com.freecharge.android")),
        UpiApp("Airtel Payments Bank", listOf("com.airtel.airtelpaymentsbank")),
        UpiApp("SBI YONO", listOf("com.sbi.lotusintouch", "com.sbi.SBIFreedomPlus")),
        UpiApp("HDFC Bank", listOf("com.snapwork.hdfc")),
        UpiApp("ICICI iMobile", listOf("com.csam.icici.bank.imobile")),
        UpiApp("Axis Mobile", listOf("com.axis.mobile")),
        UpiApp("Kotak Bank", listOf("com.msf.kbank.mobile")),
        UpiApp("Navi / Super.money", listOf("com.naviapp", "money.super.payments"))
    )

    fun nameFor(packageName: String): String? =
        apps.firstOrNull { packageName in it.packages }?.name
}
