package ninja.doskey.app.levana.ui.settings

import android.app.Application
import android.os.Looper
import kotlinx.coroutines.CompletableDeferred
import ninja.doskey.app.levana.update.UpdateCheckResult
import ninja.doskey.app.levana.update.UpdateLookup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** About's on-demand update check and privacy dialog, with a fake GitHub lookup (TASK-57.4.2). */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AboutViewModelTest {

    /** Each [check] waits for the test to [answer] it, so the Checking state can be seen. */
    private class FakeLookup(private val applies: Boolean = true) : UpdateLookup {
        var checks = 0
        private var pending = CompletableDeferred<UpdateCheckResult>()

        override fun appliesToThisInstall() = applies

        override suspend fun check(): UpdateCheckResult {
            checks++
            return pending.await().also { pending = CompletableDeferred() }
        }

        fun answer(result: UpdateCheckResult) {
            pending.complete(result)
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun AboutViewModel.check() {
        onIntent(AboutIntent.CheckForUpdates)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `store and dev installs hide the row and never check`() {
        val lookup = FakeLookup(applies = false)
        val viewModel = AboutViewModel(lookup)
        assertFalse(viewModel.state.value.updateCheckShown)
        viewModel.check()
        assertEquals(0, lookup.checks)
        assertEquals(UpdateCheckStatus.Idle, viewModel.state.value.updateCheck)
    }

    @Test
    fun `sideloaded installs show the row idle until tapped`() {
        val lookup = FakeLookup()
        val viewModel = AboutViewModel(lookup)
        assertTrue(viewModel.state.value.updateCheckShown)
        assertEquals(UpdateCheckStatus.Idle, viewModel.state.value.updateCheck)
        assertEquals(0, lookup.checks)
    }

    @Test
    fun `a check shows checking, then up to date`() {
        val lookup = FakeLookup()
        val viewModel = AboutViewModel(lookup)
        viewModel.check()
        assertEquals(UpdateCheckStatus.Checking, viewModel.state.value.updateCheck)
        lookup.answer(UpdateCheckResult.UpToDate)
        assertEquals(UpdateCheckStatus.UpToDate, viewModel.state.value.updateCheck)
    }

    @Test
    fun `a newer release is reported with its version`() {
        val lookup = FakeLookup()
        val viewModel = AboutViewModel(lookup)
        viewModel.check()
        lookup.answer(UpdateCheckResult.Available("0.5.0"))
        assertEquals(UpdateCheckStatus.Available("0.5.0"), viewModel.state.value.updateCheck)
    }

    @Test
    fun `a failed check can be retried`() {
        val lookup = FakeLookup()
        val viewModel = AboutViewModel(lookup)
        viewModel.check()
        lookup.answer(UpdateCheckResult.Failed)
        assertEquals(UpdateCheckStatus.Failed, viewModel.state.value.updateCheck)

        viewModel.check()
        assertEquals(UpdateCheckStatus.Checking, viewModel.state.value.updateCheck)
        lookup.answer(UpdateCheckResult.UpToDate)
        assertEquals(UpdateCheckStatus.UpToDate, viewModel.state.value.updateCheck)
        assertEquals(2, lookup.checks)
    }

    @Test
    fun `taps while checking start no second request`() {
        val lookup = FakeLookup()
        val viewModel = AboutViewModel(lookup)
        viewModel.check()
        viewModel.check()
        assertEquals(1, lookup.checks)
        lookup.answer(UpdateCheckResult.UpToDate)
        assertEquals(UpdateCheckStatus.UpToDate, viewModel.state.value.updateCheck)
    }

    @Test
    fun `the privacy dialog opens and closes`() {
        val viewModel = AboutViewModel(FakeLookup())
        assertFalse(viewModel.state.value.privacyShown)
        viewModel.onIntent(AboutIntent.ShowPrivacy)
        assertTrue(viewModel.state.value.privacyShown)
        viewModel.onIntent(AboutIntent.DismissPrivacy)
        assertFalse(viewModel.state.value.privacyShown)
    }
}
