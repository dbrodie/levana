## Draft: Screenshot verify hides later mismatches in tests that capture several images
labels: testing, screenshots, tooling

Found in TASK-124. Several Roborazzi tests capture more than one image per test method (AgendaScreenshotTest.agenda captures the agenda, its Gregorian variant and the month header; AppShellScreenshotTest.daySheetShabbat the peek and the expanded sheet; ListDetailScreenshotTest each split 40/50/65 and collapsed; FoldableLargeTextScreenshotTest calendar then picker). `verifyRoborazziDebug` fails a method at its first mismatched capture, so the captures after it are never compared.

Repro: on TASK-124's branch before re-recording, `:app:verifyRoborazziDebug` reported 66 failing images. After recording exactly those, a second verify failed 12 more (e.g. app_agenda_gregorian_*, app_day_sheet_shabbat_expanded_*, listdetail_*_list_50_*); in total 93 baselines had changed (all digit-only, measured against master's PNGs). "Re-record only the baselines that fail" therefore needs several verify/record rounds, or a record of the whole class followed by a pixel diff against the committed baselines to drop unchanged ones.

Proposal: make the multi-capture tests compare every capture before failing (Roborazzi's `compareOptions`/collecting failures, or one test per image), or document the pitfall in AGENTS.md next to the Roborazzi verification step. The pixel-diff helper used here is /tmp/TASK-124/tools/DiffBoxes.java (lists the differing regions per image).
