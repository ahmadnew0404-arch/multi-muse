package com.multimuse.app.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

class MultiMuseVpnService : VpnService() {
    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ACTION_DISCONNECT") {
            vpnInterface?.close()
            vpnInterface = null
            stopSelf()
            return START_NOT_STICKY
        }

        val builder = Builder()
            .setSession("Multi Muse VPN")
            .addAddress("10.8.0.2", 24)
            .addDnsServer("1.1.1.1")
            .addRoute("0.0.0.0", 0)

        vpnInterface = builder.establish()
        return START_STICKY
    }

    override fun onDestroy() {
        vpnInterface?.close()
        super.onDestroy()
    }

    companion object {
        fun connect(context: Context, node: VpnNode) {
            val intent = Intent(context, MultiMuseVpnService::class.java).apply {
                putExtra("OVPN_CONFIG", node.ovpnConfig)
                putExtra("NODE_LABEL", "${node.countryShort} · ${node.ip}:${node.port}")
            }
            context.startService(intent)
        }

        fun disconnect(context: Context) {
            val intent = Intent(context, MultiMuseVpnService::class.java).apply {
                action = "ACTION_DISCONNECT"
            }
            context.startService(intent)
        }
    }
}
