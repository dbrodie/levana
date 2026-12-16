# TASK-57.30 handover

No drafts proposed. One observation for the coordinator, not a bug in Levana:

- The agent emulator template (Levana_Agent_Template_API_36_1) boots with time zone IST while its GPS location is elsewhere, so Levana shows its "Time zone doesn't match your location" dialog on every fresh launch and reminder texts show odd local times (e.g. candle lighting 02:33). Agents automating the app need to dismiss that dialog first; setting the template's time zone to match its location would avoid it.
