package ninja.doskey.app.levana.data

import androidx.annotation.StringRes
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR_72
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.ALOT_HASHACHAR_90
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CHATZOT
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.CHATZOT_HALAYLAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.FAST_ENDS_LECHUMRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.FAST_ENDS_RABBEINU_TAM
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_GEDOLAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MINCHA_KETANAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR_BEDIEVED
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.MISHEYAKIR_LECHATCHILA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.NIGHTFALL
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.NIGHTFALL_LECHUMRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.PLAG_HAMINCHA_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.RABBEINU_TAM
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_BAAL_HATANYA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_SHEMA_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_BAAL_HATANYA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_GRA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SOF_ZMAN_TEFILLAH_MGA
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNRISE
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNRISE_SEA_LEVEL
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNSET
import ninja.doskey.app.levana.data.ZmanimRepository.Companion.SUNSET_FROM_HEIGHT
import ninja.doskey.app.levana.domain.model.ZmanName

/**
 * What a time is for, in a sentence or two, for the method details page (TASK-133.3). It is
 * the same in every method that shows the row; how each method computes it is the engine's
 * ([ZmanimMethodCalendar]). Every row a method shows needs one: an unknown name fails, so a new
 * row can't reach the page without it.
 */
@StringRes
internal fun purposeOf(name: ZmanName): Int = when (name) {
    ALOT_HASHACHAR -> R.string.method_purpose_alot
    ALOT_HASHACHAR_90 -> R.string.method_purpose_alot_90
    ALOT_HASHACHAR_72 -> R.string.method_purpose_alot_72
    MISHEYAKIR -> R.string.method_purpose_misheyakir
    MISHEYAKIR_LECHATCHILA -> R.string.method_purpose_misheyakir_lechatchila
    MISHEYAKIR_BEDIEVED -> R.string.method_purpose_misheyakir_bedieved
    SUNRISE -> R.string.method_purpose_sunrise
    SUNRISE_SEA_LEVEL -> R.string.method_purpose_sunrise_sea_level
    SOF_ZMAN_SHEMA_MGA -> R.string.method_purpose_shema_mga
    SOF_ZMAN_SHEMA_GRA -> R.string.method_purpose_shema_gra
    SOF_ZMAN_SHEMA_BAAL_HATANYA -> R.string.method_purpose_shema_baal_hatanya
    SOF_ZMAN_TEFILLAH_MGA -> R.string.method_purpose_tefillah_mga
    SOF_ZMAN_TEFILLAH_GRA -> R.string.method_purpose_tefillah_gra
    SOF_ZMAN_TEFILLAH_BAAL_HATANYA -> R.string.method_purpose_tefillah_baal_hatanya
    CHATZOT -> R.string.method_purpose_chatzot
    MINCHA_GEDOLAH -> R.string.method_purpose_mincha_gedolah
    MINCHA_GEDOLAH_MGA -> R.string.method_purpose_mincha_gedolah_mga
    MINCHA_GEDOLAH_GRA -> R.string.method_purpose_mincha_gedolah_gra
    MINCHA_KETANAH -> R.string.method_purpose_mincha_ketanah
    MINCHA_KETANAH_MGA -> R.string.method_purpose_mincha_ketanah_mga
    MINCHA_KETANAH_GRA -> R.string.method_purpose_mincha_ketanah_gra
    PLAG_HAMINCHA -> R.string.method_purpose_plag
    PLAG_HAMINCHA_MGA -> R.string.method_purpose_plag_mga
    PLAG_HAMINCHA_GRA -> R.string.method_purpose_plag_gra
    SUNSET -> R.string.method_purpose_sunset
    SUNSET_FROM_HEIGHT -> R.string.method_purpose_sunset_from_height
    NIGHTFALL -> R.string.method_purpose_tzeit
    NIGHTFALL_LECHUMRA -> R.string.method_purpose_tzeit_lechumra
    RABBEINU_TAM -> R.string.method_purpose_tzeit_rabbeinu_tam
    CHATZOT_HALAYLAH -> R.string.method_purpose_chatzot_halaylah
    FAST_ENDS_RABBEINU_TAM -> R.string.method_purpose_fast_ends_rabbeinu_tam
    FAST_ENDS_LECHUMRA -> R.string.method_purpose_fast_ends_lechumra
    else -> error("No purpose for ${name.english} on the method details page")
}
