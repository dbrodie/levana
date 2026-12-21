package ninja.doskey.app.levana.ui

import android.content.Context
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.model.CandleLightingBasis

/**
 * What a candle-lighting time is based on, shown under the time on the Shabbat / Yom Tov card
 * and the agenda (TASK-125.3): "40 min before sunset", "At plag hamincha" or "After nightfall".
 */
fun candleLightingBasisText(context: Context, basis: CandleLightingBasis): String = when (basis) {
    is CandleLightingBasis.BeforeSunset -> context.getString(R.string.candle_basis_before_sunset, basis.minutes)
    CandleLightingBasis.AtPlag -> context.getString(R.string.candle_basis_at_plag)
    CandleLightingBasis.AfterNightfall -> context.getString(R.string.candle_basis_after_nightfall)
}
