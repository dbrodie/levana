---
id: DRAFT-53
title: >-
  A location fix outside Israel with an Israeli device zone gets Israel's
  candle-lighting custom
status: Draft
assignee: []
created_date: '2026-12-21T19:46:16Z'
labels:
  - candle-lighting
  - zmanim
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found in TASK-125.2. `CandleLightingCustoms` decides "in Israel" for a place with no country code (every GPS fix, older saved cities) by its time zone, and a fix always carries the device's zone (`PreferencesRepository` re-zones it). A device left on Asia/Jerusalem while abroad (manual zone, some travellers) therefore gets 20 minutes instead of 18 at its fix, and an Israeli fix with a foreign device zone gets 18 instead of 20. Inside the seven municipal boundaries the coordinates decide, so only "rest of Israel" vs "Diaspora" is affected (2 minutes).

Repro: `VerifyReschedulingEndToEndTest` stores a New York fix; on a JVM whose zone is Asia/Jerusalem, LocalCustom gave New York 20 minutes (the test now sets an own 18 for that reason).

Proposal: for a place without a country code, decide Israel by coordinates (a coarse Israel + Judea and Samaria polygon from the same OSM source as `CandleLightingBoundaries`), falling back to the zone only when that is unavailable.
<!-- SECTION:DESCRIPTION:END -->
