package ninja.doskey.app.levana.ui.zmanim.methoddetails

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import ninja.doskey.app.levana.AppDataStores
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.CityRepository
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.data.ZmanimRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The walkthrough's overlay (TASK-133.2): its own title, and both back paths call onClose. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class MethodDetailsOverlayTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app get() = RuntimeEnvironment.getApplication()
    private var closes = 0

    @Before
    fun setUp() {
        AppDataStores.clearPreferences(app)
        val preferences = PreferencesRepository(app, CityRepository(app))
        val viewModel = ZmanimMethodDetailsViewModel(
            ZmanimRepository(), preferences, DeviceContext(preferences.preferences)
        )
        compose.setContent {
            MaterialTheme {
                ZmanimMethodDetailsScreen(
                    method = ZmanimMethod.entries.first(),
                    onClose = { closes++ },
                    viewModel = viewModel,
                )
            }
        }
    }

    @After
    fun tearDown() = AppDataStores.clearPreferences(app)

    @Test
    fun `the overlay shows its own title`() {
        compose.onNodeWithText(app.getString(R.string.method_details_title)).assertExists()
    }

    @Test
    fun `the back arrow calls onClose`() {
        compose.onNodeWithContentDescription(app.getString(R.string.back)).performClick()
        assertEquals(1, closes)
    }

    @Test
    fun `system back calls onClose`() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, closes)
    }
}
