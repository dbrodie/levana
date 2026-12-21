## Draft: A location fix outside Israel with an Israeli device zone gets Israel's candle-lighting custom
labels: candle-lighting, zmanim, bug

Found in TASK-125.2. `CandleLightingCustoms` decides "in Israel" for a place with no country code (every GPS fix, older saved cities) by its time zone, and a fix always carries the device's zone (`PreferencesRepository` re-zones it). A device left on Asia/Jerusalem while abroad (manual zone, some travellers) therefore gets 20 minutes instead of 18 at its fix, and an Israeli fix with a foreign device zone gets 18 instead of 20. Inside the seven municipal boundaries the coordinates decide, so only "rest of Israel" vs "Diaspora" is affected (2 minutes).

Repro: `VerifyReschedulingEndToEndTest` stores a New York fix; on a JVM whose zone is Asia/Jerusalem, LocalCustom gave New York 20 minutes (the test now sets an own 18 for that reason).

Proposal: for a place without a country code, decide Israel by coordinates (a coarse Israel + Judea and Samaria polygon from the same OSM source as `CandleLightingBoundaries`), falling back to the zone only when that is unavailable.

## Draft: Check GeoNames neighbourhoods near Tel Aviv, Bnei Brak, Petach Tikva and Haifa for misplaced coordinates
labels: geonames, candle-lighting

TASK-125.2 fixed Ir Gannim (Jerusalem) and Qiryat HaTekhniyyon (Haifa) with `scripts/geonames/coordinate_overrides.tsv` and checked every unpopulated place in Jerusalem's district (the others outside the boundary really are outside: Ramat Rahel, Ma'oz Tsiyyon, Ora, Motsa Illit, Even Sappir). The other cities were not checked. `/tmp/TASK-125.1/scratch/classified.tsv` lists neighbourhoods 100–450 m outside a boundary, e.g. Neve On and Shkhunat HaShahar (Bnei Brak, 112 m), Shikun Illit and Qiryat Yosef (Tel Aviv, 114 m / 141 m), Neve Gan (Tel Aviv, 133 m), Qiryat Nahum (Haifa, 363 m). Each should be compared with Wikipedia / OSM; a misplaced one gets 20 instead of 40 or 30 (Tel Aviv and Bnei Brak are 20 either way today, so only Petach Tikva, Haifa, Safed and Zikhron Ya'akov change a time). Method: README "5. Coordinates"; script /tmp/TASK-125.2/scratch/jer_out.py (filter by district) with /tmp/TASK-125.1/scratch/classify.py.

## Draft: verifyRoborazziDebug reports only the first changed screenshot of each test method
labels: testing, screenshots

In TASK-125.2 verify failed 34 baselines, but recording changed 57: the other 23 (e.g. `app_agenda_gregorian_*`, `listdetail_*_collapsed_*`, `*_list_50_*`, `*_list_65_*`) are later captures in the same test methods, which stop at the first mismatch, so verify never compared them. A verify run therefore understates what changed, and a regression in a later capture is hidden behind an expected change in an earlier one. Proposal: compare all captures of a method before failing (Roborazzi's `RoborazziOptions.compareOptions` / collect-then-assert), or split the parameterised captures into separate test cases.
