# TASK-57.17 handover: proposed drafts

Found while building the GeoNames city picker. Evidence: `/Users/daniel/.paseo/evidence/task-57.17/`.

## Draft: City labels in Judea and Samaria: mixed script, "Palestine", and missing places
labels: city-picker, data, i18n

Several problems with how the bundled GeoNames data labels places in Judea and Samaria (found in TASK-57.17):
- Places GeoNames codes as Israel (e.g. Ariel, Ma'ale Adumim) have the region "Judea and Samaria Area", which has no Hebrew name in GeoNames. So the Hebrew UI shows "Judea and Samaria Area, ישראל" in mixed script. More generally, 2,459 of 3,743 bundled regions have no Hebrew name and show in English in the Hebrew UI.
- Places GeoNames codes as PS read "West Bank, Palestine" / "הגדה המערבית, פלסטין". Examples: East Jerusalem (`34-search-jerusalem-he.png`), and Beitar Illit, whose GeoNames record (284375) is named "Battir" in English and "ביתר עילית" in Hebrew.
- Smaller communities coded PS are not bundled: only Israel's file (IL) is included in full; PS places need 5,000+ people (cities5000).

Proposal: decide how these places should be labelled (owner decision). Then:
- add Hebrew names for at least Israel's regions (IL.WE "יהודה ושומרון") to the override data;
- add region/country and name overrides keyed by GeoNames id or admin1 for the PS-coded Israeli communities (Beitar Illit's English name);
- consider including PS feature class P places that have a Hebrew name, as the IL file is.

## Draft: Some English city names come out odd from GeoNames
labels: city-picker, data

GeoNames' English names are sometimes not what users expect: Puyang is shown as "Pujiang"; "City of Taguig" instead of Taguig; Israeli places use romanization marks, e.g. "Kfar H̱abad", "Mevo H̱amma" (H with macron below). Search still finds them (the normalizer folds the mark), but the display looks wrong. Found in TASK-57.17 while checking results.

Proposal: in `scripts/geonames/build_city_data.py`, fold the macron below (U+0331) in English display names, and allow English names in the override table (`hebrew_overrides.tsv` becomes a names override with English and Hebrew columns) for the few clear cases.

## Draft: Same-named places in one region cannot be told apart
labels: city-picker, data

Results show "Region, Country" to tell same-named places apart, but a few still read identically. For example, Pennsylvania has two Springfields (4561407, 7259029), both "Springfield / Pennsylvania, United States", so the user cannot tell which is which. Found in TASK-57.17; CityRepositoryTest asserts order rather than unique labels for this reason. (A similar Hebrew case, West Springfield, MA carrying GeoNames' Hebrew name "ספרינגפילד", was fixed in the override table.)

Proposal: when two results would show the same name and "Region, Country", add the county (GeoNames admin2, a small extra column) to those rows only.

## Draft: Historic city names are not searchable
labels: city-picker, data

GeoNames flags names such as Bombay (Mumbai) as historic, and the build leaves historic alternate names out, so "Bombay" finds nothing. Some users still search by old names. Found in TASK-57.17.

Proposal: include historic alternate names as search keys ranked below every current name, if the APK size allows (measure the asset size change).

## Draft: Name the current location from the bundled cities when the geocoder has no name in the app language
labels: location, i18n

With the app in Hebrew, a GPS fix in Lakewood, NJ shows "Lakewood" in Latin script in the drawer and in Cities (`32-drawer-he.png`, `33-cities-he.png`): the platform geocoder returned no Hebrew name, so TASK-44's rule falls back to the English one. The fix was taken on the emulator with the app in English, then the language changed. The bundled GeoNames data now has Hebrew names for many places (לייקווד). It also works offline, where the geocoder gives no name at all.

Proposal: when the geocoder has no name in the app language (or no network), name the fix after the nearest bundled place within a few kilometres, in the app language; keep the geocoder's name when it has one.

## Draft: A superseded city search keeps running to the end
labels: performance, city-picker

The picker cancels stale searches with mapLatest, but `CityTable.search` never checks for cancellation, so a superseded scan of the 71,715 keys runs to completion on Dispatchers.Default (release build: median 22 ms, p90 97 ms, max 287 ms per keystroke; `keystroke-timings-release.txt`). Results stay correct, but fast typing on a slow phone does wasted work. Found in TASK-57.17.

Proposal: call `ensureActive()` (or check a cancellation flag) every few thousand keys in the scan.

## Draft: Re-granting location shows the old fix until a new one arrives
labels: location

After location permission is revoked, the stored fix is ignored (TASK-57.34 rule, in PreferencesRepository). When permission is granted again, the stored fix is used immediately, even if it is old and a new fix fails (for example indoors), and nothing marks it as old. This predates TASK-57.17; the permission rule only hides the fix while permission is missing. Found in TASK-57.17 (`26-regranted-en.png` shows Lakewood again right after the grant).

Proposal: on a grant, treat the stored fix as unconfirmed until a new fix arrives (show the "Looking for your location" state), or drop it when the permission is revoked.

## Draft: Version number reads backwards in the Hebrew About screen
labels: i18n, bug

In Hebrew, About shows the version as "dev-debug-0.0.0" instead of "0.0.0-dev-debug" (`31-about-he.png`): the version string is laid out right-to-left. This predates TASK-57.17.

Proposal: wrap the version text in an LTR direction (BidiFormatter or `⁦…⁩`), as other Latin values are shown in RTL.

## Draft: Licences row still says "library licenses" now that data is included
labels: i18n, copy

The About row "Open-source licenses" says "View the third-party library licenses", but the notices now also cover GeoNames city data (TASK-57.17 added a "City data" row too). Minor copy mismatch.

Proposal: "View the third-party licenses" (Hebrew: "הצגת הרישיונות של צד שלישי").

## Draft: uiautomator cannot dump Levana's main screens
labels: tooling

`adb shell uiautomator dump` fails with "null root node" on the calendar screen, the drawer, Settings and system permission dialogs while Levana is in front, so agents navigate by coordinates and screenshots only. It worked intermittently on simple screens. Probably the window never goes idle (an animation or a continuously recomposing element). Found in TASK-57.17.

Proposal: find what keeps the window busy (for example an infinite animation on the month screen) and stop it when nothing changes, or document a workaround in the android-debug skill.
