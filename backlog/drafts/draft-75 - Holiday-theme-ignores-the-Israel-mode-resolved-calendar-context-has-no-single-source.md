---
id: DRAFT-75
title: >-
  Holiday theme ignores the Israel mode: resolved calendar context has no single
  source
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
labels:
  - architecture
  - holidays
  - theme
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review, Astra finding 12 (Low) — /tmp/task-121-reviews/astra/REPORT.md. Owner (2026-12-23): a draft; it looks like an architecture bug about where state is kept.

The holiday theme builds its own calendar without the user's Israel/Diaspora mode: ui/theme/HolidayTheme.kt creates JewishCalendar(date) with the default (Diaspora), even for a user in Israel. Festival colours can therefore stay on for the Diaspora's extra day in Israel (e.g. 2026-04-09, 2026-05-23, 2026-10-04 per the review). Core holiday dates and cards are unaffected because CalendarRepository passes the mode.

The wider problem: the resolved Israel mode (and similar resolved state: location, method) is not available from one place, so a component that needs a JewishCalendar can construct one itself and silently miss the setting. Proposal: one source for the resolved calendar context (Israel mode, location, zmanim method) that every consumer uses (theme, widgets, notifications, screens), and no direct JewishCalendar construction outside it; fix HolidayTheme through it. Related: the cleanup draft for a single calculation place (from the same review).
<!-- SECTION:DESCRIPTION:END -->
