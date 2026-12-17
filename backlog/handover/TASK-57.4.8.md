## Draft: Calendar header subtitle truncates on a 360dp phone (Hebrew grid mode, English)
labels: design-review, ui

Found during TASK-57.4.8. On a 360x640dp window at font scale 1.0, in English with the Hebrew grid mode, the header subtitle (Gregorian range) is cut mid-date: "Jan 9, 2027 – Feb 7," with the year missing. The subtitle shares its row with the Hebrew/Gregorian mode toggle. Evidence: /Users/daniel/.paseo/evidence/task-57.4.8/robolectric/six_row_hebrew_small_x1.0_en_light.png. Hebrew UI ("9 בינו׳ 2027 – 7 בפבר׳ 2027") fits. Proposal: shorten the range when it doesn't fit (drop the first year when both dates share it: "Jan 9 – Feb 7, 2027"), or let the subtitle wrap or ellipsize properly.

## Draft: Month grid at 200% font on a small phone shows about two rows
labels: design-review, accessibility

Found during TASK-57.4.8. At system font scale 2.0 on a 360x640dp window, the grid floor (ScrollingGrid: 320dp x font scale = 640dp) and the larger peek (~285dp) leave about 2 week rows visible above the collapsed day sheet, for any month. The header title also truncates ("January …") and the subtitle shows only "Te". Cell text is already capped at 1.3, so the floor scaling by the uncapped font scale makes cells about 100dp tall for text that is capped. Evidence: /Users/daniel/.paseo/evidence/task-57.4.8/robolectric/six_row_gregorian_small_x2.0_en_light.png. Proposal: scale the floor by the capped scale (CellMaxFontScale), and/or cap the peek's font-scale growth on short windows.
