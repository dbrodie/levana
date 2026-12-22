package ninja.doskey.app.levana.domain.candle

import ninja.doskey.app.levana.domain.model.CandleLightingSetting
import ninja.doskey.app.levana.domain.model.Location

/**
 * How candle lighting is counted at a place (TASK-132): [minutes] before the sunset of [basis].
 * For [SunsetBasis.ELEVATION] the sunset is the one at [height] metres; a null [height] means no
 * height is known for the place, and the sea-level sunset is used ([sunsetHeight] 0).
 * [custom] is the place's custom when the rule is the local custom's, null for a fixed number.
 */
data class CandleLightingRule(
    val minutes: Int,
    val basis: SunsetBasis,
    val height: Int?,
    val custom: CandleLightingCustom?,
) {
    /** The height whose sunset candle lighting is counted from: 0 is the sea-level sunset. */
    val sunsetHeight: Int get() = if (basis == SunsetBasis.ELEVATION) height ?: 0 else 0
}

/**
 * The rule candles are lit by at [location] under this setting (TASK-125.2, TASK-132): the
 * place's custom ([CandleLightingCustoms]), or the user's own number, which applies everywhere
 * from the sunset they chose. A fixed number counted from elevation uses the place's custom's
 * height when its custom has one (Jerusalem's 786 m everywhere in Jerusalem), else the place's
 * bundled GeoNames height ([Location.placeHeight]). [Location.elevation] (a GPS fix's altitude)
 * is never used: it varies from fix to fix and can be below zero.
 */
fun CandleLightingSetting.ruleAt(location: Location): CandleLightingRule = when (this) {
    CandleLightingSetting.LocalCustom -> CandleLightingCustoms.customFor(location).let {
        CandleLightingRule(it.minutes, it.basis, it.height, it)
    }
    is CandleLightingSetting.Own -> CandleLightingRule(
        minutes = minutes,
        basis = basis,
        height = if (basis == SunsetBasis.ELEVATION) {
            CandleLightingCustoms.customFor(location).height ?: location.placeHeight
        } else null,
        custom = null,
    )
}
