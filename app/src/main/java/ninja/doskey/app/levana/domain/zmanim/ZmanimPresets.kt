package ninja.doskey.app.levana.domain.zmanim

import ninja.doskey.app.levana.domain.model.ZmanimMethod
import ninja.doskey.app.levana.domain.zmanim.Formula.ByPlace
import ninja.doskey.app.levana.domain.zmanim.Formula.Degrees
import ninja.doskey.app.levana.domain.zmanim.Formula.FixedMinutes
import ninja.doskey.app.levana.domain.zmanim.Formula.HalfDay
import ninja.doskey.app.levana.domain.zmanim.Formula.HalfNight
import ninja.doskey.app.levana.domain.zmanim.Formula.NotBefore
import ninja.doskey.app.levana.domain.zmanim.Formula.Relative
import ninja.doskey.app.levana.domain.zmanim.Formula.SeasonalHours
import ninja.doskey.app.levana.domain.zmanim.Formula.SeasonalMinutes
import ninja.doskey.app.levana.domain.zmanim.Formula.Sun
import ninja.doskey.app.levana.domain.zmanim.Formula.Transit
import ninja.doskey.app.levana.domain.zmanim.Horizon.PLACE_HEIGHT
import ninja.doskey.app.levana.domain.zmanim.Horizon.SEA_LEVEL
import ninja.doskey.app.levana.domain.zmanim.MethodTime.ALOT
import ninja.doskey.app.levana.domain.zmanim.MethodTime.ALOT_72
import ninja.doskey.app.levana.domain.zmanim.MethodTime.CHATZOT
import ninja.doskey.app.levana.domain.zmanim.MethodTime.CHATZOT_HALAYLAH
import ninja.doskey.app.levana.domain.zmanim.MethodTime.FAST_BEGINS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.FAST_ENDS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.FAST_SECOND_END
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_GEDOLAH
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_GEDOLAH_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_KETANAH
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MINCHA_KETANAH_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MISHEYAKIR
import ninja.doskey.app.levana.domain.zmanim.MethodTime.MISHEYAKIR_BEDIEVED
import ninja.doskey.app.levana.domain.zmanim.MethodTime.NIGHTFALL
import ninja.doskey.app.levana.domain.zmanim.MethodTime.NIGHTFALL_LECHUMRA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.PLAG
import ninja.doskey.app.levana.domain.zmanim.MethodTime.PLAG_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.RABBEINU_TAM
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHABBAT_END
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHABBAT_END_RABBEINU_TAM
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHEMA_BAAL_HATANYA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHEMA_GRA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SHEMA_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SUNRISE
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SUNSET
import ninja.doskey.app.levana.domain.zmanim.MethodTime.SUNSET_FROM_HEIGHT
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TEFILLAH_BAAL_HATANYA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TEFILLAH_GRA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TEFILLAH_MGA
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TISHA_BAV_BEGINS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TISHA_BAV_ENDS
import ninja.doskey.app.levana.domain.zmanim.MethodTime.TISHA_BAV_SECOND_END
import ninja.doskey.app.levana.domain.zmanim.Twilight.AFTER_SUNSET
import ninja.doskey.app.levana.domain.zmanim.Twilight.BEFORE_SUNRISE

/**
 * The five built-in zmanim methods (TASK-133) as data (TASK-134.1). Their specification and its
 * evidence are TASK-133's description and TASK-121's notes; ZmanimMethodSourcesTest pins each
 * to the luachs it was checked against, and ZmanimMethodGoldenTest to what it showed before it
 * was data.
 *
 * Heights: Sephardi in Israel counts every sunrise- and sunset-based time from the place's
 * height; Eretz Yisrael only in Jerusalem, for the second sunset line, Rabbeinu Tam and the start
 * of Tisha B'Av. Every other time of every method is at sea level, and degree times always are.
 */
object ZmanimPresets {

    fun of(method: ZmanimMethod): MethodDefinition = when (method) {
        ZmanimMethod.ASHKENAZ_DEGREES -> ASHKENAZ_DEGREES
        ZmanimMethod.ASHKENAZ_72_MINUTES -> ASHKENAZ_72_MINUTES
        ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ -> ERETZ_YISRAEL_ASHKENAZ
        ZmanimMethod.CHABAD -> CHABAD
        ZmanimMethod.SEPHARDI_RAV_OVADIA -> SEPHARDI_RAV_OVADIA
    }

    private fun before(degrees: Double) = Degrees(degrees, BEFORE_SUNRISE)
    private fun after(degrees: Double) = Degrees(degrees, AFTER_SUNSET)
    private fun gra(hours: Double, horizon: Horizon = SEA_LEVEL) = SeasonalHours(hours, Day.SunriseToSunset(horizon))
    private fun mga(hours: Double) = SeasonalHours(hours, Day.MagenAvraham)

    /** The Gra's mincha gedolah, 6½ seasonal hours, but not before 30 minutes after chatzot. */
    private val minchaGedolahNotBefore30 = NotBefore(gra(6.5), Relative(CHATZOT, Offset.Clock(30)))

