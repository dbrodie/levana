## Draft: Hebrew Omer count: owner to confirm tens-first (עשרים ואחד) or the Ashkenaz siddur's units-first (אחד ועשרים)
labels: omer, hebrew, question

Found while implementing TASK-103. The owner's decision text gives the compound numbers tens first ("עשרים ושנים יום", "שלושים ושלושה יום", "ארבעים ותשעה יום"), and TASK-103 implements exactly that. Standard Ashkenaz siddurim (Artscroll, Koren, Rinat Yisrael) print the count units first: "היום אחד ועשרים יום, שהם שלשה שבועות בעומר", "שלשה ושלשים יום", "תשעה וארבעים יום". Tens first is the Sephardi / Edot HaMizrach form, which also says לעומר, not בעומר. So the app's sentence today has a Sephardi number order with the Ashkenaz בעומר, for days 21–49 apart from 30 and 40.

Proposal: the owner picks one order. If units first, the change is one line in `daysPhrase` (`ui/HebrewOmerCount.kt`), the rows for days 21–49 (except 30 and 40) in `HebrewOmerCountTest`, the day-33/49 expectations in `OmerCardTextTest`, and re-recording `day_panel_rosh_chodesh_omer_he_dark` only if that screenshot's day (16) is affected, which it isn't.

Evidence: /Users/daniel/.paseo/evidence/task-103/ (emulator: day 28 "היום עשרים ושמונה יום, שהם ארבעה שבועות בעומר", day 33 "היום שלושים ושלושה יום, שהם ארבעה שבועות וחמישה ימים בעומר").
