package ninja.doskey.app.levana.domain.model

/**
 * A zmanim method (שיטת הזמנים, TASK-133): one complete system of halachic times, each checked
 * end to end against the luachs it follows. Which calculation fills each row is
 * [ninja.doskey.app.levana.data.ZmanimMethodCalendar]'s. [english] and [hebrew] are the names
 * shown; the constant's name is what is stored, so it must never be renamed.
 */
enum class ZmanimMethod(val english: String, val hebrew: String) {
    /** The MyZmanim / OU system: 16.1° dawn and Magen Avraham day, 8.5° nightfall, sea level. */
    ASHKENAZ_DEGREES("Ashkenaz – degrees", "אשכנז – מעלות"),

    /** 72 clock minutes for dawn, the Magen Avraham day and nightfall (HaMefarsem, Ezras Torah). */
    ASHKENAZ_72_MINUTES("Ashkenaz – 72 minutes", "אשכנז – 72 דקות"),

    /** R' Tukachinsky's minhag Eretz Yisrael as Itim LeBina and Chazon Shamayim compute it. */
    ERETZ_YISRAEL_ASHKENAZ("Eretz Yisrael – Ashkenaz", "ארץ ישראל – אשכנז"),

    /** Chabad.org's Baal HaTanya system, everywhere. */
    CHABAD("Chabad", "חב״ד"),

    /** Moreshet Maran's "Chazon Yosef": seasonal minutes, the place's height in Israel. */
    SEPHARDI_RAV_OVADIA("Sephardi – Rav Ovadia Yosef", "ספרדי – הרב עובדיה יוסף");

    companion object {
        /** What new and existing users have until they choose (TASK-133). */
        val DEFAULT = ERETZ_YISRAEL_ASHKENAZ

        /**
         * The walkthrough's preselection on a new install, by the Israel / Diaspora choice
         * (owner, TASK-133.2): Eretz Yisrael – Ashkenaz in Israel, Ashkenaz – degrees abroad.
         */
        fun preselectedFor(mode: IsraelMode): ZmanimMethod =
            if (mode == IsraelMode.ISRAEL) ERETZ_YISRAEL_ASHKENAZ else ASHKENAZ_DEGREES

        /** The stored [value]'s method; unset or unknown reads as [DEFAULT]. */
        fun parse(value: String?): ZmanimMethod = entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}
