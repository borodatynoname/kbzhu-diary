# Architecture

## Structure
- `shared`: common domain, repository/state, Compose UI, and common tests.
- `androidApp`: Android manifest, Activity, and platform storage wiring.
- `iosApp`: SwiftUI host embedding the shared Compose controller.
- `shared/src/androidMain` and `iosMain`: local persistence adapters/entry points.
- A small expect/actual function supplies a Russian calendar locale on each target.
- JVM target: fast execution of common tests without requiring an iOS SDK.

One shared module keeps the learning project navigable. A separate Android launcher
uses the supported Android KMP library plugin instead of the legacy application target.
Compose shares UI as well as business logic; native SwiftUI/Android UI would duplicate
screens. Simple screen state and constructor injection avoid navigation/DI frameworks.

## Architectural scope

This MVP is being refactored incrementally. Domain owns pure business models and
repository/loading contracts. Data implements those contracts and owns serialization,
file-format versioning and platform persistence. The dependency direction is
`ui -> domain <- data`; platform entry points construct the current graph manually.
The application loads/observes through use cases; screens invoke use cases for mutations
and calculation previews. They still accept the domain repository to construct their
use cases with remember until the later DI/ViewModel migration. There is no Koin
container or per-screen ViewModel yet.

The `jvm` target runs shared tests; its source set supplies the calendar locale needed
to compile the shared UI. The Android/iOS source sets contain real platform adapters.
`iosApp` is an Xcode host, not a Gradle module. Only `shared` and `androidApp` are Gradle
modules, and both are required. Generated build directories are not source modules.

## Refactoring stage 1

The stage-1 changes retain the current repository/UI architecture while clarifying ownership:

- `domain/model`: Nutrition, UserProfile, Sex, ActivityLevel, WeightGoal.
- `domain/calculation`: the existing daily-target estimate, with the same operation order.
- `domain/policy`: named formula, activity, and weight-goal coefficients.
- `domain/validation`: profile, food, portion, and daily-target limits shared by their callers.
- `presentation/input`: unsigned decimal text parsing with comma/dot support.
- `presentation/formatting`: calorie/gram display and lossless editable-number formatting.

Screens remain under `ui` until their later ViewModel/stateless migration. DI remains
a subsequent task. Stages 2 and 3 introduce the boundaries below.
Model type names changed without changing version-1 JSON field names or enum values.
Frozen fictional JSON documents in `Version1DiaryFixtures` cover old defaults, profiles,
manual precision, historical snapshots, and round-trip behavior independently of fixture generation.

## UI strings

Common UI text, validation errors, accessibility descriptions, date arrays, and formatted
nutrition labels are defined in `shared/src/commonMain/composeResources/values/strings.xml`.
Russian is the default resource language because the agreed app is Russian-only.
The Android KMP target explicitly enables `androidResources` so shared resources
are packaged into the APK, not only generated as Kotlin accessors.
Compose generates `dev.kbzhu.resources.Res`; composables use `stringResource` and
`stringArrayResource`. Event handlers store a StringResource for errors, which the UI
resolves when rendering; suspend snackbar work uses `getString`. Domain exceptions
remain developer diagnostics and are not displayed directly to the user.

