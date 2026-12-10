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
`ui -> domain <- data`; platform entry points initialize Koin with platform storage.
The application loads/observes through use cases; screens invoke use cases for mutations
and calculation previews. Koin supplies application/loaded-diary dependencies; AppViewModel owns root loading,
date tracking and navigation. Feature screens still resolve their scoped use cases in
monolithic UI functions until their later Route/ViewModel migration. Feature ViewModels
and stateless screen contents are not implemented yet.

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

Screens remain under `ui` until their later feature ViewModel/stateless migration.
Stages 2–4 introduce the boundaries below.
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
  Stage 4 now ensures one loaded repository per application graph.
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

Stage 3 introduced these operations without changing the storage format. Stage 4 supplies
them through Koin and makes root collection lifecycle-aware; feature ViewModels and
stateless screen contents remain tasks R17–R25.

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
Published [Lifecycle metadata](https://repo.maven.apache.org/maven2/org/jetbrains/androidx/lifecycle/lifecycle-viewmodel-compose/maven-metadata.xml)
and [Koin metadata](https://repo.maven.apache.org/maven2/io/insert-koin/koin-core/maven-metadata.xml)
confirm stable Lifecycle 2.11.0 and Koin 4.2.2; the 4.3 beta is excluded.
Use the common `org.jetbrains.androidx.lifecycle` and `io.insert-koin` artifacts.
The JVM target is for tests, where Main is supplied by coroutines-test; it is not a desktop
UI application and does not need Swing. Kotlin/Compose/Gradle versions remain unchanged.

## Application lifetime, root ViewModel and navigation (stage 4)

```mermaid
flowchart TD
  Android[Android Application] --> Graph[Isolated Koin application graph]
  IOS[iOS process object] --> Graph
  Graph --> Loader[Async session loader]
  Loader --> Session[Loaded diary scope: one repository and use cases]
  Graph --> VM[AppViewModel per native ViewModelStore]
  VM --> Load[Loading / error / retry]
  VM --> Nav[Typed tabs and add-food visits]
  VM --> Date[DateSource and foreground date checks]
```

ApplicationGraph creates an isolated Koin container, not GlobalContext. Android owns it
in DiaryApplication; the iOS Kotlin process object owns it independently of any controller.
Neither Activity nor Compose/controller disposal closes this graph. Tests/explicit owners
can close it. Module definitions are created fresh for each graph so independent graphs
cannot accidentally share a scoped instance by scope ID.

DiarySessionLoader serializes initialization and caches only a successful loaded scope.
Reading, decoding and validation happen asynchronously through LocalDiaryRepositoryLoader;
constructing the graph/loaders or resolving use-case definitions performs no file I/O.
Failed/cancelled loading can be retried by a new/current root owner. The loaded scope owns
one DiaryRepository and its use cases; it remains valid while controllers/Activities are
recreated. No placeholder empty repository is exposed before successful loading. Domain
and data classes do not query Koin; container access stays in DI and current UI boundaries.
The screen Scope parameters/injection are temporary until R17–R25 introduce feature Routes.

AppViewModel is a Koin ViewModel factory, retained by the native ViewModelStore: the Android
Activity owner survives configuration changes; a new iOS controller gets its own root owner
but reuses the process graph/repository. Clearing the owner cancels loading/date jobs.
Root AppRoute renders loading/failure/ready and calls retry; it never opens storage itself.
It uses collectAsStateWithLifecycle. LifecycleStartEffect starts/stops the 30-second
DateRefreshPolicy timer and refreshes immediately on return to the foreground. SystemDateSource
reads both clock and current system time zone on every check. Today follows midnight; an
explicit past selection stays selected, and a now-future selection is clamped backward.

AppTab and FoodInputMode replace numeric navigation/mode conventions. AppViewModel keeps
selected diary date, tab and optional AddFoodSession in SavedStateHandle as primitive names,
ISO dates and IDs. Invalid/unknown restored values fall back safely. Hosts with saved-state
restoration can restore this navigation; a force-stop/cold launch is not a guaranteed saved
UI session, and iOS process relaunch starts a new native UI owner. Persistent diary JSON is
independent and remains intact.

Each add-food visit gets a fresh ID. Compose key(id) separates its form state from old closed
visits. Opening from Home selects today; opening from Diary uses its selected date. An open
visit retains its original date through normal midnight rollover, so success returns to the
actual entry day. If a backwards clock/time-zone change makes that date future, it is clamped
to the new today. Back closes adding first, then returns another tab to Home, then lets the
native host handle Back. Duplicate open events reuse the currently open visit.

The current creation draft and input mode use explicit Compose savers for exact text during
host recreation; closing/reopening starts a fresh draft. Edit/delete modals and validation
messages remain ephemeral. R21–R25 will move business form state and SaveAction into feature
ViewModels. Their addition owner must keep the same per-visit lifetime and clear on close;
Home/Diary/Profile owners should survive tab switches. Stage 4 does not claim that feature
screens are stateless or that every in-flight form operation is restored after process death.
