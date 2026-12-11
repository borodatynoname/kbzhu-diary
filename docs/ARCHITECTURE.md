# Architecture

## Modules and source sets

Shared Kotlin packages below live under `shared/src/<sourceSet>/kotlin/dev/kbzhu`.

| Location | Responsibility |
| --- | --- |
| `shared/commonMain/domain` | Pure models, formula/policy/limits, repository/loader contracts and use cases |
| `shared/commonMain/data` | Versioned JSON DTOs, mappings, codec and repository implementation |
| `shared/commonMain/presentation` | ViewModels, immutable state/events, input parsing, formatting and failure/effect mapping |
| `shared/commonMain/ui` | Routes and stateless screen rendering |
| `ui/components`, `ui/theme` | Reusable widgets/icons and role-based shapes, typography and layout tokens |
| `shared/androidMain`, `shared/iosMain` | Native storage, entry points and calendar-locale adapters |
| `shared/jvmMain`, `commonTest` | JVM test support and the shared regression suite |
| `androidApp` | Android Application/Activity, manifest, launcher and resources |
| `iosApp/iosApp` | SwiftUI application/window and UIKit-to-Compose bridge |
| `iosAppTests`, `iosAppUITests` | Hosted UIKit test and external app-driving XCTest UI tests |

Only `shared` and `androidApp` are Gradle modules. `iosApp` is the required Xcode host;
its two test targets are not application feature modules. JVM is a test target, not a
desktop product. Native business tests execute the same common suite on iOS Simulator.

## Dependency direction

```mermaid
flowchart TD
  Platform[Native entry points] --> DI[Isolated application graph]
  Route[Compose Route] --> VM[Feature ViewModel]
  Route --> Screen[Screen: state and events]
  VM --> UseCase[Domain use cases]
  UseCase --> Contract[Domain repository / loader contracts]
  Data[Data implementation / DTO mappings] --> Contract
  Data --> Storage[Platform LocalStorage adapter]
```

Domain has no dependency on data, UI, serialization, platform storage or Koin. Data does
not depend on presentation/UI/DI. Presentation uses constructor injection and maps errors
to resource IDs; only DI and Route boundaries resolve Koin dependencies. Screens perform
rendering/formatting and emit events; input parsing, commands and calculation previews
are owned by ViewModels/use cases. There is no generic base UseCase framework.

## Process graph and native owners

Android's DiaryApplication and Kotlin's IosApplication process object own ApplicationGraph.
It creates an isolated Koin container, independently of composition/Activity/controller
lifetimes. Constructors register dependencies without file I/O. DiarySessionLoader serializes
initialization, caches only a successful loaded-diary scope and supplies one repository/use-case
session to all native roots in that process. Failed/cancelled loading can be retried; no
placeholder empty repository is exposed. Graph close is explicit for its owner/tests.

AppViewModel belongs to the native ViewModelStore. Android retains it across Activity
configuration changes. On iOS, Compose supplies the controller's owner; a new controller
gets a new root owner and reuses the process graph/repository. Removing a view from a
window is not a promise about Kotlin/Native GC or Swift ARC collection timing.

AppRoute renders loading/failure/retry/ready and collects state with lifecycle awareness.
LifecycleStartEffect starts/stops DateSource polling and refreshes immediately on return
to the foreground. DateRefreshPolicy names the 30-second interval. SystemDateSource reads
the current clock and system time zone on every check. Today follows midnight; explicit
past dates remain selected and newly future selections clamp backward.

## Feature state, navigation and effects

HomeViewModel derives today's totals, bounded ring/bar fractions, the real (possibly over
100) calorie percentage and three recent entries. DiaryViewModel owns the selected day,
marked dates and portion/delete dialogs. FoodViewModel owns library search, forms, selected
product identity and portion preview. ProfileViewModel owns calculated/manual goals, estimates,
validation and save feedback. Unrelated diary updates preserve unsaved profile inputs.

