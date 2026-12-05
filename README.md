# KBZHU Diary

An offline Kotlin Multiplatform calorie and macronutrient diary for Android and iOS.
Russian UI, system light/dark theme, reusable foods, daily history, estimated or manual goals.
No account or backend. Calculated targets are approximate, not medical advice.

## Development
Use JDK 17, Android SDK 37.1/build-tools 36, and Xcode 27 for iOS.
Versions live in `gradle/libs.versions.toml`. Local SDK paths belong in ignored
`local.properties` (`sdk.dir=...`) or `ANDROID_HOME`; never commit machine paths.

Planned build commands (available after bootstrap):

```sh
./gradlew :shared:jvmTest :androidApp:assembleDebug :androidApp:lintDebug
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
```

Open the root in Android Studio and run `androidApp`. Open
`iosApp/iosApp.xcodeproj` in Xcode and select the `iosApp` scheme and a simulator.
A physical iPhone additionally needs a signing team configured locally.

See [requirements](docs/REQUIREMENTS.md), [architecture and formulas](docs/ARCHITECTURE.md),
and [current progress / actual checks](docs/ROADMAP.md). Read [AGENTS.md](AGENTS.md)
before agent work. The project is in development; platform checks are reported separately.
