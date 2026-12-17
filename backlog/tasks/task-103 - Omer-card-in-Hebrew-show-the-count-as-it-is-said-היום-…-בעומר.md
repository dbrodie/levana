---
id: TASK-103
title: 'Omer card in Hebrew: show the count as it is said (היום … בעומר)'
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-15T22:54:41Z'
updated_date: '2026-12-17T08:31:13Z'
labels:
  - omer
  - hebrew
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Owner decision 2026-12-17: don't follow the Figma Omer frame; pick a simple, solid solution.

Today the Hebrew Omer card (day panel, ui/OmerCountText.kt omerCardText) shows the short KosherJava label plus weeks, e.g. 'ט״ז בעומר, שהם שבועיים ושני ימים'. Hebrew users expect the count as it is said.

Decision:
- Hebrew only: the card text becomes the full counting sentence, one fixed nusach with בעומר (matches the app's existing ל״ג בעומר labels; no setting):
  - day 1: 'היום יום אחד בעומר'
  - days 2–6: 'היום שלושה ימים בעומר'
  - day 7+: 'היום שמונה ימים, שהם שבוע אחד ויום אחד בעומר'; whole weeks 'שהם שני שבועות בעומר' etc.
  - numbers in words with correct gender and the traditional forms (e.g. אחד עשר יום, עשרים יום, שלושים ושלושה יום, ארבעים ותשעה יום; days 11+ use 'יום', 2–10 use 'ימים').
- English unchanged. Card layout unchanged (no subtitle/second line). Omer notifications unchanged unless they already reuse omerCardText.
- Implementation: a small pure formatter (no Context) with a unit test covering all 49 days against a hand-checked table; Hebrew screenshot baselines re-recorded.
<!-- SECTION:DESCRIPTION:END -->
