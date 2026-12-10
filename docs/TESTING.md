# Testing and acceptance

## Current result — 2026-12-11

| Check | Executed result |
| --- | --- |
| Common regression suite / JVM | 97 tests, zero failures; final `jvmTest --rerun` |
| Same common suite / Kotlin Native | 97 tests, zero failures on the isolated arm64 iPhone 17 / iOS 27.2 Simulator |
| Android | Debug APK and Lint passed, zero Lint issues |
| iOS compilation | Simulator framework/app and device-arm64 Kotlin compilation passed |
| Xcode hosted UIKit | 1 test passed: real Compose controller attach/detach/reattach/replacement in one process |
| Xcode external UI | 5 tests passed; the final six-test Xcode run had zero failures/skips |
| Android runtime | Isolated Kbzhu_Redesign_QA, Android 16/API 36; flows listed below passed |

The 97 shared cases run on two runtimes, not 194 different test cases. XCTest UI and hosted
UIKit checks are separate from those business tests. Final Xcode bundle on the QA machine:
`/private/tmp/kbzhu-stage7-final.xcresult`. Detailed stage-by-stage evidence, including earlier
failures and corrections, is retained in [refactoring/PLAN.md](refactoring/PLAN.md).

## Reproduce the checks

Use JDK 17 and the checked-in wrapper. Android SDK is needed when Gradle configures the
project. Native checks additionally need macOS, Xcode 27.2 and an installed arm64 iOS runtime.
`./gradlew printBuildPaths` locates build reports outside the checkout.

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
./gradlew :shared:jvmTest :androidApp:assembleDebug :androidApp:lintDebug
./gradlew :shared:compileKotlinIosArm64
```

For common tests on Kotlin/Native, explicitly select a disposable QA Simulator UUID:

```sh
./gradlew :shared:iosSimulatorArm64Test --device QA_SIMULATOR_UUID
```

The native suite uses in-memory doubles and deterministic dispatchers/clocks. It does not
exercise Foundation storage or the app UI; those are covered by the separate Xcode run.

### Full Xcode acceptance

Create a separate QA iPhone Simulator in Xcode. Use Python 3 and its explicit UUID:

```sh
python3 scripts/test-ios-simulator.py --qa-simulator QA_SIMULATOR_UUID
```

The runner boots only that device, builds/installs Debug, temporarily seeds an empty QA diary,
then executes both Xcode test targets with parallel cloning disabled. It saves original diary
bytes/directory permissions before installation, resolves the current container after installation,
and restores them on exit. A private recovery snapshot outside the repo survives an abrupt
runner termination; its printed path contains recovery metadata and optional original JSON.
Do not use a personal installation. Tests deliberately change permissions to provoke failures.

Optional `--derived-data PATH`, `--result-bundle NEW_PATH.xcresult` and repeatable
`--only-testing TARGET/CLASS/METHOD` support focused checks. Existing result bundles are rejected.
The runner requires at least one executed test and zero failures/skips. It leaves the app installed
and stopped; shut down only your QA device afterward. Open the `.xcresult` in Xcode for attachments.

Ordinary **⌘U** can run the hosted and basic UI scenarios on a clean QA installation. Three
file-fixture UI cases require the runner's explicit environment and skip without it; a partial
manual run must not be reported as full acceptance. The fixture helper validates that the test
runner and target app belong to the same explicitly selected Simulator container parent.
No production reset/fixture hooks are built into the app.

## Regression coverage

- Frozen `Version1DiaryFixtures` cover legacy JSON defaults, enum spellings, precise manual
  targets, historical snapshots and reopen/round-trip. Codec tests compare complete JSON trees.
- Formula, policy, boundary, decimal-input and resource tests cover reference values,
  macro-sum tolerance, independent manual kcal, exact editable numbers and Russian hints/dates.
- Repository contract tests run against both JSON storage and a storage-free domain fake.
  Failure tests use explicit gates/dispatchers for corrupt/future documents, failed writes,
  retry, concurrency and cancellation before/during commit. Atomic write/publication completes
  together; cancellation still propagates. No hidden command replay is expected.
- Use-case tests cover explicit loading, projection subscription lifetime, independent dates,
  returned food IDs, snapshots, exact portions and goal-mode switching. The real v1 repository
  is also exercised through the use cases.
- Graph/root tests cover no-I/O construction, shared successful session, failed-load retry,
  graph isolation, owner cancellation, primitive navigation restoration, date rollover and
  foreground polling. Feature ViewModel tests cover immutable state, guarded duplicate events,
  retained drafts/selection after failures and interrupted create/add without automatic retry.
- Screen source auditing checks no DI/repository/use-case lookup, input parsing or write jobs.
  Scroll, focus, dropdown and calendar mechanics remain intentional local UI state.

## Final Android acceptance

On the final APK, isolated UI-driving scripts verified profile validation/activity/calculation,
exact manual targets, reusable food create/search/edit/reuse/delete, historical snapshots,
precise comma portions, invalid portions and selected entry deletion. Russian calendar/future-date
rejection, past dates, Back and Home-to-today navigation passed. Rotation and background process
kill/relaunch retained the selected day and exact open draft; a closed visit produced a fresh draft.
This saved-state scenario is distinct from force-stop/cold-launch semantics.

Corrupt/future JSON survived failed load/retry unchanged and recovered after restoring valid data.
Read-only-directory failures exercised real Android food and portion writes: unchanged bytes,
retained draft/selection, explicit retries and exactly one food/entry. QA bytes were restored.

Fresh Home captures were inspected in light/dark at 360×780 and 360×640 dp. Compact dark mode
exercised the soft keyboard, form scrolling and 37.5 g → 75 kcal. Content scrolls and reserves
bottom clearance for the floating action button. All display/theme/rotation overrides were reset.

The validated emulator used `-gpu host -cores 4` (Apple M4 Pro/Metal). Default SwiftShader/2-vCPU
cold startup initially produced a FocusEvent ANR. Repeated acceptance with host GPU had no new
`am_anr` events. No production workaround was added and this is not a performance benchmark.
Temporary UI scripts/logs/screenshots remained outside the checkout under `/private/tmp`.

## Final iOS acceptance

`ControllerLifecycleTests` mounts the production Compose controller in a real UIWindow/parent,
detaches and reattaches it, then replaces it with a different controller in the same process.
It checks UIKit attachment/geometry, not GC timing or direct native ViewModel identity. Process
graph/owner semantics are also exercised by common Native tests and reviewed platform wiring.

`NutritionFlowTests` contains five external UI scenarios:

1. Profile validation/calculated and exact manual goals, food creation, fractional portion,
   history, cold reload, portion validation/edit, library search/edit/delete, snapshot retention
   and selected entry deletion; keyboard/focus handling uses real controls.
2. Russian monthly calendar opens/cancels without changing diary data.
3. Corrupt and future-version files remain unchanged after failed load/retry; restored valid
   data loads through Retry in the same failed application root.
4. A real Foundation write failure retains the entered draft/file; explicit save after restoring
   directory permissions creates one product.
5. A past-day visit discards a closed draft, creates a food/37.5 g entry on that date, and reuses
   the same food for 50 g today, preserving independent totals and exact stored dates.

The full runner restored original diary bytes and permissions, verified after completion.
The owner's Simulator was never used. iOS cold relaunch reloads persistent JSON; restoration
of an unsaved iOS form after process death is not promised.

## Visual preservation and limits

Stage 6 compared 24 Android states across light/dark and normal/compact layouts: 20 static
viewports matched after masking system bars; four scrolled profile views were inspected with
scroll offsets accounted for. Final Home snapshots matched on both platforms in both themes.
Stage 7 made no screen/token changes and repeated Android layout/keyboard checks and iOS flows.
README artwork was audited, not regenerated; its Swift/AppKit tool remains macOS-only and
independent of application builds.

No physical iPhone/Android device, minimum-API-26 runtime, exhaustive accessibility/memory-leak
profiling or performance benchmark is claimed. Native debug-symbol and AppIntents metadata
warnings do not prevent the tested Debug build. Repository locking covers one process session,
not independent processes editing the same file. See [ARCHITECTURE.md](ARCHITECTURE.md).

## Manual acceptance checklist

Run this on Android and iOS Simulator separately. Start with a new installation or use
uniquely named test foods. Do not clear an installation containing wanted diary data.
App labels below are Russian; calculations are in kcal and grams.
Home always shows today; Diary uses its selected date. Adding a product first saves it
to the reusable library; adding a portion then creates a diary entry.

1. Open **Профиль**. With calculation mode active, try saving an empty/under-18 profile.
   Validation must explain the problem and not save the invalid values.
2. Enter male, age 30, height 180 cm, weight 80 kg, minimum activity, maintenance goal.
   Preview: 2136 kcal; protein 106.8 g, fat 71.2 g, carbs 267 g. Save the goals.
3. Tap **Добавить еду (+) → Новый продукт**. Add `Oats test`: 200 kcal, protein 10 g,
   fat 5 g, carbs 20 g per 100 g. Missing numbers or macro sums over 100 must be rejected.
4. Open **Дневник → Добавить еду (+) → Мои продукты**. Select the food and add 50 g. Daily calories: 100.
   Edit the portion to `37,5`: daily calories 75; protein 3.8, fat 1.9, carbs 7.5
   after display rounding. Zero/negative portions must be rejected.
5. Select yesterday in the week strip, add 75 g (150 kcal), then select today.
   Today's 75 kcal must stay unchanged. Choose a past day using the calendar;
   future dates must be disabled and calendar month/day labels must stay Russian.
6. Under **Добавить еду → Мои продукты**, change the original product's name or nutrition, then delete it. Existing diary
   entries must keep the original name and nutrition; adding that deleted food is unavailable.
7. In **Профиль**, enable **Свои цели КБЖУ** and save 2200 kcal / 120 / 60 / 280 g.
   Diary progress must use these goals. Disable manual mode, save the profile, and check
   that calculated goals are used again. The profile remains available while using manual goals.
8. Delete one diary entry and verify only that day's totals change.
9. Fully close/reopen the app: saved profile, targets, products, entries, and dates remain.
10. Change the system light/dark theme; verify all screens/dialogs are legible, with
    no clipped controls. Scroll forms with the keyboard open. Test on a compact simulator too.

Estimates are approximate. All writes happen locally; no network or account is needed.
