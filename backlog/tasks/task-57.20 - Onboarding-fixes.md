---
id: TASK-57.20
title: Onboarding fixes
status: Done
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-23T19:14:34Z'
field_updated_at:
  status: '2026-12-23T19:14:34.502Z'
  assignee: '2026-12-23T18:25:03.444Z'
  labels: '2026-12-23T18:30:29.209Z'
  content: '2026-12-23T19:14:34.502Z'
labels:
  - design-review
  - store-listing
dependencies:
  - TASK-133.2
references:
  - specs/reviews/2026-11-01-figma-design-review.md
parent_task_id: TASK-57
priority: medium
type: chore
ordinal: 90000
workflow_history:
  - at: '2026-12-23T18:25:03Z'
    from: To Do
    status: In Progress
  - at: '2026-12-23T19:01:23Z'
    checked: {ac: [1, 2, 3, 4]}
  - at: '2026-12-23T19:14:34Z'
    from: In Progress
    status: Done
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Onboarding improvements: page count and order (language/region early), the >9-page counter fallback, and the denied-permission action. Related: TASK-55 (single source for walkthrough content).

Findings (from specs/reviews/2026-11-01-figma-design-review.md):
- **O3** (Medium) — Walkthrough flow. 9 pages, Israel/Diaspora never asked, language choice is on page **9**. A Hebrew speaker on an English-system device reads 8 English pages first. *Why:* Long first-run; the one decision that changes halachic output is auto-detected silently. *Reviewer suggestion:* Put language + Israel/Diaspora confirmation on page 1 ("Detected: Israel · Change"). Cut to 5–6 pages; merge Widgets+Appearance; merge Agenda into Calendar.
- **O4** (Low) — Bottom bar (51:437). Dots are centred while Back/Next are at the edges; the dots row has 9 dots at 8 dp — fine, but "n of m" fallback above 9 pages is spec'd, indicating awareness the flow is at its limit. *Why:* Signal to shorten. *Reviewer suggestion:* See O3.
- **O5** (Low) — Permission panel Denied variant (51:454). "Not allowed. Everything else works, and you can allow it later from Settings." still offers "Use my location" — on permanent denial this button can't open the system prompt. *Why:* Dead button. *Reviewer suggestion:* Change CTA to "Open settings" in the Denied state.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Changes designed against specs/DESIGN.md, implemented and checked with renders
- [x] #2 Existing users who completed the old walkthrough don't see the merged pages as new; only pages introducing content they haven't seen are shown (tested with the old seen-page state)
- [x] #3 The walkthrough's sample month draws the grid's current chips (DRAFT-39)
- [x] #4 No sample text is cut off in the walkthrough in English or Hebrew, including the Agenda sample's candle-lighting basis line (DRAFT-57)
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
1. Registry (WalkthroughRegistry, FeatureScreen): 8 screens in the owner's order. Unchanged ids for welcome-hebrew-calendar, zmanim-location, israel-diaspora, zmanim-method, personal-events. Merged pages get new ids with FeatureScreen.replaces (the old ids they merge): calendar = {days-shabbat-holidays, agenda}; reminders-device-calendars = {reminders, device-calendars}; widgets-appearance = {widgets, appearance}. Old ids are retired, never reused.
2. Seen rule (WalkthroughSelection.onLaunch): a screen is seen if its id is seen, or if all the ids it replaces are seen. A merged page shows only when some of its content is new to the user. Examples: an 11-page user sees nothing; a pre-TASK-133.2 user sees only zmanim-method; a pre-TASK-8 user (agenda unseen) sees the calendar page, because the Agenda is new to them. Seen marking records the new id.
3. Permissions: FeatureScreen.permission becomes a list (permissions). Page 7 asks for notifications and calendars in two PermissionPanels; each keeps its blocked "Open settings" state. NotNow names its permission. It moves on as before, unless another ask on the page is still pending: then that panel is marked declined (DENIED note, Allow still offered) and the page stays.
4. Language on page 1: a LanguagePanel (radio rows "עברית" / "English", each in its own language, in the panel container) under the welcome body. The selection is read from the current configuration. Choosing goes through the VM to WalkthroughDevice.setAppLanguage: LocaleManager, iw for Hebrew; for English an empty list, or "en" when the system language is Hebrew. The activity is recreated and the activity-scoped VM keeps the run and page, so every page switches language. The language segments leave the appearance illustration.
5. Illustrations: welcome month strip uses the real ui/calendar DayCell (DayChipView chips: candle glyph + time on Friday, parasha + havdalah flame + time on Shabbat, a personal event by name), laid out at phone width and scaled down (DRAFT-39). Calendar page: the Agenda sample, also at phone width and scaled, so nothing is cut (DRAFT-57), plus the halachic-times choice chips. Reminders + calendars: notification cards + the phone-calendars day. Widgets + appearance: home screen plus the four theme phones. Walkthrough-only text is allowed to wrap where it was ellipsised. No edits to ui/theme or ui/calendar (TASK-138).
6. Strings EN+HE: merged bodies, welcome language line; remove the retired pages' strings.
7. Tests: WalkthroughSelectionTest (approved 8; seen-state migration: before TASK-8, before TASK-126, before TASK-133.2, after it, partial runs), VM tests (language intent, NotNow on two-ask page), LaunchTest/NextScrollTest/Foldable/WalkthroughScreenshotTest updated; re-record baselines.
8. Docs: ARCHITECTURE_SPEC Feature Walkthrough (replaces, permissions list, language), STORE_LISTING walkthrough table, DESIGN walkthrough line if needed. Label store-listing + Store listing note.
9. Verify: full gate + verifyRoborazziDebug; review renders EN light / HE dark and audit at fontScale 2; emulator check of the language switch and the page-7 permission dialogs.
<!-- SECTION:PLAN:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator check (2026-12-23): O5 done (blocked permission shows Open settings, WalkthroughComponents.kt:118); O3 Israel/Diaspora done (TASK-126). Still open: 10 pages (11 with TASK-133.2's method step), language only on the last page. Proposed 8 pages: 1 Welcome with language; 2 Location; 3 Israel/Diaspora; 4 Zmanim method; 5 Calendar (days, Shabbat and holidays merged with Agenda); 6 Personal events; 7 Reminders and device calendars; 8 Widgets and appearance. Owner (2026-12-23): its own task, right after TASK-133.2.

Owner (2026-12-23): the proposed 8 pages are approved (1 Welcome with language; 2 Location; 3 Israel/Diaspora; 4 Zmanim method; 5 Calendar = days/Shabbat/holidays + Agenda; 6 Personal events; 7 Reminders + device calendars; 8 Widgets + appearance). Existing users do not see the reorganised walkthrough. They still see, once, any page that introduces something they haven't seen, as the walkthrough already does for new pages (e.g. TASK-133.2's method step). A merged page whose content they have already seen must not count as new: map the old page ids to the merged ones so the 'seen' state carries over. Only genuinely new content shows.

