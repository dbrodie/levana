---
id: TASK-69
title: >-
  Review the unit and screenshot test suite; remove redundant and unimportant
  tests
status: Done
assignee:
  - '@claude'
created_date: '2026-12-16T05:16:41Z'
updated_date: '2026-12-16T06:00:28Z'
labels:
  - chore
  - test
dependencies: []
priority: medium
ordinal: 111000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-16). The suite has grown to about 1,370 test runs (158 test files, ~1,130 @Test methods, 13 screenshot test classes with 484 committed Roborazzi baselines) and the full local gate takes several minutes. Review every test and keep the ones that protect something that matters; remove the rest.

What matters most (keep and strengthen if weak): halachic and calendar correctness (zmanim, candle lighting/havdalah incl. post-midnight cases, holidays and Israel/Diaspora, parasha, molad, Omer, Rosh Chodesh, festival day counts), notification scheduling and reconciliation (time zones, travel, clock changes), data safety (Room/DataStore migrations, contact birthdays, backup), regression tests for past bugs named in their task ids, and one representative screenshot per screen/state that a person would actually look at.

Candidates for removal: tests that duplicate another test's assertions with trivially different inputs; tests of framework or library behaviour rather than ours; tests asserting implementation details (private wiring, exact call counts) that break on harmless refactors without catching bugs; parameterized grids where a few boundary cases would do; screenshot baselines that are combinatorial (every screen x EN/HE x light/dark x sizes) where one or two variants carry the signal; trivially true tests; tests for code that no longer exists. Merging near-duplicates into one clearer test is preferred over deleting coverage.

Rules: never delete a test that is the only coverage of a halachic calculation or of a named past bug without replacing it. Do not weaken assertions to make things pass. Keep store screenshot generation (StoreScreenshotTest) working. Coordinate with TASK-2, which is changing CI in parallel (workflows only); do not edit .github/.

Output: in this task, a table of what was removed or merged, grouped by area, each with a one-line reason; before/after counts (files, @Test methods, test runs, baselines) and before/after wall time of the local gate.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Every test file reviewed; removals and merges recorded in this task with a reason each, grouped by area
- [x] #2 Halachic/calendar correctness, notification scheduling, data migrations and named past-bug regressions keep coverage
- [x] #3 Local gate (assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug) passes; before/after test counts and gate time recorded
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
Baseline (commit 1bef99f): 158 test files (173 .kt incl. helpers), 1,136 @Test methods, 1,374 executed runs (8 skipped: opt-in store shots), 165 JUnit classes, 484 Roborazzi baselines. Full gate (assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug) 255.8 s wall, of which ~200 s is the single-fork test task; screenshot classes take ~150 s of that.

