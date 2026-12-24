# Android test cases

The `Android` sheet in `Speprove_Test_Cases.xlsx` identifies each scenario with a `TC-AND-` ID. Search the ID in the Kotlin tests or the Gradle test report. A scenario can have multiple tests, for example separate checks for a ViewModel and a dialog. Count unique IDs when comparing the results with the workbook.

Run the local suite and generate JaCoCo coverage from the repository root.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:createDebugUnitTestCoverageReport --max-workers=2
```

Run a single scenario with its workbook ID.

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*TC-AND-UI-020*"
```

Run the full suite again after a filtered run to refresh the reports.

- Test report — `app/build/reports/tests/testDebugUnitTest/index.html`
- JUnit XML — `app/build/test-results/testDebugUnitTest/`
- JaCoCo — `app/build/reports/coverage/test/debug/index.html`

| Workbook IDs | Scope |
| --- | --- |
| UNIT 001–015 | Validation, OTP state, score mapping, recording deadlines and room constraints |
| INT 001–019 | ViewModels, use cases, session storage, submission retries, payments and events |
| API 001–005 | Retrofit requests, serialization and response handling against MockWebServer |
| UI 001–008, 010–013, 015–024, 026–040, 042–043, 049–052 | Compose screens on Robolectric, Android API 35, Vietnamese locale |

External services, hardware audio, payment events and room participants are simulated. Screens are connected through test callbacks where needed. These tests do not exercise the full production navigation graph or a live backend. UI-018 checks the price on the selection card and the mode, duration and question count in the lobby. The lobby does not display a price.

The workbook reserves UI-009, 014, 025, 041, 044–048 and 053 for manual testing. A passing JVM run does not verify those cases or the quality of recorded or transmitted audio.
