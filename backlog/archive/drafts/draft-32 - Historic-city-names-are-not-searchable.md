---
id: DRAFT-32
title: Historic city names are not searchable
status: Draft
assignee: []
created_date: '2026-12-16T12:14:58Z'
labels:
  - city-picker
  - data
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
GeoNames flags names such as Bombay (Mumbai) as historic, and the build leaves historic alternate names out, so "Bombay" finds nothing. Some users still search by old names. Found in TASK-57.17.

Proposal: include historic alternate names as search keys ranked below every current name, if the APK size allows (measure the asset size change).
<!-- SECTION:DESCRIPTION:END -->
