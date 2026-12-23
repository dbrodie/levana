## Draft: Remove the unused Location.elevation field
labels: cleanup, location

Found in TASK-135. Since TASK-132/133.1 no time reads `Location.elevation`: every calendar is built by `ZmanimMethodCalendar.calendar(date, location, height)` from the city data's height, and TASK-135 made a new GPS fix store 0. The field survives only in stored JSON (legacy fixes with their GPS altitude, pre-v0.4.7 cities with the list's height, e.g. Tiberias -200), dayinfo's `--location LAT,LON,ELEV,...` header, and tests. Proposal: drop the field (check the Json config ignores unknown keys first), change dayinfo's `--location` to ignore or reject the elevation part, and update the tests that set it (`ZmanimRepositoryTest` "a GPS fix's altitude is never used", `SavedCitiesUpgradeTest`). Low priority: nothing is wrong today.

## Draft: dayinfo --batch exits 0 when a line fails
labels: tooling

Found in TASK-135, which made a single `scripts/dayinfo` run exit 2 on an argument or calculation error. In `--batch`, a failing line still only prints "dayinfo: <error>" under its header and the run exits 0 (documented in the README). If batch runs are used in scripts, make `dayInfoBatch` report whether any line failed and have `DayInfoTool` write the same `failed` marker, so the script exits 2 after running every line.
