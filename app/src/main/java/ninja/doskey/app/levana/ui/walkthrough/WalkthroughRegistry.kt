package ninja.doskey.app.levana.ui.walkthrough

import ninja.doskey.app.levana.R

/**
 * Every walkthrough screen, in the order shown. A major feature adds its screen here (see
 * specs/ARCHITECTURE_SPEC.md, "Feature walkthrough"); a new ID is shown once to everyone who
 * has not seen it, new installs and existing users alike. Never rename or reuse an ID.
 *
 * TASK-57.20 merged eleven screens into eight. The merged ones have new IDs and list the
 * retired IDs they replace, so whoever saw those isn't shown them again. Retired IDs, never to
 * be reused: days-shabbat-holidays, agenda, reminders, device-calendars, widgets, appearance.
 */
object WalkthroughRegistry {

    val screens: List<FeatureScreen> = listOf(
        // The language first, so the rest reads in it (TASK-57.20)
        FeatureScreen(
            id = "welcome-hebrew-calendar",
            title = R.string.walkthrough_welcome_title,
            body = R.string.walkthrough_welcome_body,
            asksLanguage = true,
            illustration = { WelcomeIllustration() },
        ),
        FeatureScreen(
            id = "zmanim-location",
            title = R.string.walkthrough_location_title,
            body = R.string.walkthrough_location_body,
            permissions = listOf(WalkthroughPermission.LOCATION),
            illustration = { actions -> LocationIllustration(onAddCity = actions.onAddCity) },
        ),
        // Its own screen: the location screen already has its permission ask and Add city
        FeatureScreen(
            id = "israel-diaspora",
            title = R.string.walkthrough_holidays_title,
            body = R.string.walkthrough_holidays_body,
            asksIsraelMode = true,
            illustration = { actions -> HolidaysIllustration(actions.israelMode) },
        ),
        // After Israel / Diaspora, whose choice a new install's preselection follows (TASK-133.2)
        FeatureScreen(
            id = "zmanim-method",
            title = R.string.walkthrough_method_title,
            body = R.string.walkthrough_method_body,
            asksZmanimMethod = true,
            illustration = { actions -> ZmanimMethodIllustration(actions.zmanimMethod) },
        ),
        FeatureScreen(
            id = "calendar",
            title = R.string.walkthrough_days_title,
            body = R.string.walkthrough_days_body,
            replaces = setOf("days-shabbat-holidays", "agenda"),
            illustration = { CalendarIllustration() },
        ),
        FeatureScreen(
            id = "personal-events",
            title = R.string.walkthrough_events_title,
            body = R.string.walkthrough_events_body,
            permissions = listOf(WalkthroughPermission.CONTACTS),
            illustration = { EventsIllustration() },
        ),
        FeatureScreen(
            id = "reminders-device-calendars",
            title = R.string.walkthrough_reminders_title,
            body = R.string.walkthrough_reminders_body,
            permissions = listOf(WalkthroughPermission.NOTIFICATIONS, WalkthroughPermission.CALENDAR),
            replaces = setOf("reminders", "device-calendars"),
            illustration = { RemindersIllustration() },
        ),
        FeatureScreen(
            id = "widgets-appearance",
            title = R.string.walkthrough_appearance_title,
            body = R.string.walkthrough_appearance_body,
            replaces = setOf("widgets", "appearance"),
            illustration = { WidgetsIllustration() },
        ),
    )
}

/** Which screens a run shows. Pure, so the seen/unseen rules are unit-tested. */
object WalkthroughSelection {

    /**
     * The screens shown when the app opens: the available ones not yet seen
     * ([FeatureScreen.isSeenIn]), in registry order. None when the app was opened by a deep link (a notification, widget or tile tap);
     * they wait for the next normal launch.
     */
    fun onLaunch(
        registry: List<FeatureScreen>,
        seenIds: Set<String>,
        deepLink: Boolean,
        isAvailable: (FeatureScreen) -> Boolean,
    ): List<FeatureScreen> =
        if (deepLink) emptyList() else registry.filter { !it.isSeenIn(seenIds) && isAvailable(it) }

    /** "Show walkthrough again": every available screen, whatever has been seen. */
    fun replay(registry: List<FeatureScreen>, isAvailable: (FeatureScreen) -> Boolean): List<FeatureScreen> =
        registry.filter(isAvailable)
}
