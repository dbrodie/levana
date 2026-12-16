# TASK-98 handover

No drafts proposed.

Note for whoever deletes or renames a baseline: Roborazzi (1.59, custom `outputDir`) keeps a copy of the baselines in `app/build/intermediates/roborazzi` and copies it back into `app/src/test/screenshots` on the next verify/record run, so a deleted PNG reappears (untracked) unless it is also deleted there (or `app/build` is cleaned). The new `checkScreenshotBaselines` error message and specs/ARCHITECTURE_SPEC.md say so. Seen while verifying TASK-98: the six deleted orphans came back after the first verify run.