Folded in (owner, 2026-12-23): DRAFT-39, the walkthrough's sample month still shows the old "Candles" and generic "Yahrzeit" chips; make its chips follow the real grid (candle glyph + time, havdalah flame + time, event names), e.g. by reusing DayChipView. DRAFT-57, the walkthrough's sample Agenda cuts the candle-lighting basis line to "40 min before sun…" in English; widen the list or let the line wrap. Both drafts archived. Evidence in the archived drafts.

Implementation (TASK-57.20 agent, 2026-12-23):
- 8 screens: welcome-hebrew-calendar (+ language), zmanim-location, israel-diaspora, zmanim-method, calendar (new id, replaces days-shabbat-holidays + agenda), personal-events, reminders-device-calendars (new id, replaces reminders + device-calendars; asks notifications then calendars), widgets-appearance (new id, replaces widgets + appearance). Seen rule: FeatureScreen.isSeenIn: own id seen, or all replaced ids seen.
- Language on page 1: LanguagePanel (עברית / English) → WalkthroughDevice.setAppLanguage → LocaleManager (iw; English = system default, or en on a Hebrew-language device). The activity restarts in the language; the activity-scoped VM keeps the run and page.
- Two asks on one page: each PermissionPanel keeps its own blocked "Open settings" state; NotNow(permission) stays on the page while another ask is open (that ask shows the "Not allowed" note).
- DRAFT-39: the sample month draws the real ui/calendar DayCell + DayChipView (candle glyph + time, parasha + havdalah flame + time, a contact birthday by name), one week laid out at phone width (PhoneWidth) and scaled. One week because "Chayei Sarah" is cut in the real grid too (handover draft).
- DRAFT-57: the Agenda sample draws the real DayRow at phone width. The basis line was cut on a real 360dp phone too, so AgendaCard now lets candle lighting's secondary line wrap to 2 lines (CardContent.secondaryMaxLines). The only other baseline that changed is listdetail_agenda_fold8_ultra_inner_portrait_list_40_en_light (the basis wraps instead of being cut).
- Sample times: the walkthrough's typed-in times (candles 16:01, havdalah 17:34, sunrise 6:12, sunset 16:41, nightfall 17:11/17:13, Pesach 19:50) didn't match the app's calculation for Jerusalem (scripts/dayinfo 2026-10-30 --city Jerusalem: 16:15, 17:28, 05:54, 16:51, 17:11) and disagreed with the method step's live times. They now come from ZmanimRepository (SampleTimes), so every page agrees.
- Removed: the retired pages' strings (both languages) and their 18 orphaned baselines (copies in the evidence before/ folder).
- Docs: ARCHITECTURE_SPEC Feature Walkthrough, STORE_LISTING walkthrough table, DESIGN.md Layout → Walkthrough.

