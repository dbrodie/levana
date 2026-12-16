package ninja.doskey.app.levana.domain.model

/** When the candle-lighting reminder fires; [stored] is the value kept in preferences. */
enum class CandleLightingNotifyMode(val stored: String) {
    /** At a set time on the morning of the day. */
    MORNING("morning"),

    /** A set number of hours before candle lighting. */
    HOURS_BEFORE("hours_before")
}