Routes resolve these ViewModels and collect immutable state/effects with
collectAsStateWithLifecycle. Screen contents receive explicit callbacks or typed events
such as ChangePortionGrams, RequestEntryDeletion and SaveGoals. Intentional local UI state
covers scrolling, dropdown expansion and the monthly date-picker. Date selection becomes
a business event only on confirmation. Focus, keyboard and snackbar handling stay at UI boundaries.

AppTab and FoodInputMode are named types. AppViewModel keeps tab/date/add-food visit IDs in
primitive SavedStateHandle values. Home opens today's diary/addition; Diary uses its selected
date. Back closes adding first, then returns another tab to Home, then lets the native host
handle Back. An open visit retains its day over midnight, with future-date clamping when needed.

Each add-food visit has a child ViewModelStore retained by AppViewModel. Closing clears its
owner/checkpoint; reopening starts a fresh visit. FoodDraftPersistence stores exact input strings,
mode/search/selection and pending-command markers in the root SavedStateHandle, never diary.json.
Android saved-state process recreation restores these UI values. iOS cold launch starts a new UI
owner; unsaved-draft process restoration is not promised there. Persistent diary JSON is separate.

FeatureMutations launches only in viewModelScope. A session-shared OperationStatus prevents
concurrent commands and navigation while a write is pending; repository serialization still
belongs to its mutex. Duplicate pending events do not queue another operation. Definite failures
retain drafts for explicit retry. Cancelled/interrupted create/add commands are never replayed
automatically: they may have committed. Restored uncertain creation asks for library review;
uncertain addition returns to the selected diary day for review. A returned food ID is reused
when retrying a failed portion, so it does not create another product.

FeatureEffects acknowledges a saved/diary-added/message effect before handling focus, keyboard,
snackbar or navigation. Recomposition never starts persistence. Snackbar delivery is best effort;
repository/feature state represents committed success. Root Compose coroutines only display UI
messages. CancellationException is rethrown, not translated into an error banner.

## Persistence and cancellation

DiaryRepository exposes immutable snapshots/StateFlow and named food, entry and goal operations.
DiaryRepositoryLoader performs explicit asynchronous initialization. LocalDiaryRepository implements
the contract; LocalDiaryRepositoryLoader reads, decodes and validates through LocalStorage on its
worker dispatcher. AndroidStorage and IosStorage are constructor-injected platform implementations.
The small calendar-locale function uses expect/actual; storage does not require an expect class.

Versioned DTOs/mappers in data preserve the v1 JSON field/enum spellings. Domain types have no
serialization annotations. Frozen fictional v1 fixtures independently test defaults, exact values,
history and round-trip behavior. Corrupt/unsupported documents are preserved; a future version is
rejected before incompatible fields are decoded. Technical causes never become user-facing text.

Every entry stores a name/nutrition snapshot and precise grams/date. Product edits/deletion leave
historical entries unchanged. History uses the current saved daily target, not a target saved for
each date. Creating a reusable product and adding its portion are two confirmed writes.

A repository mutex validates/encodes the next snapshot. Cancellation is checked before persistence.
Only atomic write + StateFlow publication run inside NonCancellable; cancellation is checked again
afterward. A queued cancelled caller does not write. Once commit starts, cancellation can leave a
committed change, and callers must observe/review rather than assume rollback. Failed writes leave
both the previous file and snapshot unchanged. This mutex covers one process session, not multiple
independent processes editing the same file.

Android syncs a temporary file and atomically moves it into place. iOS uses Foundation's atomic
NSString write on Dispatchers.IO. ReadFailure, CorruptStorage, UnsupportedVersion, WriteFailure,
InvalidInput and NotFound map to Russian presentation resources. Real native read-only-directory
acceptance verifies unchanged bytes/drafts and explicit retry through both adapters.

## Rendering, resources and tokens

Russian Compose strings, formatted values, labels and date arrays are in composeResources;
Android/iOS launcher names remain native resources. The calendar uses an explicit Russian locale
on English-language devices. UTF-8 inputs accept decimal comma/dot. Editable saved numbers use
lossless decimal formatting; display rounding never feeds another calculation.

