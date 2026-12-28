package ninja.doskey.app.levana.domain.zmanim

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ninja.doskey.app.levana.domain.candle.CandleLightingCustom
import ninja.doskey.app.levana.domain.candle.CandleLightingCustoms
import ninja.doskey.app.levana.domain.model.Location
import ninja.doskey.app.levana.domain.model.ZmanCategory
import ninja.doskey.app.levana.domain.model.ZmanimMethod

/**
 * The fixed set of times a method can have (TASK-134): the union of the five presets' lines, in
 * display order, then the times on the Shabbat / Yom Tov and fast cards. No method adds a time;
 * one it doesn't give a formula is off. The constant's name is the stored form: never rename it.
 *
 * Each line's name and `selectedZmanim` keys are the engine's, from the time and which others
 * the method has (a second dawn line names the first "(90 min.)"; an MGA mincha line takes the
 * row's key and names the other "(GRA)"), so a key keeps meaning the same line in every method.
 */
@Serializable
enum class MethodTime(
    /** The day panel's group of a line; null for a card time. */
    val category: ZmanCategory?,
    /** A second line shown only when it is later than this time's (owner, TASK-133.1). */
    val shownOnlyIfLaterThan: MethodTime? = null,
) {
    ALOT(ZmanCategory.MORNING),
    /** Eretz Yisrael's second dawn, "Alot hashachar (72 min.)". */
    ALOT_72(ZmanCategory.MORNING),
    MISHEYAKIR(ZmanCategory.MORNING),
    /** Sephardi's later misheyakir; with it [MISHEYAKIR] is "(lechatchila)". */
    MISHEYAKIR_BEDIEVED(ZmanCategory.MORNING),
    SUNRISE(ZmanCategory.MORNING),
    SHEMA_MGA(ZmanCategory.MORNING),
    SHEMA_GRA(ZmanCategory.MORNING),
    /** Chabad's one Shema line, which either the MGA or the GRA key selects. */
    SHEMA_BAAL_HATANYA(ZmanCategory.MORNING),
    TEFILLAH_MGA(ZmanCategory.MORNING),
    TEFILLAH_GRA(ZmanCategory.MORNING),
    TEFILLAH_BAAL_HATANYA(ZmanCategory.MORNING),
    CHATZOT(ZmanCategory.AFTERNOON),
    /** Mincha gedolah on the Magen Avraham day, beside [MINCHA_GEDOLAH]. */
    MINCHA_GEDOLAH_MGA(ZmanCategory.AFTERNOON),
    /** The mincha gedolah line: the Gra's, or Chabad's on the Baal HaTanya day. */
    MINCHA_GEDOLAH(ZmanCategory.AFTERNOON),
    MINCHA_KETANAH_MGA(ZmanCategory.AFTERNOON),
    MINCHA_KETANAH(ZmanCategory.AFTERNOON),
    PLAG_MGA(ZmanCategory.AFTERNOON),
    PLAG(ZmanCategory.AFTERNOON),
    SUNSET(ZmanCategory.EVENING),
    /** Eretz Yisrael in Jerusalem: the sunset seen from the city's height, beside the sea-level one. */
    SUNSET_FROM_HEIGHT(ZmanCategory.EVENING),
    NIGHTFALL(ZmanCategory.EVENING),
    NIGHTFALL_LECHUMRA(ZmanCategory.EVENING),
    RABBEINU_TAM(ZmanCategory.EVENING, shownOnlyIfLaterThan = NIGHTFALL),
    CHATZOT_HALAYLAH(ZmanCategory.NIGHT),

    /** Havdalah: when Shabbat, Yom Tov and Yom Kippur end; also candle lighting from Yom Tov into Yom Tov. */
    SHABBAT_END(null),
    SHABBAT_END_RABBEINU_TAM(null, shownOnlyIfLaterThan = SHABBAT_END),
    /** When a minor fast begins. */
    FAST_BEGINS(null),
    FAST_ENDS(null),
    /** A second end line, named by [MethodDefinition.fastSecondEndName]. */
    FAST_SECOND_END(null, shownOnlyIfLaterThan = FAST_ENDS),
    /** When Tisha B'Av begins, computed on the evening before it. */
    TISHA_BAV_BEGINS(null),
    TISHA_BAV_ENDS(null),
    TISHA_BAV_SECOND_END(null, shownOnlyIfLaterThan = TISHA_BAV_ENDS),
    ;

    /** Whether this is a line of the day (a row), not a card time. */
    val isRow: Boolean get() = category != null

    companion object {
        val ROWS: List<MethodTime> = entries.filter { it.isRow }
        val CARD_TIMES: List<MethodTime> = entries.filterNot { it.isRow }
    }
}

