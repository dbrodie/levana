package ninja.doskey.app.levana.data

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.device.localeChanges
import ninja.doskey.app.levana.device.systemTimeChanges
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.YahrzeitFirstYear
import ninja.doskey.app.levana.domain.model.YahrzeitLeapYearAdar
import ninja.doskey.app.levana.domain.model.YahrzeitMissingDay
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import ninja.doskey.app.levana.domain.model.SavedLocation
import ninja.doskey.app.levana.domain.model.ThemeMode
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.notifications.isHebrewLanguage
import ninja.doskey.app.levana.notifications.withAppLocale
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.zmanim.MethodDefinitionJson

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences",
    // The two Israel migrations are a chain: the legacy switch first, then Auto (or no value) is
    // saved as the zone's choice. The candle-lighting one reads and writes only its own keys, so
    // its place is free; it stays where TASK-125.2 appended it. The city heights (TASK-132) touch
    // only the saved cities, after the location migration. The zmanim method's (TASK-133.2) comes
    // first: it tells an upgrade from a new install by whether the store had anything at all, before
    // the Israel choice is saved into a new install's empty store
    produceMigrations = { context ->
        listOf(
            ZmanimMethodMigration, LocationModeMigration, IsraelModeMigration, IsraelModeChoiceMigration(), CandleLightingModeMigration,
            CityHeightMigration(CityRepository(context).let { cities -> { saved -> cities.heightOf(saved.location) } }),
        )
    }
)

