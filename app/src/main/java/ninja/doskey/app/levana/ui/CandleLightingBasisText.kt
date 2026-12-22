package ninja.doskey.app.levana.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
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

/** The place a candle-lighting custom covers, as Settings lists it (TASK-132). */
@Composable
fun candleLightingCustomName(custom: CandleLightingCustom): String = stringResource(
    when (custom) {
        CandleLightingCustom.JERUSALEM -> R.string.candle_custom_jerusalem
        CandleLightingCustom.BEITAR_ILLIT -> R.string.candle_custom_beitar_illit
        CandleLightingCustom.BEIT_EL -> R.string.candle_custom_beit_el
        CandleLightingCustom.EMANUEL -> R.string.candle_custom_emanuel
        CandleLightingCustom.MERON -> R.string.candle_custom_meron
        CandleLightingCustom.TEL_ZION -> R.string.candle_custom_tel_zion
        CandleLightingCustom.PETACH_TIKVA -> R.string.candle_custom_petach_tikva
        CandleLightingCustom.HAIFA -> R.string.candle_custom_haifa
        CandleLightingCustom.KRAYOT -> R.string.candle_custom_krayot
        CandleLightingCustom.ZIKHRON_YAAKOV -> R.string.candle_custom_zikhron_yaakov
        CandleLightingCustom.SAFED -> R.string.candle_custom_safed
        CandleLightingCustom.TIBERIAS -> R.string.candle_custom_tiberias
        CandleLightingCustom.NAHARIYA -> R.string.candle_custom_nahariya
        CandleLightingCustom.KARMIEL -> R.string.candle_custom_karmiel
        CandleLightingCustom.MAALOT -> R.string.candle_custom_maalot
        CandleLightingCustom.MODIIN_ILLIT -> R.string.candle_custom_modiin_illit
        CandleLightingCustom.KIRYAT_YEARIM -> R.string.candle_custom_kiryat_yearim
        CandleLightingCustom.NETIVOT -> R.string.candle_custom_netivot
        CandleLightingCustom.OFAKIM -> R.string.candle_custom_ofakim
        CandleLightingCustom.TEL_AVIV -> R.string.candle_custom_tel_aviv
        CandleLightingCustom.BNEI_BRAK -> R.string.candle_custom_bnei_brak
        CandleLightingCustom.RAMAT_GAN -> R.string.candle_custom_ramat_gan
        CandleLightingCustom.GIVATAYIM -> R.string.candle_custom_givatayim
        CandleLightingCustom.ASHDOD -> R.string.candle_custom_ashdod
        CandleLightingCustom.ISRAEL -> R.string.candle_custom_israel
        CandleLightingCustom.DIASPORA -> R.string.candle_custom_diaspora
    }
)
