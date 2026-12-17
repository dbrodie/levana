# TASK-57.4.2 handover

## Draft: Name known installers in About's Install source row
labels: design-review, about

About's "Install source" shows the raw installer package name for store installs (e.g. `com.android.vending`, `org.fdroid.fdroid`). TASK-57.4.2 made the no-installer case read "None (installed manually)", but a Play install still reads as a package id (evidence: /Users/daniel/.paseo/evidence/task-57.4.2/emu_about_play_install.png). Proposal: map the installers UpdateSource already knows (Play, F-Droid, the system package installer) to "Google Play", "F-Droid", "Installed manually" (EN+HE), and keep the raw package name for any other installer. Originating task: TASK-57.4.2.

## Draft: PROJECT_SPEC Data and Privacy omits the place-name lookup and Android backup
labels: docs, privacy

specs/PROJECT_SPEC.md "Data and Privacy" says only GitHub update checks use the network. The code also asks Android's Geocoder (`AndroidReverseGeocoder`, `getFromLocation`) to name the current location, which on Google devices is a network service, and the manifest has `android:allowBackup="true"` with no backup rules, so Android Auto Backup can copy the Room database and DataStore to the user's Google account. AGENTS.md already mentions the location naming. About's new Privacy dialog (TASK-57.4.2) states both. Proposal: add both to PROJECT_SPEC Data and Privacy, and decide whether backup should stay on (it is what preserves events across a phone change). Originating task: TASK-57.4.2.

## Note for the coordinator (store listing, no fastlane change)

The store full description says "No ads, no data collection." It agrees with the Privacy dialog: Levana itself collects nothing; the GitHub check (sideloaded installs only), the platform geocoder and Android backup are not collection by the app. No mismatch found. The Play Data safety form should stay consistent with the dialog (location coordinates go to the platform geocoder, not to the developer). The About screen is not in the store screenshots.

## Figma

- Screens — Light › 07 Settings › About (47:3314) now has Check for updates, Privacy and City data rows (City data was already in the app but missing in Figma), "None (installed manually)" and the current licences summary.
- New icon components on Components: icon/system_update_outlined (191:19354), icon/privacy_tip_outlined (191:19357).
- The Dark and Hebrew pages have no About frame, so nothing changed there. No frame for the Privacy dialog was added; the Roborazzi baselines settings_about_privacy_{en_light,he_dark} show it.
