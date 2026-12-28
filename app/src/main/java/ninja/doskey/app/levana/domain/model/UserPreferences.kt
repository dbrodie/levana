package ninja.doskey.app.levana.domain.model

import ninja.doskey.app.levana.domain.candle.SunsetBasis
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition

data class UserPreferences(
    /**
     * The device position: the last current-location fix, always in the device's current time
     * zone, or the device time zone's fallback city without one. Read it through
     * [ninja.doskey.app.levana.device.DeviceNow.position].
     */
    val currentLocation: Location = Location.JERUSALEM,
    /** Whether [currentLocation] is a real location fix rather than the zone's fallback city. */
    val currentLocationIsFix: Boolean = false,
    val savedLocations: List<SavedLocation> = emptyList(),
    val activeLocationId: String? = null,
    /** How many minutes before sunset candles are lit (TASK-125.2). */
    val candleLighting: CandleLightingSetting = CandleLightingSetting.LocalCustom,
    /**
     * The Israel / Diaspora setting, chosen in the walkthrough or Settings (TASK-126). Outside
     * the screens that edit it, read it through a [CalendarContext] ([deviceCalendar],
     * [displayCalendar]), whose `inIsrael` is the one resolved Israel mode (TASK-138).
     */
    val israelMode: IsraelMode = IsraelMode.DIASPORA,
    /**
     * The zmanim method every displayed halachic time follows (TASK-133). Reminders keep one
     * nightfall of their own ([ninja.doskey.app.levana.data.ZmanimRepository.getReminderNightfall]).
     * Outside the screens that edit it, read it through a [CalendarContext] (TASK-138).
     */
    val zmanimMethod: ZmanimMethod = ZmanimMethod.DEFAULT,
    /**
     * The user's Custom method (TASK-134.2), a copy of a preset with their changes; null until
     * they make one. Kept when they switch to a preset and back.
     */
    val customZmanimMethod: MethodDefinition? = null,
    /** Whether the times follow [customZmanimMethod] instead of [zmanimMethod]. */
    val zmanimCustomSelected: Boolean = false,
    val showModernIsraeliHolidays: Boolean = true,
    val calendarHebrewMode: Boolean = false,
    val dynamicHolidayTheme: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Material You: wallpaper colors, when the device supports them and no holiday theme applies. */
    val materialYou: Boolean = false,
    val selectedCalendarIds: Set<Long> = emptySet(),
    val showDeveloperSettings: Boolean = true,
    /**
     * TEST ONLY — the developer override: the fixed date the device acts as if it is on, null
     * when off. Applied solely by [ninja.doskey.app.levana.device.DeviceContext].
     */
    val devDateOverride: java.time.LocalDate? = null,
    val devForceHolidayTheme: String? = null,
    val notifyCandleLighting: Boolean = false,
    val candleLightingNotifyMode: CandleLightingNotifyMode = CandleLightingNotifyMode.MORNING,
    val candleLightingMorningTime: Int = 480,
    val candleLightingHoursBefore: Int = 2,
    val notifyHolidays: Boolean = false,
    val holidayNotifyDaysBefore: Int = 1,
    val notifyFasts: Boolean = false,
    val notifyPersonalEvents: Boolean = false,
    val notifyOmer: Boolean = false,
    val notifyOmerTzait: Boolean = true,
    val notifyOmerMorning: Boolean = false,
    val notifyOmerMorningTime: Int = 420,
    val selectedZmanim: Set<String> = setOf("Netz hachama", "Shkia", "Tzeit hakochavim"),
    val yahrzeitRules: YahrzeitRules = YahrzeitRules()
)

/**
 * The selected (display) city: the saved city chosen in the sidebar, or the current location
 * when none is. It is a display lens only — read it for the Zmanim screen, the day panel's
 * and the agenda's times and the city pickers, never for dates, notifications or Israel/Diaspora, which follow
 * the device ([ninja.doskey.app.levana.device.DeviceContext]).
 */
val UserPreferences.displayCity: Location
    get() = savedLocations.find { it.id == activeLocationId }?.location ?: currentLocation

/**
 * How candle-lighting minutes are chosen (TASK-125): the custom of the place being computed
 * ([ninja.doskey.app.levana.domain.candle.CandleLightingCustoms]), or the user's own number,
 * which then applies everywhere.
 */
sealed interface CandleLightingSetting {
    data object LocalCustom : CandleLightingSetting

    /**
     * A fixed number of [minutes] before the sunset of [basis] (TASK-132): sea level, or the
     * place's height ([ninja.doskey.app.levana.domain.candle.ruleAt]).
     */
    data class Own(val minutes: Int, val basis: SunsetBasis = SunsetBasis.SEA_LEVEL) : CandleLightingSetting

    companion object {
        /** The minutes the old single setting offered as its default, and the Diaspora custom. */
        const val LEGACY_DEFAULT_MINUTES = 18.0
    }
}

/** The Custom method when it is the one the times follow, else null (TASK-134.2). */
val UserPreferences.selectedCustomMethod: MethodDefinition?
    get() = customZmanimMethod.takeIf { zmanimCustomSelected }
