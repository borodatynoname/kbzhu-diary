# Manual acceptance checklist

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

## Automated checks

`./gradlew :shared:jvmTest` covers formula reference values and activity/goal policies,
portion precision, invalid/edge inputs, decimal comma, persistence round-trip, historical
snapshots, isolated days, failed writes, corrupt/future storage, concurrent changes,
and lossless values when editing existing nutrition inputs. Resource checks load the
actual Compose resource bundle and verify formatted percentages, decimal values,
macro placeholders, and Russian month/week arrays.

See ROADMAP for checks actually executed; this checklist is not a claim that every
platform/device combination has been tested.

## iOS UI automation

The shared Xcode scheme includes `iosAppUITests`. Use a **fresh disposable iPhone simulator**:
the flow creates test foods, goals, and diary records and expects an empty initial installation.
Never uninstall an app containing wanted records to prepare this test. Create a separate
simulator in Xcode's device manager instead. Substitute its UUID below:

```sh
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -configuration Debug -destination 'platform=iOS Simulator,id=QA_SIMULATOR_UUID' \
  -derivedDataPath /private/tmp/kbzhu-ui-tests \
  CODE_SIGNING_ALLOWED=NO test
```

This XCTest target drives the real shared Compose UI. It is separate from JVM business tests.
It checks profile entry, keyboard dismissal, food/portion creation, history, relaunch,
manual goals, portion editing, and the calorie progress display. Results and screenshots
are available in Xcode's test report. See ROADMAP for actual pass/failure status.

## Stage-1 regression coverage

`StorageCompatibilityTest` loads frozen fictional v1 JSON strings from
`Version1DiaryFixtures` rather than generating its fixtures with the current serializer.
It checks omitted/explicit defaults, calculated profiles, precise manual targets,
historical food snapshots, IDs, persisted enum strings, and a write/reopen cycle.
`BusinessRulesTest` checks inclusive limits and adjacent rejected values, macro-sum
floating-point tolerance, independent manual energy, reference mass, and baseline multipliers.
Input grammar tests are separated into `DecimalInputParserTest`; display formatting is
covered by `NutritionFormattingTest`, with lossless editable values in `InputPrecisionTest`.
Resource checks also verify that displayed limit hints agree with the domain limits.

## Stage-2 repository coverage

`DiaryCodecTest` compares the complete frozen JSON tree against the newly encoded
version and checks every legacy enum spelling, unknown fields and rejected enum values.
`DiaryRepositoryContractTest` exercises the same load/observe/mutation API against both
the JSON implementation and a storage-free domain fake. It verifies returned identities,
precision, snapshots and invalid/missing changes.

`RepositoryFailureTest` uses an injected test dispatcher and explicit read/write gates
rather than timing sleeps. It covers no-I/O construction, load retry, corrupt documents,
unsupported headers with incompatible bodies, failed write without emissions, retry
without duplicate foods, serialized queued writes, and cancellation before work, while
waiting for the mutex, during loading and during commit. Once persistence begins,
write/publication complete together even if the caller is cancelled; cancellation still
propagates afterward. Adapter CancellationException is never wrapped. Tests account
for coroutine stack-trace recovery when inspecting original technical causes.
`RepositoryErrorMessagesTest` verifies the mapping to user-facing resource IDs.

The repository mutex protects a single loaded instance; cross-process/multiple-instance
locking and application graph lifecycle are not covered by this stage. Native UI checks
exercise real adapters and Compose flows separately from deterministic failure tests.

## Stage-3 use-case coverage

`DiaryObservationUseCaseTest` uses storage-free repository doubles to check explicit
loading/retry/cancellation, selected-date changes, target updates and independent days.
It also verifies that food/diary-day projections do not keep repository subscriptions
after their consumers cancel, and ignore unrelated changes.

`FoodUseCaseTest`, `DiaryMutationUseCaseTest` and `NutritionGoalUseCaseTest` cover commands
before persistence: invalid inputs never reach repository methods; returned identities
are reused, editing/deleting foods preserves history, exact portions stay on their
selected dates, manual kcal remain independent, and saved profiles survive mode switches.
Failed food creation has no hidden retry; failed portion creation can be retried with
the already saved food ID. Typed failures/cancellation remain visible to callers.

`DiaryUseCasePersistenceTest` additionally exercises the use cases against the real JSON
repository, starting from the frozen complete v1 document. It saves/deletes a food,
adds/edits a historical snapshot, switches goals, reopens storage and returns to the
original snapshot without losing numeric precision or old entries.

These tests run on JVM. Native builds and the existing iOS XCTest flow are recorded
separately in the refactoring plan; they are not native executions of these unit tests.

