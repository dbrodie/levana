package ninja.doskey.app.levana.ui.settings

import ninja.doskey.app.levana.domain.zmanim.CustomMethod
import ninja.doskey.app.levana.domain.zmanim.PlaceKind
import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ninja.doskey.app.levana.data.PreferencesRepository
import ninja.doskey.app.levana.device.DeviceContext
import ninja.doskey.app.levana.domain.model.displayCity
import ninja.doskey.app.levana.ui.theme.supportsMaterialYou
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val deviceContext: DeviceContext,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        val localeManager = context.getSystemService(LocaleManager::class.java)
        val currentLocales = localeManager.applicationLocales
        val initialLanguage = if (!currentLocales.isEmpty &&
            currentLocales[0]?.language.let { it == "iw" || it == "he" }
        ) {
            AppLanguage.HEBREW
        } else {
            AppLanguage.SYSTEM
        }
        _state.value = _state.value.copy(appLanguage = initialLanguage, materialYouSupported = supportsMaterialYou)
        observePreferences()
    }

    fun onIntent(intent: SettingsIntent) {
        viewModelScope.launch {
            when (intent) {
                is SettingsIntent.SetIsraelMode ->
                    preferencesRepository.saveIsraelMode(intent.mode)
                is SettingsIntent.SetShowModernIsraeli ->
                    preferencesRepository.saveShowModernIsraeliHolidays(intent.show)
                is SettingsIntent.SetAppLanguage -> {
                    val localeManager = context.getSystemService(LocaleManager::class.java)
                    if (intent.language == AppLanguage.HEBREW) {
                        localeManager.applicationLocales =
                            LocaleList.forLanguageTags("iw")
                    } else {
                        localeManager.applicationLocales =
                            LocaleList.getEmptyLocaleList()
                    }
                    _state.value = _state.value.copy(appLanguage = intent.language)
                }
                is SettingsIntent.SetCandleLighting ->
                    preferencesRepository.saveCandleLightingSetting(intent.setting)
                is SettingsIntent.SetDynamicHolidayTheme ->
                    preferencesRepository.saveDynamicHolidayTheme(intent.enabled)
                is SettingsIntent.SetThemeMode ->
                    preferencesRepository.saveThemeMode(intent.mode)
                is SettingsIntent.SetMaterialYou ->
                    preferencesRepository.saveMaterialYou(intent.enabled)
                is SettingsIntent.SetDevDateOverride ->
                    preferencesRepository.saveDevDateOverride(intent.date)
                is SettingsIntent.SetDevForceHolidayTheme ->
                    preferencesRepository.saveDevForceHolidayTheme(intent.theme)
                is SettingsIntent.SetNotifyCandleLighting ->
                    preferencesRepository.saveNotifyCandleLighting(intent.enabled)
                is SettingsIntent.SetCandleLightingNotifyMode ->
                    preferencesRepository.saveCandleLightingNotifyMode(intent.mode)
                is SettingsIntent.SetCandleLightingMorningTime ->
                    preferencesRepository.saveCandleLightingMorningTime(intent.minutes)
                is SettingsIntent.SetCandleLightingHoursBefore ->
                    preferencesRepository.saveCandleLightingHoursBefore(intent.hours)
                is SettingsIntent.SetNotifyHolidays ->
                    preferencesRepository.saveNotifyHolidays(intent.enabled)
                is SettingsIntent.SetHolidayNotifyDaysBefore ->
                    preferencesRepository.saveHolidayNotifyDaysBefore(intent.days)
                is SettingsIntent.SetNotifyFasts ->
                    preferencesRepository.saveNotifyFasts(intent.enabled)
                is SettingsIntent.SetNotifyPersonalEvents ->
                    preferencesRepository.saveNotifyPersonalEvents(intent.enabled)
                is SettingsIntent.SetNotifyOmer ->
                    preferencesRepository.saveNotifyOmer(intent.enabled)
                is SettingsIntent.SetNotifyOmerTzait ->
                    preferencesRepository.saveNotifyOmerTzait(intent.enabled)
                is SettingsIntent.SetNotifyOmerMorning ->
                    preferencesRepository.saveNotifyOmerMorning(intent.enabled)
                is SettingsIntent.SetNotifyOmerMorningTime ->
                    preferencesRepository.saveNotifyOmerMorningTime(intent.minutes)
                is SettingsIntent.SetYahrzeitLeapYearAdar ->
                    preferencesRepository.saveYahrzeitLeapYearAdar(intent.value)
                is SettingsIntent.SetYahrzeitFirstYear ->
                    preferencesRepository.saveYahrzeitFirstYear(intent.value)
                is SettingsIntent.SetYahrzeitAdarI30AlsoNisan1 ->
                    preferencesRepository.saveYahrzeitAdarI30AlsoNisan1(intent.enabled)
                is SettingsIntent.SetYahrzeitMissingDay ->
                    preferencesRepository.saveYahrzeitMissingDay(intent.value)
                is SettingsIntent.ToggleZman ->
                    preferencesRepository.toggleSelectedZman(intent.keys, intent.enabled)
                is SettingsIntent.SetZmanimMethod ->
                    preferencesRepository.saveZmanimMethod(intent.method)
                SettingsIntent.SelectCustomZmanimMethod ->
                    preferencesRepository.selectCustomZmanimMethod()
                is SettingsIntent.StartCustomZmanimMethod -> preferencesRepository.saveCustomZmanimMethod(
                    CustomMethod.copyOf(intent.preset, PlaceKind.of(_state.value.zmanimCity)),
                    select = true,
                )
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val device = deviceContext.now(prefs)
                _state.value = _state.value.copy(
                    loaded = true,
                    currentLocationName = prefs.currentLocation.name,
                    currentLocationLatitude = prefs.currentLocation.latitude,
                    currentLocationIsFix = prefs.currentLocationIsFix,
                    savedLocations = prefs.savedLocations,
                    activeLocationId = prefs.activeLocationId,
                    israelMode = prefs.israelMode,
                    showModernIsraeliHolidays = prefs.showModernIsraeliHolidays,
                    candleLighting = prefs.candleLighting,
                    dynamicHolidayTheme = prefs.dynamicHolidayTheme,
                    themeMode = prefs.themeMode,
                    materialYou = prefs.materialYou,
                    showDeveloperSettings = prefs.showDeveloperSettings,
                    deviceToday = device.today,
                    overriddenDeviceDate = prefs.devDateOverride,
                    devForceHolidayTheme = prefs.devForceHolidayTheme,
                    notifyCandleLighting = prefs.notifyCandleLighting,
                    candleLightingNotifyMode = prefs.candleLightingNotifyMode,
                    candleLightingMorningTime = prefs.candleLightingMorningTime,
                    candleLightingHoursBefore = prefs.candleLightingHoursBefore,
                    notifyHolidays = prefs.notifyHolidays,
                    holidayNotifyDaysBefore = prefs.holidayNotifyDaysBefore,
                    notifyFasts = prefs.notifyFasts,
                    notifyPersonalEvents = prefs.notifyPersonalEvents,
                    notifyOmer = prefs.notifyOmer,
                    notifyOmerTzait = prefs.notifyOmerTzait,
                    notifyOmerMorning = prefs.notifyOmerMorning,
                    notifyOmerMorningTime = prefs.notifyOmerMorningTime,
                    selectedZmanim = prefs.selectedZmanim,
                    zmanimMethod = prefs.zmanimMethod,
                    customZmanimMethod = prefs.customZmanimMethod,
                    zmanimCustomSelected = prefs.zmanimCustomSelected,
                    zmanimCity = prefs.displayCity,
                    yahrzeitRules = prefs.yahrzeitRules
                )
            }
        }
    }
}
