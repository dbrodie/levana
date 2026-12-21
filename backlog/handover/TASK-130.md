## Draft: In Israel, 22 Tishrei shows only "Shemini Atzeret", never "Simchat Torah"
labels: halacha, holidays, israel

Found by TASK-130 (KosherJava 3.1.0 migration), unchanged by it.

In Israel, Shemini Atzeret and Simchat Torah are the same day (22 Tishrei). KosherJava (2.5.0 and 3.1.0 alike) returns `SHEMINI_ATZERES` for that day in Israel and never `SIMCHAS_TORAH`; `isSimchasTorah()` is false in Israel ("if in Israel, Holiday index of SIMCHAS_TORAH will not be returned"). `HolidayMapper` maps the index only, so Israeli users see just "Shemini Atzeret" / "שמיני עצרת".

Repro: `scripts/dayinfo 2026-10-03 --city Jerusalem --israel` → `Cards: Shemini Atzeret [TORAH]` (also in /tmp/TASK-130/before/all.txt).

Proposal: in Israel mode label 22 Tishrei "Shemini Atzeret · Simchat Torah" / "שמיני עצרת · שמחת תורה" (cards, chips, holiday notice), with a test for both modes. Owner to confirm the wording.

## Draft: Purim Meshulash and other KosherJava changes waiting on master (after 3.1.0)
labels: dependencies, holidays, zmanim

Found by TASK-130. KosherJava's GitHub master (b51b3b54, 2026-12-21) is 30 commits past the 3.1.0 release and not on Maven Central. When it is released, the next upgrade has to handle the following:
- `PURIM_MESHULASH` (yomTovIndex 38, commit 1313508a): the Sunday 16 Adar after Shushan Purim on Shabbat, returned whether or not the place is walled. `HolidayMapper` has no entry, so it would show nothing. Decide whether to show it, for Jerusalem only or everywhere. Tachanun change 56cabd28.
- Ben Joffe's fast Hebrew-date algorithm in `JewishDate` (078a6341): re-run the TASK-130 Hebrew-calendar harness (/tmp/TASK-130/harness/Heb2.java / Heb3.java, 1840–2240, Israel and Diaspora) to show nothing changes.
- `HebrewDateFormatter.formatHebrewNumber` up to 999,999 (5f499b11); `ZmanimFormatter` escaping and zone fixes. Levana doesn't use `ZmanimFormatter`.
- The Android-before-12 `Duration.toSeconds()` fix (50451543) doesn't affect Levana (minSdk 34).

## Draft: Show Ta'anit Bechorot and the chametz deadlines on Erev Pesach
labels: halacha, holidays, zmanim

Found by TASK-130 while listing KosherJava capabilities.
- `JewishCalendar.isTaanisBechoros()` (already in 2.5.0, unchanged in 3.1.0): 14 Nisan, or Thursday 12 Nisan when 14 Nisan is Shabbat. It is not a yomTovIndex, so Levana never shows it.
- 3.1.0 returns the chametz zmanim only on Erev Pesach (null on other days) and adds the generic `getSofZmanAchilasChametz(start, end, synchronous)` / `getSofZmanBiurChametz(...)` plus `...MGA72MinutesZmanis` variants. Levana shows neither the deadline to eat chametz nor the deadline to burn it.

Proposal: an Erev Pesach card line for Ta'anit Bechorot and the two chametz deadlines. Which opinion (GRA / MGA 72 / MGA 16.1°) follows the zmanim-opinion decision (TASK-121 finding 8).
