# Levana

Levana is an open-source Hebrew calendar app for Android, for Orthodox Jewish users in Israel and the Diaspora. Calendar calculations and locally stored data work offline. It requires Android 14 (API 34) or later.

This project uses AI-generated code and assets.

## Features

- Monthly Hebrew-primary and Gregorian-primary calendars with day details, and an agenda with search.
- Jewish holidays, fasts, Rosh Chodesh, weekly Torah readings, special Shabbatot, the Omer count and the molad, with Israel or Diaspora observance.
- Location-based halachic times, candle lighting and havdalah, with a choice of which times to show.
- Personal Hebrew-date events, including birthdays and yahrzeits; optional Android Contacts and Calendar integration.
- Notifications for candle lighting, holidays, fasts, personal events and the Omer.
- Hebrew and English with RTL layout, Material 3 theming, a Hebrew-date launcher icon, a Quick Settings tile and home-screen widgets.

## Install

Signed APKs are published on [GitHub Releases](https://github.com/dbrodie/levana/releases). See the [privacy policy](docs/privacy-policy.md) for how the app handles data.

## Building

The app is built with Gradle (JDK 17 and the Android SDK):

```bash
./gradlew :app:assembleDebug
```

## Day info (debug helper)

`scripts/dayinfo` prints what the app shows and reminds for a date or a date range, without an emulator: the Gregorian and Hebrew dates, the day sheet's cards (Shabbat and parasha, holidays with "day n of m", Rosh Chodesh, Chanukah, Omer), fast times, candle lighting and havdalah, the day sheet's halachic times, the Tonight card, personal events and the reminders that would fire, with their notification text (the daily run has no fixed time, so a holiday notice whose text changes at sunset on the eve is listed both before and from sunset). It runs the app's own code in a Robolectric unit test (`app/src/test/java/ninja/doskey/app/levana/tools/`), so the output is what the app computes. It needs the `.env` described in AGENTS.md, and a run takes under a minute.

```bash
scripts/dayinfo 2026-09-11 2026-09-12 --city "New York" --all-reminders
scripts/dayinfo 2026-12-18 --offset 30 --set candleLightingNotifyMode=HOURS_BEFORE --set notifyCandleLighting=true
scripts/dayinfo 2027-05-09 --lang he --clock 12 --events my-events.json --set notifyPersonalEvents=true
scripts/dayinfo 2027-06-25 --city Miami --device-city "New York" --set notifyCandleLighting=true
scripts/dayinfo 2027-01-01 2027-12-31 --city London --brief
scripts/dayinfo --help
```

The settings start from the app's defaults (`UserPreferences()`, with Jerusalem), and Israel mode, unless `--israel`, `--diaspora` or `--set israelMode=` gives it, is what the walkthrough preselects on the device: Israel when the device's zone (the city's, or `--device-city`'s) is Israel's, else Diaspora. `--set FIELD=VALUE` (or `--settings FILE`) sets any field by name, with dots for nested fields (`yahrzeitRules.missingDay=BOTH`). An unknown field fails with the list of valid ones. Candle lighting follows each place's custom (`candleLighting=local`, the default); Each custom counts from the sunset at sea level or at its city's height (TASK-132). The zmanim method is `--set zmanimMethod=` one of `ASHKENAZ_DEGREES`, `ASHKENAZ_72_MINUTES`, `ERETZ_YISRAEL_ASHKENAZ` (the default), `CHABAD` and `SEPHARDI_RAV_OVADIA` (TASK-133); the header names it. `--offset N` (`--set candleLighting=N`) is the user's own number, everywhere, from the sea-level sunset; `--offset N:elevation` counts it from the sunset at the custom's height, or else the city's bundled height (which `--city` fills in, and `--location LAT,LON,ZONE,NAME|COUNTRY|HEIGHT` takes after the name). `--location` (and `--device-location`) is `LAT,LON,ZONE[,NAME[|COUNTRY[|HEIGHT]]]`; the older `LAT,LON,ELEV,ZONE,...` form still works, its `ELEV` ignored, since no time reads a location's own elevation (TASK-139). The report prints which sunset candle lighting counted from. The header lists every setting and marks the changed ones. `--events` reads personal events in the app's JSON export format. The device is assumed to be at the chosen city, unless `--device-city` (or `--device-location`) puts it elsewhere: the chosen city is then the selected city the screens show, while the reminders and the Today widget's times follow the device, as in the app. `--seconds` prints the times as computed (the app shows them cut to the minute), and `--brief` prints one line per day that has a card or a fast, for scanning a year of holidays. Most of a run is Gradle and Robolectric starting up, so `--batch FILE` runs many reports at once, one argument list per line. `--find-city NAME` lists the cities the picker offers for a name, in its order, since `--city` takes the first one (`--city Lakewood` is Lakewood, Colorado). Contact birthdays and device-calendar events are not included. A bad argument prints the error and the usage and exits 2 (`--help` exits 0); in a `--batch`, a failing line reports its error and the rest still run.

`--render SCREENS` also draws the app's real screens for the date to PNG, with every option above applied, by the screenshot harness on the JVM (Robolectric native graphics and Roborazzi), with no emulator. SCREENS is a comma list of `month`, `daysheet` (the day sheet's peek and expanded), `agenda`, `zmanim` and `widgets` (the Month widget at both sizes), or `all`. The device is on the date at noon (`--time HH:MM` for another time), in the chosen city with a location fix there (or at `--device-city`), so today's highlight and the selected city are the app's own. The images go to `app/build/dayinfo/` (or `--out DIR`), named `<screen>_<date>_<city>_<lang>.png`, and their paths are printed after the report; `--render-only` leaves the report out. `--theme dark`, `--size tablet|foldable|fold8_cover|…|WIDTHxHEIGHT` (dp) and `--font-scale 2` change the device. A range renders each of its dates, and with `--batch`, render options given beside it apply to every line. One date's screens take about 10 seconds; nothing is written to the screenshot baselines.

```bash
scripts/dayinfo 2026-12-25 --city Jerusalem --lang he --render daysheet,month,agenda,zmanim
```

## Licence

Levana is licensed under the [MIT License](LICENSE). It bundles third-party libraries under their own licences, including [KosherJava Zmanim](https://github.com/KosherJava/zmanim) (LGPL-2.1); see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Regenerate that file with `scripts/generate_third_party_notices.py` whenever dependencies change.
