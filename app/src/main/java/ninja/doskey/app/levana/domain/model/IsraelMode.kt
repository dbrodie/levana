package ninja.doskey.app.levana.domain.model

import java.time.ZoneId

/**
 * Settings → Israel / Diaspora: the user's choice, asked in the walkthrough (TASK-126). The
 * device's time zone only preselects it ([forZone]); once saved, nothing changes it but the user.
 */
enum class IsraelMode {
    ISRAEL,
    DIASPORA;

    companion object {
        private val ISRAEL_ZONE: ZoneId = ZoneId.of("Asia/Jerusalem")

        /**
         * The preselected choice for a device in [zone]: Israel exactly when the zone is Israel's
         * (Asia/Jerusalem or an alias such as Asia/Tel_Aviv or Israel). It is the walkthrough's
         * preselection, the one-time migration of the old Auto-detect, dayinfo's default, and
         * the in-Israel test of a place with no country code for its candle-lighting custom.
         */
        fun forZone(zone: ZoneId): IsraelMode = if (zone.rules == ISRAEL_ZONE.rules) ISRAEL else DIASPORA
    }
}
