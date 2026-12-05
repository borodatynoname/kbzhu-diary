# Roadmap

## Current stage: bootstrap approval, domain and diary implementation
- [x] Interview and MVP agreed.
- [x] Inspect environment and verify stable versions against official sources.
- [x] Record requirements, architecture, and agent workflow.
- [x] Owner approved `docs: define MVP requirements and development workflow`.
- [x] Gradle Wrapper, shared module, Android launcher, and iOS Xcode host.
- [ ] Pure nutrition calculations and validation, common tests.
- [ ] Local persistence and diary operations, common repository tests.
- [ ] Russian shared UI: diary, food library, profile and targets.
- [ ] Android build, lint, launch, and flow checks.
- [ ] iOS framework/app build, launch, and flow checks after Xcode update.
- [ ] Private GitHub repository and verified pushes.

## Environment and access
- Java 17 and Android SDK 36/build-tools 36 installed; Android Studio also bundles JBR 25.
- Gradle 9.6.0 distribution exists locally. Git on main, no prior commits/remotes.
- GitHub CLI authorized as borodatynoname; private repository created and verified.
- Documentation commit 87b5a01 pushed to origin/main.
- Xcode 14.2/iOS 16.2 simulator installed. Owner agreed to install Xcode 27.
- Every commit requires owner approval of its exact message (owner instruction).

## Validation
Android: bootstrap APK assembled successfully with SDK 37.1 (installed by Gradle); not launched yet.
iOS: project/plist syntax checked with plutil; no framework/app build or launch.
Common tests: 15 calculation/repository tests passed on JVM; awaiting separate commits.
Bootstrap commit pending owner approval.
