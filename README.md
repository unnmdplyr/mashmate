# MashMate

MashMate is an Android app for logging the fermentation of fruit mashes.
Mashes are grouped by year; each year holds barrels, and each barrel holds samples
(temperature, pH, sugar content in °Brix, a short note and the time of sampling).
The app estimates the alcohol content from the Brix readings, shows charts per barrel,
and can export and import all data as CSV or XLSX. Data is stored locally on the phone.

Built with Kotlin Multiplatform (Android target only), Jetpack Compose, Room and Koin.

# Agreed decisions

## Tech stack

| Area | Choice |
|---|---|
| Platform | Android only, Kotlin Multiplatform project layout, Jetpack Compose (UI later) |
| Build | Gradle with Kotlin DSL, version catalog |
| Database | Room 3 (KMP) + BundledSQLiteDriver, schema export kept in git |
| Date/time | kotlinx-datetime; instants stored as UTC epoch millis |
| Async | kotlinx-coroutines + Flow |
| DI | Koin |
| Backend boundary | Kotlin service interfaces (YearService, BarrelService, SampleService). No HTTP server |
| Navigation | Navigation 3 (Compose Multiplatform), ViewModels injected by Koin |
| Chart | Drawn with Compose Canvas, no chart library |
| CSV | kotlin-csv |
| UI look | Material 3 themed after the HTML mockup; fonts Bricolage Grotesque + IBM Plex Mono (SIL OFL 1.1, bundled), Lucide icons (ISC) |
| XLSX | FastExcel (dhatim), after an Android spike; its reader needs the StAX API (stax-api 1.0-2, used under CDDL 1.0) |
| Files | Storage access framework pickers: no storage permission. CSV export writes a new dated folder, XLSX export a file the user names |
| Licenses | AboutLibraries Gradle plugin collects them into the app (Settings › Open-source licenses); fonts, icons and corrections in `androidApp/aboutlibraries/` |
| Testing | kotlin-test (JUnit), koin-test, Robolectric, Turbine, kotlinx-coroutines-test |
| minSdk / target | 26 / latest |

## Domain rules

- Every entity has a UUID string id, `createdAt` and `updatedAt`.
- **Year**: only a number, unique. Create, read, delete; update is not allowed. The service accepts any year from
  1970 to 2100, the UI only lets the user add the current year. Deleting a year deletes its barrels and samples.
- **Barrel**: name (required, max 16 chars, unique within its year), note (optional, max 64),
  fruit type (optional, max 16), volume in liters (optional, integer 1–1000), added-at datetime.
  Deleting a barrel deletes its samples.
- **Sample**: datetime (required); temperature °C (−10…50), pH (0–14), Brix (0–40), note (max 64), all optional,
  but at least one of them must be filled. No limit on samples per day and no warning.
- **ABV**: estimated on read, never stored. Starting Brix = the barrel's earliest sample that has a Brix value.
  Refractometer correction: Terrill formula.
- **Import** merges into existing data. CSV: one file per table. XLSX: one workbook with the sheets Years, Barrels, Samples.
  - A year matches by id, otherwise by value; an existing year is never changed.
  - A barrel matches by id, otherwise by name within its year (ignoring case); a sample matches by id.
    A matched row is overwritten only if the imported one is newer (`updatedAt`).
  - Unmatched rows are added with their ids and timestamps. Children follow a matched parent.
  - All or nothing: any problem (unreadable value, broken rule, unknown reference) cancels the whole import.
- **CSV layout**: `years.csv`, `barrels.csv`, `samples.csv`; header row with the field names, comma separated,
  UTF-8, RFC 4180 quoting. Times in ISO 8601 UTC (`2026-09-28T08:10:00Z`), decimals with a dot, empty field = no value.

## Steps (one commit each, reviewed before the next)

Backend:
1. git init, .gitignore, README decisions
2. Gradle skeleton (Android only, newest versions), `./gradlew check` passes
3. Koin setup with a verify test
4. Domain model + validation
5. ABV estimator
6. Room + Year entity/DAO
7. Barrel entity/DAO
8. Sample entity/DAO
9. Repositories
10. Services (backend boundary) wired via Koin
11. CSV export, 12. CSV import, 13. XLSX spike + export, 14. XLSX import

UI (style from the HTML mockup based on `pictures/`):
15. Theme, 16. Navigation + year selector, 17. Barrel list + CRUD, 18. Samples + CRUD + ABV, 19. Chart, 20. Export/import UI

UI requirements:
- Wherever the alcohol content is shown, make clear that it is an estimate, not a measurement: e.g. a small
  info icon next to the value that shows a short explanation when tapped (calculated from the Brix readings,
  less reliable early in fermentation).

## Later options

- Hungarian language, dark theme, Google account sync.
- MCP server for statistics: first an existing SQLite MCP server on an exported database file on the PC;
  later, if needed, a JVM MCP server that reuses the shared domain code. To keep this easy, domain and
  statistics code stays free of Android dependencies, and statistics live in a separate `StatisticsService`.
- Distilled barrels (after step 20, as a backend step and a UI step): the user marks a barrel as distilled with
  "Mark as distilled…" in the barrel screen's ⋮ menu; a confirmation shows the last Brix and ABV estimate and
  asks for the distillation date. The app never closes a barrel on its own (a "looks finished" hint may suggest it).
  - A distilled barrel is read only: its samples cannot be added, changed or deleted one by one, and the barrel
    cannot be edited. Deleting the whole barrel with its samples stays possible. The services enforce this,
    so an import cannot get around it.
  - The barrel gets a nullable `distilledAt`; it goes into the CSV/XLSX files too. No database migration: the app
    is not installed anywhere yet, so the schema is changed in place and the database recreated.
  - UI: the barrel's card turns grey with uncoloured tiles and a "Distilled" chip, below the active barrels; the
    barrel screen shows a read-only banner and no Add sample. Mockup: the "Distilled barrel" screens.
  - Open questions: can it be reopened (suggested: yes, with a confirmation); the word (Distilled, Closed,
    Finished); anything else to record at distillation (note, amount and strength of the distillate); whether an
    import touching a distilled barrel is ignored or cancels the whole import.
