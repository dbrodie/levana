package ninja.doskey.app.levana.ui.events

import android.net.Uri

sealed interface EventsIntent {
    data object LoadEvents : EventsIntent
    data object ContactsPermissionGranted : EventsIntent
    data class ExportEvents(val uri: Uri, val isCsv: Boolean) : EventsIntent
    data object DismissMessage : EventsIntent
    data class ImportFromUri(val uri: Uri) : EventsIntent
    data object DismissImportResult : EventsIntent
}