class PreferencesRepository(
    private val context: Context,
    private val cityRepository: CityRepository,
    /** Re-reads the preferences, so the zone's fallback city follows a time-zone change. */
    systemTimeChanges: Flow<Unit> = systemTimeChanges(context),
    /** Re-reads the preferences, so the current location's name follows the app language. */
    localeChanges: Flow<Unit> = localeChanges(context),
    /**
     * Whether location permission is granted. Without it the stored fix is ignored and the
     * current location is the time-zone city, for every reader alike (TASK-57.34). Revoking the
     * permission restarts the app, and a grant is followed by a new fix, so both are re-read.
     */
    private val hasLocationPermission: () -> Boolean = { ninja.doskey.app.levana.data.hasLocationPermission(context) }
) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SAVED_LOCATIONS = stringPreferencesKey("saved_locations")
        val ACTIVE_LOCATION_ID = stringPreferencesKey("active_location_id")
        // Key name predates the always-on current location; kept so stored fixes survive.
        val CURRENT_LOCATION = stringPreferencesKey("gps_location")

        // The removed general Minhag selection stored "minhag". Older stores may still
        // contain it; it is deliberately left unread and in place (DataStore keeps unknown keys).
        val ISRAEL_MODE = stringPreferencesKey(ISRAEL_MODE_KEY)
        // The zmanim method's constant name (TASK-133); unset reads as ZmanimMethod.DEFAULT
        val ZMANIM_METHOD = stringPreferencesKey(ZMANIM_METHOD_KEY)
        // The Custom method as MethodDefinitionJson, and whether the times follow it (TASK-134.2)
        val ZMANIM_CUSTOM_METHOD = stringPreferencesKey("zmanim_custom_method")
        val ZMANIM_CUSTOM_SELECTED = booleanPreferencesKey("zmanim_custom_selected")
        // A new install whose method isn't chosen yet (ZmanimMethodMigration); saving one removes it
        val ZMANIM_METHOD_UNCHOSEN = booleanPreferencesKey(ZMANIM_METHOD_UNCHOSEN_KEY)
        val SHOW_MODERN_ISRAELI =
            booleanPreferencesKey("show_modern_israeli")
        val CALENDAR_HEBREW_MODE = booleanPreferencesKey("hebrew_primary")
        val DYNAMIC_HOLIDAY_THEME =
            booleanPreferencesKey("dynamic_holiday_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MATERIAL_YOU = booleanPreferencesKey("material_you")
        val SHOW_DEVELOPER_SETTINGS =
            booleanPreferencesKey("show_developer_settings")
        // Test only; see UserPreferences.devDateOverride
        val DEV_DATE_OVERRIDE = longPreferencesKey("dev_date_override")
        val DEV_FORCE_HOLIDAY_THEME =
            stringPreferencesKey("dev_force_holiday_theme")
        val SELECTED_CALENDAR_IDS =
            stringSetPreferencesKey("selected_calendar_ids")
        val NOTIFY_CANDLE_LIGHTING =
            booleanPreferencesKey("notify_candle_lighting")
        val CANDLE_LIGHTING_NOTIFY_MODE =
            stringPreferencesKey("candle_lighting_notify_mode")
        val CANDLE_LIGHTING_MORNING_TIME =
            intPreferencesKey("candle_lighting_morning_time")
        val CANDLE_LIGHTING_HOURS_BEFORE =
            intPreferencesKey("candle_lighting_hours_before")
        val NOTIFY_HOLIDAYS =
            booleanPreferencesKey("notify_holidays")
        val HOLIDAY_NOTIFY_DAYS_BEFORE =
            intPreferencesKey("holiday_notify_days_before")
        val NOTIFY_FASTS =
            booleanPreferencesKey("notify_fasts")
        val NOTIFY_PERSONAL_EVENTS =
            booleanPreferencesKey("notify_personal_events")
        val NOTIFY_OMER =
            booleanPreferencesKey("notify_omer")
        val NOTIFY_OMER_TZAIT =
            booleanPreferencesKey("notify_omer_tzait")
        val NOTIFY_OMER_MORNING =
            booleanPreferencesKey("notify_omer_morning")
        val NOTIFY_OMER_MORNING_TIME =
            intPreferencesKey("notify_omer_morning_time")
        val SELECTED_ZMANIM =
            stringSetPreferencesKey("selected_zmanim")
        val YAHRZEIT_LEAP_YEAR_ADAR =
            stringPreferencesKey("yahrzeit_leap_year_adar")
        val YAHRZEIT_FIRST_YEAR =
            stringPreferencesKey("yahrzeit_first_year")
        val YAHRZEIT_ADAR_I_30_NISAN_1 =
            booleanPreferencesKey("yahrzeit_adar_i_30_nisan_1")
        val YAHRZEIT_MISSING_DAY =
            stringPreferencesKey("yahrzeit_missing_day")

        // Internal update-checker state — NOT part of UserPreferences
        val LAST_NOTIFIED_UPDATE_VERSION =
            stringPreferencesKey("last_notified_update_version")

        // The time-zone mismatch last shown (TASK-46) — NOT part of UserPreferences
        val ZONE_MISMATCH_NOTICE = stringPreferencesKey("zone_mismatch_notice")

        // Walkthrough screen IDs already shown (TASK-43) — NOT part of UserPreferences
        val WALKTHROUGH_SEEN_IDS = stringSetPreferencesKey("walkthrough_seen_ids")
    }

    val preferences: Flow<UserPreferences> = combine(
        context.dataStore.data,
        merge(systemTimeChanges, localeChanges).onStart { emit(Unit) }
    ) { prefs, _ -> prefs }.map { prefs ->
        // City and country names in the app language, resolved on every read (TASK-57.17);
        // the stored cities keep their English names, coordinates and zones
        val appContext = context.withAppLocale()
        val hebrew = appContext.isHebrewLanguage()
        val locale = appContext.resources.configuration.locales[0]
        val savedLocations = decodeSavedLocations(prefs).map {
            it.copy(location = cityRepository.localize(it.location, hebrew, locale))
        }
        // A fix keeps only its place: it is always in the device's current zone, whatever zone
        // it was stored with, so a zone change re-zones it without waiting for a new fix
        val fix = decodeFix(prefs)?.takeIf { hasLocationPermission() }
            ?.let { it.copy(timezoneId = DeviceContext.realZone().id, name = currentLocationName(it)) }
        val currentLocation = fix ?: cityRepository.localize(
            cityRepository.defaultForTimeZone(DeviceContext.realZone(), DeviceContext.realClock().instant()),
            hebrew, locale
        )

        val activeLocationId = prefs[Keys.ACTIVE_LOCATION_ID]

        // Always stored after IsraelModeChoiceMigration; unset reads as the walkthrough's preselection
        val israelMode = parseIsraelMode(prefs[Keys.ISRAEL_MODE]) ?: IsraelMode.forZone(DeviceContext.realZone())

        UserPreferences(
            currentLocation = currentLocation,
            currentLocationIsFix = fix != null,
            savedLocations = savedLocations,
            activeLocationId = activeLocationId,
            candleLighting = prefs.candleLightingSetting(),
            israelMode = israelMode,
            zmanimMethod = ZmanimMethod.parse(prefs[Keys.ZMANIM_METHOD]),
            customZmanimMethod = MethodDefinitionJson.decodeOrNull(prefs[Keys.ZMANIM_CUSTOM_METHOD]),
            // An unreadable Custom method falls back to the preset it can't be
            zmanimCustomSelected = prefs[Keys.ZMANIM_CUSTOM_SELECTED] == true &&
                MethodDefinitionJson.decodeOrNull(prefs[Keys.ZMANIM_CUSTOM_METHOD]) != null,
            showModernIsraeliHolidays = prefs[Keys.SHOW_MODERN_ISRAELI] ?: true,
            calendarHebrewMode = prefs[Keys.CALENDAR_HEBREW_MODE] ?: false,
            dynamicHolidayTheme = prefs[Keys.DYNAMIC_HOLIDAY_THEME] ?: true,
            themeMode = parseThemeMode(prefs[Keys.THEME_MODE]),
            materialYou = prefs[Keys.MATERIAL_YOU] ?: false,
            selectedCalendarIds = prefs[Keys.SELECTED_CALENDAR_IDS]
                ?.mapNotNull { it.toLongOrNull() }?.toSet() ?: emptySet(),
            showDeveloperSettings = prefs[Keys.SHOW_DEVELOPER_SETTINGS] ?: true,
            devDateOverride = prefs[Keys.DEV_DATE_OVERRIDE]?.let { LocalDate.ofEpochDay(it) },
            devForceHolidayTheme = prefs[Keys.DEV_FORCE_HOLIDAY_THEME],
            notifyCandleLighting = prefs[Keys.NOTIFY_CANDLE_LIGHTING] ?: false,
            candleLightingNotifyMode = parseCandleLightingNotifyMode(prefs[Keys.CANDLE_LIGHTING_NOTIFY_MODE]),
            candleLightingMorningTime = prefs[Keys.CANDLE_LIGHTING_MORNING_TIME] ?: 480,
            candleLightingHoursBefore = prefs[Keys.CANDLE_LIGHTING_HOURS_BEFORE] ?: 2,
            notifyHolidays = prefs[Keys.NOTIFY_HOLIDAYS] ?: false,
            holidayNotifyDaysBefore = prefs[Keys.HOLIDAY_NOTIFY_DAYS_BEFORE] ?: 1,
            notifyFasts = prefs[Keys.NOTIFY_FASTS] ?: false,
            notifyPersonalEvents = prefs[Keys.NOTIFY_PERSONAL_EVENTS] ?: false,
            notifyOmer = prefs[Keys.NOTIFY_OMER] ?: false,
            notifyOmerTzait = prefs[Keys.NOTIFY_OMER_TZAIT] ?: true,
            notifyOmerMorning = prefs[Keys.NOTIFY_OMER_MORNING] ?: false,
            notifyOmerMorningTime = prefs[Keys.NOTIFY_OMER_MORNING_TIME] ?: 420,
            selectedZmanim = parseSelectedZmanim(prefs[Keys.SELECTED_ZMANIM]),
            yahrzeitRules = parseYahrzeitRules(
                prefs[Keys.YAHRZEIT_LEAP_YEAR_ADAR],
                prefs[Keys.YAHRZEIT_FIRST_YEAR],
                prefs[Keys.YAHRZEIT_ADAR_I_30_NISAN_1],
                prefs[Keys.YAHRZEIT_MISSING_DAY]
            )
        )
    }

    /** The fix's name in the app language now, so it is resolved on every read (TASK-44). */
    private fun currentLocationName(fix: Location): String {
        val localized = context.withAppLocale()
        return currentLocationName(
            fix.localizedNames,
            fix.name,
            hebrewUi = localized.isHebrewLanguage(),
            fallback = localized.getString(R.string.current_location_fallback)
        )
    }

    suspend fun yahrzeitRules(): YahrzeitRules = preferences.first().yahrzeitRules

    suspend fun saveYahrzeitLeapYearAdar(value: YahrzeitLeapYearAdar) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YAHRZEIT_LEAP_YEAR_ADAR] = value.name
        }
    }

    suspend fun saveYahrzeitFirstYear(value: YahrzeitFirstYear) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YAHRZEIT_FIRST_YEAR] = value.name
        }
    }

    suspend fun saveYahrzeitMissingDay(value: YahrzeitMissingDay) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YAHRZEIT_MISSING_DAY] = value.name
        }
    }

    suspend fun saveYahrzeitAdarI30AlsoNisan1(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YAHRZEIT_ADAR_I_30_NISAN_1] = enabled
        }
    }

    private fun decodeFix(prefs: Preferences): Location? =
        prefs[Keys.CURRENT_LOCATION]?.let { runCatching { json.decodeFromString<Location>(it) }.getOrNull() }

    private fun decodeSavedLocations(prefs: Preferences): List<SavedLocation> =
        prefs[Keys.SAVED_LOCATIONS]?.let {
            runCatching { json.decodeFromString<List<SavedLocation>>(it) }.getOrDefault(emptyList())
        } ?: emptyList()

    /** Saves [location]. It is not selected: the city is chosen only in the sidebar. */
    suspend fun addSavedLocation(location: Location) {
        val newEntry = SavedLocation(id = UUID.randomUUID().toString(), location = location)
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_LOCATIONS] = json.encodeToString(decodeSavedLocations(prefs) + newEntry)
        }
    }

    /** Removes a saved location; if it was active, the current location takes over. */
    suspend fun removeSavedLocation(id: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_LOCATIONS] =
                json.encodeToString(decodeSavedLocations(prefs).filter { it.id != id })
            if (prefs[Keys.ACTIVE_LOCATION_ID] == id) {
                prefs.remove(Keys.ACTIVE_LOCATION_ID)
            }
        }
    }

    /** Selects a saved location by [id], or the current location when [id] is null. */
    suspend fun setActiveLocation(id: String?) {
        context.dataStore.edit { prefs ->
            if (id != null) {
                prefs[Keys.ACTIVE_LOCATION_ID] = id
            } else {
                prefs.remove(Keys.ACTIVE_LOCATION_ID)
            }
        }
    }

    /** Stores a fix, unless it is within 500 m of the stored one with the same names (jitter). */
    suspend fun updateCurrentLocation(location: Location) {
        context.dataStore.edit { prefs ->
            val stored = decodeFix(prefs)
            val meters = FloatArray(1)
            stored?.run { android.location.Location.distanceBetween(latitude, longitude, location.latitude, location.longitude, meters) }
            // Writing nothing leaves DataStore silent: no fast-notice, alarm or widget refresh follows
            if (stored == null || meters[0] >= 500 || stored.name != location.name || stored.localizedNames != location.localizedNames) {
                prefs[Keys.CURRENT_LOCATION] = json.encodeToString(location)
            }
        }
    }

    suspend fun saveCandleLightingSetting(setting: CandleLightingSetting) {
        context.dataStore.edit { it.setCandleLightingSetting(setting) }
    }

    /** Chooses a preset; a Custom method is kept, unselected, for choosing it again. */
    suspend fun saveZmanimMethod(method: ZmanimMethod) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ZMANIM_METHOD] = method.name
            prefs.remove(Keys.ZMANIM_METHOD_UNCHOSEN)
            prefs[Keys.ZMANIM_CUSTOM_SELECTED] = false
        }
    }

    /**
     * Stores [definition] as the user's Custom method (TASK-134.2) and, with [select], makes the
     * times follow it.
     */
    suspend fun saveCustomZmanimMethod(definition: MethodDefinition, select: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ZMANIM_CUSTOM_METHOD] = MethodDefinitionJson.encode(definition)
            if (select) {
                prefs[Keys.ZMANIM_CUSTOM_SELECTED] = true
                prefs.remove(Keys.ZMANIM_METHOD_UNCHOSEN)
            }
        }
    }

    /** Makes the times follow the stored Custom method again; nothing when there is none. */
    suspend fun selectCustomZmanimMethod() {
        context.dataStore.edit { prefs ->
            if (MethodDefinitionJson.decodeOrNull(prefs[Keys.ZMANIM_CUSTOM_METHOD]) != null) {
                prefs[Keys.ZMANIM_CUSTOM_SELECTED] = true
                prefs.remove(Keys.ZMANIM_METHOD_UNCHOSEN)
            }
        }
    }

    /**
     * The stored zmanim method, or null on a new install that hasn't chosen one yet: the
     * walkthrough then preselects by the Israel / Diaspora choice (TASK-133.2). The times use
     * [ZmanimMethod.DEFAULT] until then ([UserPreferences.zmanimMethod]).
     */
    suspend fun storedZmanimMethod(): ZmanimMethod? {
        val prefs = context.dataStore.data.first()
        return prefs[Keys.ZMANIM_METHOD]?.let(ZmanimMethod::parse)
    }

    suspend fun saveIsraelMode(mode: IsraelMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ISRAEL_MODE] = mode.name
        }
    }

    suspend fun saveShowModernIsraeliHolidays(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_MODERN_ISRAELI] = show
        }
    }

    suspend fun saveCalendarHebrewMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CALENDAR_HEBREW_MODE] = enabled
        }
    }

    suspend fun saveDynamicHolidayTheme(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_HOLIDAY_THEME] = enabled
        }
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveMaterialYou(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MATERIAL_YOU] = enabled
        }
    }

    suspend fun saveShowDeveloperSettings(show: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_DEVELOPER_SETTINGS] = show
        }
    }

    /** Test only: the developer override's fixed date; null turns it off. */
    suspend fun saveDevDateOverride(date: LocalDate?) {
        context.dataStore.edit { prefs ->
            if (date != null) {
                prefs[Keys.DEV_DATE_OVERRIDE] = date.toEpochDay()
            } else {
                prefs.remove(Keys.DEV_DATE_OVERRIDE)
            }
        }
    }

    suspend fun saveDevForceHolidayTheme(theme: String?) {
        context.dataStore.edit { prefs ->
            if (theme != null) {
                prefs[Keys.DEV_FORCE_HOLIDAY_THEME] = theme
            } else {
                prefs.remove(Keys.DEV_FORCE_HOLIDAY_THEME)
            }
        }
    }

    suspend fun saveSelectedCalendarIds(ids: Set<Long>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_CALENDAR_IDS] =
                ids.map { it.toString() }.toSet()
        }
    }

    suspend fun saveNotifyCandleLighting(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_CANDLE_LIGHTING] = enabled
        }
    }

    suspend fun saveCandleLightingNotifyMode(mode: CandleLightingNotifyMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CANDLE_LIGHTING_NOTIFY_MODE] = mode.stored
        }
    }

    suspend fun saveCandleLightingMorningTime(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CANDLE_LIGHTING_MORNING_TIME] = minutes
        }
    }

    suspend fun saveCandleLightingHoursBefore(hours: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CANDLE_LIGHTING_HOURS_BEFORE] = hours
        }
    }

    suspend fun saveNotifyHolidays(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_HOLIDAYS] = enabled
        }
    }

    suspend fun saveHolidayNotifyDaysBefore(days: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOLIDAY_NOTIFY_DAYS_BEFORE] = days
        }
    }

    suspend fun saveNotifyFasts(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_FASTS] = enabled
        }
    }

    suspend fun saveNotifyPersonalEvents(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_PERSONAL_EVENTS] = enabled
        }
    }

    suspend fun saveNotifyOmer(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_OMER] = enabled
        }
    }

    suspend fun saveNotifyOmerTzait(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_OMER_TZAIT] = enabled
        }
    }

    suspend fun saveNotifyOmerMorning(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_OMER_MORNING] = enabled
        }
    }

    suspend fun saveNotifyOmerMorningTime(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFY_OMER_MORNING_TIME] = minutes
        }
    }

    /**
     * Selects a zman line by the first of its [keys], or unselects it by all of them, editing the
     * stored set so quick toggles never overwrite each other.
     */
    suspend fun toggleSelectedZman(keys: Set<String>, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = parseSelectedZmanim(prefs[Keys.SELECTED_ZMANIM])
            prefs[Keys.SELECTED_ZMANIM] = if (enabled) current + keys.first() else current - keys
        }
    }

    suspend fun getLastNotifiedUpdateVersion(): String? {
        return context.dataStore.data.first()[Keys.LAST_NOTIFIED_UPDATE_VERSION]
    }

    suspend fun setLastNotifiedUpdateVersion(version: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] = version
        }
    }

    /** The key of the time-zone mismatch last shown, see [ninja.doskey.app.levana.device.zoneMismatchKey]. */
    suspend fun getZoneMismatchNotice(): String? =
        context.dataStore.data.first()[Keys.ZONE_MISMATCH_NOTICE]

    /** Records the mismatch shown, or null once there is none, so a new one shows again. */
    suspend fun setZoneMismatchNotice(key: String?) {
        context.dataStore.edit { prefs ->
            if (key != null) prefs[Keys.ZONE_MISMATCH_NOTICE] = key
            else prefs.remove(Keys.ZONE_MISMATCH_NOTICE)
        }
    }

    /** The walkthrough screen IDs the user has seen; IDs of removed screens are kept. */
    val walkthroughSeenIds: Flow<Set<String>> =
        context.dataStore.data.map { it[Keys.WALKTHROUGH_SEEN_IDS].orEmpty() }

    suspend fun markWalkthroughSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.dataStore.edit { prefs ->
            prefs[Keys.WALKTHROUGH_SEEN_IDS] = prefs[Keys.WALKTHROUGH_SEEN_IDS].orEmpty() + ids
        }
    }

    /** Developer settings: every walkthrough screen shows again on the next launch. */
    suspend fun resetWalkthroughSeen() {
        context.dataStore.edit { it.remove(Keys.WALKTHROUGH_SEEN_IDS) }
    }
}

