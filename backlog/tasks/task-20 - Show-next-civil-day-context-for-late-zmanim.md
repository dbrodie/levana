---
id: TASK-20
title: Show next-civil-day context for late zmanim
status: To Do
assignee: []
created_date: '2026-10-21T11:19:37Z'
updated_date: '2026-12-23T14:35:27Z'
field_updated_at:
  content: '2026-12-23T14:35:27.498Z'
labels:
  - curated-import
  - source-specs
dependencies:
  - TASK-133
references:
  - levana-aw1
priority: low
type: chore
ordinal: 20000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Source: specs/TASKS.md — remaining findings: Show next-day context for late zmanim (Open)

Indicate when a displayed nightfall or fast-end time belongs to the following civil day. This is display context, distinct from preserving candle-lighting and havdalah instants in notification planning.

Review basis: document-only curation from specs/TASKS.md and specs/rfes/. No code verification is claimed.

Related specifications:
- specs/rfes/fix-omer-nightfall-rollover.md
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 Displayed nightfall and fast-end times that occur on the following civil day carry clear next-day context. English and Hebrew presentations are understandable. Ordinary same-day times retain their normal presentation.
- [ ] #2 The Zmanim screen marks every time that falls on the following civil day, in English and Hebrew
- [ ] #3 The next-zman logic (widget and day panel) includes the previous day's still-pending times, such as chatzot halaylah between civil midnight and chatzot
- [ ] #4 Verified on the final TASK-133 method rows with scripts/dayinfo and Roborazzi renders (summer New York and London)
<!-- AC:END -->

## Implementation Notes

<!-- SECTION:NOTES:BEGIN -->
Coordinator check (2026-12-23, master f53bdab9): half done. The day cards already mark next-day times ("…, tomorrow": sheet_tomorrow_time, DayCards.kt Tisha B'Av eve card and Friday's Shabbat times). Not done: the Zmanim screen has no next-day marker (New York 2027-07-02 lists Chatzot halaylah 01:00 under 2 July), and the widget's next-zman logic skips that chatzot halaylah between civil midnight and chatzot (DRAFT-72, folded in here, below). TASK-133's new late rows (Rabbeinu Tam, 72-minute nightfall in UK summers) make this more common. Owner (2026-12-23): fold DRAFT-72 in; start this task after TASK-133 finishes, on the final method rows.

Folded from DRAFT-72:
Origin: TASK-121 halachic review, Astra finding 13 (Medium) — /tmp/task-121-reviews/astra/REPORT.md, "/tmp/task-121-reviews/astra/data/New York.txt" around line 4017. Owner (2026-12-23): save the information as a draft to look at later.

In plain terms: chatzot halaylah (halachic midnight) usually falls after civil midnight, e.g. 01:00. The app files that 01:00 under the previous day's list. At 00:15 on 3 July (New York), tonight's chatzot halaylah (01:00 on 3 July) is still ahead, but the "next zman" logic looks only at 3 July's and 4 July's own lists; 3 July's own chatzot halaylah is the one at 01:00 on 4 July. So for the 45 minutes between civil midnight and chatzot halaylah, a user who selected chatzot halaylah sees the widget's "next" skip it and point at a later time.

Code: widget/WidgetZmanim.kt (next zman from today's list, then tomorrow's), ui/daydetail/DayCards.kt (scans only the displayed rows).

Proposal (from the review): when finding the next time, also include the previous day's still-pending chatzot halaylah, and label it "tonight" or with its civil date. Keep the day grouping for browsing. Re-check after TASK-133 (zmanim methods), which redefines chatzot halaylah per method.
<!-- SECTION:NOTES:END -->

## Beads history

```json
{
  "_type": "issue",
  "id": "levana-aw1",
  "spec_id": "specs/TASKS.md",
  "owner": "dbrodie@gmail.com",
  "created_by": "Daniel Brodie",
  "external_ref": "specs-import:followup-late-zmanim",
  "metadata": {
    "import_key": "followup-late-zmanim",
    "review_basis": "documents-only",
    "import_source": "specs/TASKS.md — remaining findings: Show next-day context for late zmanim (Open)"
  },
  "dependency_count": 0,
  "dependent_count": 0,
  "comment_count": 0,
  "original_status": "open",
  "original_priority": 3
}
```