    /** Chatzot halaylah 12 hours after chatzot. */
    private val twelveHoursAfterChatzot = Relative(CHATZOT, Offset.Clock(12 * 60))

    /** Sephardi: from the place's height in Israel (Jerusalem included), at sea level abroad. */
    private fun heightInIsrael(formula: (Horizon) -> Formula) = ByPlace(israel = formula(PLACE_HEIGHT), abroad = formula(SEA_LEVEL))

    /** The times every preset has the same way: Tisha B'Av begins at the luach's sunset and ends as a minor fast. */
    private val common: Map<MethodTime, Formula> = mapOf(
        FAST_BEGINS to Relative(ALOT),
        TISHA_BAV_BEGINS to Relative(SUNSET),
        TISHA_BAV_ENDS to Relative(FAST_ENDS),
    )

    /** The MyZmanim / OU system: 16.1° dawn and Magen Avraham day, 8.5° nightfall, sea level. */
    val ASHKENAZ_DEGREES = MethodDefinition(
        basedOn = ZmanimMethod.ASHKENAZ_DEGREES,
        formulas = common + mapOf(
            ALOT to before(16.1),
            MISHEYAKIR to before(10.2),
            SUNRISE to Sun(SunEvent.SUNRISE),
            SHEMA_MGA to mga(3.0),
            SHEMA_GRA to gra(3.0),
            TEFILLAH_MGA to mga(4.0),
            TEFILLAH_GRA to gra(4.0),
            CHATZOT to Transit,
            MINCHA_GEDOLAH to minchaGedolahNotBefore30,
            MINCHA_KETANAH to gra(9.5),
            PLAG to gra(10.75),
            SUNSET to Sun(SunEvent.SUNSET),
            NIGHTFALL to after(8.5),
            RABBEINU_TAM to FixedMinutes(72, AFTER_SUNSET),
            CHATZOT_HALAYLAH to twelveHoursAfterChatzot,
            SHABBAT_END to after(8.5),
            SHABBAT_END_RABBEINU_TAM to Relative(RABBEINU_TAM),
            FAST_ENDS to after(6.45),
        ),
    )

    /** 72 clock minutes for dawn, the Magen Avraham day and nightfall (HaMefarsem, Ezras Torah). */
    val ASHKENAZ_72_MINUTES = MethodDefinition(
        basedOn = ZmanimMethod.ASHKENAZ_72_MINUTES,
        formulas = common + mapOf(
            ALOT to FixedMinutes(72, BEFORE_SUNRISE),
            MISHEYAKIR to FixedMinutes(50, BEFORE_SUNRISE),
            SUNRISE to Sun(SunEvent.SUNRISE),
            SHEMA_MGA to mga(3.0),
            SHEMA_GRA to gra(3.0),
            TEFILLAH_MGA to mga(4.0),
            TEFILLAH_GRA to gra(4.0),
            CHATZOT to HalfDay(),
            MINCHA_GEDOLAH_MGA to mga(6.5),
            MINCHA_GEDOLAH to gra(6.5),
            MINCHA_KETANAH_MGA to mga(9.5),
            MINCHA_KETANAH to gra(9.5),
            PLAG_MGA to mga(10.75),
            PLAG to gra(10.75),
            SUNSET to Sun(SunEvent.SUNSET),
            NIGHTFALL to FixedMinutes(72, AFTER_SUNSET),
            CHATZOT_HALAYLAH to twelveHoursAfterChatzot,
            SHABBAT_END to FixedMinutes(72, AFTER_SUNSET),
            FAST_ENDS to FixedMinutes(60, AFTER_SUNSET),
            FAST_SECOND_END to FixedMinutes(72, AFTER_SUNSET),
            TISHA_BAV_SECOND_END to Relative(FAST_SECOND_END),
        ),
        fastSecondEndName = FastSecondEndName.RABBEINU_TAM,
    )

