# TASK-133.1 handover

## Draft: Confirm the labels of the zmanim methods' new lines
labels: zmanim, terminology, i18n

TASK-133.1 added lines that a method shows next to or instead of the base rows. Their English and Hebrew labels are the task agent's proposals, not owner-confirmed terminology:
- "Alot hashachar (90 min.)" / "עלות השחר (90 דק׳)" and "Alot hashachar (72 min.)" / "עלות השחר (72 דק׳)" (Eretz Yisrael – Ashkenaz: 19.75° and 16.01°, named after the minutes they stand for in Eretz Yisrael, as Itim LeBina does)
- "Misheyakir (lechatchila)" / "משיכיר (לכתחילה)", "Misheyakir (bedieved)" / "משיכיר (בדיעבד)" (Sephardi)
- "Netz hachama (sea level)" / "הנץ החמה (מישורי)" (Sephardi, whose other rows use the city's height in Israel)
- "Sof zman Shema (Baal HaTanya)", "Sof zman tefillah (Baal HaTanya)" (Chabad)
- "Mincha gedolah / ketanah, Plag hamincha (MGA)" and "(GRA)" (Ashkenaz – 72 minutes)
- "Shkia (from height)" / "שקיעה (מהגובה)" (Eretz Yisrael – Ashkenaz in Jerusalem)
- "Tzeit hakochavim (lechumra)" / "צאת הכוכבים (לחומרא)", "Tzeit hakochavim (Rabbeinu Tam)" / "צאת הכוכבים (ר״ת)", "Havdalah (Rabbeinu Tam)" / "הבדלה (ר״ת)", "Fast ends (Rabbeinu Tam)" / "סוף הצום (ר״ת)", "Fast ends (lechumra)" / "סוף הצום (לחומרא)"

They are defined in `ZmanimRepository`'s companion. Proposal: check them against TERMINOLOGY and the method details page (TASK-133.3), and decide on them with TASK-133.2's method choice. Existing users of the default method now see "Alot hashachar (90 min.)" wherever they selected "Alot hashachar", in the day panel and the Zmanim widget (verified in the Roborazzi renders).

## Draft: Sephardi Rabbeinu Tam havdalah can come before the main havdalah outside Israel
labels: zmanim, halacha, bug

Under Sephardi – Rav Ovadia Yosef outside Israel, Shabbat ends with the sun at 7.165°, and the Rabbeinu Tam line is 72 seasonal minutes after sunset. On short winter days at high latitudes the seasonal 72 minutes come first. For example, with `scripts/dayinfo 2026-12-18 2026-12-20 --city London --set zmanimMethod=SEPHARDI_RAV_OVADIA`, Shabbat 19 Dec 2026 shows Havdalah 16:42 and Havdalah (Rabbeinu Tam) 16:40. Manchester shows 16:43 and 16:36. The saved Moreshet Maran data has only New York and Los Angeles abroad, where this doesn't happen. The daily rows are consistent (Tzeit 16:02, Rabbeinu Tam 16:40). Originating task: TASK-133.1 (evidence `/tmp/t1331/dayinfo/all.txt`). Proposal: show the Rabbeinu Tam havdalah line only when it is later than the main havdalah, or use the later of the two. The owner chooses.

## Draft: Settings lists Jerusalem's method lines for every city
labels: zmanim, settings

Settings → Halachic times lists `ZmanimRepository.selectableZmanim(method)`, which is built from a sample day in Jerusalem. Under Eretz Yisrael – Ashkenaz it therefore offers "Shkia (from height)" everywhere, though that line only exists in Jerusalem. A user elsewhere can check it and nothing appears. Proposal: list the lines for the selected city (pass the location to `selectableZmanim`) when TASK-133.2 reworks the settings screen.

## Draft: Day card shows more than Figma's two key times
labels: design, figma

`DayCard` used to cut its key times at two (Figma `Day sheet / Day card`: "up to two Key time rows"). TASK-133.1's acceptance criteria require a second fast end on the fast card, and the Rabbeinu Tam havdalah line adds one more. The card now shows every key time: a minor fast with two ends shows three rows, and Friday's Tonight card shows tomorrow's first zman, Havdalah and Havdalah (Rabbeinu Tam). Renders: `app/src/test/screenshots/day_panel_fast_day_*.png` and `day_panel_evening_*.png`. Proposal: update the Figma component to allow three key times, or decide which line to drop on a collapsed card.

## Draft: Order of Sephardi misheyakir lines
labels: zmanim, sephardi

Sephardi – Rav Ovadia Yosef lists "Misheyakir (lechatchila)" (60 seasonal minutes before sunrise) before "Misheyakir (bedieved)" (66 seasonal minutes before sunrise), as Moreshet Maran does, so the earlier time comes second. Proposal: confirm the order in TASK-133.3's details page, or put the lines in time order.

## Observations for the coordinator (not drafts)

- Store listing: the default method changes every displayed time that differs from Standard. Examples: Tzeit hakochavim is now 4.65° (Jerusalem 16:59 instead of 17:18 on 18 Dec 2026), a fast shows a second end, and a Rabbeinu Tam havdalah line appears. Any store screenshot that shows the day panel, the Zmanim screen or a fast card changes. The task has the `store-listing` label. Store listing: day-panel and Zmanim-screen screenshots show the new default method's times and lines.
- The holiday notice's "tonight" boundary follows the method's sunset (`getObservanceStart` with the method, shared with the Tonight card, TASK-123). It differs from before only under Sephardi in Israel, where sunset is from the city's height.
- A row that can't be computed is now hidden in the Zmanim widget too, matching the day panel. It used to be listed without a time (a Tromsø midsummer selection now lists only Chatzot hayom).
- There is no jewishluach.com fixture: no copy of its to-the-second times was saved. Ashkenaz – 72 minutes rests on HaMefarsem and Luach Hatzibur, in whole minutes.
- The United Synagogue (London) 10 Tevet fast end of 16:41 that ZmanRoundingTableTest used to pin matches Standard's 7.083°, not any of the five methods. That test now pins only the rounding direction.
