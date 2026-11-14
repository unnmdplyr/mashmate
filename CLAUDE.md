# MashMate

Android-only Kotlin Multiplatform app logging fruit-mash fermentation: years → barrels → samples, ABV estimated from Brix.
README.md holds the agreed decisions and the 20-step plan (one commit per step, user reviews before the next).

## Source map
- `androidApp/`: MainActivity (light system bars), MashMateApplication (starts Koin: platformModule, appModule, uiModule), androidTest = FastExcel/StAX device check.
- `shared/src/commonMain/kotlin/org/kszm/mashmate/`
  - `domain/`: entities, `validate()` returning typed `ValidationError`s, `Errors.kt` (MashMateException family, ImportProblem), `AbvEstimator` (Terrill).
  - `data/`: Room 3 entities/DAOs (`data/db`), repositories mapping to domain; `RoomTransactionRunner`.
  - `service/`: backend boundary (YearService, BarrelService, SampleService, TransactionRunner, IdGenerator). No HTTP server.
  - `transfer/`: CSV export/import; `TableImporter` holds the shared merge rules, CSV/XLSX importers only produce tables.
  - `di/`: appModule (backend), uiModule (view models, TimeZone factory).
  - `ui/`: theme, components, icons (Lucide), format (all number/date text), navigation, home, barrel, settings (export/import, licenses).
- `shared/src/androidMain/`: platformModule (DB file, XLSX, file transfer, licenses source, AppInfo), XlsxExporter/XlsxImporter (FastExcel is JVM-only), AndroidDataTransfer, AboutLibrariesSource, the pickers' actual.
- `shared/schemas/`: exported Room schema, kept in git.
- Tests: `shared/src/androidHostTest` (JVM host tests, in-memory Room), `shared/src/commonTest` (pure domain).
- `androidApp/aboutlibraries/`: AboutLibraries config: the fonts, Lucide icons and license corrections (stax-api → CDDL, stax2-api BSD text) with full texts. `THIRD_PARTY_NOTICES.md` explains them.
- Export/import: `transfer/DataTransfer` (common, locations are URI strings) → `AndroidDataTransfer` (SAF); `ui/settings/TransferPickers` is expect/actual over the activity-result pickers.

## Invariants
- Errors are typed, never message strings, so the UI words (and later translates) them.
- ABV is computed on read, never stored; wherever shown it is marked as an estimate with an info icon/dialog.
- Instants are UTC (`kotlin.time.Instant`); the UI formats in the phone's time zone.
- Import merges all-or-nothing; matching rules are in `TableImporter` KDoc and README.
- A closed barrel is read only: BarrelService/SampleService throw `BarrelClosedException` for edits of it or its samples (deleting the barrel is allowed). The importer writes through repositories and may change closed barrels on purpose.
- UI is English-only and light-only for now.

