<p align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png" alt="Levana: Hebrew Calendar &amp; Zmanim" width="720">
</p>

# Levana: Hebrew Calendar

**Hebrew calendar with halachic times, holidays, yahrzeits and Hebrew birthdays.**

Levana is a Hebrew calendar for Orthodox Jewish users in Israel and the Diaspora. No ads, no data collection. It is free and open source, for Android 14 or later.

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1_hebrew-months.png" alt="Month view in Hebrew months" width="200">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2_gregorian-month.png" alt="Month view in Gregorian months" width="200">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3_hebrew-interface.png" alt="The Hebrew interface" width="200">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4_agenda.png" alt="The Agenda" width="200">
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5_day-sheet-erev-shabbat.png" alt="The day sheet on erev Shabbat" width="200">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6_zmanim.png" alt="Halachic times" width="200">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7_event-date-picker.png" alt="Choosing an event's Hebrew date" width="200">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8_cities.png" alt="Choosing a city" width="200">
</p>

## Features

- Hebrew and Gregorian month views, plus an Agenda with search
- Holidays, fasts, Torah readings, Omer and molad, for Israel or the Diaspora
- Halachic times, candle lighting and havdalah for your location or any city
- Yahrzeits, Hebrew birthdays and other events by their Hebrew date
- Your phone's calendar events alongside the Jewish dates
- Reminders for candle lighting, holidays, fasts, the Omer and your events
- Widgets, a Quick Settings tile and an icon showing today's Hebrew date
- Hebrew or English, light or dark

## Privacy

No ads, no data collection. The calendar calculations and your events stay on your phone and work offline. The network is used only to name your current location and, for installs from GitHub, to check for updates. See the [privacy policy](docs/privacy-policy.md).

## Get Levana

Download the signed APK from [GitHub Releases](https://github.com/dbrodie/levana/releases/latest) and install it on your phone. The app checks GitHub for new versions.

## Building

You need JDK 17 and the Android SDK. Then:

```bash
./gradlew :app:assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/`. For tests, lint and the developer tools (such as `scripts/dayinfo`, which prints what the app computes for any date), see [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

This project uses AI-generated code and assets.

## Licence and credits

Levana is licensed under the [MIT License](LICENSE). It is built on [KosherJava Zmanim](https://github.com/KosherJava/zmanim) (LGPL-2.1) and other libraries, with city data from [GeoNames](https://www.geonames.org/) (CC BY 4.0) and municipal boundaries from [OpenStreetMap](https://www.openstreetmap.org/copyright) (© OpenStreetMap contributors, ODbL). The full list is in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and on the app's About screen.
