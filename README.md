# KBZHU Diary

An offline Kotlin Multiplatform calorie and macronutrient diary for Android and iOS.
Russian Compose UI, system light/dark theme, reusable foods, daily history, and estimated
or manual goals. No account, backend, food API, or internet permission.
Calculated targets are approximate and are not medical advice.

## Toolchain

JDK 17; Gradle Wrapper 9.6.0; Kotlin 2.5.0; Compose Multiplatform/Material 3 1.13.0;
AGP 9.4.1. Dependency and plugin versions are in `gradle/libs.versions.toml`.
Android: SDK 37.1, build-tools 36, minimum Android 8 (API 26), target API 37.
iOS: Xcode 27, minimum iOS 16, Apple Silicon simulator or arm64 device.
See [actual verification status](docs/ROADMAP.md); iOS compilation alone is not an app run.

## Android Studio

1. Open this repository's root folder as a project and allow Gradle Sync.
2. Install JDK 17. The tracked `gradle/gradle-daemon-jvm.properties` selects Java 17
   for the Gradle daemon. In Settings → Build, Execution, Deployment → Build Tools →
   Gradle, also select JDK 17 for consistency.
3. Install Android SDK Platform 37.1 and build-tools 36 through SDK Manager if missing.
   Gradle can also download missing SDK packages when licenses have been accepted.
4. Choose the `androidApp` run configuration and an API 26+ emulator; click Run.

For terminal builds on macOS:

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :shared:jvmTest :androidApp:assembleDebug :androidApp:lintDebug
./gradlew :androidApp:installDebug
adb shell am start -n dev.kbzhu.diary/dev.kbzhu.MainActivity
```

SDK paths can instead go in ignored `local.properties` (`sdk.dir=...`). Never commit it.
Build artifacts live outside the checkout, under Gradle User Home, to avoid duplicate
files introduced in the Documents workspace. Run `./gradlew printBuildPaths` to see
this checkout's module directories. In the printed Android directory, the APK is
`outputs/apk/debug/androidApp-debug.apk` and the lint report is `reports/lint-results-debug.html`.
Android Studio Run and `installDebug` find these paths automatically.

## iOS Simulator in Xcode

1. Install Xcode 27, open it once, accept its license, and install an iOS Simulator runtime.
2. Verify `xcodebuild -version` points to the new installation. If it does not, choose the
   new Xcode in Xcode Settings → Locations → Command Line Tools.
3. Ensure JDK 17 is installed and Android SDK location is configured as above; Gradle
   configures the whole project even when building just an iOS target.
4. Open `iosApp/iosApp.xcodeproj`. Select the shared `iosApp` scheme and an iPhone simulator.
5. Click Run (⌘R). In Xcode 27.2 the simulator window is managed by Device Hub,
   also available from Xcode → Open Developer Tool → Device Hub. The first build downloads Kotlin/Native dependencies and builds the shared
   framework through the project's Gradle build phase. Later builds reuse caches.

No Apple Developer subscription, signing team, or physical iPhone is required for Simulator.
A physical iPhone is optional and requires separate signing/device configuration.

For command-line verification:

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
```

## Screens

- **Главная**: today's calories, target ring, three macro cards, and recent entries.
- **Дневник**: Russian week strip/calendar, daily entries, portion editing/deletion.
- **Добавить еду (+)**: reusable food library, new food per 100 g, then portion preview/save.
- **Профиль**: grouped profile, activity and weight goal, or manual nutrition targets.

The visual rules and reference scope are in [design notes](docs/DESIGN.md).
Shared UI text lives in `shared/src/commonMain/composeResources/values/strings.xml`;
platform launcher names use Android strings and iOS InfoPlist.strings.
The app uses compact layers inside `shared`; see [architectural scope](docs/ARCHITECTURE.md#architectural-scope).

## Test and explore

Start with [the short manual checklist](docs/TESTING.md). Common business and repository
tests run with `./gradlew :shared:jvmTest`, without Xcode. Their reports are under
`reports/tests/jvmTest/` in the printed shared build directory. The Xcode scheme also includes an end-to-end UI test for a fresh disposable simulator;
see [test instructions](docs/TESTING.md#ios-ui-automation). An iOS target can compile independently with
`./gradlew :shared:compileKotlinIosSimulatorArm64`; this does not link or launch the app.

Profile and diary are private local JSON files. Android cloud backup/device transfer is
excluded; iOS system backup may include the data. Uninstalling may remove the diary.
Editing/deleting a food preserves existing diary snapshots. History uses the current
saved daily target, not a historical snapshot of past targets.

Build outputs are isolated by checkout path under Gradle User Home, so different
working copies do not share generated artifacts. Xcode finds the Shared framework
through `BUILT_PRODUCTS_DIR`; no machine-specific path is committed. Old ignored
`build` folders inside the checkout are not used by the current build.

See [requirements](docs/REQUIREMENTS.md), [architecture and formulas](docs/ARCHITECTURE.md),
and [agent instructions](AGENTS.md). Read the current [roadmap](docs/ROADMAP.md) before
continuing work in another session.
