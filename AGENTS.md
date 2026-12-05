# Agent instructions

Read this file and the current stage in docs/ROADMAP.md first. Load only relevant files.

## Product and architecture
- Implement only the agreed MVP in docs/REQUIREMENTS.md.
- Kotlin Multiplatform and Compose UI shared by Android/iOS; no backend or account.
- Keep domain calculations pure in shared/commonMain and cover them in commonTest.
- Use the version catalog, stable compatible dependencies, and Gradle Wrapper.
- Use constructor injection; avoid unnecessary modules, frameworks, and abstractions.
- UI is Russian; code, documentation, and commit messages are English.
- Do not log personal data or commit credentials, local configuration, or build outputs.

## Workflow
- Before EVERY commit, show its scope and exact Conventional Commit message to the owner.
  Commit only after explicit approval of that message. Never bundle unrelated work.
- Use main for this new repository. Never force-push or overwrite existing work.
- Before pushing, verify remote URL, authenticated owner, and repository privacy.
- Keep ROADMAP current, distinguish Android and iOS checks, and never claim unrun checks.
- No extra agents unless explicitly requested or substantially necessary and permitted.
- Use focused checks while implementing; run full checks after meaningful stages.

## Commands (after bootstrap)
- `./gradlew :shared:allTests` — common tests on configured targets (requires Xcode for iOS).
- `./gradlew :shared:jvmTest` — common business and persistence tests without Xcode.
- `./gradlew :androidApp:assembleDebug :androidApp:lintDebug` — Android build and lint.
- `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64` — shared iOS framework.
- `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build`

See README for environment setup. Check task names after changing plugins.
