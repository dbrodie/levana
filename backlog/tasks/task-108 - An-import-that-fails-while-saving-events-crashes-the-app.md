---
id: TASK-108
title: An import that fails while saving events crashes the app
status: In Progress
assignee:
  - '@claude'
created_date: '2026-12-16T12:31:31Z'
updated_date: '2026-12-17T14:52:15Z'
labels:
  - bug
dependencies: []
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Found during TASK-79 by code reading; not reproduced. `EventsViewModel.importEvents` catches parse and validation failures, but the loop that inserts the parsed events (`personalEventRepository.insert`) runs in `viewModelScope` without a catch. A database failure mid-import (disk full, a locked or corrupted database) would end the app, and the events inserted before the failure stay, so the user cannot tell what was imported.

Proposal: insert the plan in one Room transaction; on failure show a localized "Import failed. Nothing was imported." (no exception text, as TASK-79) and keep the database unchanged. Cover it with a view-model test using a DAO that throws on insert.
<!-- SECTION:DESCRIPTION:END -->