/** What a fast's second end line is called. */
@Serializable
enum class FastSecondEndName {
    /** "Fast ends (Rabbeinu Tam)", Ashkenaz – 72 minutes' sunset + 72. */
    @SerialName("rabbeinu_tam") RABBEINU_TAM,

    /** "Fast ends (lechumra)", Eretz Yisrael's 6.45°. */
    @SerialName("lechumra") LECHUMRA,
}

/**
 * A zmanim method as data (TASK-134): which of the fixed [MethodTime]s it has and each one's
 * formula. The five built-in methods are five of these ([ZmanimPresets]); a Custom method
 * (TASK-134.2) is a copy of one, edited, and stored with [MethodDefinitionJson].
 */
@Serializable
data class MethodDefinition(
    /** The preset this is, or that a Custom method was copied from. */
    val basedOn: ZmanimMethod,
    /** The method's times and their formulas; a time not here is off: no line, no card time. */
    val formulas: Map<MethodTime, Formula>,
    /** The day [Day.MagenAvraham] refers to: by default from dawn to its mirror after sunset. */
    val magenAvrahamDay: Day = Day.FromDawn,
    /** The name of [MethodTime.FAST_SECOND_END] and [MethodTime.TISHA_BAV_SECOND_END]. */
    val fastSecondEndName: FastSecondEndName = FastSecondEndName.LECHUMRA,
    /**
     * Times with a formula that aren't shown (TASK-134.2: a Custom method's time switched off):
     * no line and no card time, but the times that refer to them still have their value, and
     * switched on again they have the formula they had.
     */
    val hidden: Set<MethodTime> = emptySet(),
) {
    /**
     * This method as it is at [place]: every [Formula.ByPlace] replaced by its branch there (a
     * time whose branch is null dropped). What a Custom method copied from a preset starts from.
     */
    fun resolvedFor(place: PlaceKind): MethodDefinition = copy(
        formulas = formulas.mapNotNull { (time, formula) -> formula.resolvedFor(place)?.let { time to it } }.toMap(),
    )
}

/** Where a place is, for a [Formula.ByPlace]. */
enum class PlaceKind {
    JERUSALEM, ISRAEL, ABROAD;

    companion object {
        /**
         * By the place's candle-lighting custom ([CandleLightingCustoms]): Jerusalem's, another of
         * Israel's (by its country, else its time zone), or the Diaspora's.
         */
        fun of(location: Location): PlaceKind = of(CandleLightingCustoms.customFor(location))

        fun of(custom: CandleLightingCustom): PlaceKind = when (custom) {
            CandleLightingCustom.JERUSALEM -> JERUSALEM
            CandleLightingCustom.DIASPORA -> ABROAD
            else -> ISRAEL
        }
    }
}

/** [this] with every [Formula.ByPlace] in it replaced by its branch at [place]; null if that branch is null. */
fun Formula.resolvedFor(place: PlaceKind): Formula? = when (this) {
    is Formula.ByPlace -> when (place) {
        PlaceKind.JERUSALEM -> jerusalem
        PlaceKind.ISRAEL -> israel
        PlaceKind.ABROAD -> abroad
    }?.resolvedFor(place)
    is Formula.NotBefore -> {
        val main = formula.resolvedFor(place)
        val floor = earliest.resolvedFor(place)
        if (main == null) null else if (floor == null) main else Formula.NotBefore(main, floor)
    }
    else -> this
}