/**
 * Replaces the old `location_mode` key ({"type":"gps"} or {"type":"saved","id":…}) with
 * `active_location_id`. GPS mode maps to "no id", i.e. the current location.
 */
internal object LocationModeMigration : DataMigration<Preferences> {
    private val LOCATION_MODE = stringPreferencesKey("location_mode")
    private val ACTIVE_LOCATION_ID = stringPreferencesKey("active_location_id")

    override suspend fun shouldMigrate(currentData: Preferences) = LOCATION_MODE in currentData

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        val mode = runCatching {
            Json.parseToJsonElement(prefs[LOCATION_MODE]!!).jsonObject
        }.getOrNull()
        if (mode?.get("type")?.jsonPrimitive?.content == "saved") {
            mode["id"]?.jsonPrimitive?.content?.let { prefs[ACTIVE_LOCATION_ID] = it }
        }
        prefs.remove(LOCATION_MODE)
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}

private const val ISRAEL_MODE_KEY = "israel_mode"
private const val ZMANIM_METHOD_KEY = "zmanim_method"
private const val ZMANIM_METHOD_UNCHOSEN_KEY = "zmanim_method_unchosen"

/**
 * TASK-133.2: the zmanim method becomes the user's choice. Runs once, while no method is stored
 * and no new-install marker either. A store that already holds anything is an existing user's:
 * they keep Eretz Yisrael – Ashkenaz, the method the times used since TASK-133.1, now stored, so
 * the walkthrough's new method step preselects it. An empty store is a new install: it gets only
 * the marker, so a later launch before the choice isn't mistaken for an upgrade, and the
 * walkthrough preselects by the Israel / Diaspora choice. Nothing else is touched.
 */
