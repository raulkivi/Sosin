package io.github.raulkivi.sosin.location

import android.annotation.SuppressLint
import android.location.LocationManager
import android.os.CancellationSignal
import io.github.raulkivi.sosin.core.GeoPosition
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executor
import kotlin.coroutines.resume

/** Where the phone is now. */
fun interface LocationSource {
    /** The current position, or null when it cannot be found. */
    suspend fun current(): GeoPosition?
}

/**
 * Asks Android for one fresh position, from the best location provider that is switched on.
 * The caller makes sure the location permission is granted; without it Android refuses the request.
 */
class SystemLocationSource(
    private val manager: LocationManager,
    private val executor: Executor = Executor(Runnable::run),
) : LocationSource {
    @SuppressLint("MissingPermission")
    override suspend fun current(): GeoPosition? {
        val provider = PROVIDERS.firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) } ?: return null
        return suspendCancellableCoroutine { continuation ->
            val cancellation = CancellationSignal()
            continuation.invokeOnCancellation { cancellation.cancel() }
            manager.getCurrentLocation(provider, cancellation, executor) { location ->
                if (continuation.isActive) continuation.resume(location?.let { GeoPosition(it.latitude, it.longitude) })
            }
        }
    }

    private companion object {
        /** Best first: the fused provider combines satellites, Wi-Fi and mobile network. */
        val PROVIDERS = listOf(LocationManager.FUSED_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    }
}
