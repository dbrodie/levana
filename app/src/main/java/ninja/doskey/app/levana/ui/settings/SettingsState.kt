package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.MethodDefinition
import ninja.doskey.app.levana.domain.model.CandleLightingNotifyMode
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.SavedLocation
import ninja.doskey.app.levana.domain.model.ThemeMode
import ninja.doskey.app.levana.domain.model.YahrzeitRules
import java.time.LocalDate


data class SettingsState(
    /** Whether preferences have been read; until then the other fields are placeholders. */
    val loaded: Boolean = false,
    val currentLocationName: String = "",
    val currentLocationLatitude: Double = 0.0,
    /** Whether the current location is the device's location rather than the time-zone city. */
    val currentLocationIsFix: Boolean = false,
    val savedLocations: List<SavedLocation> = emptyList(),
    val activeLocationId: String? = null,
    val israelMode: IsraelMode = IsraelMode.DIASPORA,
    val showModernIsraeliHolidays: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val candleLighting: CandleLightingSetting = CandleLightingSetting.LocalCustom,
    val dynamicHolidayTheme: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val materialYou: Boolean = false,
    /** Whether the device offers Material You; its switch is hidden otherwise. */
    val materialYouSupported: Boolean = false,
    val showDeveloperSettings: Boolean = false,
    /** The device date when preferences were last read, for the override picker. */
    val deviceToday: LocalDate? = null,
    /** The device date while the developer override is on, otherwise null. */
    val overriddenDeviceDate: LocalDate? = null,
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
    val zmanimMethod: ZmanimMethod = ZmanimMethod.DEFAULT,
    /** The user's Custom method (TASK-134.2), kept when a preset is chosen; null until made. */
    val customZmanimMethod: MethodDefinition? = null,
    /** Whether the times follow [customZmanimMethod] rather than [zmanimMethod]. */
    val zmanimCustomSelected: Boolean = false,
    /** The selected city, whose lines Settings → Halachic times offers. */
    val zmanimCity: Location = Location.JERUSALEM,
    val yahrzeitRules: YahrzeitRules = YahrzeitRules()
) {
    /** The Custom method when the times follow it, else null. */
    val selectedCustomMethod: MethodDefinition? get() = customZmanimMethod?.takeIf { zmanimCustomSelected }
}
