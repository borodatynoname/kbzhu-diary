# Roadmap

## Completed stage 7: architecture-refactoring handoff

The detailed task/dependency/evidence source is [refactoring/PLAN.md](refactoring/PLAN.md).
Read it and [AGENTS.md](../AGENTS.md) before continuing. Stages 1–6 were merged by the owner
into develop through PRs #1–#6. Stage 7 (R30–R33) is on `refactoring/stage-7`, based on
`9c0bb36`. R00–R33 are complete. [PR #7](https://github.com/borodatynoname/kbzhu-diary/pull/7)
is published, ready for review and targets develop; it has not been merged. Main remains unchanged.
Only the owner may request merging. Publication/audit evidence is recorded in the plan.

The implementation now has pure domain models/contracts/use cases, versioned data DTOs and
repository implementation, process-owned Koin wiring, shared feature ViewModels, stateless
screen contents, Russian resources and role-based design tokens. Only shared/androidApp are
Gradle modules; the Xcode host and JVM test source set remain required. Schema v1, formulas
and approved UI are preserved. No new product feature or dependency upgrade was added.

## Final verification — 2026-12-11

- 97 shared JVM tests and the same 97 shared Kotlin/Native Simulator cases passed.
- Android debug APK and zero-issue Lint passed; API 36 isolated acceptance covered storage,
  precise forms/portions/history, failure/retry, rotation/background process restoration,
  light/dark and compact keyboard layouts.
- Device-arm64 Kotlin compilation, Simulator framework/app build and six Xcode tests passed:
  one hosted real UIKit-controller lifecycle case plus five external UI cases, zero skips.
- QA JSON bytes/permissions were restored; the owner's installations were not used.
- Tests are not a physical-device/performance/leak audit. iOS unsaved-form restoration after
  cold process launch is not promised. Exact coverage and commands: [TESTING.md](TESTING.md).

## Delivered product and documentation

- Local Russian nutrition diary, food library, exact portions, calculated/manual goals,
  independent dates and historical nutrition snapshots; no backend/account.
- Reference-inspired shared Home/Diary/Add/Profile UI, light/dark themes and Russian calendar.
- Native Android/iOS launchers, iOS AppIcon, Android Studio/Xcode launch instructions.
- Russian GitHub README with real fictional-data captures in schematic Android/iPhone frames.
  Swift/AppKit image renderer is an optional macOS documentation utility, outside app builds.
- Current [architecture](ARCHITECTURE.md), [design](DESIGN.md), [requirements](REQUIREMENTS.md),
  and an Android-native-oriented KMP/Swift explanation in [README](../README.md).

## Repository workflow and environment

Private remote: `https://github.com/borodatynoname/kbzhu-diary.git`, using the owner's existing
GitHub account. Refactoring commits/PR creation are autonomously authorized; messages are
English without type prefixes. Do not merge without instruction. Outside this authorization,
retain the owner's exact-message approval workflow from AGENTS.md.

Build artifacts live in checkout-specific Gradle User Home directories (`./gradlew printBuildPaths`).
Use JDK 17, Android SDK 37.1/build-tools 36 and Xcode 27.2/iOS 27.2 for the tested macOS setup.
Temporary test logs/screenshots/result bundles live outside Git. Historical stage checks and
corrections are retained in the plan and Git history; current totals supersede earlier counts.
