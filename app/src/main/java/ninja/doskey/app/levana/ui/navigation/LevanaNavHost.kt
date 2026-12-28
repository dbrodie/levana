package ninja.doskey.app.levana.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import ninja.doskey.app.levana.ui.agenda.AgendaNavigation
import ninja.doskey.app.levana.ui.agenda.AgendaScreen
import ninja.doskey.app.levana.ui.birthday.ContactBirthdayScreen
import ninja.doskey.app.levana.ui.settings.custommethod.CustomMethodScreen
import ninja.doskey.app.levana.ui.calendar.CalendarScreen
import ninja.doskey.app.levana.ui.calendarselection.CalendarSelectionScreen
import ninja.doskey.app.levana.ui.events.AddEditEventScreen
import ninja.doskey.app.levana.ui.events.EventsScreen
import ninja.doskey.app.levana.ui.location.CityPickerScreen
import ninja.doskey.app.levana.ui.settings.AboutScreen
import ninja.doskey.app.levana.ui.settings.CandleLightingCustomsScreen
import ninja.doskey.app.levana.ui.settings.DeveloperSettingsScreen
import ninja.doskey.app.levana.ui.settings.HalachicTimesSettingsScreen
import ninja.doskey.app.levana.ui.settings.LocationsSettingsScreen
import ninja.doskey.app.levana.ui.settings.SettingsScreen
import ninja.doskey.app.levana.ui.zmanim.ZmanimScreen
import ninja.doskey.app.levana.ui.zmanim.methoddetails.ZmanimMethodDetailsScreen
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import com.kosherjava.zmanim.hebrewcalendar.JewishDate
import java.time.LocalDate
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Month screen's saved-state key for a day to show, as an epoch day (0 = none). */
private const val CALENDAR_SHOW_DAY = "showDay"

/**
 * Every app route. [deepLinkEpochDay] opens the calendar on that day; My events and its editors
 * register their top-bar actions through [onRegisterTopBarActions], and unregister them by name.
 */
