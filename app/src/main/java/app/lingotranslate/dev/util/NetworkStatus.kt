package app.lingotranslate.dev.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private fun isCurrentlyOnline(connectivity: ConnectivityManager?): Boolean {
    if (connectivity == null) return true
    return try {
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (e: Exception) {
        true
    }
}

/** Observes the default network and exposes a Compose state used for the offline banner. */
@Composable
fun rememberIsOnline(): State<Boolean> {
    val appContext = LocalContext.current.applicationContext
    val connectivity = remember(appContext) {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    val state = remember(connectivity) { mutableStateOf(isCurrentlyOnline(connectivity)) }

    DisposableEffect(connectivity, appContext) {
        val manager = connectivity
        if (manager == null) {
            onDispose { }
        } else {
            val mainExecutor = ContextCompat.getMainExecutor(appContext)
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    mainExecutor.execute { state.value = true }
                }

                override fun onLost(network: Network) {
                    mainExecutor.execute { state.value = isCurrentlyOnline(manager) }
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities
                ) {
                    mainExecutor.execute {
                        state.value = networkCapabilities
                            .hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    }
                }
            }
            val registered = runCatching { manager.registerDefaultNetworkCallback(callback) }.isSuccess
            onDispose {
                if (registered) runCatching { manager.unregisterNetworkCallback(callback) }
            }
        }
    }
    return state
}
