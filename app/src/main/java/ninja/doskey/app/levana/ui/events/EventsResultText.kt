package ninja.doskey.app.levana.ui.events

import android.content.Context
import ninja.doskey.app.levana.R

/** The export snackbar: "Exported 1 event", "Exported 2 events"; Hebrew "יוצא אירוע אחד" (TASK-76). */
internal fun exportedText(context: Context, count: Int): String =
    context.resources.getQuantityString(R.plurals.events_exported, count, count)

/**
 * The import dialog's result: "Imported 3 events", plus ", skipped 1 duplicate" when any
 * duplicates were skipped; Hebrew "יובאו 3 אירועים, דולגה כפילות אחת" (TASK-76).
 */
internal fun importedText(context: Context, imported: Int, skipped: Int): String {
    val resources = context.resources
    val importedPart = resources.getQuantityString(R.plurals.events_imported, imported, imported)
    return if (skipped > 0) {
        importedPart + resources.getQuantityString(R.plurals.events_import_skipped, skipped, skipped)
    } else {
        importedPart
    }
}
