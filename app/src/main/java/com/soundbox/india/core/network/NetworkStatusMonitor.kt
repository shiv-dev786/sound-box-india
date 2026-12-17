package com.soundbox.india.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import com.soundbox.india.core.common.AppLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class NetworkStatus(
    val isOnline: Boolean = false,
    val transportLabel: String = "Offline"
)

/**
 * Lightweight, zero-tracking local connectivity observer backed by Android [ConnectivityManager].
 * Performs zero external requests — inspects system capabilities (`NET_CAPABILITY_INTERNET` +
 * `NET_CAPABILITY_VALIDATED` when reported) so the app starts cleanly offline and shows accurate
 * offline/online UI state before optional user-initiated GitHub update checks.
 */
class NetworkStatusMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager: ConnectivityManager? = runCatching {
        appContext.getSystemService(ConnectivityManager::class.java)
    }.onFailure { error ->
        AppLog.warn("network", "ConnectivityManager unavailable", error)
    }.getOrNull()

    private val _status = MutableStateFlow(currentStatus())
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refresh()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            refresh()
        }

        override fun onLost(network: Network) {
            refresh()
        }

        override fun onUnavailable() {
            refresh()
        }
    }

    init {
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(callback)
        }.onFailure { error ->
            AppLog.warn("network", "Could not register network callback", error)
        }
    }

    fun refresh(): NetworkStatus {
        val next = currentStatus()
        _status.value = next
        return next
    }

    fun currentStatus(): NetworkStatus = readStatus(connectivityManager)

    fun unregister() {
        runCatching { connectivityManager?.unregisterNetworkCallback(callback) }
    }

    companion object {
        fun readStatus(manager: ConnectivityManager?): NetworkStatus {
            if (manager == null) return NetworkStatus(isOnline = false, transportLabel = "Offline")
            return runCatching {
                val network = manager.activeNetwork
                    ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")
                val caps = manager.getNetworkCapabilities(network)
                    ?: return NetworkStatus(isOnline = false, transportLabel = "Offline")

                val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                // Some custom/local or Robolectric shadow networks set NET_CAPABILITY_INTERNET without
                // explicitly asserting NET_CAPABILITY_VALIDATED; treat explicitly validated or non-captive
                // active transport safely.
                val hasValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                val notCaptive = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)

                val isOnline = hasInternet && (hasValidated || notCaptive)
                val label = when {
                    !isOnline -> "Offline"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                    else -> "Online"
                }
                NetworkStatus(isOnline = isOnline, transportLabel = label)
            }.getOrElse {
                NetworkStatus(isOnline = false, transportLabel = "Offline")
            }
        }
    }
}
