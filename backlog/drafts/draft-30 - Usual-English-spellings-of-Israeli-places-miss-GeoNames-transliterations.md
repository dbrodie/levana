---
id: DRAFT-30
title: Usual English spellings of Israeli places miss GeoNames' transliterations
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - city-picker
  - data
  - search
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Search matches whole words and word prefixes, so a usual English spelling does not find a place GeoNames spells with its BGN transliteration and no English alternate name: "Kochav Yaakov" misses *Kokhav Ya‘aqov* (8,194 people), "Beit Aryeh" misses *Bet Arye*, "Mitzpe Yericho" misses *Miẕpé Yeriẖo*, "Maale Efraim", "Maale Michmash", "Neve Tzuf", "Kfar Tapuach", "Maskiot", "Matityahu" likewise; the Hebrew name always finds them. Found in TASK-57.17 by checking ~130 common spellings of communities in Judea and Samaria against the asset (script: `/Users/daniel/.paseo/evidence/task-57.17/judea-samaria/find.py`). The same applies to the rest of Israel (*Kefar*, *Qiryat*, *Ẕ*, *H̱*). Ma'ale Adumim and Modi'in Illit, the two big cases, were given their official names in `english_overrides.tsv`.

Proposal: fold common transliteration variants on both sides of the match in `CityNormalizer`/`normalize()` (k/q, kh/ch, tz/z/ẕ, single/double letters, final h, "bet"/"beit"), or add the usual spellings as search keys in the data script; measure the effect on result quality and key size first.
<!-- SECTION:DESCRIPTION:END -->