internal object ZmanimMethodMigration : DataMigration<Preferences> {
    private val method = stringPreferencesKey(ZMANIM_METHOD_KEY)
    private val unchosen = booleanPreferencesKey(ZMANIM_METHOD_UNCHOSEN_KEY)

    override suspend fun shouldMigrate(currentData: Preferences) =
        method !in currentData && unchosen !in currentData

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        if (currentData.asMap().isEmpty()) prefs[unchosen] = true
        else prefs[method] = ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ.name
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}

/**
 * Replaces the old "In Israel" switch (`is_in_israel`, made manual for good by
 * `is_in_israel_manual`) with the Israel / Diaspora setting: a manual choice is kept as Israel
 * or Diaspora; everyone else is left unset, which [IsraelModeChoiceMigration] then decides.
 */
internal object IsraelModeMigration : DataMigration<Preferences> {
    private val inIsrael = booleanPreferencesKey("is_in_israel")
    private val manual = booleanPreferencesKey("is_in_israel_manual")
    private val mode = stringPreferencesKey(ISRAEL_MODE_KEY)

    override suspend fun shouldMigrate(currentData: Preferences) =
        inIsrael in currentData || manual in currentData

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        if (prefs[manual] == true && mode !in prefs) {
            prefs[mode] = if (prefs[inIsrael] == true) IsraelMode.ISRAEL.name else IsraelMode.DIASPORA.name
        }
        prefs.remove(inIsrael)
        prefs.remove(manual)
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}

