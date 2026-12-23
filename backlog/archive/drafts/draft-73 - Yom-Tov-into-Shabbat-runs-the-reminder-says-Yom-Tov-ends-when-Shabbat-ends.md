---
id: DRAFT-73
title: 'Yom Tov into Shabbat runs: the reminder says "Yom Tov ends" when Shabbat ends'
status: Draft
assignee: []
created_date: '2026-12-23T12:56:05Z'
labels:
  - notifications
  - wording
  - halacha
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Origin: TASK-121 halachic review, Astra finding 10 ("night lighting" bullet) — /tmp/task-121-reviews/astra/REPORT.md. Owner (2026-12-23): create a draft.

When Yom Tov runs straight into Shabbat (or Shabbat into Yom Tov), the candle-lighting reminder's second part says "Yom Tov ends <time>" for the end of the whole run, even when the day that ends is Shabbat. Example: 2026-04-01 (New York) the reminder says "Yom Tov ends Saturday 20:05", but Saturday's end is Shabbat ending after Friday Yom Tov. String: res/values/localized_ui_strings.xml notification_candle_lighting_body_with_yom_tov_end "Candle lighting at %1$s · Yom Tov ends %2$s" (and Hebrew); built in notifications/NotificationTexts.kt.

Proposal: name the day that actually ends ("Shabbat ends" when the run's last day is Shabbat, "Yom Tov ends" otherwise), or "Shabbat / Yom Tov ends" for mixed runs. Coordinate with TASK-128 (Yom Kippur: "fast ends") and DRAFT-45 (the erev reminder's later lines).
<!-- SECTION:DESCRIPTION:END -->
