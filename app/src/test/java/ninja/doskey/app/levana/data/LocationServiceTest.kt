package ninja.doskey.app.levana.data

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.SystemClock
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.Location
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLocationManager

/**
 * [LocationService.refresh] over the platform [LocationManager], with no Play services: what
 * it stores, and that a same-place fix (TASK-89) stores nothing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LocationServiceTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val manager = app.getSystemService(LocationManager::class.java)
    private val shadow: ShadowLocationManager = shadowOf(manager)
    private val repository =
        PreferencesRepository(app, CityRepository(app), systemTimeChanges = MutableSharedFlow(), localeChanges = MutableSharedFlow())
    private var placeName = "Ukiah"
    private val service = LocationService(app, repository, geocoder = { _, _, _ -> listOf(placeName) })

    @Before
    fun setUp() {
        AppDataStores.clearPreferences(app)
        shadow.setLocationEnabled(true)
        LocationFixer.PROVIDER_ORDER.forEach { shadow.setProviderEnabled(it, true) }
    }

    @After
    fun tearDown() = AppDataStores.clearPreferences(app)

    private fun location(provider: String, latitude: Double = 39.15, longitude: Double = -123.21, altitude: Double = 190.0) =
        android.location.Location(provider).apply {
            this.latitude = latitude
            this.longitude = longitude
            this.altitude = altitude
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }

    /** A recent last-known fix at ([latitude], [longitude]), so [LocationService.refresh] takes it at once. */
    private fun lastKnownAt(latitude: Double, longitude: Double = -123.21) =
        shadow.setLastKnownLocation(LocationManager.NETWORK_PROVIDER, location(LocationManager.NETWORK_PROVIDER, latitude, longitude))

    private suspend fun current(): Location = repository.preferences.first().currentLocation

    private suspend fun storedFix(): String = AppDataStores.preferences(app).data.first()[stringPreferencesKey("gps_location")]!!

    @Test
    fun `no permission stores nothing`() = runBlocking {
        shadowOf(app).denyPermissions(*LocationService.PERMISSIONS)
        lastKnownAt(39.15)
        service.refresh()
        assertNull(AppDataStores.preferences(app).data.first()[stringPreferencesKey("gps_location")])
    }

    @Test
    fun `recent last known fix is stored, named and stamped with the device zone`() = runBlocking {
        shadowOf(app).grantPermissions(*LocationService.PERMISSIONS)
        lastKnownAt(39.15)
        service.refresh()
        val result = current()
        assertEquals(39.15, result.latitude, 1e-9)
        assertEquals(-123.21, result.longitude, 1e-9)
        // The GPS altitude (190 m) is not stored (TASK-135, TASK-139)
        assertFalse(storedFix().contains("elevation"))
        assertFalse(storedFix().contains("190"))
        assertEquals("Ukiah", result.name)
        assertEquals(mapOf("en" to "Ukiah", "he" to "Ukiah"), result.localizedNames)
        assertEquals(DeviceContext.realZone().id, result.timezoneId)
    }

    @Test
    fun `a fix below sea level is stored without its altitude`() = runBlocking {
        // Ellipsoid height: the Dead Sea, or low ground where the geoid is below the ellipsoid (TASK-135)
        shadowOf(app).grantPermissions(*LocationService.PERMISSIONS)
        shadow.setLastKnownLocation(
            LocationManager.NETWORK_PROVIDER,
            location(LocationManager.NETWORK_PROVIDER, 31.2, 35.4, altitude = -430.0)
        )
        service.refresh()
        val stored = current()
        assertEquals(31.2, stored.latitude, 1e-9)
        assertFalse(storedFix().contains("430"))
        // And it computes: KosherJava's GeoLocation throws on a negative elevation
        assertNotNull(ZmanimRepository().getZmanim(java.time.LocalDate.of(2026, 12, 25), stored))
    }

    @Test
    fun `fresh fix comes from the preferred provider`() = runBlocking {
        shadowOf(app).grantPermissions(*LocationService.PERMISSIONS)
        val provider = LocationFixer(PlatformLocationSource(app)).usableProviders().first()
        assertEquals(LocationManager.FUSED_PROVIDER, provider)
        val request = async(start = CoroutineStart.UNDISPATCHED) { service.refresh() }
        shadow.simulateLocation(provider, location(provider))
        request.await()
        assertEquals(39.15, current().latitude, 1e-9)
    }

    @Test
    fun `only approximate location is asked for and declared`() {
        // TASK-141: no ACCESS_FINE_LOCATION, so Play needs no location permissions declaration
        assertEquals(listOf(Manifest.permission.ACCESS_COARSE_LOCATION), LocationService.PERMISSIONS.toList())
        val declared = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty().toList()
        assertTrue(Manifest.permission.ACCESS_COARSE_LOCATION in declared)
        assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in declared)
    }

    @Test
    fun `an approximate grant alone counts as permission`() {
        shadowOf(app).denyPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        assertTrue(service.hasPermission())
    }

    @Test
    fun `a fix from GPS is taken while the fused provider stays silent`() = runBlocking {
        // Approximate only: fused runs at low power and may not answer; GPS does (TASK-141)
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        val request = async(start = CoroutineStart.UNDISPATCHED) { service.refresh() }
        shadow.simulateLocation(LocationManager.GPS_PROVIDER, location(LocationManager.GPS_PROVIDER, 31.77))
        request.await()
        assertEquals(31.77, current().latitude, 1e-9)
    }

    @Test
    fun `a failed fix keeps the stored one`() = runBlocking {
        shadowOf(app).grantPermissions(*LocationService.PERMISSIONS)
        lastKnownAt(39.15)
        service.refresh()
        // Location services off: no provider gives a fix
        LocationFixer.PROVIDER_ORDER.forEach { shadow.setProviderEnabled(it, false) }
        service.refresh()
        assertEquals(39.15, current().latitude, 1e-9)
    }

    @Test
    fun `a fix within 500 m with the same names writes nothing`() = runBlocking {
        // 0.003° of latitude is about 330 m
        val emissions = refreshTwice(firstLatitude = 39.15, secondLatitude = 39.153)
        assertNull("no preferences emission", emissions)
        assertEquals(39.15, current().latitude, 1e-9)
    }

    @Test
    fun `a move of over 500 m is stored`() = runBlocking {
        // 0.006° of latitude is about 670 m
        val emitted = refreshTwice(firstLatitude = 39.15, secondLatitude = 39.156)
        assertNotNull(emitted)
        assertEquals(39.156, emitted!!.latitude, 1e-9)
    }

    @Test
    fun `a fix in the same place under new names is stored`() = runBlocking {
        val emitted = refreshTwice(firstLatitude = 39.15, secondLatitude = 39.15) { placeName = "Talmage" }
        assertEquals("Talmage", emitted?.name)
    }

    /**
     * Stores a fix at [firstLatitude], then refreshes at [secondLatitude] after [between]; the
     * current location of the preferences emission that follows, or null when none follows.
     */
    private suspend fun refreshTwice(
        firstLatitude: Double,
        secondLatitude: Double,
        between: () -> Unit = {},
    ): Location? = coroutineScope {
        shadowOf(app).grantPermissions(*LocationService.PERMISSIONS)
        lastKnownAt(firstLatitude)
        service.refresh()
        val emissions = Channel<Location>(Channel.UNLIMITED)
        val collector = launch { repository.preferences.collect { emissions.send(it.currentLocation) } }
        assertEquals(firstLatitude, withTimeout(10_000) { emissions.receive() }.latitude, 1e-9)

        between()
        lastKnownAt(secondLatitude)
        service.refresh()
        val next = withTimeoutOrNull(1_000) { emissions.receive() }
        collector.cancel()
        assertFalse(emissions.tryReceive().isSuccess)
        next
    }
}
