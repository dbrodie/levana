---
id: DRAFT-72
title: Next zman skips tonight's chatzot halaylah between civil midnight and chatzot
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
labels:
  - zmanim
  - widgets
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review, Astra finding 13 (Medium) — /tmp/task-121-reviews/astra/REPORT.md, "/tmp/task-121-reviews/astra/data/New York.txt" around line 4017. Owner (2026-12-23): save the information as a draft to look at later.

In plain terms: chatzot halaylah (halachic midnight) usually falls after civil midnight, e.g. 01:00. The app files that 01:00 under the previous day's list. At 00:15 on 3 July (New York), tonight's chatzot halaylah (01:00 on 3 July) is still ahead, but the "next zman" logic looks only at 3 July's and 4 July's own lists; 3 July's own chatzot halaylah is the one at 01:00 on 4 July. So for the 45 minutes between civil midnight and chatzot halaylah, a user who selected chatzot halaylah sees the widget's "next" skip it and point at a later time.

Code: widget/WidgetZmanim.kt (next zman from today's list, then tomorrow's), ui/daydetail/DayCards.kt (scans only the displayed rows).

Proposal (from the review): when finding the next time, also include the previous day's still-pending chatzot halaylah, and label it "tonight" or with its civil date. Keep the day grouping for browsing. Re-check after TASK-133 (zmanim methods), which redefines chatzot halaylah per method.
<!-- SECTION:DESCRIPTION:END -->