    /** R' Tukachinsky's minhag Eretz Yisrael as Itim LeBina and Chazon Shamayim compute it. */
    val ERETZ_YISRAEL_ASHKENAZ = MethodDefinition(
        basedOn = ZmanimMethod.ERETZ_YISRAEL_ASHKENAZ,
        formulas = common + mapOf(
            // 19.75°: 90 minutes as degrees, the fast's start and the Magen Avraham day
            ALOT to before(19.75),
            ALOT_72 to before(16.01),
            MISHEYAKIR to before(11.5),
            SUNRISE to Sun(SunEvent.SUNRISE),
            SHEMA_MGA to mga(3.0),
            SHEMA_GRA to gra(3.0),
            TEFILLAH_MGA to mga(4.0),
            TEFILLAH_GRA to gra(4.0),
            CHATZOT to Transit,
            MINCHA_GEDOLAH to minchaGedolahNotBefore30,
            MINCHA_KETANAH to gra(9.5),
            PLAG to gra(10.75),
            SUNSET to Sun(SunEvent.SUNSET),
            SUNSET_FROM_HEIGHT to ByPlace(jerusalem = Sun(SunEvent.SUNSET, PLACE_HEIGHT), israel = null, abroad = null),
            NIGHTFALL to after(4.65),
            NIGHTFALL_LECHUMRA to after(6.45),
            // In Jerusalem Rabbeinu Tam and the start of Tisha B'Av count from the height sunset
            RABBEINU_TAM to ByPlace(
                jerusalem = FixedMinutes(72, AFTER_SUNSET, PLACE_HEIGHT),
                israel = FixedMinutes(72, AFTER_SUNSET),
                abroad = FixedMinutes(72, AFTER_SUNSET),
            ),
            CHATZOT_HALAYLAH to twelveHoursAfterChatzot,
            SHABBAT_END to after(8.5),
            SHABBAT_END_RABBEINU_TAM to Relative(RABBEINU_TAM),
            FAST_ENDS to after(4.65),
            FAST_SECOND_END to after(6.45),
            TISHA_BAV_BEGINS to ByPlace(
                jerusalem = Sun(SunEvent.SUNSET, PLACE_HEIGHT),
                israel = Sun(SunEvent.SUNSET),
                abroad = Sun(SunEvent.SUNSET),
            ),
            // Tisha B'Av ends at 6.45° only
            TISHA_BAV_ENDS to after(6.45),
        ),
        fastSecondEndName = FastSecondEndName.LECHUMRA,
    )

    /** Chabad.org's Baal HaTanya system, everywhere: seasonal hours of the 1.583° day. */
    val CHABAD = MethodDefinition(
        basedOn = ZmanimMethod.CHABAD,
        formulas = common + mapOf(
            // Not occurring north of about 49.7° in June: hidden, and the fast has no start
            // (TASK-133.1; the owner may choose Chabad.org's midnight instead)
            ALOT to before(16.9),
            MISHEYAKIR to before(10.2),
            SUNRISE to Sun(SunEvent.SUNRISE),
            SHEMA_BAAL_HATANYA to SeasonalHours(3.0, Day.Degrees(1.583)),
            TEFILLAH_BAAL_HATANYA to SeasonalHours(4.0, Day.Degrees(1.583)),
            CHATZOT to HalfDay(),
            MINCHA_GEDOLAH to SeasonalHours(6.5, Day.Degrees(1.583)),
            MINCHA_KETANAH to SeasonalHours(9.5, Day.Degrees(1.583)),
            PLAG to SeasonalHours(10.75, Day.Degrees(1.583)),
            SUNSET to Sun(SunEvent.SUNSET),
            NIGHTFALL to after(6.0),
            CHATZOT_HALAYLAH to HalfNight(),
            SHABBAT_END to after(8.5),
            FAST_ENDS to after(6.0),
        ),
    )

    /** Moreshet Maran's "Chazon Yosef": seasonal minutes, the place's height in Israel. */
    val SEPHARDI_RAV_OVADIA = MethodDefinition(
        basedOn = ZmanimMethod.SEPHARDI_RAV_OVADIA,
        formulas = common + mapOf(
            ALOT to heightInIsrael { SeasonalMinutes(72.0, BEFORE_SUNRISE, it) },
            MISHEYAKIR to heightInIsrael { SeasonalMinutes(60.0, BEFORE_SUNRISE, it) },
            MISHEYAKIR_BEDIEVED to heightInIsrael { SeasonalMinutes(66.0, BEFORE_SUNRISE, it) },
            // The one row at sea level: the luachs print a visible sunrise the app can't compute
            SUNRISE to Sun(SunEvent.SUNRISE),
            SHEMA_MGA to mga(3.0),
            SHEMA_GRA to heightInIsrael { gra(3.0, it) },
            TEFILLAH_MGA to mga(4.0),
            TEFILLAH_GRA to heightInIsrael { gra(4.0, it) },
            CHATZOT to Transit,
            // 6½ seasonal hours, 30 seasonal minutes after the day's midpoint, with no 30-minute floor
            MINCHA_GEDOLAH to heightInIsrael { gra(6.5, it) },
            MINCHA_KETANAH to heightInIsrael { gra(9.5, it) },
            // 1¼ seasonal hours before nightfall (Yalkut Yosef)
            PLAG to heightInIsrael { Relative(NIGHTFALL, Offset.Seasonal(-75.0, it)) },
            SUNSET to heightInIsrael { Sun(SunEvent.SUNSET, it) },
            NIGHTFALL to heightInIsrael { SeasonalMinutes(13.5, AFTER_SUNSET, it) },
            RABBEINU_TAM to heightInIsrael { SeasonalMinutes(72.0, AFTER_SUNSET, it) },
            CHATZOT_HALAYLAH to twelveHoursAfterChatzot,
            SHABBAT_END to ByPlace(israel = FixedMinutes(30, AFTER_SUNSET, PLACE_HEIGHT), abroad = after(7.165)),
            SHABBAT_END_RABBEINU_TAM to Relative(RABBEINU_TAM),
            FAST_ENDS to heightInIsrael { FixedMinutes(20, AFTER_SUNSET, it) },
        ),
    )

    val ALL: List<MethodDefinition> = ZmanimMethod.entries.map(::of)
}
