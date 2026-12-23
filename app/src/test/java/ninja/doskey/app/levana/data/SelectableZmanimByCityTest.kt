package ninja.doskey.app.levana.data

import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TASK-133.2: Settings → Halachic times offers the lines the selected city has under the method,
 * so Eretz Yisrael – Ashkenaz's "Shkia (from height)", Jerusalem's only, isn't offered elsewhere.
 */
class SelectableZmanimByCityTest {

    private val repo = ZmanimRepository()
    private val bneiBrak = Location(32.0858, 34.8349, timezoneId = "Asia/Jerusalem", name = "Bnei Brak", countryCode = "IL", placeHeight = 51)
    private val newYork = Location(40.7128, -74.0060, timezoneId = "America/New_York", name = "New York", countryCode = "US", placeHeight = 10)

    private fun names(method: ZmanimMethod, city: Location) = repo.selectableZmanim(method, city).map { it.name }

    @Test
    fun shkiaFromHeightIsOfferedOnlyInJerusalem() {
        val method = ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ
        assertTrue(ZmanimRepository.SUNSET_FROM_HEIGHT in names(method, Location.JERUSALEM))
        assertFalse(ZmanimRepository.SUNSET_FROM_HEIGHT in names(method, bneiBrak))
        assertFalse(ZmanimRepository.SUNSET_FROM_HEIGHT in names(method, newYork))
        // Otherwise the same lines, in the same order
        assertEquals(names(method, Location.JERUSALEM) - ZmanimRepository.SUNSET_FROM_HEIGHT, names(method, bneiBrak))
    }

    @Test
    fun everyOtherMethodOffersTheSameLinesEverywhere() {
        for (method in ZmanimMethod.entries - ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ) {
            val jerusalem = names(method, Location.JERUSALEM)
            assertEquals("$method", jerusalem, names(method, bneiBrak))
            assertEquals("$method", jerusalem, names(method, newYork))
        }
    }

    /** Jerusalem, the default, still lists every line a method has (what the other tests read). */
    @Test
    fun theDefaultIsJerusalem() {
        for (method in ZmanimMethod.entries) {
            assertEquals("$method", names(method, Location.JERUSALEM), repo.selectableZmanim(method).map { it.name })
        }
    }
}
