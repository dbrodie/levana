package ninja.doskey.app.levana.ui

import androidx.compose.runtime.mutableStateOf
import ninja.doskey.app.levana.ui.PermissionAsk.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The switch flow of [PermissionRequester]: system dialog, blocked dialog, system settings and back. */
class PermissionRequesterTest {

    private var granted = false
    private var launches = 0
    private var settingsOpened = 0
    private val turnedOn = mutableListOf<String>()

    private fun requester(blocked: Boolean = false) = PermissionRequester(
        blockedState = mutableStateOf(blocked),
        askState = mutableStateOf(null),
        isGranted = { granted },
        launch = { launches++ },
        openSettingsPage = { settingsOpened++ },
        onGranted = { turnedOn += it },
    )

    @Test
    fun alreadyGrantedTurnsOnAtOnce() {
        granted = true
        val requester = requester()
        requester.turnOn("Fasts")
        assertEquals(listOf("Fasts"), turnedOn)
        assertEquals(0, launches)
        assertNull(requester.ask)
    }

    @Test
    fun grantedInSystemDialogTurnsOn() {
        val requester = requester()
        requester.turnOn("Fasts")
        assertEquals(1, launches)
        assertEquals(PermissionAsk("Fasts", Step.REQUESTING), requester.ask)

        requester.onResult(granted = true, permanentlyDenied = false)
        assertEquals(listOf("Fasts"), turnedOn)
        assertNull(requester.ask)
    }

    @Test
    fun deniedInSystemDialogTurnsNothingOn() {
        val requester = requester()
        requester.turnOn("Fasts")
        requester.onResult(granted = false, permanentlyDenied = false)
        assertTrue(turnedOn.isEmpty())
        assertNull(requester.ask)
        assertFalse(requester.blocked)
    }

    @Test
    fun blockedToSystemSettingsAndGrantedTurnsTheSwitchOn() {
        val requester = requester()
        requester.turnOn("Holidays")
        // The system stops asking: the dialog pointing to system settings shows
        requester.onResult(granted = false, permanentlyDenied = true)
        assertTrue(requester.blocked)
        assertEquals(PermissionAsk("Holidays", Step.BLOCKED), requester.ask)

        requester.openSettingsForAsk()
        assertEquals(1, settingsOpened)
        assertEquals(PermissionAsk("Holidays", Step.IN_SETTINGS), requester.ask)

        // Allowed there, then back in the app
        granted = true
        requester.onResume()
        assertEquals(listOf("Holidays"), turnedOn)
        assertNull(requester.ask)
    }

    @Test
    fun backFromSystemSettingsWithoutGrantTurnsNothingOn() {
        val requester = requester(blocked = true)
        requester.turnOn("Omer")
        assertEquals(0, launches)
        assertEquals(PermissionAsk("Omer", Step.BLOCKED), requester.ask)
        requester.openSettingsForAsk()
        requester.onResume()
        assertTrue(turnedOn.isEmpty())
        assertNull(requester.ask)
    }

    @Test
    fun cancelInBlockedDialogEndsTheAsk() {
        val requester = requester(blocked = true)
        requester.turnOn("Omer")
        requester.cancelAsk()
        assertNull(requester.ask)
        granted = true
        requester.onResume()
        assertTrue(turnedOn.isEmpty())
        assertEquals(0, settingsOpened)
    }

    @Test
    fun resumeWhileOtherStepsIgnored() {
        val requester = requester()
        requester.turnOn("Fasts")
        granted = true
        // The system dialog pauses and resumes the activity; only its result turns the switch on
        requester.onResume()
        assertTrue(turnedOn.isEmpty())
        assertEquals(PermissionAsk("Fasts", Step.REQUESTING), requester.ask)
    }

    @Test
    fun plainRequestOpensSettingsOnceBlocked() {
        val requester = requester()
        requester.request()
        assertEquals(1, launches)
        // A result with no switch waiting only updates blocked
        requester.onResult(granted = false, permanentlyDenied = true)
        assertNull(requester.ask)
        requester.request()
        assertEquals(1, launches)
        assertEquals(1, settingsOpened)
    }
}