/**
 * TASK-126: Auto-detect is gone. A user on Auto (`israel_mode` = "AUTO"), or with no value at
 * all (a new install, or the legacy switch never set by hand), gets what Auto resolved to on
 * this device at migration time, saved once: nothing changes on the day of the upgrade, and no
 * later time-zone change moves it. An explicit Israel or Diaspora is kept. Runs after
 * [IsraelModeMigration], so the legacy switch also ends in one of the two values.
 */
internal class IsraelModeChoiceMigration(
    private val deviceZone: () -> ZoneId = DeviceContext::realZone,
) : DataMigration<Preferences> {
    private val mode = stringPreferencesKey(ISRAEL_MODE_KEY)

    override suspend fun shouldMigrate(currentData: Preferences) = parseIsraelMode(currentData[mode]) == null

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        prefs[mode] = IsraelMode.forZone(deviceZone()).name
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() = Unit
}

/** The stored Israel / Diaspora setting; null when unset or the retired "AUTO". */
internal fun parseIsraelMode(value: String?): IsraelMode? = IsraelMode.entries.firstOrNull { it.name == value }

/**
 * Saved zman keys, with renamed zmanim mapped to their current names. Candle lighting and
 * Havdalah are no longer selectable (the day card shows them, TASK-57.2), so they are dropped.
 */