The iOS tap helper checks all visible/hittable keyboard elements and repeats keyboard
handling after revealing a control, then resolves its final geometry. It can repeat only the harmless background-dismiss gesture a bounded number of times
when a keyboard transition consumes it; it never retries the action itself. The portion dialog's save step explicitly keeps the keyboard open:
an outside dismissal tap would cancel the modal; the real save action closes it after
success. Failed UI-run attachments remain outside the repository for diagnosis.

## Stage-4 graph, ViewModel and navigation coverage

ApplicationGraphTest checks no-I/O construction/resolution, all loaded use-case definitions,
concurrent root initialization with one repository/scope, retry after failure, isolation
between graph owners, and a time-zone-aware DateSource. AppViewModelTest checks loading,
typed failures, guarded retry, cancellation on ViewModelStore clear, a new owner after
cancelled loading, midnight/past-date behavior and foreground/background polling lifetime.
AppNavigationTest covers typed tabs/Back, Home-to-today, per-visit addition identity/date,
midnight while adding, primitive SavedStateHandle round-trip and invalid restore values.
These are JVM tests with an injected Main test dispatcher and deterministic clock.

Native lifetime checks use only the disposable QA devices. Android Activity rotation is
checked with an altered on-disk fixture after initial loading: a recreated UI must continue
using its valid loaded session. Creation draft rotation/reopening and background process
recreation check native saved-state wiring separately from JVM SavedStateHandle tests.
Exact commands/results and coverage limits are recorded in the refactoring plan.

Executed on 2026-12-10: 80 JVM tests; Android debug/Lint; Kotlin iOS compilation;
Xcode app build and one iPhone 17/iOS 27.2 UI test. Android QA also verified restoration
of an open add-food draft after background process kill/relaunch, including its exact
text/date and a clean subsequent visit. This is separate from force-stop/cold-launch
semantics. UIKit controller reconstruction was not separately automated in this stage;
its process-owned graph wiring and shared-root tests complement real iOS launch/relaunch.


## Stage-5 feature state coverage

Feature tests execute on JVM with a deterministic Main dispatcher and ViewModelStore owners:

- HomeViewModelTest checks empty data/missing goals, bounded fractions, real over-goal
  percentages, repository updates and midnight/date changes without Compose.
- DiaryViewModelTest checks independent days, future-date rejection, exact editable grams,
  invalid portions, failed saves/deletes with explicit retry, duplicate events, cancellation
  and a pending command in another owner blocking navigation/mutation.
- FoodViewModelTest checks the returned product ID, failed-portion retry without another
  food creation, search/edit/delete with historical snapshots, per-visit retention/clear,
  primitive checkpoints and interrupted commands without automatic replay.
- ProfileViewModelTest checks estimates/manual switching, exact persisted values, saved
  profile retention, unsaved edits during unrelated updates, limits, independent manual
  energy, failure/retry, duplicate events and owner cancellation.

The full suite now has 97 JVM tests, with no business tests claimed as native unit tests.
Source auditing verifies that *Screen.kt files contain no DI/repository/use-case lookup,
input parsing or persistence coroutine scopes. Scroll positions, dropdown expansion and
calendar selection/visibility deliberately remain local UI mechanics.

Android checks use the disposable Kbzhu_Redesign_QA emulator. Each scenario backs up and
restores that QA app's JSON bytes; only that device's rotation is changed and restored.
The frozen v1 fixture includes renamed/deleted foods and precise manual goals/portions.
Checks cover profile errors/calculation/dropdown/manual goals, search/edit/reuse/delete,
portion errors/deletion, past dates, Russian calendar and disabled future dates, Back and
Home callbacks, cold storage reload, Activity rotation and saved-state process recreation.
An open food visit must restore exact text (including comma input) and its selected day;
a closed visit must not leak its draft into another visit. Corrupt/unsupported load + Retry
must leave the original document unchanged until valid data is explicitly restored.

The iOS XCTest suite contains two UI tests, run on the disposable iPhone 17/iOS 27.2 QA
simulator. The main scenario starts from an empty installation and checks calculated/manual
goals, food creation, fractional portion, week navigation, cold launch, portion edit/error,
food search/edit/delete without rewriting historical nutrition, and selected entry deletion.
The calendar test opens/cancels the Russian monthly picker without changing diary data.
Action lookup excludes keyboard delete keys that share the localized Delete label.
Modal input avoids background keyboard-dismiss taps that would cancel the dialog.

