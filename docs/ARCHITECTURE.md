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

## Data and state
Immutable serializable models, pure calculation/validation functions, one repository
publishing StateFlow, and a small Compose root. Writes are serialized by a Mutex and
run off the UI thread; publish only after persistence succeeds. Local versioned JSON
is sufficient for a small personal diary. Both platforms use an atomic file replacement in private application storage. A damaged/unsupported file is never
silently overwritten. SQL storage can replace the adapter if real usage warrants it.
Diary records snapshot food data. IDs are generated independently of list positions.

## Toolchain
Verified against published Maven metadata and official documentation on 2026-12-05:
Kotlin/Compose compiler 2.5.0, Compose Multiplatform and explicit Material 3 1.13.0, AGP 9.4.1,
Gradle 9.6.0, JDK 17; Android compile 37.1 / target 37, minimum 26; iOS minimum 16.
Kotlin compatibility lists Xcode 27.0 for Kotlin 2.5.0. Installed Xcode 14.2
is insufficient; the owner will install Xcode 27. No downgrade to obsolete KMP.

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
