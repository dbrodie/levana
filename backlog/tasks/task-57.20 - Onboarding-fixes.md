---
id: TASK-57.20
title: Onboarding fixes
status: In Progress
assignee:
  - '@claude'
created_date: '2026-11-01T11:34:00Z'
updated_date: '2026-12-23T18:25:03Z'
field_updated_at:
  content: '2026-12-23T17:52:57.410Z'
  status: '2026-12-23T18:25:03.444Z'
  assignee: '2026-12-23T18:25:03.444Z'
labels:
  - design-review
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
- [ ] #1 Changes designed against specs/DESIGN.md, implemented and checked with renders
- [ ] #2 Existing users who completed the old walkthrough don't see the merged pages as new; only pages introducing content they haven't seen are shown (tested with the old seen-page state)
- [ ] #3 The walkthrough's sample month draws the grid's current chips (DRAFT-39)
- [ ] #4 No sample text is cut off in the walkthrough in English or Hebrew, including the Agenda sample's candle-lighting basis line (DRAFT-57)
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator check (2026-12-23): O5 done (blocked permission shows Open settings, WalkthroughComponents.kt:118); O3 Israel/Diaspora done (TASK-126). Still open: 10 pages (11 with TASK-133.2's method step), language only on the last page. Proposed 8 pages: 1 Welcome with language; 2 Location; 3 Israel/Diaspora; 4 Zmanim method; 5 Calendar (days, Shabbat and holidays merged with Agenda); 6 Personal events; 7 Reminders and device calendars; 8 Widgets and appearance. Owner (2026-12-23): its own task, right after TASK-133.2.

Owner (2026-12-23): the proposed 8 pages are approved (1 Welcome with language; 2 Location; 3 Israel/Diaspora; 4 Zmanim method; 5 Calendar = days/Shabbat/holidays + Agenda; 6 Personal events; 7 Reminders + device calendars; 8 Widgets + appearance). Existing users do not see the reorganised walkthrough. They still see, once, any page that introduces something they haven't seen, as the walkthrough already does for new pages (e.g. TASK-133.2's method step). A merged page whose content they have already seen must not count as new: map the old page ids to the merged ones so the 'seen' state carries over. Only genuinely new content shows.

Folded in (owner, 2026-12-23): DRAFT-39, the walkthrough's sample month still shows the old "Candles" and generic "Yahrzeit" chips; make its chips follow the real grid (candle glyph + time, havdalah flame + time, event names), e.g. by reusing DayChipView. DRAFT-57, the walkthrough's sample Agenda cuts the candle-lighting basis line to "40 min before sun…" in English; widen the list or let the line wrap. Both drafts archived. Evidence in the archived drafts.
<!-- SECTION:NOTES:END -->