Reusable rendering is in ui/components. Theme shapes/typography and component-role tokens are in
ui/theme. Screen-specific ring/calendar/editor settings stay private to their screen. Equal numbers
with unrelated responsibilities do not need an accidental global constant. Modifier parameters
remain available. Home text styles merge into LocalTextStyle to retain inherited metrics. Vector
path coordinates, normalized fractions and layout weights stay structural. Compact forms/lists
scroll and reserve bottom space for actions and the keyboard.

## Swift host boundary

The production Swift file has these responsibilities:

- SwiftUI, UIKit and Shared imports provide the native window/controller APIs and generated Kotlin framework.
- `@main KbzhuDiaryApp: App` selects the app entry; WindowGroup creates its native scene/window.
- ComposeView conforms to UIViewControllerRepresentable to embed the Kotlin Compose controller in SwiftUI.
- Its internal makeController factory calls MainViewControllerKt.MainViewController; the app and hosted
  UIKit test use the same factory. The generated `Kt` facade comes from the Kotlin source filename.
- makeUIViewController returns that controller. updateUIViewController has no imperative state work because
  the shared Compose tree observes its own state. The SwiftUI Context is the adapter's context.
- ignoresSafeArea delegates insets to the shared Compose layout, including its keyboard/system handling.

The Kotlin factory reads IosApplication.graph and constructs ComposeUIViewController { App(graph) }.
The Xcode build phase invokes Gradle to create/link Shared.framework. Swift contains window/interop
wiring; screens, validation, calculations, state and persistence remain Kotlin. Hosted tests mount,
detach, reattach and replace real controllers, without asserting GC collection timing.

The macOS AppKit README renderer is a separate documentation utility. It is not part of Gradle,
the SwiftUI host or app runtime; it produces tracked PNGs from local fictional demo captures.

## Nutrition policy

The implemented resting estimate is `10*w + 6.25*h - 5*age + s`, using kg/cm/years,
with s = +5 (male) / -161 (female). Activity factors are 1.2/1.375/1.55/1.725/1.9;
lose/maintain/gain factors are 0.85/1.0/1.1. The default split is 20/30/50 percent,
converted using 4/9/4 kcal per gram. These are product heuristics; manual kcal remain
independent of macro-derived energy. Out-of-range estimates require manual entry.

Product guardrails: age 18–100, height 100–250 cm, weight 30–350 kg; food 0–1000 kcal/100 g,
each macro 0–100 g/100 g with sum <=100; portions >0–5000 g; targets 800–10000 kcal,
each macro 0–1500 g, at least one positive. No intermediate rounding.

Background references retained from the requirements:
[original equation](https://doi.org/10.1093/ajcn/51.2.241),
[adult reference ranges](https://www.canada.ca/en/health-canada/services/food-nutrition/healthy-eating/dietary-reference-intakes/tables/reference-values-macronutrients.html).

## Toolchain and output isolation

The version catalog pins Kotlin/compiler 2.5.0, Compose/Material 3 1.13.0, Lifecycle 2.11.0,
Koin 4.2.2, AGP 9.4.1 and Gradle Wrapper 9.6.0; Gradle uses JDK 17. Android compile SDK is
37.1, target 37, minimum 26; iOS minimum 16. Acceptance used Android 16/API 36 and iPhone 17 /
iOS 27.2 with Xcode 27.2. No dependency upgrade was part of the final stage.

Builds live under Gradle User Home in a checkout-specific directory to avoid duplicate generated
files in Documents. `./gradlew printBuildPaths` locates reports/APKs. Xcode framework search paths
use BUILT_PRODUCTS_DIR and the Shared framework link from KMP integration. This checkout supports
Apple Silicon simulators; x86_64 is excluded. No physical iPhone/signing account is needed for QA.

See [TESTING.md](TESTING.md) for executable commands, current counts, UIKit/UI distinctions and
coverage limits. The detailed implementation/audit history is [refactoring/PLAN.md](refactoring/PLAN.md).