## Tech stack notes
Versions live in `gradle/libs.versions.toml`; these are the non-obvious parts:
- AGP 9: `shared` uses `com.android.kotlin.multiplatform.library`; host tests are `withHostTest`, task `testAndroidHostTest`. minSdk 26, compileSdk/target 37, JVM 11.
- Material 3 is versioned separately from Compose Multiplatform: `material3` must be the release paired with the CMP version; keep them in step.
- Compose resources (fonts) generate `org.kszm.mashmate.resources.Res`; `androidResources.enable = true` is required in shared.
- Room 3 (`androidx.room3`) + BundledSQLiteDriver; host tests need `sqlite-bundled-jvm`.
- Koin + koin-compose-viewmodel. Navigation 3 + `lifecycle-viewmodel-navigation3` scopes view models to back-stack entries; routes are `@Serializable`.
- Instant/Clock come from `kotlin.time`, not kotlinx-datetime.
- FastExcel reader needs the StAX API on Android: `javax.xml.stream:stax-api:1.0-2`, used under CDDL 1.0 (user's decision, recorded in THIRD_PARTY_NOTICES.md and androidApp/aboutlibraries/libraries/stax-api.json).
- Licenses: plugin `com.mikepenz.aboutlibraries.plugin.android` in androidApp writes res/raw/aboutlibraries.json on each build (kept by res/raw/keep.xml); shared reads it with aboutlibraries-core (`AboutLibrariesSource`). A config library JSON merges with the detected one and its licenses are added, not replaced, so the source drops licenses without text when one with text exists. Entries tagged "asset" are listed as fonts & icons. The plugin runs in offline mode, so every license text it shows must be in androidApp/aboutlibraries/licenses (Apache-2.0 included); a new library under another license needs its text added there.
- Fonts Bricolage Grotesque (variable, weights via FontVariation) and IBM Plex Mono, bundled (SIL OFL); icons are Lucide SVG paths turned into ImageVectors in `ui/icons/LucideIcons.kt` (ISC/MIT).

## Conventions
- Comments: KDoc on public types/functions saying what and why, sparse inline comments; English throughout.
- Typed results over strings: `ValidationError`, `ImportProblem`, `MashMateException` subclasses; UI maps them to text.
- View models: `StateFlow` via `stateIn(viewModelScope, WhileSubscribed(5_000), initial)`; state data classes with derived getters (e.g. `gone`, `canAddCurrentYear`).
- Screen arguments reach view models through Koin `parametersOf`: `viewModel { params -> X(params.get(), get(), ...) }` in uiModule; screens call `koinViewModel { parametersOf(arg) }`.
- Navigation: every route must be registered in `routeSaving` (Routes.kt); a screen that closes itself removes its own entry (`backStack.remove(route)`), never `removeLast`; Home stays at the bottom.
- Forms keep text as typed; errors appear after Save, not live (user decision). Number input accepts a decimal comma.
- All number/date text goes through `ui/format/Formats` (common code has no String.format).
- UI strings are inline English for now (Hungarian later → string resources).
- Sample sheet logic lives in `SampleEditor`, owned by BarrelViewModel; shared dialogs/components in `ui/components` (ConfirmDeleteDialog, AbvInfoDialog, DateTimeFields, MashTextField, MetricTile).
- Tests: `ServiceFixture` (in-memory Room, `TestClock` fixed at 2026-09-28T08:00Z, ids "id1", "id2", ...); `ui/ViewModelScope` sets Dispatchers.Main and cancels+joins view-model work before resetting it. Test names are camelCase sentences.
- Commits: one per plan step (fixes the user asks for go in their own commit); imperative title, wrapped explanatory body, `Co-Authored-By` trailer; author email is the hobby address configured in the repo's git config.

## Commands (Linux)
- Full verification: `./gradlew check :androidApp:assembleDebug` (host tests + lint + debug APK).
- Signed release APK: `./gradlew :androidApp:assembleRelease` → `androidApp/build/outputs/apk/release/mashmate-release.apk` (Play bundle: `bundleRelease` → `mashmate-release.aab`). The release build is shrunk by R8 (code and resources); keep rules in `androidApp/proguard-rules.pro` (FastExcel's StAX parser is loaded by name). After changing dependencies, test the release build on the emulator, especially XLSX export/import. The key and its passwords are in `secret/` (git-ignored, `keystore.properties` + `.jks`): never read or print the passwords. Without that folder the release build is unsigned. A release and a debug build have different signatures, so switching between them on a device needs an uninstall (export the data first).
- Host tests only: `./gradlew :shared:testAndroidHostTest`; one class: `--tests '*HomeViewModelTest*'`. Plain `./gradlew test` does not run them.
- Gradle may report a cached `check`; add `--rerun-tasks` (or delete `shared/build/test-results`) when a real run matters, then sum `shared/build/test-results/*/TEST-*.xml`.
- Lint report: `androidApp/build/reports/lint-results-debug.sarif` (baseline warnings: MonochromeLauncherIcon, AndroidGradlePluginVersion).
- Emulator: `/home/ns/Android/Sdk/emulator/emulator -avd Pixel_9 -no-window -no-audio -no-boot-anim -no-snapshot-save` (run in background); wait for `adb shell getprop sys.boot_completed` = 1; stop with `adb emu kill`.
  - `-no-snapshot-save` boots from the quick-boot snapshot and discards every change on stop (app data, installed APK, files): right for testing, as the user's emulator stays as it was.
  - When a change must stay (e.g. restoring the user's data after a schema change), start without `-no-snapshot-save`, `adb shell sync` before `adb emu kill`, then restart and check that it stayed.
  - A schema change in place (same Room version) makes an old database crash the app ("Room cannot verify the data integrity"): export with the old build first, or copy the database out with `adb exec-out run-as org.kszm.mashmate cat databases/mashmate.db`; then `pm clear` and import.
  - The shell cannot delete files in shared storage that the media index does not know (`rm` gives "Bad address"); no root on this image.
- adb: `/home/ns/Android/Sdk/platform-tools/adb` (not on PATH). Install `androidApp/build/outputs/apk/debug/mashmate-debug.apk`, start `org.kszm.mashmate/.MainActivity`, clear data `adb shell pm clear org.kszm.mashmate`, screenshot `adb exec-out screencap -p`, element bounds `adb exec-out uiautomator dump /dev/tty`.
- Device tests: `./gradlew :androidApp:connectedDebugAndroidTest` with the emulator running.
- Emulator crash buffer often shows `com.google.android.bluetooth` aborts: emulator noise, not the app.

## Before calling a task done
- `./gradlew check :androidApp:assembleDebug` passes (use `--rerun-tasks` when cache results are suspect); lint shows no new rule IDs.
- UI changes: run on the Pixel_9 emulator and look at screenshots; compare with the HTML mockup on claude.ai (canvas "MashMate UI Mockup").
- Changes touching FastExcel/StAX: also `:androidApp:connectedDebugAndroidTest`.
- Stop the emulator afterwards (`adb emu kill`).
- Commit only the step/fix just done; do not start the next plan step until the user asks.
