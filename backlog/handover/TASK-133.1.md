# TASK-133.1 handover

## Draft: Sephardi Rabbeinu Tam havdalah can come before the main havdalah outside Israel
labels: zmanim, halacha, bug

Under Sephardi – Rav Ovadia Yosef outside Israel, Shabbat ends with the sun at 7.165°, and the Rabbeinu Tam line is 72 seasonal minutes after sunset. On short winter days at high latitudes the seasonal 72 minutes come first. For example, with `scripts/dayinfo 2026-12-18 2026-12-20 --city London --set zmanimMethod=SEPHARDI_RAV_OVADIA`, Shabbat 19 Dec 2026 shows Havdalah 16:42 and Havdalah (Rabbeinu Tam) 16:40. Manchester shows 16:43 and 16:36. The saved Moreshet Maran data has only New York and Los Angeles abroad, where this doesn't happen. The daily rows are consistent (Tzeit 16:02, Rabbeinu Tam 16:40). Originating task: TASK-133.1 (evidence `/tmp/t1331/dayinfo/all.txt`). Proposal: show the Rabbeinu Tam havdalah line only when it is later than the main havdalah, or use the later of the two. The owner chooses.
