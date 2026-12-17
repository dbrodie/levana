# TASK-57.4.7 handover

## Draft: Editor loading state shows Save/⋮ before the event loads; Figma loading frame shows none
labels: design-review, figma

The editors register their top-bar actions before the loading return. While an existing event or birthday loads, the top bar already shows a disabled Save and the ⋮ menu (Delete is disabled). The production Figma frame "Events / Edit event" loading state (Light/Dark pages, section "05 My events") still has the old top bar with no actions. Decide which is wanted. Option 1: hide the actions until loading finishes (in code). Option 2: show the disabled actions in the loading frame (in Figma). Originating task: TASK-57.4.7.

## Draft: My events rows no longer show the contact photo for birthdays
labels: design-review

The accepted Option B row puts a Hebrew-date tile at the start of each row. The tile replaces the contact photo/avatar the Birthdays rows showed before. This is intended by the accepted design, but the owner may want the photo somewhere, for example in the birthday editor's contact card, which still shows it. No change has been made. Recorded here so the change isn't overlooked. Originating task: TASK-57.4.7.

## Draft: Figma "Editor top bar" component has an unused "Show delete" property
labels: figma

The "Editor top bar" component set (Components page, 199:29321) has a boolean "Show delete" (default false). It was kept from design Option A, which had a Delete icon in the bar. In the accepted design, Delete lives in the ⋮ menu, so no production frame uses the property. Remove it, or keep it for a future icon-Delete variant. Originating task: TASK-57.4.7.