@Composable
internal fun LevanaNavHost(
    navController: NavHostController,
    deepLinkEpochDay: Long,
    onOpenDrawer: () -> Unit,
    onRegisterTopBarActions: (@Composable () -> Unit) -> Unit,
    onUnregisterTopBarActions: (@Composable () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = CalendarRoute,
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(150)) },
    ) {
        composable<CityPickerRoute> {
            CityPickerScreen(
                onLocationSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }

        composable<CalendarRoute> { backStack ->
            // A day another screen asked to show (the agenda's holidays, candle lighting, Shabbat and havdalah)
            val showDay by backStack.savedStateHandle.getStateFlow(CALENDAR_SHOW_DAY, 0L).collectAsState()
            CalendarScreen(
                initialDate = deepLinkEpochDay.takeIf { it != 0L }?.let(LocalDate::ofEpochDay),
                showDate = showDay.takeIf { it != 0L }?.let(LocalDate::ofEpochDay),
                onDateShown = { backStack.savedStateHandle[CALENDAR_SHOW_DAY] = 0L },
                onOpenDrawer = onOpenDrawer,
                onShowZmanim = { date ->
                    navController.navigate(ZmanimRoute(date.toEpochDay()))
                },
                onAddEvent = { day, month, year ->
                    navController.navigate(
                        AddEditEventRoute(
                            prefillDay = day,
                            prefillMonth = month,
                            prefillYear = year
                        )
                    )
                },
                onSearch = { navController.navigate(MonthSearchRoute) { launchSingleTop = true } },
            )
        }

        composable<AgendaRoute> {
            AgendaScreen(
                AgendaNavigation(
                    onOpenDrawer = onOpenDrawer,
                    onEditEvent = { eventId -> navController.navigate(AddEditEventRoute(eventId = eventId)) },
                    onEditBirthday = { lookupKey -> navController.navigate(ContactBirthdayRoute(contactLookupKey = lookupKey)) },
                    onShowZmanim = { date -> navController.navigate(ZmanimRoute(date.toEpochDay())) },
                    onShowDay = navController::showDayInMonth,
                    onChooseCalendars = { navController.navigate(CalendarSelectionRoute) },
                    onAddEvent = navController::addEventOn,
                )
            )
        }

        composable<MonthSearchRoute> {
            AgendaScreen(
                AgendaNavigation(
                    onEditEvent = { eventId -> navController.navigate(AddEditEventRoute(eventId = eventId)) },
                    onEditBirthday = { lookupKey -> navController.navigate(ContactBirthdayRoute(contactLookupKey = lookupKey)) },
                    onShowZmanim = { date -> navController.navigate(ZmanimRoute(date.toEpochDay())) },
                    onShowDay = navController::showDayInMonth,
                    onCloseSearch = { navController.popBackStack() },
                ),
                viewModel = koinViewModel { parametersOf(true) },
            )
        }

        composable<ZmanimRoute> { backStack ->
            val route = backStack.toRoute<ZmanimRoute>()
            val initialDate = if (route.dateEpochDay != 0L) {
                LocalDate.ofEpochDay(route.dateEpochDay)
            } else {
                null
            }
            ZmanimScreen(
                initialDate = initialDate,
                onOpenMethodDetails = { navController.navigate(ZmanimMethodDetailsRoute()) },
            )
        }

        composable<ZmanimMethodDetailsRoute> { backStack ->
            val route = backStack.toRoute<ZmanimMethodDetailsRoute>()
            ZmanimMethodDetailsScreen(
                method = ZmanimMethod.entries.firstOrNull { it.name == route.method },
                custom = route.method == ZmanimMethodDetailsRoute.CUSTOM,
            )
        }

        composable<CustomZmanimMethodRoute> {
            CustomMethodScreen(
                onOpenDetails = { navController.navigate(ZmanimMethodDetailsRoute(ZmanimMethodDetailsRoute.CUSTOM)) },
                onRegisterTopBarActions = onRegisterTopBarActions,
                onUnregisterTopBarActions = onUnregisterTopBarActions,
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                onChangeLocation = {
                    navController.navigate(LocationsSettingsRoute)
                },
                onSystemCalendars = {
                    navController.navigate(CalendarSelectionRoute)
                },
                onHalachicTimesSettings = {
                    navController.navigate(HalachicTimesSettingsRoute)
                },
                // Each method's details page (TASK-133.3)
                onZmanimMethodDetails = { method ->
                    navController.navigate(ZmanimMethodDetailsRoute(method.name))
                },
                onDeveloperSettings = {
                    navController.navigate(DeveloperSettingsRoute)
                },
                onAbout = {
                    navController.navigate(AboutRoute)
                },
                // The candle-lighting dialog's customs table (TASK-143)
                onCandleLightingCustoms = {
                    navController.navigate(CandleLightingCustomsRoute)
                },
                // The Custom zmanim method (TASK-134.2)
                onCustomZmanimMethod = {
                    navController.navigate(CustomZmanimMethodRoute)
                }
            )
        }

        composable<CandleLightingCustomsRoute> {
            CandleLightingCustomsScreen()
        }

        composable<HalachicTimesSettingsRoute> {
            HalachicTimesSettingsScreen()
        }

        composable<DeveloperSettingsRoute> {
            DeveloperSettingsScreen()
        }

        composable<AboutRoute> {
            AboutScreen()
        }

        composable<LocationsSettingsRoute> {
            LocationsSettingsScreen(
                onAddLocation = {
                    navController.navigate(CityPickerRoute)
                }
            )
        }

        composable<PersonalEventsRoute> {
            EventsScreen(
                onAddEvent = {
                    navController.navigate(AddEditEventRoute())
                },
                onEditEvent = { eventId ->
                    navController.navigate(
                        AddEditEventRoute(eventId = eventId)
                    )
                },
                onAddBirthday = {
                    navController.navigate(ContactBirthdayRoute())
                },
                onEditBirthday = { lookupKey ->
                    navController.navigate(
                        ContactBirthdayRoute(
                            contactLookupKey = lookupKey
                        )
                    )
                },
                onRegisterTopBarActions = onRegisterTopBarActions,
                onUnregisterTopBarActions = onUnregisterTopBarActions,
                onShowDay = navController::showDayInMonth
            )
        }

        composable<AddEditEventRoute> { backStack ->
            val route = backStack.toRoute<AddEditEventRoute>()
            AddEditEventScreen(
                eventId = route.eventId,
                prefillDay = route.prefillDay,
                prefillMonth = route.prefillMonth,
                prefillYear = route.prefillYear,
                onDone = {
                    navController.popBackStack()
                },
                onRegisterTopBarActions = onRegisterTopBarActions,
                onUnregisterTopBarActions = onUnregisterTopBarActions
            )
        }

        composable<CalendarSelectionRoute> {
            CalendarSelectionScreen()
        }

        composable<ContactBirthdayRoute> { backStack ->
            val route =
                backStack.toRoute<ContactBirthdayRoute>()
            ContactBirthdayScreen(
                contactLookupKey = route.contactLookupKey,
                onDone = {
                    navController.popBackStack()
                },
                onRegisterTopBarActions = onRegisterTopBarActions,
                onUnregisterTopBarActions = onUnregisterTopBarActions
            )
        }
    }
}

/** The event editor for a new event on [date], given as its Hebrew date. */
private fun NavHostController.addEventOn(date: LocalDate) {
    val hebrew = JewishDate(date)
    navigate(AddEditEventRoute(prefillDay = hebrew.jewishDayOfMonth, prefillMonth = hebrew.jewishMonth, prefillYear = hebrew.jewishYear))
}

/**
 * Back to the Month screen with [date] selected, its month shown and the day sheet (or the day
 * panel at ≥840dp) on it: the agenda's holidays and My events' "Show in calendar".
 */
private fun NavHostController.showDayInMonth(date: LocalDate) {
    // Month is the start destination, so it is always below the calling screen
    getBackStackEntry<CalendarRoute>().savedStateHandle[CALENDAR_SHOW_DAY] = date.toEpochDay()
    popBackStack<CalendarRoute>(inclusive = false)
}
