package ninja.doskey.app.levana.notifications

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import ninja.doskey.app.levana.data.EventDataChanges
import ninja.doskey.app.levana.data.EventFileRepository
import ninja.doskey.app.levana.di.allModules
import ninja.doskey.app.levana.ui.birthday.ContactBirthdayViewModel
import ninja.doskey.app.levana.ui.calendar.CalendarViewModel
import ninja.doskey.app.levana.ui.calendarselection.CalendarSelectionViewModel
import ninja.doskey.app.levana.ui.daydetail.DayDetailViewModel
import ninja.doskey.app.levana.ui.events.EventsViewModel
import ninja.doskey.app.levana.ui.zmanim.ZmanimViewModel
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.koin.core.parameter.parametersOf
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Independent check (verify-bugfix-integration) that the real Koin graph resolves. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class IntegrationVerifierSettingsFlowTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun `real Koin graph resolves every view model and notification dependency`() {
        val koin = startKoin { androidContext(app); modules(allModules) }.koin
        try {
            assertNotNull(koin.get<NotificationAlarmRebuilder>())
            assertNotNull(koin.get<NotificationDeliveryLog>())
            assertNotNull(koin.get<NotificationAlarmScheduler>())
            assertNotNull(koin.get<EventDataChanges>())
            assertNotNull(koin.get<EventFileRepository>())
            // koinViewModel() supplies the SavedStateHandle; here the test does
            assertNotNull(koin.get<CalendarViewModel> { parametersOf(SavedStateHandle()) })
            assertNotNull(koin.get<DayDetailViewModel>())
            assertNotNull(koin.get<EventsViewModel>())
            assertNotNull(koin.get<ContactBirthdayViewModel>())
            assertNotNull(koin.get<CalendarSelectionViewModel>())
            assertNotNull(koin.get<ZmanimViewModel>())
            // Application.onCreate path: starts the observers via injected dependencies
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            NotificationRescheduling.start(scope)
            Thread.sleep(200)
            scope.cancel()
        } finally {
            stopKoin()
        }
    }
}
