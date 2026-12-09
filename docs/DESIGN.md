# UI design

Approved by the owner on 2026-12-05 from supplied nutrition-app references.

## Visual system
- Russian labels and metric units; system light/dark theme.
- Pale neutral background, white cards in light mode, 24 dp card corners, subtle borders/shadows.
- Green primary actions and calorie progress; violet protein, blue fat, amber carbohydrates.
- Large calorie value and circular progress; visible numeric values alongside color indicators.
- Filled neutral inputs, clear units, keyboard-aware scrolling, and explicit error text.
- Line icons are code-native; no new image assets, camera permissions, or food-photo storage.

## Screen responsibilities
- Home: today's calories, goal, remaining/excess calories, three macro cards and recent entries.
- Diary: selected date, Monday-first week strip, dots for days containing entries,
  full Russian calendar, compact totals, entry editing/deletion. Future dates stay disabled.
- Add food: full-screen route opened by +; saved-food search, reuse/edit/delete,
  new-food creation per 100 g, then a portion in grams and a live nutrition preview.
  Creating a reusable food and adding a portion remain separate confirmed writes;
  a failed diary write cannot accidentally create duplicate foods on retry.
- Profile: grouped personal data, activity and goal controls, calculated or manual daily targets.

Home always displays today. Adding from Home uses today; adding from Diary uses the
selected diary date. After adding a portion, open that day's Diary. System Back closes
the Add route and returns from secondary tabs to Home. Use NavigationEvent for back
handling, without introducing a navigation framework.

The redesign preserves the repository, calculation policy, storage schema and existing
records. It does not introduce fiber, meal grouping, scanning, photos, or external food APIs.
