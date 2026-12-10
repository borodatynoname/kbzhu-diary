# Roadmap

## Current stage: incremental architecture refactoring

Detailed tasks, dependencies, acceptance criteria, and execution evidence are tracked in
[the refactoring plan](refactoring/PLAN.md). Read it and AGENTS.md before continuing.
Stage 1 was merged by the owner through Pull Request #1 into develop (269d0ef).
Stage 2 (R05–R08) was merged by the owner through Pull Request #2 into develop (6d5436b).
Stage 3 (R09–R12) was merged by the owner through Pull Request #3 into develop (a3452f4).
Stage 4 (R13–R16) was merged by the owner through Pull Request #4 into develop (38d7a1c).
Stage 5 (R17–R25) was merged by the owner through Pull Request #5 into develop (2dc30cb).
Stage 6 (R26–R29) is complete on refactoring/stage-6 and published in
[Pull Request #6](https://github.com/borodatynoname/kbzhu-diary/pull/6) targeting develop; it is not merged.
It covers semantic tokens, preserved screen geometry, component/theme ownership, explicit event
names and the standalone README-renderer audit. Final checks: 97 JVM tests, Android debug/Lint
(zero issues), iOS Simulator compilation/Xcode build and two XCTest UI tests passed.
Visual comparisons and the observed emulator/focus-helper failures are detailed in TESTING/PLAN.
Stage 7 (R30–R33) is next and has not started.
Main remains unchanged. Detailed evidence is in the linked plan.


## Russian GitHub project presentation (2026-12-09)

- [x] Rewrite the root README in Russian with capabilities, launch steps, stack, actual architectural scope, validation, and data boundaries.
- [x] Capture actual Android/iPhone Home screens and Android Diary/Add/Profile screens with fictional data on isolated QA devices.
- [x] Add schematic device-frame cover and gallery, local source screenshots, and a reproducible macOS renderer.
- [x] Inspect generated images and validate the README with GitHub's Markdown API; image links, local paths and menu targets checked.
- [x] Restore original QA fixtures and display overrides; close only the task's QA devices.
- [x] Update GitHub About description to Russian and add relevant repository topics; repository stays private.
- [x] Owner requested the English commit title `format README` for the Russian project overview and device screenshots.


## iOS launcher icon (2026-12-09)

- [x] Diagnose missing iOS AppIcon asset/catalog configuration.
- [x] Add an opaque 1024×1024 AppIcon based on the existing Android launcher artwork.
- [x] Connect Assets.xcassets and AppIcon in both Debug and Release settings.
- [x] Simulator Debug build passed; compiled iPhone/iPad icon metadata and PNGs verified; installed on the isolated QA simulator without uninstalling its data.
- [x] Owner approved exact commit message `add missing iOS app icon`.

## Completed project cleanup (2026-12-09)

- [x] Owner approved the two pending redesign commit messages; published `4d55ef8` and `696651c`.
- [x] Move common UI copy, errors, accessibility labels, dates, and formatted values to Compose string resources.
- [x] Move native launcher names to Android strings / iOS InfoPlist.strings.
- [x] Remove unused nutritionText helper and unused import; remove obsolete ignored shared/build and androidApp/build directories.
- [x] Audit modules: shared and androidApp are required Gradle modules; iosApp is required Xcode host; JVM is the test target. No empty source modules found.
- [x] Owner explicitly approved changing Studio's generated daemon JDK 25 settings to tracked JDK 17 criteria. Preserve the existing parallel-sync preference.
- [x] Document actual layered architecture and its limits rather than describe it as strict Clean Architecture.
- [x] Android debug APK and zero-issue Lint passed on JDK 17; 19 JVM tests passed (including 2 resource-loading/formatting tests).
- [x] Android QA launch verified bundled strings, Russian date, 1368/1900 kcal = 72%, resource-based validation and decimal-comma portion editing. APK contains strings.commonMain.cvr.
- [x] iOS final build and complete UI scenario passed with zero failures, including the localized launcher name. Result: /private/tmp/kbzhu-cleanup-20261209-verified.xcresult.
- [x] XCTest helper now waits for stable control geometry and explicitly dismisses a visible keyboard before locating action buttons; it checks keyboard visibility rather than the presence of an offscreen AX node.
- [x] Owner approved both exact cleanup commit messages. Resource migration committed as `a25c8f5`; configuration and documentation use `chore: align Gradle JDK and document project structure`.

## Completed reference-inspired UI redesign

- [x] Locate relocated checkout: /Users/kirillbalobaev/AndroidStudioProjects/KMP PET PROJECT.
- [x] Preserve Android Studio changes in gradle.properties and gradle/gradle-daemon-jvm.properties; exclude them from redesign commits.
- [x] Shared palette/type/cards/inputs/icons and Monday-first date labels; owner approved commit message.
- [x] Commit/push 4b4e1df: feat: add shared nutrition design system.
- [x] Implement Home, week-strip Diary, full-screen Add/library, grouped Profile and system back handling.
- [x] Final Android debug build, zero-issue Lint, and 17 common JVM tests passed.
- [x] iOS Simulator build and XCTest UI flow passed on iPhone 17 / iOS 27.2.
- [x] Isolated Android flow checks: profile validation/save, product creation/edit/delete, exact 37.5 g portion, 75 kcal total, manual goals, 684 g edit / 72% progress, past-day isolation, future-date rejection, snapshot preservation, entry deletion, process restart, and Back navigation.
- [x] Android light/dark screenshots inspected at normal and compact 360×640 dp size; display overrides restored.
- [x] iOS XCTest: profile 2136 kcal, food creation, 37.5 g / 75 kcal, past-week navigation, relaunch, manual 1900 kcal goals, portion edit to 684 g / 1368 kcal / 72%; keyboard dismissal checked. One end-to-end test passed with zero failures.
- [x] iOS final Home light/dark screenshots inspected; system appearance restored to light.
- [x] Owner approved screen/navigation and documentation commit messages; published 2026-12-09.

The checks below describe the earlier MVP and are retained as a historical baseline.
Current redesign results are listed above. iOS UI testing now uses XCTest because native
window automation is unavailable. Initial test taps raced Compose scrolling; the helper
now waits for scrolling and checks that controls are above the keyboard. No production
reset hooks or fixture data were added.

## Previous MVP baseline

- [x] Interview, agreed compact MVP, stable toolchain verification.
- [x] KMP/shared UI structure, Gradle Wrapper, Android launcher, Xcode host/scheme.
- [x] Pure calculation/validation logic and tests.
- [x] Local atomic storage, reusable foods, diary snapshots, repository tests.
- [x] Russian diary, food library, profile, manual goals, system light/dark theme.
- [x] Russian calendar independent of device language; future dates disabled.
- [x] Android debug build, lint, launch, and principal runtime scenarios.
- [x] Prepare setup instructions and separate-platform acceptance checklist.
- [x] Owner approved UI commit: `feat: add shared diary food library and profile screens`.
- [x] Owner approved docs commit: `docs: document app setup testing and KMP integration`.
- [x] Owner installed and selected Xcode 27.2 (27B52).
- [x] Owner accepted the Xcode license and installed iOS 27.2 Simulator.
- [x] Link iOS framework, build Xcode app, launch and validate principal flows in iOS Simulator.
- [x] Correct arm64 simulator configuration, external build output paths, and keyboard dismissal.
- [x] Owner approved build fix: `fix: stabilize simulator builds and generated output paths`.
- [x] Publish approved build and UI commits to the private origin/main.
- [x] Prepare this approved documentation checkpoint for publication.
- [ ] Finish optional iOS manual-target/edit/delete interactions when window automation is available.
- [x] Document the KMP/Swift host boundary and provide a practical owner handoff.

## Checks actually executed (2026-12-05)

| Area | Result |
| --- | --- |
| Common logic | 16 JVM tests passed: 9 nutrition, 6 repository, 1 input precision regression |
| Android | Debug APK built; lint passed with zero issues after icon/backup refinements |
| Android runtime | Pixel 10 Pro emulator (API 36): profile validation/calculation/save, food validation/create, add/edit portion incl. comma, separate-day history, food deletion preserving snapshots, process restart, manual goal override and return to calculated goals, invalid portion rejection, entry deletion preserving other days |
| Android layout | Light/dark screenshots inspected, Russian calendar verified on English device, future-date cells disabled; compact 360×640 dp diary/form inspected |
| iOS source | Simulator arm64 and device arm64 Kotlin compilation passed; simulator framework linked |
| Xcode host | Debug app built successfully with Xcode 27.2; installed and launched on iPhone 17 / iOS 27.2 |
| iOS runtime | Invalid profile rejected; male 30/180 cm/80 kg profile calculates 2136 kcal; food created via UI; 37.5 g portion gives 75 kcal and correct macros; previous day stays empty; today restored; Russian calendar and disabled future dates verified |
| iOS storage/theme | Foundation JSON contains UI-entered profile, food and exact portion; reinstall/relaunch preserves them; light/dark diary screenshots inspected |
| Remaining UI coverage | Manual targets and editing/deleting are exercised on Android and in shared tests; full repeat on iOS not completed because native window automation began returning cgWindowNotFound |
| Xcode warnings | Debug-symbol warnings for objects in the static Kotlin framework and an AppIntents metadata note remain; build and launch succeeded |

Principal iOS Simulator flows passed and implementation source was pushed after the owner approved all three final commit messages.
No physical iPhone is required. Native XCTest business tests have not been run; common tests ran on JVM.

## Git and access

Private remote: `https://github.com/borodatynoname/kbzhu-diary.git`; owner/privacy verified.
GitHub CLI uses the owner's existing account. Do not create a new account.

Published implementation commits:
- `87b5a01` — docs: define MVP requirements and development workflow
- `f4c7d20` — build: bootstrap Kotlin Multiplatform Android and iOS apps
- `9f69dad` — feat: add nutrition calculations and input validation
- `32ff716` — feat: persist foods goals and diary locally
- `72f568f` — fix: correct Kotlin Native file storage interop
- `8ded057` — fix: stabilize simulator builds and generated output paths
- `c0e1c9c` — feat: add shared diary food library and profile screens

The owner also approved `docs: document app setup testing and KMP integration` for this documentation checkpoint.
Every subsequent commit also requires its exact message to be approved (owner instruction).

## Environment notes

JDK 17, Android Studio, Android SDK 37.1/build-tools 36, Git and gh available.
Ignored local.properties contains only the machine SDK path. Xcode 27.2 is active at
/Applications/Xcode.app/Contents/Developer; its license and iOS 27.2 runtime are installed.
iPhone 17 simulator UUID: 633FC118-4D11-4E1C-A142-B35CEF6132E6. Device Hub replaced
the old Simulator app entry point in this Xcode installation. The app is installed and running.
The simulated appearance was restored to light after QA.
An Android emulator was launched without wiping existing AVD data; only this app's test
fixtures were added. Display-size/density overrides and temporary dark theme were reset;
the test emulator was closed. Temporary scripts/screenshots/logs are outside the repository.
Repeated generated ` 2` files broke builds in the checkout. Artifacts now live under
Gradle User Home in a checkout-specific directory (`./gradlew printBuildPaths`). The relocated
checkout key is f774a824. Old ignored in-repo build folders are no longer used.
Current redesign iOS DerivedData: /private/tmp/kbzhu-redesign-ios.
Passing UI result bundle: /private/tmp/kbzhu-redesign-ui-tests-4.xcresult.
Redesign fixtures use separate disposable QA devices (Android Kbzhu_Redesign_QA,
iOS KBZHU Redesign QA); existing user simulator data was not cleared.
