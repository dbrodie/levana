package ninja.doskey.app.levana.domain.candle

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location

/**
 * The minutes before sunset candles are lit at [location] under this setting (TASK-125.2): the
 * place's custom ([CandleLightingCustoms]) or the user's own number, which applies everywhere.
 */
fun CandleLightingSetting.minutesAt(location: Location): Int = when (this) {
    CandleLightingSetting.LocalCustom -> CandleLightingCustoms.minutesFor(location).minutes
    is CandleLightingSetting.Own -> minutes
}
