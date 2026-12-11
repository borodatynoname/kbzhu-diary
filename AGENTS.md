# Agent instructions

Read this file and the current stage in docs/ROADMAP.md first. For refactoring work, also
read docs/refactoring/PLAN.md before starting or resuming. Load only relevant files.

## Product and architecture
- Implement only the agreed MVP in docs/REQUIREMENTS.md.
- Kotlin Multiplatform and Compose UI shared by Android/iOS; no backend or account.
- Keep domain calculations pure in shared/commonMain and cover them in commonTest.
- Domain models/contracts must not depend on serialization, data, UI or platform APIs.
  Keep versioned DTOs/mappings in data; preserve frozen v1 fixtures when changing storage.
- Load storage asynchronously through the domain loader contract. Keep atomic write and
  state publication consistent under cancellation; do not expose raw exception text in UI.
- ApplicationGraph is process-owned (Android Application / iOS process object), with an
  async successful diary session shared across root owners. Do not start/close graphs in
  composition; do not allocate a new graph per Activity/controller or close it on UI
  disposal. Platform entry points resolve the process owner. Koin stays in DI/UI boundaries.
- AppViewModel belongs to the native ViewModelStore; use lifecycle-aware collection and
  DateSource for current-day behavior. Navigation uses typed tabs and per-add-visit IDs;
  SavedStateHandle stores primitive navigation and per-visit food UI checkpoints, not diary data.
- Feature Routes resolve ViewModels and collect state/effects with lifecycle awareness.
  Screen contents accept immutable UiState and events/callbacks; no DI, use-case lookup,
  parsing or persistence jobs in screens. Keep domain/data constructor-injected.
- Commands belong to viewModelScope; OperationStatus guards pending writes/navigation.
  Never automatically replay an interrupted create/add. Preserve exact per-visit food
  checkpoints in root SavedStateHandle and clear the child owner/checkpoint on close.
- Keep reusable rendering in ui/components and design tokens in ui/theme. Screen-specific
  geometry belongs in private feature token groups; name roles rather than numeric values.
  Preserve inherited text metrics when extracting styles. Icon path geometry stays local.
  Preserve component Modifier parameters; do not introduce a global DIMEN_N constant bag.
- Use the version catalog, stable compatible dependencies, and Gradle Wrapper.
- Use constructor injection; avoid unnecessary modules, frameworks, and abstractions.
- Route application commands and calculation previews through domain use cases. Keep
  use cases independent of data/UI/DI, without hidden scopes or automatic write retries;
  observation subscriptions belong to their consumers.
- UI, the root README, and docs/refactoring/PLAN.md are Russian; source code, other technical documentation, and commit messages are English.
- Do not log personal data or commit credentials, local configuration, or build outputs.

## Workflow
- Use small coherent commits with English messages without type prefixes such as feat:,
  docs:, or chore:. Do not bundle unrelated work.
- The owner authorized autonomous execution of requested refactoring stages, including
  routine commit naming and Pull Request creation. Do not repeatedly request commit-message
  approval during that work. Do not merge the PR without an explicit instruction.
- Outside authorized refactoring work, retain the owner's commit-message approval workflow.
- Refactoring workflow: develop is the integration branch; create refactoring/stage-N
  from develop for stage N and open a Pull Request targeting develop. Keep main unchanged
  during stage work. Never force-push, overwrite existing work, or merge without instruction.
- Before pushing, verify remote URL, authenticated owner, and repository privacy.
- Keep ROADMAP current, distinguish Android and iOS checks, and never claim unrun checks.
- No extra agents unless explicitly requested or substantially necessary and permitted.
- Use focused checks while implementing; run full checks after meaningful stages.

## Refactoring plan and progress

- Keep the incremental refactoring plan in docs/refactoring/PLAN.md. It is the source
  of truth for refactoring tasks; ROADMAP contains only the high-level status/link.
- Before changing implementation code, select a ready unchecked task and record it
  in the plan's execution log. Respect the listed dependencies and task boundaries.
- Update the plan as work proceeds and at every handoff. Mark a task [x] only after
  its deliverable and acceptance checks are complete; record actual commands/results,
  Android/iOS coverage, and any remaining limits. Never mark planned/unrun checks as done.
- Keep incomplete tasks unchecked, documenting the blocker and next action. Revise
  dependencies and explain any scope change in the execution log.
- Keep each task independently buildable. Update callers/tests in the same task and
  explicitly track removal of any temporary compatibility adapters.
- Make small coherent commits as tasks are completed; obtain approval for each exact
  message outside autonomously authorized refactoring stages. Track publication separately
  from implementation status.
- Preserve the existing storage schema/data, calculation behavior, and UI during this
  refactor. The plan describes the target architecture, not the current implementation.

## Build outputs
Generated artifacts live outside the checkout under Gradle User Home to avoid duplicate
files observed in the Documents workspace. Use `./gradlew printBuildPaths` to locate APKs
and reports. Keep Xcode framework search paths based on BUILT_PRODUCTS_DIR.

## Commands
- `./gradlew :shared:iosSimulatorArm64Test --device QA_SIMULATOR_UUID` — common tests on an explicitly selected disposable arm64 iOS Simulator.
- `./gradlew :shared:jvmTest` — common business and persistence tests without Xcode.
- `./gradlew :androidApp:assembleDebug :androidApp:lintDebug` — Android build and lint.
- `./gradlew :shared:linkDebugFrameworkIosSimulatorArm64` — shared iOS framework.
- `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build`

- `python3 scripts/test-ios-simulator.py --qa-simulator QA_SIMULATOR_UUID` — full Debug hosted/UIKit and UI acceptance; requires macOS/Python 3, restores QA diary bytes/permissions and rejects skipped checks.

Use only explicitly selected disposable QA devices for fixture/permission tests. Never erase,
uninstall or change data on the owner’s Simulator. Parallel Simulator clones are disabled
for file-fixture UI tests. Preserve the runner’s private recovery snapshot if restoration fails.
The owner validates iOS in Simulator; a physical iPhone is not required.
After implementation explain KMP-specific choices using this project and the owner’s Android-native experience,
including every part of the small Swift host and why iOS needs an entry point.

See README for environment setup. Check task names after changing plugins.
