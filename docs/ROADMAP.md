# Roadmap

## Current stage: bootstrap
- [x] Interview and MVP agreed.
- [x] Inspect environment and verify stable versions against official sources.
- [x] Record requirements, architecture, and agent workflow.
- [x] Owner approved `docs: define MVP requirements and development workflow`.
- [ ] Gradle Wrapper, shared module, Android launcher, and iOS Xcode host.
- [ ] Pure nutrition calculations and validation, common tests.
- [ ] Local persistence and diary operations, common repository tests.
- [ ] Russian shared UI: diary, food library, profile and targets.
- [ ] Android build, lint, launch, and flow checks.
- [ ] iOS framework/app build, launch, and flow checks after Xcode update.
- [ ] Private GitHub repository and verified pushes.

## Environment and access
- Java 17 and Android SDK 36/build-tools 36 installed; Android Studio also bundles JBR 25.
- Gradle 9.6.0 distribution exists locally. Git on main, no prior commits/remotes.
- GitHub CLI installed; existing-account authorization pending. Do not create an account.
- Xcode 14.2/iOS 16.2 simulator installed. Owner agreed to install Xcode 27.
- Every commit requires owner approval of its exact message (owner instruction).

## Validation
Android: no application checks yet. iOS: runtime inventory only; no app build/launch.
Tests: not yet implemented or executed. No source has been pushed.