Method: every file read (data/domain, notifications, ui view models + verifyio, other ui/device/widget reviewed by four read-only review passes, screenshots by me); each cut names the remaining test that makes the same assertion, or what replaces it. Overlaps were spot-checked against the code before applying (e.g. the dead NotificationAlarmScheduler single-reminder methods have no production caller; VerifyHolyDayTransitionsTest's 2024-2040 oracle sweep covers every candle/havdalah/observance-end case the IntegrationVerifier copies assert).

Area-by-area plan (KEEP unless listed):

| Area | Action | Main cuts / merges |
|---|---|---|
| Screenshots | Variants → EN light + HE dark (LTR/RTL and light/dark each once; no screen's layout depends on the combination). Store shots unchanged (own variants). | ~484 → ~210 baselines; orphaned `dayOfWeekHeader_*` deleted; ListDetail 3 sizes × 4 variants → Fold8 inner landscape (EN light, HE dark) + Ultra inner portrait (EN light, narrowest two-pane width); Foldable sizes 8 → 4 (Fold8 cover, Fold8 inner portrait, Fold8 inner landscape, Ultra inner portrait; the dropped ones are within ~20dp of a kept one); FoldContinuity Fold8 only (its path crosses two-pane↔one-pane on fold, rotate and split; Ultra's inner sizes are all two-pane); one OptionDialog capture instead of four; `app_agenda_drawer` (= app_drawer with another item selected) and `walkthrough_run_1` (= agenda-after-update run of one) dropped. |
| Notifications | Remove duplicated verifier files, keep primary files | Remove IntegrationVerifierNotificationTest, NotificationAlarmSchedulerTest, OmerNightfallRolloverSchedulingTest, VerifyLookaheadPathTest, VerifyTimeZoneSingletonTest; merge IntegrationVerifierRebuildEntryTest into SettingsRebuildOverdueCandleTest, NotificationPosterIdentityTest into NotificationIdentityVerificationTest (trimmed to the poster/alarm identity cases, alarm cases rewritten on scheduleAll), VerifyLookaheadPlanTest into ReminderAlarmPlanTest, OmerReminderPlanTest into OmerReminderPlanVerificationTest; trim VerifyOmerNightfallRolloverTest 25 → 11, TimeZoneChangeReminderTest, VerifyTimeZoneCrossingTest, VerifyReschedulingEndToEndTest, IntegrationVerifierSettingsFlowTest (7 s sleep-driven step test → AlarmSettingsTest/DailyCategorySettingsTest cover each step), DeviceVsDisplayCityTest, PostMidnight* single duplicates. Moves keep sole coverage: hours-before overdue candle, deliverAlarm records delivery, one-kind Omer off, year-collision alarms (577c17f), TASK-5 candle-on-zone-change assertion. |
| ui calendar/events/birthday + verifyio | Remove verifier re-tests of the *IoTest primaries | Remove VerifyBirthdayEditorRaceTest, VerifyCancelledCallerErrorTest, VerifyImportParseCostTest (benchmark); trim VerifyBirthdayLoadLifecycleTest 12 → 2, VerifyCandidateIoTest 16 → 4 (CSV export merged into EventsFileIoTest), VerifyProviderMainThreadTest 6 → 1, VerifyCalendarSelectionLatestLoadTest 6 → 2, ReactiveCalendarRefreshTest 8 → 2 (supersets in VerifyReactiveRefresh*), CalendarModeSelectorTest 10 → 3 and CalendarSelectionScreenTest 10 → 3 (Compose framework behaviour: a11y action, Enter key, RTL mirroring, touch target), a few editor duplicates; IntegrationVerifierSupersededLoadTest's late-success case moves into ProviderIoTest. |
| ui other / device / widget / update | Trim duplicates and framework tests | SettingsCheckboxRowTest 11 → 6, SettingsStepperRowTest 16 → 10 (keys/a11y/RTL framework behaviour; bounds kept via the real sections), AppearanceThemeTest 7 → 3, MainActivityThemeTest 7 → 4, WalkthroughSelectionTest 11 → 7, AgendaTapTest phone-mode runs only for the rail (only handler that depends on panes), UpdateSourceTest 4 same-branch tests → 1, merges in navigation/walkthrough/agenda VMs, string-only label tests. |
| data / domain | Trim duplicates of the independent-oracle sweeps and library/constant tests | Keep HolyDayTransitionsTest (named halachic scenarios) and the data/ provider IO tests (ProviderIoTest, ContactBirthdayRepositoryIoTest, SystemCalendarRepositoryIoTest are the repository-level home; verifyio copies go). VerifyHolyDayTransitionsTest: 3 "baseline failure" copies out, sweep gains includesYomTov. YahrzeitMissingDayTest 10 → 4 (spec-table sweep over 5760-5800 × 5700-5900 covers the matrix cases), HebrewDateMatcherTest/YahrzeitAdarRulesTest/Day30/PersonalEventRepositoryAdarTest cases already in adarMatrix / section tables, SystemCalendarRepositoryTest 12 → 1 (SystemCalendarVerifierTest covers each case at extreme zones/DST), HebrewMonthTest/SupportedHebrewYearsTest tautologies, CurrentLocationNameTest/ResolvePlaceNamesTest overlaps, EventDataChangesTest Room-tracker test. |

Rules kept: no assertion weakened; halachic calculations and named past bugs keep at least one test (listed per area in the notes); .github/ and fastlane/ untouched; ARCHITECTURE_SPEC's screenshot section updated to the new variant policy.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
## Results

Tested commit: 7e016ea (the five test commits e59b269..7e016ea on base 1bef99f; the commit after it only adds this task file and drafts). Full gate `assembleDebug testDebugUnitTest lintDebug verifyRoborazziDebug` passes from a clean build: 935 runs, 0 failures, 8 skipped (opt-in store shots), lint clean, every committed baseline verified, and no baseline missing or newly written.

| | Before (1bef99f) | After | Change |
|---|---|---|---|
| Test .kt files (incl. helpers) | 173 | 161 | −12 |
| Files with @Test | 158 | 147 | −11 |
| @Test methods (`grep -r @Test`) | 1,136 | 855 | −281 (−25%) |
| Executed test runs (JUnit XML) | 1,374 | 935 | −439 (−32%) |
| JUnit classes | 165 | 154 | −11 |
| Roborazzi baselines | 484 | 210 | −274 (−57%) |
| Gate wall time, clean build, warm daemon | 196.8 s | 108.8 s | −45% |
| Test task (first start → last end in XML) | ~175 s | 88.5 s | −49% |

Timing method: both measured with `/usr/bin/time -p` on a clean build (61 tasks executed), warm Gradle daemon, same machine. "Before" was measured in a temporary detached worktree of 1bef99f outside this worktree, since removed. The first cold run of the base commit took 255.8 s (cold daemon), which is not a fair comparison. Logs: /tmp/task69/before-gate-warm.log, /tmp/task69/after-gate-2.log; JUnit XML: /tmp/task69/before-results, /tmp/task69/after-results.

Biggest cuts:
- Screenshots: from four variants to EN light + HE dark; foldable sizes from 8 to 4; ListDetail from 96 to 24 images; FoldContinuity on the Fold8 only. This saves about 85 s of test time.
- Notifications: 9 verifier files folded into their primary tests, 265 → 157 @Test.
- ui/verifyio: the verifyio copies of the *IoTest primaries were removed, 294 → 218 @Test.
- data/domain: duplicates of the independent-oracle sweeps were removed, 262 → 209 @Test.

## Policy for screenshot baselines (also in specs/ARCHITECTURE_SPEC.md)

- **Variants.** `ScreenshotTest.BASELINE_VARIANTS` = EN light + HE dark. This shows every screen once LTR and once RTL, and once in each theme. No layout depends on the combination, so none needed all four. ForcedThemeScreenshotTest still covers both directions: system light forced dark (EN light) and system dark forced light (HE dark). The `Variant` enum keeps all four for StoreScreenshotTest and audit runs.
- **Foldable sizes.** `FoldableScreenshotTest.BASELINE_SIZES` = Fold8 cover (compact), Fold8 inner portrait (medium), Fold8 inner landscape (expanded, short) and Fold8 Ultra inner portrait (narrowest expanded). The others are each within about 20dp of a kept size in the same size class. Audit mode still renders any `FoldableSize`. Large text keeps both covers.
- **StoreScreenshotTest.** Unchanged and still compiles, skipped as before unless `-Plevana.store.shots`. It was not run with the flag, since nothing under fastlane/ changes.
- **Gotcha found.** Roborazzi's finalize step restores `src/test/screenshots` from `app/build/intermediates/roborazzi`, so deleted baselines come back after the next build until `app/build` is cleaned. The deletion was redone and verified after `./gradlew clean`.

## Removed and merged, by area

Each row names what still asserts the behaviour, or the merged test that took its assertions.

### Screenshots
| Class | Removed / merged | Reason (→ remaining coverage) |
|---|---|---|
| All baseline classes (AppShell, Agenda, Settings, SettingsState x4, PermissionBlocked, ContactBirthday, DatePicker, DayPanel, Walkthrough, MonthWidget) | EN dark and HE light variants (210 images, half the runs) | Combinatorial; EN light + HE dark covers LTR/RTL and light/dark |
| — | `dayOfWeekHeader_gregorian_ltr/hebrew_rtl.png` | Orphaned: no test writes them |
| FoldableScreenshotTest, FoldableWalkthroughScreenshotTest | Fold8 split half, Ultra cover, Ultra inner landscape, Ultra split half (28 images) | Each lays out as a kept size within about 20dp in the same size class; audit mode renders them on demand |
| ListDetailScreenshotTest | Ultra inner landscape; Ultra portrait HE; EN dark/HE light (72 images) | Kept: Fold8 inner landscape EN light + HE dark (divider mirrors) and Ultra inner portrait EN light (narrowest two-pane), every divider stop each |
| FoldContinuityTest | Fold8 Ultra device (11 runs) | Ultra's inner sizes are all two-pane; the Fold8 path crosses two-pane↔one-pane on fold, rotate and split, through the same code |
| SettingsScreenshotTest::dialogs | theme_mode, yahrzeit_leap, yahrzeit_first_year captures | Same OptionDialog as yahrzeit_missing_day, which stays; they differ only in strings |
| AgendaScreenshotTest::agenda | `app_agenda_drawer` | Same drawer as AppShell `app_drawer`, only another item highlighted |
| WalkthroughScreenshotTest | `runOfOne` | Same run-of-one layout as `agendaAfterUpdate` (TASK-8), which stays and now carries its KDoc |

### Notifications (265 → 157 @Test; 9 files deleted)
| File | Removed / merged / moved | Reason (→ remaining coverage) |
|---|---|---|
| IntegrationVerifierNotificationTest (deleted) | Hours-before overdue rebuild → moved to SettingsRebuildOverdueCandleTest (SROC). Morning-candle duplicate, candle-off, daily DST runs, Sukkot/Shemini Atzeret/Israel Sukkot, Pesach/RH/Shavuot/ordinary Fri-Sat, 2025-30 candle indicator, Omer counts, Tromsø, evening vs morning, reminder-time replace → removed | SROC `unrelatedSettingsChange…`; NotificationAlarmRebuilderTest (NARB) disabling; NotificationAlarmReceiverTest; ReminderAlarmPlanTest (RAP) hours-before/Israel spring-forward/Pesach window; data/HolyDayTransitionsTest named scenarios plus the VerifyHolyDayTransitionsTest 2024-2040 oracle sweep (every candle/havdalah/end date, now also includesYomTov); NotificationTextsTest `candleLightingEnglish` ("Yom Tov ends Sunday"); OmerReminderPlanVerificationTest (ORPV); NotificationKeysTest (NKT); ReminderAlarmSchedulingTest (RAS) |
| IntegrationVerifierRebuildEntryTest (deleted) | 3 → SROC (`movingTheMorningTimeLater…`, `switchingToMorningModeAfterItsTime…`, `catchUpAfterTheAlarmWasDelivered…`, now delivered through `deliverAlarm`); 3 removed | SROC `unrelatedSettingsChange…`, `dailyCatchUp…`, `switchingCandleLightingOff…`; NARB |
| VerifyLookaheadPathTest (deleted) | deliverAlarm catch-up → SROC; one-kind Omer off → RAS; 8 removed | SROC `dailyCatchUp…`; RAS overdue-Omer survive/cancel; VerifyOmerNightfallRolloverTest (VOmer) simulated week; ShiftedWindowReconciliationTest (SWR) registry; OmerNightfallRolloverTest (ONRT) last evening; RAP |
| VerifyLookaheadPlanTest (deleted) | 10 merged into RAP; 7 removed (window = today+7, late Friday run, skipped runs, hours-before never due, late after nightfall, Omer on Shabbat eves, NY fall-back) | RAP window/run-after-morning/run-before/hours-before/run-after-nightfall/counts-advance/fall-back tests; ORPV season loop |
| OmerReminderPlanTest (deleted) | 6 removed, disabled-prefs merged into ORPV, tzait call-count test removed | ORPV across-years and missing-tzait tests; the call count was an implementation detail |
| OmerNightfallRolloverSchedulingTest (deleted) | 4 removed | VOmer repeated runs / overdue previous evening / evening-off-after-midnight; ONRT run-between-midnight |
| NotificationAlarmSchedulerTest (deleted) | Year collision → rewritten on `scheduleAll` in NotificationIdentityVerificationTest (NIVT); legacy cancel → NIVT (rewritten); adjacent days, replace, cancelAll removed | RAS every-planned-alarm / rerun-replaces; VOmer one alarm per date; the single-reminder methods and cancelAll have no production caller (DRAFT-7) |
| NotificationPosterIdentityTest (deleted) | Reposting test moved to NIVT; 5 removed | NKT omer-morning/same-title/full-date/simultaneous; NIVT same-day-of-year and untagged-copy |
| VerifyTimeZoneSingletonTest (deleted) | Removed | TimeZoneChangeReminderTest Koin-singleton test (90e400f); VerifyTimeZoneCrossingTest (VTZC) eastward, which now also asserts the TASK-5 candle move (09:00 NY → 09:00 Moscow) |
| NotificationIdentityVerificationTest | 15 removed (omer season, all-categories-one-date, holiday+fast, coinciding holidays, language change, legacy hash collisions ×3, same title/name, label change, contacts without key, rescheduling extras, morning vs next evening) | NKT (plus two new pure assertions: an Adar I/II label keeps the identity; a renamed contact keeps it), the moved reposting test, RAS |
| VerifyOmerNightfallRolloverTest | 14 removed (St Petersburg 33, consecutive nights, ordinary latitude, two first-run cases, Stornoway / last night ×3, missing nightfall ×2, last window date, device behind / foreign zone, location DST) | ONRT equivalents (post-midnight, successive, ordinary, run-between-midnight, last evening 49, missing nightfall, last lookahead date, device-zone independence, Santiago DST); the Helsinki anchor moved into `oracle anchors…` |
| ReminderAlarmPlanTest | 5 removed (never due early, holy day transitions, first night from erev Pesach, end of Omer, device-zone Omer morning) | Merged `late Thursday run…`, `Pesach window…`, `first Omer night appears…`, `last Omer night…`, `zone mismatch…` |
| TimeZoneChangeReminderTest | 5 removed; Koin-singleton test kept | VTZC manifest / eastward (candle assertion moved in) / rebuild-failure / clock jump / disabled morning; SWR; SROC |
| VerifyTimeZoneCrossingTest | 4 removed (westward ×2, clock jump backward, unrelated action) | OmerTravelDeliveryTest westward replan; SWR westward shift, manual clock jumps, repeated broadcasts; the unrelated-action test checked a trivial guard |
| VerifyReschedulingEndToEndTest | 2 removed (stale alarm dropped, unrelated prefs); persisted-settings test trimmed (city/device and Omer sub-steps) | NotificationAlarmReceiverTest; AlarmSettingsTest; NARB city/device and Omer tests; `receiverOnReceiveReadsPersistedPrefs` kept |
| IntegrationVerifierSettingsFlowTest | Sleep-driven step test removed (~7 s); Koin graph test kept | AlarmSettingsTest `rebuildsOnlyWhenAlarmSettingsChange` (gains the offset step) and DailyCategorySettingsTest |
| DailyNotificationWorkerTest | `savedSettingChangesRepostOnlyTheAffectedCategory` | DailyCategorySettingsTest; the worker's own refresh / stale-run / fast-position tests |
| DeviceVsDisplayCityTest | DST morning, row 11, Jerusalem device | RAP fall-back offsets; ONRT run-between-midnight; `the selected city changes no reminder at all`, row 2 |
| PostMidnightCandleLightingTest | Old reconstruction would fire a day early | `hours-before reminder fires before the next-day lighting…` asserts the exact trigger and not 30 May |
| PostMidnightHavdalahTest | Ordinary and consecutive-day ends | HolyDayTransitionsTest ordinary and Rosh Hashanah tests (full ObservanceEnd) |
| BirthdayNotificationTextTest | `systemDefaultOnHebrewDevice` | `hebrewDevice` (same qualifier and body) and `systemDefaultKeepsDeviceLanguage` |
| ReminderAlarmSchedulingTest | Overdue-kept / unplanned-cancelled | `undelivered overdue Omer alarms survive…` and `alarms in the window that are no longer planned are cancelled` |

### ui: calendar, events, birthdays, day detail, calendar selection; verifyio (294 → 218 @Test; 3 files deleted)
| File | Removed / merged | Reason (→ remaining coverage) |
|---|---|---|
| verifyio/VerifyBirthdayEditorRaceTest (deleted) | 6 | ContactBirthdayViewModelIoTest (IoTest): picks and selections during a load, edited fields win, repeated load, loading another record |
| verifyio/VerifyCancelledCallerErrorTest (deleted) | 8 (5×4 context grid with printlns, active-caller errors, NonCancellable, file read, superseded pick/load) | data/ProviderIoTest (cancelled Main.immediate/Unconfined/IO callers, live caller, new `cancelledCallerNeverReceivesALateValue`); ContactBirthdayRepositoryIoTest; IoTest superseded pick/load. The app does not use NonCancellable |
| verifyio/VerifyImportParseCostTest (deleted) | 1 | Timing benchmark whose only assertion held by construction |
| verifyio/VerifyBirthdayLoadLifecycleTest | 10 of 12 | IoTest repeated-load / choice / another-record / save-during-load / superseded-pick tests. Two removed tests covered states the app cannot reach (one view model per route; the pick button only shows without a contact). Kept: resumed-but-unapplied selection, save during first load |
| verifyio/VerifyCandidateIoTest | 11 of 16 (export merged) | data/SystemCalendarRepositoryIoTest and ContactBirthdayRepositoryIoTest cancellation; EventsFileIoTest delete failure (now also asserts the birthday stays listed), restore-removed, import off main (now also asserts the stream closes), oversize, unreadable import, export failure, and JSON+CSV export; IoTest picks/loads |
| verifyio/VerifyProviderMainThreadTest | 5 of 6 | SystemCalendarRepositoryIoTest responsiveness; IoTest load/save/failure off main; repository off-main tests and the reactive-refresh end-to-end tests. Kept: updating an existing birthday row (data safety) |
| verifyio/VerifyCalendarSelectionLatestLoadTest | 4 of 6 | SystemCalendarRepositoryIoTest slower-earlier / pending-revocation / superseded-failure; kept: late success dropped, toggle during reload |
| ui/calendar/ReactiveCalendarRefreshTest | 6 of 8 | VerifyReactiveRefreshEndToEndTest (Room insert/edit/delete, cached neighbours, Hebrew mode) and VerifyReactiveRefreshLifecycleTest (paused changes, resume without change, observer release); EventDataChangesTest |
| ui/calendar/CalendarModeSelectorTest | 7 of 10 (1 merged) | `repeatedSelectionNeverInverts` (levana-5xh); a11y action, Enter key, RTL mirroring and 48dp target are Compose/M3 behaviour |
| ui/calendarselection/CalendarSelectionScreenTest | 5 taps merged into `aTapAnywhereOnTheRowTogglesItOnce`; a11y/Enter/RTL removed | `eachCalendarIsOneLabeledCheckbox` (463386e); framework behaviour |
| ui/events/AddEditEventViewModelTest | Restored-draft and process-death tests merged; 3 removed (stored year shown, new event year, Adar II→Adar) | `aStoredEventOpensLoadingAndLoadsOnce`; `newEventHonoursTheDateOverride` (049c450); EditorDayClampCases `adarI30ThenAnOrdinaryYear` |
| ui/birthday/ContactBirthdayViewModelTest | 4 (new birthday year, set year, Adar II→Adar, select contact with birthday) | `newBirthdayHonoursTheDateOverride`; `enteredYearStaysInTheSupportedYears`; EditorDayClampCases; IoTest pick tests |
| ui/birthday/ContactBirthdayViewModelIoTest | `anUneditedLoadStillShowsTheStoredDate` | `aLoadOfAnotherRecordReplacesThePendingOne`; `openingAStoredDay30ThatExistsKeepsIt` |
| ui/events/DeleteActionLabelsTest | `keyboardActivatesDeleteButton` | Compose behaviour; `birthdayRemoveConfirmsAndTargetsThatContact` |
| ui/daydetail/IntegrationVerifierSupersededLoadTest | Cancelled-vs-active caller test (late-value case moved to ProviderIoTest) | ProviderIoTest; the 31af9f6 view-model regression stays |

### ui: other, device, widget, update (243 → 199 @Test; 250 → 200 runs)
| File | Removed / merged | Reason (→ remaining coverage) |
|---|---|---|
| ui/settings/SettingsCheckboxRowTest | 5 of 11 (unchecked state, row tap, a11y action, Enter, RTL) | `halachicTimesSectionExposesOneCheckboxPerZman`, `tapOnLabelTogglesOnce`, `exposesOneLabeledCheckbox` (fe7d0c4/463386e); framework behaviour; HE settings screenshots |
| ui/settings/SettingsStepperRowTest | 6 of 16 (generic bounds ×2, step once, a11y action, Enter, RTL) | The real-section bounds tests (candle-lighting morning time, Omer morning time, holiday days, hours before); `keyboardFocusStaysInRowWhenReachingBound` (levana-419); `buttonsAreSeparateContextualControls…` |
| ui/theme/AppearanceThemeTest | 4 of 7 | MainActivityThemeTest system/forced tests; `material you on/off…` tests with identical expectations |
| MainActivityThemeTest | 3 holiday-theme tests | WidgetThemeTest `active holiday theme follows the date, the setting and the forced theme`; `resolveHolidayTheme` is a null guard around it |
| ui/walkthrough/WalkthroughSelectionTest | 4 (upgrade, new install, deep link, replay) | `theAgendaScreenFollowsDays…`, `aFreshInstallSeesEveryScreenInOrder` + registry test; WalkthroughViewModelTest deep-link and replay tests |
| ui/walkthrough/WalkthroughViewModelTest | `addCityOpensAndClosesThePicker` removed; `nothingLeftToSeeShowsNothing` merged into `skipMarksTheWholeRunSeen…` | Two one-line flag setters; the merged assertions are kept |
| ui/walkthrough/WalkthroughLaunchTest | `testsNeverSeeItUnlessTheyAsk` | Tested the harness default: every harness test's launch would fail otherwise; WalkthroughViewModelTest `withoutTheGate…` |
| ui/walkthrough/WalkthroughNextScrollTest | TalkBack no-label test merged into `aPageThatFitsAdvancesOnTheFirstTap` | Same setup; both images unchanged |
| ui/agenda/AgendaTapTest | Phone-mode runs of the 6 card/toolbar tests | Only the rail handler depends on the panes (AgendaScreen.kt); the rail runs in both layouts in `AgendaRailTapTest` |
| ui/agenda/AgendaViewModelTest | Inside/outside-window test merged into the TASK-59 rail test (+3 assertions) | Same scenario |
| ui/navigation/LevanaAppNavigationTest | Back-arrow test merged into `drawerItemsNavigateToEachDestination` | Saves one MainActivity launch; all checks kept |
| ui/navigation/ZoneMismatchNoticeTest | `aFixThatFitsOrNoFixShowsNothing` (sleep-based negative) | ZoneMismatchTest fallback and fitting-zone tests; the shows-once test covers the key clearing |
| ui/settings/CityIncalculableTimesNoteTest | `hebrewNote` | Pinned a translation string with no arguments; lint MissingTranslation |
| ui/settings/NotificationSwitchTest | `grantedEnablesOnlyThePendingSwitch` | `everySwitchMapsToItsIntent` (granted = true for all 7) |
| ui/settings/SettingsTimeFormatTest | Noon-reads-AM pin merged into `englishLabelsAcrossTheStepperRange` | Pin kept (TASK-32 open) |
| ui/theme/HolidayThemeLabelTest | `labels map to the expected holidays` | Restated the `when`; distinct-labels test kept |
| ui/zmanim/DisplayCityZmanimTest | Two `getString` label tests | No project code under test |
| device/DeviceContextTest | `theRealClockIsUnshifted` removed; position test merged | java.time behaviour; same fixture |
| update/UpdateSourceTest | 4 same-branch installer tests merged into one | Same `else -> OtherInstaller` branch; all 11 package names kept |
| widget/MonthWidgetSnapshotsTest | Today-once and refresh merged into the month test; device-zone-midnight test removed | TodayWidgetSnapshotsTest device-zone test; DeviceContextTest midnight; WidgetThemeTest |
| widget/TodayWidgetSnapshotsTest | High-latitude no-next-zman | ZmanimHighLatitudeTest `widget next zman skips the polar night's nightfall` |

### data / domain (262 → 209 @Test)
| File | Removed / merged | Reason (→ remaining coverage) |
|---|---|---|
| data/VerifyHolyDayTransitionsTest | 3 "baseline failure" tests (Shabbat→Pesach 2025, RH 2024, Simchat Torah 2024) | The 2024-2040 independent-oracle sweep checks the same dates and calls. The sweep is **strengthened**: it now also checks `ObservanceEnd.includesYomTov` from a Hebrew-date oracle |
| data/HolyDayTransitionsTest | Kept whole | Readable named halachic scenarios: the home for those cases after the notification copies went |
| data/YahrzeitMissingDayTest | 6 of 10 (fullMatrix, first-anniversary length, target before death, no-previous-year dependence, real days, fixture self-check); Cheshvan/Kislev other days merged into YahrzeitAdarRulesTest | `matchesTheSpecTableForEveryYear`: independent oracle, deaths 5760-5800 × targets 5700-5900 × all settings |
| data/YahrzeitAdarRulesTest | 2 (fixture self-check / defaults, day-30 Adar I real days) | YahrzeitRulesPreferenceTest defaults; `section1Day30OfAdarI` (54 rule sets); PersonalEventRepositoryAdarTest three-path test. `otherMonthsAreUnaffectedBySettings` **strengthened** to days 1/10/29 |
| data/HebrewDateMatcherTest | 5 removed, 2 merged | `adarMatrix` (027379f) rows; YahrzeitAdarRulesTest unknown-year and default tests; `monthsOtherThanAdarNeverMove` |
| data/Day30BirthdaysAndEventsTest | 30 Cheshvan, 30 Kislev, other days unmoved | YahrzeitMissingDayTest `nonYahrzeitEventsIgnoreTheSetting`; YahrzeitAdarRulesTest `nonYahrzeitEvents…` |
| data/PersonalEventRepositoryAdarTest | `bothAdarsAreTwoLabelledOccurrencesOnEveryPath` | `defaultSettingsShowAnOrdinaryYearAdarYahrzeitOnBothAdars`, `firstYearExceptionAppliesOnEveryPath` |
| data/ZmanimHighLatitudeTest | White-night agenda havdalah and Omer removed; midnight-sun twilight merged | Polar agenda test; ONRT missing nightfall; the merged test keeps all null asserts |
| data/ZmanimRepositoryTest | Test-only `getSunsetTime` test removed; renamed Sof Zman Tefillah merged into TerminologyTest | Sea-level sunrise/sunset test (db0a503); TerminologyTest also gains the only test of the default selection |
| data/RoshChodeshMevarchimTest | Rosh Hashana not Rosh Chodesh | CalendarPresentationTest same date and label |
| data/SystemCalendarRepositoryTest | 11 of 12 | SystemCalendarVerifierTest extreme offsets, exclusive ends, DST start of day (1696178), fall-back night, months-long events, recurring colours; SystemCalendarCoveredDatesTest |
| data/SystemCalendarVerifierTest | Six-week grid, NY midnight end | Same zone/edges in `all-day keeps date at extreme offsets`; Havana DST end test (±1 ms) |
| data/EventDataChangesTest | Room inserts signalled | Room's tracker; VerifyReactiveRefreshEndToEndTest via real Room |
| data/CurrentLocationNameTest | 3 of 5 | `switchingTheLanguageAfterTheFix…` (both names), `legacyStoredNames…`, ResolvePlaceNamesTest unnamed fix |
| data/ResolvePlaceNamesTest | Locale lookup, offline failure | `each language gets its own name…`, `one language failing keeps the other` |
| data/ZmanNamesTest, AppearancePreferenceTest | Merges within the file | All asserts kept |
| domain/model/HebrewMonthTest | 2 tautologies | `transliteratedMonth` is `englishName`; spellings pinned by HebrewDateTextTest/TerminologyTest |
| domain/model/SupportedHebrewYearsTest | `coerce` (stdlib `coerceIn`) removed; range pin merged | Range still pinned |

## Coverage kept (AC #2)

- **Halachic and calendar:**
  - VerifyHolyDayTransitionsTest sweep (strengthened) plus HolyDayTransitionsTest
  - ZmanimHighLatitudeTest
  - RoshChodeshMevarchimTest (molad vs published table)
  - Yahrzeit/Adar/day-30 spec tables
  - DayCardsTest (parasha, molad, Omer, day counts, post-midnight chatzot)
  - MoladTextTest, OmerCardTextTest
  - PostMidnightCandleLightingTest and PostMidnightHavdalahTest (TASK-15/16)
  - ONRT and the kept VOmer tests (post-midnight Omer, the only Omer-morning-across-DST test)
  - ORPV, HolidayRemindersTest (TASK-54), NotificationTextsTest
- **Scheduling and reconciliation:**
  - RAP (merged planner file), RAS, SROC (64ce0fe + moved cases), SWR (TASK-18)
  - OmerTravelDeliveryTest (TASK-17)
  - VTZC (TASK-5 Moscow case and manifest), TimeZoneChangeReminderTest (90e400f)
  - NARB, NotificationAlarmReceiverTest, NIVT/NKT (577c17f, year collision now on `scheduleAll`)
- **Data safety:**
  - LevanaDatabaseUpgradeTest, LocationModeMigrationTest, IsraelModeTest, LegacyMinhagPreferenceTest, YahrzeitRulesPreferenceTest, TerminologyTest selection migration
  - EventSerializerTest, EventsFileIoTest (now JSON + CSV export), EventsImportTest
  - ContactBirthdayRepositoryIoTest, ContactBirthday*ViewModel*Test, VerifyProviderMainThreadTest existing-row update
  - data/ provider IO tests
- **Named regressions:** every TASK-/levana-/commit-named test listed as only-coverage by the reviews stays or was moved (moves listed above).

## Limitations

- **Per-commit builds.** The commits are split by area for review, and only the final tree was built and run. Intermediate commits were not built one by one; they are expected to compile, since no area's change depends on another's helpers, apart from the ProviderIoTest addition, which is in the verifyio commit.
- **`VerifyTimeZoneCrossingTest::explicitLocationZoneStaysTiedToLocation`.** It now names Moscow as the review asked, but Moscow and Jerusalem are both UTC+3 on that April 2030 date, so it is no stronger than before. A winter date would tell them apart. Not done here.
- **NIVT legacy test.** On `scheduleAll`, a same-date legacy alarm for an unplanned reminder is cancelled as stale, which is production behaviour. The unrelated legacy candle alarm therefore moved to the next day's request code.
- **Robolectric-heavy tests.** Several pure-logic tests still run under Robolectric (PermissionSettingsTest, TerminologyTest 1–2, IsraelModeTest 3 tests, AppearanceThemeTest). Moving them to JVM classes would save a little more time; this was left out to keep the diff reviewable.
- **Not done here.** StoreScreenshotTest was not run with `-Plevana.store.shots` (fastlane/ untouched). No emulator check was needed: there is no device-visible change.

## Drafts filed

- DRAFT-6: Tisha B'Av start uses elevation-adjusted sunset; fast-time values are not asserted.
- DRAFT-7: Production API that only tests call (NotificationAlarmScheduler single-reminder methods, getSunsetTime).
- DRAFT-8: Halachic coverage gaps (parasha Israel/Diaspora, special Shabbatot, Purim/Shushan Purim, non-default candle offset, calendar facts asserted only in a widget test).
- DRAFT-9: Notification coverage gaps (boot rebuild, DST fall-back morning, Israel/Diaspora switch with a pending alarm, FakeContactsProvider ignores update values).

2026-12-16 coordinator: merged in 1fcf0f3; clean local gate passed with 210 baselines (none reappeared); CI on master passed (run 49729976604, 7m21s vs 10m33s before). Branch drafts DRAFT-6..9 re-filed on master as DRAFT-8..11.
<!-- SECTION:NOTES:END -->
