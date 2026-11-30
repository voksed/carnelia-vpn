package com.carnelia.vpn.core

import com.carnelia.vpn.R

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import com.carnelia.vpn.service.ChimeraVpnService
import com.carnelia.vpn.utils.AppLogger
import com.carnelia.vpn.utils.NetworkUtils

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
    /** Handle of the last default network; every new connection gets a new one, even on the same Wi-Fi. */
    private var lastNetwork: Long? = null
    private var lost = false

    fun register(context: Context) {
        if (registered) return
        registered = true
        val appContext = context.applicationContext
        val cm = appContext.getSystemService(ConnectivityManager::class.java) ?: return

        // The default-network callback follows the system's default network (Wi-Fi <-> mobile and back).
        // The app is excluded from its own VPN, so what it sees here is the physical network.
        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                onDefaultNetwork(appContext, network.networkHandle)
            }
            override fun onLost(network: Network) {
                if (network.networkHandle == lastNetwork) lost = true
            }
        })
        AppLogger.log("NetworkChangeWatcher: наблюдение запущено")
    }

    private fun onDefaultNetwork(context: Context, handle: Long) {
        val previous = lastNetwork
        val wasLost = lost
        lastNetwork = handle
        lost = false
        if (previous == null) return // first callback after registration is not a change
        if (previous == handle && !wasLost) return

        if (VpnGlobalState.connectionState.value != ConnectionState.CONNECTED) return

        AppLogger.log("NetworkChangeWatcher: сеть сменилась (${NetworkUtils.currentNetworkKey(context)}) — бесшовный reconnect")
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
