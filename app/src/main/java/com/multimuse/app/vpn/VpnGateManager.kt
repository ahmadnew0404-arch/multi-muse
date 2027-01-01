package com.multimuse.app.vpn

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket

data class VpnNode(
    val hostName: String,
    val ip: String,
    val port: Int,
    val countryShort: String,
    val pingMs: Int,
    val ovpnConfig: String
)

class VpnGateManager {
    private val client = OkHttpClient()
    private val apiUrl = "https://www.vpngate.net/api/iphone/"

    suspend fun fetchPool(allowedCountries: Set<String>? = null): List<VpnNode> =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(apiUrl).build()
            val body = client.newCall(req).execute().body?.string() ?: return@withContext emptyList()

            val nodes = mutableListOf<VpnNode>()
            body.lines().drop(2).forEach { line ->
                val cols = line.split(",")
                if (cols.size >= 15) {
                    val country = cols[6].uppercase()
                    if (allowedCountries != null && country !in allowedCountries) return@forEach

                    val ovpnText = runCatching {
                        String(Base64.decode(cols[14], Base64.DEFAULT))
                    }.getOrNull() ?: return@forEach

                    val match = Regex("""remote\s+([\d.]+)\s+(\d+)""").find(ovpnText)
                    val ip = match?.groupValues?.get(1) ?: cols[1]
                    val port = match?.groupValues?.get(2)?.toIntOrNull() ?: 443

                    if (ovpnText.contains("proto tcp", ignoreCase = true)) {
                        nodes.add(
                            VpnNode(
                                hostName = cols[0],
                                ip = ip,
                                port = port,
                                countryShort = country,
                                pingMs = cols[3].toIntOrNull() ?: 999,
                                ovpnConfig = ovpnText
                            )
                        )
                    }
                }
            }
            nodes.sortedBy { it.pingMs }
        }

    suspend fun checkNodeHealth(ip: String, port: Int, timeoutMs: Int = 2000): Pair<Boolean, Int> =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                Socket().use { it.connect(InetSocketAddress(ip, port), timeoutMs) }
                true to (System.currentTimeMillis() - start).toInt()
            } catch (_: Exception) {
                false to -1
            }
        }
}
