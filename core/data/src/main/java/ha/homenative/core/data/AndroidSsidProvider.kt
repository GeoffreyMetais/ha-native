package ha.homenative.core.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.wifi.WifiManager
import android.os.Build
import ha.homenative.core.domain.SsidProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class AndroidSsidProvider(
    context: Context,
) : SsidProvider {
    private val applicationContext = context.applicationContext
    private val wifiManager = applicationContext.getSystemService(WifiManager::class.java)

    override val ssid: Flow<String?> =
        callbackFlow {
            val connectivity = applicationContext.getSystemService(ConnectivityManager::class.java)
            if (connectivity == null) {
                trySend(null)
                close()
                return@callbackFlow
            }
            val callback =
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        trySend(readSsid())
                    }

                    override fun onLost(network: Network) {
                        trySend(null)
                    }
                }
            connectivity.registerDefaultNetworkCallback(callback)
            trySend(readSsid())
            awaitClose { connectivity.unregisterNetworkCallback(callback) }
        }.distinctUntilChanged()

    @Suppress("DEPRECATION")
    private fun readSsid(): String? {
        val permission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.NEARBY_WIFI_DEVICES
            } else {
                Manifest.permission.ACCESS_FINE_LOCATION
            }
        if (applicationContext.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        return wifiManager?.connectionInfo?.ssid
            ?.takeUnless { it == "<unknown ssid>" || it == "0x" }
    }
}
