package ninja.doskey.app.levana.ui.settings

import android.content.Context
import ninja.doskey.app.levana.R
import ninja.doskey.app.levana.ui.clockTimeFormat
import java.time.LocalTime

/**
 * The Settings stepper label for a morning notification time, from minutes after midnight:
 * "At 9:30 AM" / "At 09:30" / "בשעה 09:30", in the shared [clockTimeFormat] (TASK-57.11).
 */
internal fun morningTimeLabel(context: Context, minutesOfDay: Int): String =
    context.getString(
        R.string.settings_at_morning_time,
        clockTimeFormat(context)(LocalTime.of(minutesOfDay / 60, minutesOfDay % 60))
    )
