package com.carnelia.vpn.core

import com.carnelia.vpn.R

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import com.carnelia.vpn.service.ChimeraVpnService
import com.carnelia.vpn.utils.AppLogger

/**
 * Если сеть сменилась (домашний Wi-Fi → мобильная, другой Wi-Fi и т.п.) пока VPN
 * подключён — инициируем бесшовный reconnect на новой сети, НЕ опуская TUN.
 * Раньше здесь был полный разрыв (fail closed): безопасно, но пользователь
 * оставался без связи до ручного переподключения. Теперь ядро пере-дозванивается
 * само, а трафик на время паузы заперт в поднятом туннеле — окна утечки нет.
 */
object NetworkChangeWatcher {
    private const val CHANNEL_ID = "network_change"
    private const val NOTIFICATION_ID = 9002
    private var registered = false
    /** What is known about one physical network. */
    private data class Physical(val wifi: Boolean, val validated: Boolean)

    private val networks = LinkedHashMap<Long, Physical>()

    /** Handle of the network traffic currently leaves through; every new connection gets a new one. */
    private var lastNetwork: Long? = null
    private var lost = false

    fun register(context: Context) {
        if (registered) return
        registered = true
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return

        // Only physical networks are watched: the default-network callback reports the VPN itself once a
        // tunnel is up, and then a Wi-Fi or mobile change underneath it goes unnoticed.
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                networks[network.networkHandle] = Physical(
                    wifi = capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
                    validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                )
                evaluate(appContext)
            }
            override fun onLost(network: Network) {
                networks.remove(network.networkHandle)
                evaluate(appContext)
            }
        })
        AppLogger.log("NetworkChangeWatcher: наблюдение запущено")
    }

    /** The network the system would send traffic through: a validated one first, Wi-Fi before mobile. */
    private fun preferredNetwork(): Long? = networks.entries
        .sortedWith(compareByDescending<Map.Entry<Long, Physical>> { it.value.validated }.thenByDescending { it.value.wifi })
        .firstOrNull()?.key

    private fun evaluate(context: Context) {
        val current = preferredNetwork()
        if (current == null) {
            lost = true
            return
        }
        val previous = lastNetwork
        val wasLost = lost
        lastNetwork = current
        lost = false
        if (previous == null) return // the first network seen is not a change
        if (previous == current && !wasLost) return

        if (VpnGlobalState.connectionState.value != ConnectionState.CONNECTED) return

        AppLogger.log("NetworkChangeWatcher: сеть сменилась (${if (networks[current]?.wifi == true) "Wi-Fi" else "mobile"}) — бесшовный reconnect")
        val intent = Intent(context, ChimeraVpnService::class.java).apply {
            action = ChimeraVpnService.ACTION_NETWORK_RECONNECT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
        notify(context, context.getString(R.string.xncw_net_changed))
    }

    private fun notify(context: Context, text: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, context.getString(R.string.xncw_channel), NotificationManager.IMPORTANCE_LOW))
        }
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("ChimeraWire")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }
}
