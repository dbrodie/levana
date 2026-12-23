# TASK-145 handover

Store listing: the walkthrough's first page ("Your Hebrew calendar") illustration now shows the sample Friday's Shabbat card with candle lighting, havdalah and the Rabbeinu Tam line, as the app's day sheet does (baselines walkthrough_welcome_hebrew_calendar_*). The day sheet's Friday and Shabbat cards in any store screenshot change the same way. Label: store-listing.

## Draft: Walkthrough Pesach illustration shows one of the run's times, not the day card's full set
labels: walkthrough, daysheet

Found in TASK-145. The day sheet's Yom Tov card now shows the whole run's times (each evening's candle lighting and the final havdalah, labelled by weekday; `runKeyTimes` in ui/daydetail/DayCards.kt). The walkthrough's Holidays page (`HolidaysIllustration` in ui/walkthrough/WalkthroughIllustrations.kt) still hand-builds the Pesach card with a single key time: havdalah in Israel, or the second night's candle lighting in the Diaspora. The illustration exists to show the Israel/Diaspora difference, so it was left alone in TASK-145, to keep the walkthrough page's height. Proposal: the owner decides whether the illustration shows the app's full card (`runKeyTimes(SAMPLE_PESACH)`; Israel 2 rows + Rabbeinu Tam, Diaspora 3–4 rows + Rabbeinu Tam), or keeps the one row that differs.

## Draft: Walkthrough first page on the Fold8 cover at 200% puts its title below the fold
labels: walkthrough, accessibility

Found in TASK-145. At 200% font on the Fold8 cover (475x751dp), the first walkthrough page's illustration fills the screen. The body text was already below the fold before TASK-145 (/tmp/task-145/renders/audit-fold8cover-200-before/walkthrough_welcome_hebrew_calendar_he_dark.png). With the Shabbat card's two extra time rows, the page title starts there too, under the page dots (/tmp/task-145/renders/audit-fold8cover-200/walkthrough_welcome_hebrew_calendar_he_dark.png). The page scrolls, so nothing is lost. Repro: `:app:recordRoborazziDebug --tests '*.screenshots.WalkthroughScreenshotTest' -Plevana.audit.size=FOLD8_COVER -Plevana.audit.fontScale=2 -Plevana.audit.dir=<dir>`. Proposal: cap the illustration's height at large font scales, or drop the times card from the illustration there, so the title stays above the fold.
