package ninja.doskey.app.levana

import ninja.doskey.app.levana.domain.model.CalendarContext
import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.IsraelMode
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.UserPreferences
import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.model.calendarAt

/** The Israel mode a test's `inIsrael` flag stands for. */
fun israelMode(inIsrael: Boolean): IsraelMode = if (inIsrael) IsraelMode.ISRAEL else IsraelMode.DIASPORA

/** A [CalendarContext] at [location], as the preferences with these settings resolve it. */
fun calendarContext(
    location: Location,
    inIsrael: Boolean = false,
    method: ZmanimMethod = ZmanimMethod.DEFAULT,
    candleLighting: CandleLightingSetting = CandleLightingSetting.LocalCustom,
): CalendarContext = UserPreferences(
    israelMode = israelMode(inIsrael),
    zmanimMethod = method,
    candleLighting = candleLighting,
).calendarAt(location)