Launcher names use the platform's native resources: Android `res/values/strings.xml`
and iOS localized `InfoPlist.strings`. Both iOS host locales retain the Russian app name.
Test fixtures and expected UI labels intentionally remain literals in tests.
See the official [Compose resources guide](https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html)
and [Android KMP resource setup](https://developer.android.com/kotlin/multiplatform/plugin).

## Storage and repository boundary (stage 2)

- `domain/model`: Food, DiaryEntry and DiarySnapshot join the nutrition/profile models.
  DiaryEntry uses LocalDate; no domain model imports serialization or platform APIs.
  Historical entries retain independent copies of food names/nutrition.
- `domain/repository/DiaryRepository`: an already loaded StateFlow and suspend mutations.
  saveFood returns the committed Food/ID; addEntry and updatePortion return DiaryEntry.
  The UI uses returned identity instead of comparing collections.
- `domain/repository/DiaryRepositoryLoader`: explicit asynchronous load/retry. No file
  access occurs in constructors. A failed load never produces an editable empty diary.
- `data/dto`: version-one wire types and schema metadata. `data/mapper` explicitly maps
  dates and enum strings. `data/local/JsonDiaryCodec` keeps defaults/unknown-field policy
  compatible with existing JSON. The version header is checked before decoding its body.
- `data/repository/LocalDiaryRepository`: JSON persistence and serialized mutations.
  The worker dispatcher is constructor-injected by the loader, defaulting to Default;
  platform adapters use IO. One loaded repository is the intended owner of a diary file;
  its mutex does not provide synchronization between independent instances/processes.
  Application graph lifetime is addressed in the later DI/lifecycle stage.
- Android uses a synced temporary file plus atomic move; iOS uses Foundation atomic
  replacement in private application storage. Neither adapter performs file reads/writes
  during construction. Small local versioned JSON remains sufficient for this MVP.

A mutation validates and encodes the next snapshot while holding the mutex. It checks
cancellation before starting persistence. Only write + StateFlow publication run inside
`withContext(NonCancellable)`; cancellation is checked again afterward. This prevents
an atomic write from leaving disk newer than the observable state when its caller is
cancelled. Cancellation while queued prevents a write. Once commit starts, cancellation
can still leave a committed change: callers must observe/reload before retrying instead
of assuming cancellation rolled it back. CancellationException is never mapped to a
repository error. The narrow section follows the coroutine rules for
[NonCancellable](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/-non-cancellable/)
and [withContext](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/with-context.html).

ReadFailure, CorruptStorage, UnsupportedVersion, WriteFailure, InvalidInput and NotFound
are explicit domain failure categories. Presentation maps them to Russian resource IDs;
raw exception messages/causes never become UI text. Failed writes preserve both the
previous snapshot and document; corrupt/unsupported files are never silently replaced.
Stage 2 introduced no database migration or new schema; stage 3 adds the use cases below.

## Application use cases (stage 3)

`domain/usecase` exposes individual constructor-injected operations rather than a generic
base UseCase abstraction. It has no dependency on data, Compose, resource IDs, dispatchers
or a DI container.

- LoadDiaryUseCase performs explicit asynchronous initialization/retry through the loader.
  App retains the successful repository while mounted; observation never reloads storage.
- ObserveDiaryUseCase exposes the loaded StateFlow. ObserveFoodsUseCase projects distinct
  food lists; ObserveDiaryDayUseCase combines the consumer's selected-date flow with diary
  snapshots into DiaryDay (date, entries, precise total, current target). Unrelated changes
  do not emit duplicate projections. These operations create no scope or eager subscription;
  collectors own their lifetime. The food/day projections are ready for later ViewModels;
  current UI still derives its display from the single observed snapshot.
- SaveFoodUseCase trims/validates input and returns the committed Food/ID; DeleteFoodUseCase
  removes the reusable food without changing entry snapshots. Creation and adding a portion
  remain separate operations.
- AddDiaryEntryUseCase, UpdateDiaryPortionUseCase and DeleteDiaryEntryUseCase express diary
  commands with stable identities, explicit dates/gram values, and common portion validation.
- CalculateDailyNutritionUseCase and CalculatePortionNutritionUseCase call the existing pure
  algorithms without rounding. SaveNutritionGoalsUseCase validates calculated/manual goals;
  callers supply the saved profile while choosing manual goals so it remains available for
  switching back. Manual kcal remain independent of macro-derived 4/9/4 energy.

Commands validate before invoking persistence; repository validation remains a defensive
boundary for loaded/committed snapshots. Command validation maps to InvalidInput; pure
preview calculations retain IllegalArgumentException. Use cases never translate errors to
UI text, swallow cancellation, launch jobs, or automatically retry a write. In particular,
a failed portion can be retried with the returned food identity without creating another
food. Cancellation during commit retains the repository semantics described above;
observe/reload committed state before deciding to retry creation.

Manual wiring in App/screens is the current implementation, not a DI framework or
stateless-screen migration. Graph lifetime and lifecycle-aware collection remain tasks
R13–R25. No new dependencies or storage-format changes were needed for stage 3.

## Toolchain
Verified against published Maven metadata and official documentation on 2026-12-05:
Kotlin/Compose compiler 2.5.0, Compose Multiplatform and explicit Material 3 1.13.0, AGP 9.4.1,
Gradle 9.6.0, JDK 17; Android compile 37.1 / target 37, minimum 26; iOS minimum 16.
Kotlin compatibility lists Xcode 27.0 for Kotlin 2.5.0. Xcode 27.2 is installed and was used for simulator builds and UI verification.

Sources: [KMP compatibility](https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html),
[Compose compatibility](https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html),
[AGP 9.4](https://developer.android.com/build/releases/agp-9-4-0-release-notes),
[Android KMP plugin](https://developer.android.com/kotlin/multiplatform/plugin).

## Build output isolation
Generated files with ` 2` suffixes repeatedly appeared inside the Documents checkout,
causing both dex and resource failures. Build directories now live under Gradle User
Home in a checkout-specific directory. `printBuildPaths` exposes their locations;
Android Studio and Gradle install tasks resolve them automatically. Xcode uses the
Shared framework symlink created by the KMP integration in BUILT_PRODUCTS_DIR.
Simulator builds exclude x86_64 because this project supports Apple Silicon simulators.

## Nutrition policy
Mifflin–St Jeor simplified resting estimate: `10*w + 6.25*h - 5*age + s`,
where kg/cm/years are used and s is +5 (male) or -161 (female).
Multiply by selected activity factor (1.2, 1.375, 1.55, 1.725, 1.9), then by
0.85/1.0/1.1 for lose/maintain/gain. These activity/goal multipliers are explicit
product heuristics, not an individualized prescription. Use 20% protein, 30% fat,
50% carbohydrate, converted with 4/9/4 kcal per g. This default is within adult
AMDR ranges; manual targets are independent and may differ from 4/9/4 energy.

[Original equation paper](https://doi.org/10.1093/ajcn/51.2.241),
[adult reference ranges](https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/dietary-reference-intakes/tables/reference-values-macronutrients.html).

Input limits are product guardrails, not clinical advice: age 18–100, height
100–250 cm, weight 30–350 kg, food energy 0–1000 kcal/100 g, each macro
0–100 g/100 g (sum <=100), portions >0–5000 g. Targets: 800–10000 kcal,
each macro 0–1500 g, at least one macro positive. Out-of-range calculated targets
require manual entry rather than a silently clamped result. No intermediate rounding.

## iOS host boundary
`iOSApp.swift` contains only the native application entry point (`@main`), a SwiftUI
window, and a `UIViewControllerRepresentable` bridge. It asks Kotlin's
`MainViewController()` for a Compose UIViewController; Kotlin then owns the screens,
state, validation, and calculations. `updateUIViewController` is intentionally empty:
Compose observes its own state and does not need updates from SwiftUI. The Xcode build
phase invokes Gradle to create/link the Shared framework. UIKit/Foundation interop
stays outside commonMain. This is the small native host even a shared-UI KMP app needs.

## Stage-4 dependency selection

On 2026-12-10, the official [KMP ViewModel guide](https://kotlinlang.org/docs/multiplatform/compose-viewmodel.html),
[Lifecycle guide](https://kotlinlang.org/docs/multiplatform/compose-lifecycle.html) and
[Koin Compose guide](https://insert-koin.io/docs/reference/koin-compose/compose/) were checked.
Maven metadata confirms stable Lifecycle 2.11.0 and Koin 4.2.2; the 4.3 beta is excluded.
Use the common `org.jetbrains.androidx.lifecycle` and `io.insert-koin` artifacts.
The JVM target is for tests, where Main is supplied by coroutines-test; it is not a desktop
UI application and does not need Swing. Kotlin/Compose/Gradle versions remain unchanged.
