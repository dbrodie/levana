---
id: TASK-118
title: PROJECT_SPEC Data and Privacy omits the place-name lookup and Android backup
status: Done
assignee:
  - '@claude'
created_date: '2026-12-17T19:32:00Z'
updated_date: '2026-12-18T08:24:08Z'
labels:
  - docs
  - privacy
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
specs/PROJECT_SPEC.md "Data and Privacy" says only GitHub update checks use the network. The code also asks Android's Geocoder (`AndroidReverseGeocoder`, `getFromLocation`) to name the current location, which on Google devices is a network service, and the manifest has `android:allowBackup="true"` with no backup rules, so Android Auto Backup can copy the Room database and DataStore to the user's Google account. AGENTS.md already mentions the location naming. About's new Privacy dialog (TASK-57.4.2) states both. Proposal: add both to PROJECT_SPEC Data and Privacy, and decide whether backup should stay on (it is what preserves events across a phone change). Originating task: TASK-57.4.2.

## Note for the coordinator (store listing, no fastlane change)

The store full description says "No ads, no data collection." It agrees with the Privacy dialog: Levana itself collects nothing; the GitHub check (sideloaded installs only), the platform geocoder and Android backup are not collection by the app. No mismatch found. The Play Data safety form should stay consistent with the dialog (location coordinates go to the platform geocoder, not to the developer). The About screen is not in the store screenshots.

## Figma

- Screens — Light › 07 Settings › About (47:3314) now has Check for updates, Privacy and City data rows (City data was already in the app but missing in Figma), "None (installed manually)" and the current licences summary.
- New icon components on Components: icon/system_update_outlined (191:19354), icon/privacy_tip_outlined (191:19357).
- The Dark and Hebrew pages have no About frame, so nothing changed there. No frame for the Privacy dialog was added; the Roborazzi baselines settings_about_privacy_{en_light,he_dark} show it.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 PROJECT_SPEC Data and Privacy states the GitHub update check (sideloaded only), the platform geocoder for naming the current location, and Android Auto Backup, matching About's Privacy dialog
- [x] #2 Backup stays on and the reason is recorded; ARCHITECTURE_SPEC mentions it if it covers storage
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Read About Privacy dialog strings (EN/HE), manifest, ReverseGeocoder. 2. Rewrite PROJECT_SPEC Data and Privacy: GitHub check (sideloaded only), platform Geocoder, Auto Backup kept on with reason. 3. Add backup + network lines to ARCHITECTURE_SPEC Data Ownership and Safety. 4. Check AGENTS.md summary and fastlane text for consistency.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Owner, 2026-12-18: do it. Coordinator default for the backup question: keep Android Auto Backup on (it is what carries events and settings to a new phone) and document it; the owner can override.

2026-12-18 task agent: PROJECT_SPEC Data and Privacy now states no ads/account/analytics, on-device storage, network use limited to the GitHub update check (sideloaded only) and the platform Geocoder naming the current location (coordinates to Android's Geocoder, possibly a Google network service, not the developer), and Android Auto Backup kept on (allowBackup=true, no rules; carries Room + DataStore to a new phone). Wording checked against about_privacy_text (values/ and values-iw/), AndroidManifest.xml and ReverseGeocoder.kt. ARCHITECTURE_SPEC Data Ownership and Safety gained one line on Auto Backup and one on network use. AGENTS.md summary already consistent (backup is Android's, not app network use); unchanged. Store text ('No ads, no data collection.') agrees; no handover file needed. Docs only: no Gradle gate or device check run.

CI run 50255228747 passed on master (77f89e6f5c94a2b1a19e9d26f6691aaeba378e45).
<!-- SECTION:NOTES:END -->
