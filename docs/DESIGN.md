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


## Design tokens (refactoring stage 6)

`ui/theme` defines the unchanged Material shapes/typography and role-based component tokens:
AppCardTokens, InputFieldTokens, SegmentedChoiceTokens, DropdownChoiceTokens,
ScreenHeadingTokens, AppIconTokens, FoodPlaceholderIconTokens and NutritionPreviewCardTokens.
Components retain their Modifier parameters so callers can intentionally size or lay them out.
Token names describe a component role rather than a number such as DIMEN_16. Equal values
with different responsibilities do not have to share a token. Material defaults remain defaults;
this is not a custom design-system framework or a new CompositionLocal hierarchy.

Pixel comparisons exclude the system status/gesture bars. Captures after scrolling can have
different offsets; compare the actual controls and their spacing separately rather than
claiming the entire scrolled viewport is pixel-identical. Vector path coordinates stay local
in the icon renderer; they are drawing geometry, not screen spacing or domain constants.


`ScreenLayoutTokens` defines shared screen insets, section/row rhythm, primary-action
minimum height and bottom clearance for the floating action button. Individual screens
keep their own small private token groups for calorie-ring geometry, macro typography,
calendar day/marker sizes, food-editor maximum height and recovery layout. Home-specific
text styles merge with LocalTextStyle to retain the original inherited font/line metrics.
Zero progress gaps and zero navigation elevation are deliberate named settings. Layout
weights and normalized progress bounds remain structural expressions; icon path coordinates
remain local drawing geometry. Domain validation/formula policies are independent of UI tokens.