internal fun parseSelectedZmanim(saved: Set<String>?): Set<String> =
    saved?.mapTo(mutableSetOf()) { ZmanimRepository.RENAMED_ZMAN_KEYS[it] ?: it }
        ?.apply { removeAll(ZmanimRepository.DAY_CARD_TIMES) }
        ?: setOf("Netz hachama", "Shkia", "Tzeit hakochavim")

/** The stored theme mode; a missing or unrecognised value follows the system. */
internal fun parseThemeMode(value: String?): ThemeMode =
    ThemeMode.entries.firstOrNull { it.name == value } ?: ThemeMode.SYSTEM

/** The stored candle-lighting reminder mode; a missing or unrecognised value is the morning one. */
internal fun parseCandleLightingNotifyMode(value: String?): CandleLightingNotifyMode =
    CandleLightingNotifyMode.entries.firstOrNull { it.stored == value } ?: CandleLightingNotifyMode.MORNING

/** Stored yahrzeit settings; missing or unrecognised values fall back to the defaults. */
internal fun parseYahrzeitRules(
    leapYearAdar: String?,
    firstYear: String?,
    adarI30AlsoNisan1: Boolean?,
    missingDay: String? = null
): YahrzeitRules {
    val defaults = YahrzeitRules()
    return YahrzeitRules(
        leapYearAdar = YahrzeitLeapYearAdar.entries.firstOrNull { it.name == leapYearAdar }
            ?: defaults.leapYearAdar,
        firstYear = YahrzeitFirstYear.entries.firstOrNull { it.name == firstYear }
            ?: defaults.firstYear,
        adarI30AlsoNisan1 = adarI30AlsoNisan1 ?: defaults.adarI30AlsoNisan1,
        missingDay = YahrzeitMissingDay.entries.firstOrNull { it.name == missingDay }
            ?: defaults.missingDay
    )
}