Verification (pre-commit tree; the commit is the task branch head):
- Gate: ./gradlew -Dorg.gradle.daemon.registry.base=... :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:verifyRoborazziDebug, BUILD SUCCESSFUL: 1488 tests, 0 failures, 9 skipped (opt-in store/dayinfo). Lint: no new issues in the touched files.
- Seen-state tests: WalkthroughSelectionTest (after TASK-133.2: nothing; before it: zmanim-method alone; before TASK-126: israel-diaspora + zmanim-method; before TASK-8: + calendar; interrupted runs; half-seen merged pairs; new ids seen by themselves). WalkthroughViewModelTest.theOldSeenStateCarriesOverToTheMergedScreens (DataStore-backed), notNowOnAScreenWithTwoAsksWaitsForTheOther, theLanguageIsChosenOnTheFirstScreenAndAppliedAtOnce. WalkthroughLaunchTest.theWelcomeScreenSetsTheAppLanguage (MainActivity → LocaleManager iw). WalkthroughPermissionPanelsTest (blocked calendar ask beside an open notifications ask).
- Renders: before /Users/daniel/.paseo/evidence/task-57.20/before/, after .../after/, 200% font audits .../audit-200-FOLD8_COVER/ and .../audit-200-FOLD8_ULTRA_COVER/ (-Plevana.audit.fontScale=2). Compared against DESIGN.md in EN light, HE dark and 200%: panels surfaceContainerLow + shapes.large like the Israel/Diaspora and method panels; Hebrew fully mirrored (dots, chips, panels); times trail; nothing cut off in EN or HE at 100% or 200% (capped 1.3 in the illustrations). Dots instead of "n of 11".
- Emulator (Levana_Agent_Template_API_36_1, read-only, own session; screenshots in .../emulator/): fresh install opens page 1 in English. Tapping עברית restarted the activity in Hebrew on page 1 with its scroll kept (cmd locale get-app-locales: [he]). On page 7 the real notifications dialog appeared and was granted ("Notifications allowed"). The calendar dialog, denied twice, showed the "Not allowed" note and "Open settings", which opened system app settings; Back returned to the walkthrough. No Levana crash in logcat (the only fatal lines are the emulator's GoogleTTS).
- Limitations: the upgrade path was checked with DataStore-backed unit tests, not by upgrading an installed older APK. The English-on-a-Hebrew-device case ("en") wasn't run on the emulator (handover draft about Settings).

Store listing: every walkthrough page changed (8 pages instead of 11, language on page 1, merged calendar, reminders + calendars and widgets + appearance pages, real month chips, the app's own sample times); store screenshots unaffected except possibly shot 4 (Agenda) on narrow widths, where the candle-lighting basis now wraps.
TASK-138 overlap: WalkthroughIllustrations still constructs JewishCalendar directly (jewishDate(), HebrewDateText calls), as before; a TASK-138 guard may list it.

Rebased on origin/master 4dfe2f14 (TASK-138, TASK-139), 2026-12-23: no conflicts. Following TASK-138, the walkthrough samples now read one Jerusalem CalendarContext (SAMPLE_CONTEXT): jewishCalendar() for dates and the parasha, its location/method/candle setting for every time, withEveningTimes(zmanim, context), and the Pesach card a copy with the page's Israel mode. The WalkthroughIllustrations exception is removed from CalendarContextSourceTest, and ARCHITECTURE_SPEC is updated. This does DRAFT-81's proposal, so the coordinator can archive DRAFT-81. Gate on the rebased tree (assembleDebug, testDebugUnitTest, lintDebug, verifyRoborazziDebug): BUILD SUCCESSFUL, 1494 tests, 0 failures, 9 skipped; every baseline verified unchanged.

CI run 51414880411 passed on master (07aa44ff1e4a05db24008712d4bdb8af9e4d2a66).
<!-- SECTION:NOTES:END -->
