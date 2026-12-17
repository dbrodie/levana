# TASK-57.4.1 handover

## Draft: Remove unused duplicate string settings_israel_diaspora
labels: cleanup, strings

`app/src/main/res/values/strings.xml` and `values-iw/strings.xml` define `settings_israel_diaspora` ("Israel / Diaspora"), which no code uses. Settings uses `settings_israel_diaspora_label` from `ancillary_design_strings.xml` instead. TASK-57.4.1 removed the matching unused subtitle `settings_israel_desc`, which had stale text, but left this label alone to stay in scope. Proposal: delete it, and check `strings.xml` for other unused strings that duplicate the `ancillary_design_strings.xml` ones (lint did not flag these). Found during TASK-57.4.1.
