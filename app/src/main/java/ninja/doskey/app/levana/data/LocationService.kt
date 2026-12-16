package ninja.doskey.app.levana.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.location.LocationRequest
import android.os.CancellationSignal
import android.os.SystemClock
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.device.DeviceContext
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

class LocationService(
    private val context: Context,
    private val preferences: PreferencesRepository,
    private val geocoder: ReverseGeocoder = AndroidReverseGeocoder(context),
    private val fixer: LocationFixer = LocationFixer(PlatformLocationSource(context))
) {

    fun hasPermission(): Boolean = hasLocationPermission(context)

    /**
     * Stores a recent or fresh fix as the current location: the one refresh for the shell, the
     * Locations settings and the walkthrough. Nothing is stored without permission, when no
     * provider gives a fix within 15s (see [LocationFixer]), or when the fix is the same place
     * (see [PreferencesRepository.updateCurrentLocation]). The fix is named in each app language
     * off the main thread (see [resolvePlaceNames]); a language without a name is shown under
     * the localized fallback name when read.
     */
    suspend fun refresh() {
        if (!hasPermission()) return
        val fix = fixer.fixOrNull() ?: return
        val names = resolvePlaceNames(geocoder, fix.latitude, fix.longitude)
        preferences.updateCurrentLocation(
            Location(
                latitude = fix.latitude,
                longitude = fix.longitude,
                elevation = fix.altitude,
                // A fix is in the device zone (TASK-5 case 10); it is re-zoned on every read (TASK-46)
                timezoneId = DeviceContext.realZone().id,
                // Replaced by the app language's name on every read (TASK-44)
                name = names[PlaceNameLanguage.ENGLISH.key].orEmpty(),
                country = "",
                localizedNames = names
            )
        )
    }

    companion object {
        val PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }
}

/** Whether fine or coarse location permission is granted. */
fun hasLocationPermission(context: Context): Boolean =
    LocationService.PERMISSIONS.any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

/** [LocationSource] over the platform [LocationManager]. */
@SuppressLint("MissingPermission")
class PlatformLocationSource(context: Context) : LocationSource {

    private val manager = context.getSystemService(LocationManager::class.java)

    override fun providers(): List<String> = manager.allProviders

    override fun isEnabled(provider: String): Boolean = manager.isProviderEnabled(provider)

    override fun lastKnown(provider: String): Fix? = manager.getLastKnownLocation(provider)?.toFix()

    override fun elapsedRealtimeNanos(): Long = SystemClock.elapsedRealtimeNanos()

    override suspend fun current(provider: String): Fix? = suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        manager.getCurrentLocation(provider, HIGH_ACCURACY, signal, Runnable::run) { loc -> cont.resume(loc?.toFix()) }
    }

    private companion object {
        // The default is balanced, for which the fused provider may not turn on GPS
        val HIGH_ACCURACY: LocationRequest = LocationRequest.Builder(0)
            .setQuality(LocationRequest.QUALITY_HIGH_ACCURACY)
            .setDurationMillis(LocationFixer.TIMEOUT_MILLIS)
            .build()
    }

    private fun android.location.Location.toFix() =
        Fix(latitude, longitude, altitude, elapsedRealtimeNanos)
}
