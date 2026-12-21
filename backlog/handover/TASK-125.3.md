## Draft: Walkthrough agenda illustration cuts off "40 min before sunset" in English
labels: walkthrough, ui, candle-lighting

From TASK-125.3. The walkthrough's Agenda page draws the real agenda list in a narrow frame at a smaller text size. The sample candle-lighting card's new basis line reads "40 min before sun…" in English (Hebrew fits). See `app/src/test/screenshots/walkthrough_agenda_en_light.png` and `walkthrough_agenda_update_en_light.png`. The real Agenda on a phone fits it (`app_agenda_en_light.png`). The walkthrough is in the store listing.

Proposal: widen the illustration's list, or let the card's secondary line wrap to two lines inside the walkthrough sample.

## Draft: Promote the TASK-125.3 Figma page into Components and Screens once accepted
labels: figma, design, candle-lighting

From TASK-125.3. The design is on the Figma page "TASK-125.3 — Candle lighting time setting and basis line" (page 226:9229 in Levana — Android App UI), following specs/FIGMA.md:
- Building block "Day sheet / Key time (with basis)" (226:9230): the Key time component with a `Basis` text and `Show basis` boolean property, LTR and RTL, plus examples in EN and HE.
- "Settings — top (viewport), candle lighting time" (226:9243) with the renamed row and local-custom summary.
- "Settings / Dialog — Candle lighting time (local custom)" (226:9503) and "(my own number)" (226:9863).

When the owner accepts, the production pages need changing:
- Components: `Day sheet / Key time` (119:911) gains the Basis line and properties.
- Screens — Light: every Settings frame whose candle row says "Candle lighting offset / 18 min before sunset" (204:12570, 204:12607, 49:3379, 49:3451, 49:3524), and "Settings / Dialog — Candle lighting offset" (49:3592) is replaced by the two dialog frames.
- Screens — Dark and Hebrew (RTL): the same Settings frames, and the day-sheet Shabbat card frames that show candle lighting (add the basis line).
- Onboarding: the walkthrough Shabbat card and agenda sample (candle lighting 4:01 PM, "40 min before sunset").

## Draft: About's city-data row links only to GeoNames
labels: about, licensing

From TASK-125.3. The About screen's "City data" row now credits "© OpenStreetMap contributors, ODbL" on its second line (OSM's attribution guideline), but tapping the row still opens geonames.org only. OSM's guideline prefers the credit to link to openstreetmap.org/copyright. THIRD_PARTY_NOTICES.md (linked from the Licences row) already covers ODbL.

Proposal: open a small chooser or the third-party notices from this row, or split it into two rows (GeoNames, OpenStreetMap), each with its own link.
