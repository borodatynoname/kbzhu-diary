# MVP requirements

Agreed with the owner on 2026-12-05.

## Included
- Android and iOS app, Russian interface, calm minimal design, system light/dark theme.
- Adult profile: age (18+), sex used by the estimation equation, height in cm,
  weight in kg, activity, and goal (lose, maintain, gain).
- Estimated daily calories/protein/fat/carbohydrate targets and an optional manual override.
- User-created reusable foods with name and nutrition per 100 g; decimal comma accepted.
- Diary entries with food and portion in grams, editing portions and deleting entries.
- Daily totals and progress against the current target; history through date selection.
- Saved profile, goals, foods, and diary across app restarts, entirely on the device.
- Clear validation and useful empty/error states. Estimates are explicitly approximate.

## Behavior
- Food labels supply calories independently of 4/9/4; never rewrite entered label calories.
- Diary entries snapshot a food's name and nutrients so later food edits/deletion do not
  rewrite history. Target changes apply to the currently displayed progress, including history.
- Dates are local calendar dates. Future dates are not available in the diary.
- Retain calculation precision internally; round only for display.
- No nutrition data is sent to a server. Android OS backup is disabled for this MVP;
  iOS device backup may include local app data. Uninstalling may remove local data.

## Excluded
Accounts, cloud sync, backend, food APIs, barcode scanning, recipes, meal grouping,
weight charts, reminders, export/import, and medical or child nutrition guidance.

## Acceptance
Profile and manual goals survive restart; food nutrition scales correctly by grams;
entry changes immediately update the selected day's totals; other days stay unchanged;
invalid inputs never persist; deleting a food preserves existing diary entries.
Android and iOS build and launch (iOS Simulator is sufficient; no physical iPhone required),
primary flows are checked, core logic is tested,
and sources are pushed to the owner's private GitHub repository.

## Approved UI revision (2026-12-05)
Home, Diary and Profile are the main destinations; adding food is a fourth full-screen
route, with the reusable food library inside it. Visual and interaction rules live in
[DESIGN.md](DESIGN.md). Existing local data and all MVP operations must remain compatible.
