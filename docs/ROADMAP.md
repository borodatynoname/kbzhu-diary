# Roadmap

## Current stage: MVP implementation published; optional owner iOS review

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
Gradle User Home in a checkout-specific directory (`./gradlew printBuildPaths`). The current
checkout key is 73cf9221. Old ignored in-repo build folders are no longer used.
Current iOS DerivedData for QA: /private/tmp/kbzhu-ios-build.
