---
id: TASK-120
title: 'Debug helper: print a day''s times, holidays and reminders without the emulator'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-20T21:26:18Z'
updated_date: '2026-12-20T21:26:19Z'
labels:
  - tooling
  - testing
dependencies: []
priority: medium
ordinal: 133000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner request (2026-12-20): a small helper debug tool that shows what the app would show the user for a date or date range: candle lighting and havdalah, halachic times, holidays, parasha, fasts and so on. It's for debugging and testing without running the app in an emulator. Keep it simple.

**Requirements**
- **Reuse the app's real code** (ZmanimRepository, the calendar/holiday repository, the Agenda assembler, the reminder plan where practical) so the output is what the app computes, not a reimplementation. If a piece needs Android (Context, resources), use the same formatting rules or a thin adapter; note any gap.
- **One command** from the worktree root, for example `scripts/dayinfo 2026-09-12` or `./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" :app:dayInfo --args="..."`. Use the lightest mechanism that works, such as a main function in the test source set run by a small JavaExec task or a wrapper script. Don't add a new Gradle module or restructure the build unless unavoidable (the owner doesn't want build tinkering).
- **Inputs:** a date or date range; a location (a bundled city name, or lat/lon/elevation/time zone); Israel/Diaspora; candle-lighting offset; optional English or Hebrew. Default to Jerusalem, Israel mode, today, and the app's default settings.
- **Output per day, plain text:**
  - Gregorian and Hebrew date;
  - holidays and observances (Rosh Chodesh, fasts with start and end, Omer count, Chanukah day, day n of m);
  - parasha;
  - candle lighting and havdalah (including mid-run Yom Tov lighting);
  - the halachic times the day sheet shows (default selection; a flag for all);
  - what reminders would be scheduled and their text, if the reminder plan can be called without Android.
- **Docs:** a short README section, and a line in the android-debug skill's SKILL.md and AGENTS.md (Build & Test) saying when to use it.
- **A unit test** that runs the tool's core for a known date and checks a few values, so it can't rot silently.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 One documented command prints a day's (or range's) dates, holidays, parasha, candle lighting/havdalah, fast times, Omer and halachic times, computed by the app's own code
- [ ] #2 Location, Israel/Diaspora, candle offset and language are options, with sensible defaults
- [ ] #3 Reminder plan output included, or the gap documented
- [ ] #4 A unit test covers the tool's core; full gate passes; docs updated
<!-- AC:END -->
