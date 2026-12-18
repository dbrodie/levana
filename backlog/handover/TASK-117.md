## Draft: Find out why lint's UnusedResources missed 27 unused strings
labels: tooling, lint, strings

TASK-117 removed 28 string resources that nothing referenced (commit 70ee7a28; list in the TASK-117 notes). `:app:lintDebug` runs `UnusedResources` (default warning, no lint config in the repo), yet before TASK-117 nobody saw it flag these. With 27 of them deleted it flagged only the 28th, `R.string.parsha` (app/build/reports/lint-results-debug.xml), and with all 28 deleted it reports none. So the check is on but missed most of them. The cause is unknown; it may be how lint treats resources whose names also appear as Kotlin identifiers or text. Also, `UnusedResources` is a warning and CI does not fail on warnings, so new unused strings can pile up unnoticed.

Proposal: find out why lint missed them. Then either make `UnusedResources` an error in `lint {}` in app/build.gradle.kts, or add a small script check run by CI: every `<string>/<plurals>/<string-array>` name must have an `R.<type>.<name>` or `@<type>/<name>` reference, which is the check TASK-117 used.
