# Specification



An Android app should be written with kotlin multiplatform and jetpack compose. First only the backend part should be implemented with integration tests. Later the UI part if this is possible.
Gradle should be used with kotlin dsl as build system.

The base package can be org.kszm.mashmate

A kotlin multiplatform application can be seen in the directory /home/ns/projects/samples/test-multipltfm.
I didn't change too much in this project, and I downloaded this from the https://kmp.jetbrains.com/ site. I need only the android version from the application. Do not develop any other type like apple iOS, or desktop etc.
But maybe this version is not the newest. If you can get a more recent version then use that one.

Use koin for dependency injection.

Use git as version control system for storing/maintaining the project. I want to push this later to github.

The name of the application can be mashmate. Probably not the best, but this is only a name.

The application is about storing log entries about fruit based mashes. Every mash has a year when it was produced. I mean a year may contain multiple barrels which contain mash. Every mash belongs to a barrel which has a volume. This volume is constant. Even some water or other fluid is added we consider that its volume in liters is constant. 
The user will sample the mash max. twice a day. The user will provide the following data at every sampling:

temperature in Celsius, pH, Sugar Content (°Brix), datetime, note (max. 64 character).

If you can Calculate or Estimate the alcohol degree, then display it but do not store this value.

Save the data into a database. I want to later be able to export the data and import it. xlsx and csv formats.

Data must be stored locally on the phone. Which database do you recommend? Maybe later this could be synchronized into the google account. But in first store the data only locally.

First only English language. Later maybe Hungarian, too.

First only light theme. Later maybe dark, too. For the UI I would like to have in style and in color something similar to the application you can find here: https://play.google.com/store/apps/details?id=io.secondbeststud.brewbetter . Do you see the pictures on this page? Will you be able to do something similar?

I have to be able to select the year on the UI. The default should be the current one.
After selecting the year, all belonging barrels must be visible as an icon or button. Selecting the barrel, all logs belonging to the barrel should be visible or the chart above and below the log lines.

A barrel must have a name. It can be 16 character long. A barrel must have a description or note. This can be 64 character long. And a datetime when it was added to the year.
I must be able to execute CRUD operations on a barrel and all of its logs. Separately. And in case of years I want to be able to do CRUD operations. On the UI I can only add the current year. But through API REST endpoint or on the boundary of the backend this shouldn't be disabled. Probably later the import could be easier this way.

Later I want to create charts from the data for one barrel.

I want to proceed incrementally. So, create only as small changes as you can. I want to review them.

What else is missing where a technology or a tool should be chosen?

Can you list the steps how you would like to proceed to establish the application?

First answer my question. Don't do anything else yet.








1. The "backend boundary" should be a Kotlin service API (interfaces like YearService, BarrelService, SampleService). Do not create or start an HTTP server.
2. Yes, use UUID string IDs and the additional createdAt/updatedAt columns.
3. The barrel field list must contain the volume in liters. It should be not a required field. It can be empty. It can be max. 1000l. It must be integer not decimal. Add separate field as fruit type. Max. 16 char. It should be optional, not required field. 
4. take the starting Brix from the barrel's first sample. I use refractometer.
5. This is only a guideline for me. Do not prohibit or warn if the user want to add more samples.
6. Delete cascade. For both, for a year and for a barrel.
7. year is only a number. Do not add note to it. The note is enough at barrel level. The user shouldn't be able to update the year. Prohibit this.
8. yes, should be unique within a year.
9. The ranges are fine for me. yes, a sample may have empty fields, but at least one field should be provided.
10. Use the version you suggest. I will test it on simulator. I have android version 16 and One UI version 8.5 on my phone.
11. Currently only a local repo. I will push the repo to GitHub. I don't require a special commit message convention.
12. Merge the data during import. CSV import: yes, one file per database table. XLSX import: workbook with sheets where sheets contain years/barrels/samples.


Are the answers precise enough? Or do you need more clarification?


I don't like the multiple choice interaction "dialog"s you did before. Ask questions where the question contains some alternatives and I have to decide. Because if I meet a multiple choice dialog then I loose the prompt until I answer all the questions. This is a limitation for me.   

MCP server

Pictures are saved into the pictures directory. Do you see them? Can you figure out the colors, style etc.?

# Agreed decisions

## Tech stack

| Area | Choice |
|---|---|
| Platform | Android only, Kotlin Multiplatform project layout, Jetpack Compose (UI later) |
| Build | Gradle with Kotlin DSL, version catalog |
| Database | Room KMP + BundledSQLiteDriver, schema export kept in git |
| Date/time | kotlinx-datetime; instants stored as UTC epoch millis |
| Async | kotlinx-coroutines + Flow |
| DI | Koin |
| Backend boundary | Kotlin service interfaces (YearService, BarrelService, SampleService). No HTTP server |
| CSV | kotlin-csv |
| XLSX | FastExcel (dhatim), after an Android spike |
| Testing | kotlin-test (JUnit), koin-test, Robolectric, Turbine, kotlinx-coroutines-test |
| minSdk / target | 26 / latest |

## Domain rules

- Every entity has a UUID string id, `createdAt` and `updatedAt`.
- **Year**: only a number, unique. Create, read, delete; update is not allowed. The service accepts any year,
  the UI only lets the user add the current year. Deleting a year deletes its barrels and samples.
- **Barrel**: name (required, max 16 chars, unique within its year), description (required, max 64),
  fruit type (optional, max 16), volume in liters (optional, integer 1–1000), added-at datetime.
  Deleting a barrel deletes its samples.
- **Sample**: datetime (required); temperature °C (−10…50), pH (0–14), Brix (0–40), note (max 64), all optional,
  but at least one of them must be filled. No limit on samples per day and no warning.
- **ABV**: estimated on read, never stored. Starting Brix = the barrel's earliest sample that has a Brix value.
  Refractometer correction: Terrill formula.
- **Import** merges into existing data. CSV: one file per table. XLSX: one workbook with the sheets Years, Barrels, Samples.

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

## Later options

- Hungarian language, dark theme, Google account sync.
- MCP server for statistics: first an existing SQLite MCP server on an exported database file on the PC;
  later, if needed, a JVM MCP server that reuses the shared domain code. To keep this easy, domain and
  statistics code stays free of Android dependencies, and statistics live in a separate `StatisticsService`.