Executed on 2026-12-10 after root cleanup: 97 JVM tests, Android debug/Lint (zero issues),
Kotlin iOS Simulator compilation, Xcode build and both XCTest UI tests passed with no
failures (`/private/tmp/kbzhu-stage5-final.xcresult`). Android profile, food library/history
and open-draft rotation/process restoration were repeated on the final APK and passed.
The QA JSON bytes/rotation were restored; only the task's disposable devices were stopped.
Earlier stage-5 navigation, portion, calendar and load/retry scenarios also passed.
UIKit controller reconstruction and iOS process restoration of unsaved drafts are not
separately automated or promised. The real iOS cold-launch check reloads persistent JSON.


## Stage-6 tokens, naming and visual verification

Executed on 2026-12-10: 97 JVM tests (zero failures), Android debug/Lint (zero issues),
Kotlin iOS Simulator compilation, Xcode app build and two iPhone 17/iOS 27.2 XCTest UI
tests passed. Result bundle: `/private/tmp/kbzhu-stage6-final-2.xcresult`.
The common suite ran on JVM; these are native UI tests, not iOS business unit tests.

The disposable Android QA installation was captured before and after the token migration:
light/dark at 360×780 and 360×640 dp, six states per configuration (24 screenshots).
Twenty static app viewports matched exactly after masking system status/gesture bars;
the four scrolled profile-action views were inspected separately with their differing
scroll offsets. Final Home snapshots after component/event renaming matched in all four
Android configurations. Final iOS Home snapshots matched the baseline in both themes.
This verifies preserved rendering and is not a performance benchmark.

On the final Android APK, compact dark mode exercised the visible soft keyboard, form
scrolling, food creation and a comma portion of 37.5 g producing 75 kcal. The profile
scenario checked invalid age, activity dropdown, a 2136 kcal calculation, exact manual
values, tab changes and cold reload. iOS exercised calculated/manual goals, reusable food
creation/search/edit/deletion, portion edit/validation, preserved historical nutrition,
entry deletion, cold launch and the Russian monthly calendar.

One initial Android matrix run hit a FocusEvent input ANR. Its trace showed a runnable
Compose layout thread with about 9.5 seconds of scheduler waiting, high graphics-service
CPU pressure, followed by an emulator color-buffer error and stale ADB transport. The
invalid capture was excluded; the repeated matrix passed after QA emulator restart and
transport reconnection. No production workaround was added for this observation.

The first final XCTest exposed an automation focus race after keyboard dismissal: fat
input landed in protein and the empty fat field correctly failed validation. The helper
now verifies the intended field's keyboard focus and exact entered value before advancing.
Its bounded retries only focus the field; they never repeat a persistence action. Both
UI tests passed on the repeated run.

Both QA JSON backups were restored byte-for-byte, display/theme overrides were reset and
only the task's QA devices were stopped. Domain/data/schema/frozen fixtures, renderer code
and seven tracked PNG files were unchanged. The macOS README renderer was audited without
regenerating images. UIKit-controller reconstruction and native business unit tests remain
outside this phase; stage 7 is still unchecked. Process-restoration evidence from stage 5
is separate and was not claimed as a new stage-6 process-kill run.


## Final Android acceptance (stage 7, 2026-12-11)

97 common JVM tests, Android debug build and Lint (zero issues) passed. Runtime checks
used Kbzhu_Redesign_QA, Android 16/API 36. The validated launch used `-gpu host -cores 4`
(Apple M4 Pro/Metal), after a cold-start focus ANR in the default SwiftShader/2-vCPU setup.
The repeated acceptance runs had no new `am_anr` events. This is not a performance benchmark;
minimum API 26 and physical-device runtime were not separately exercised.

The final APK passed profile validation/activity selection/calculation, exact manual targets,
food create/search/edit/reuse/delete with retained historical snapshots, precise comma portions,
invalid portions/entry deletion, Russian calendar/future-date rejection, past dates, Back and
Home-to-today navigation. Activity rotation and background process kill/relaunch retained the
selected day and the exact open-draft text; closing the visit yielded a clean next draft.
Corrupt/future files survived failed load/retry unchanged and recovered after restoring valid data.
Read-only-directory failures exercised the real Android adapter for both product and portion
writes: unchanged bytes, retained draft/selection, explicit retries and exactly one food/entry.

Fresh Home captures were inspected in light/dark at 360×780 and 360×640 dp. Compact dark
mode exercised the soft keyboard, form scrolling and 37.5 g → 75 kcal. Compact content uses
scrolling and bottom clearance for the floating action button. All fixture scripts restored
the QA diary bytes; size/density/theme/rotation overrides were reset. The owner's installations
were not used. UI scripts/logs/screenshots stayed outside the checkout under `/private/tmp`.
