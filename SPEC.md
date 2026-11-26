# Weather Lab B:2 specification

## AI meta-instructions

Read this file before proposing changes. Link changes and tests to a requirement ID. Ask the student what they tried before explaining core networking, parsing, or state logic. After a working session, record which code changed, who wrote it, and which checks were actually run. Leave the reflection and the account of the student’s work for the student to write.

## Project

Android, Kotlin, Jetpack Compose, one `app` module. Retrofit/OkHttp fetches HTTPS JSON. Gson maps responses and persists typed Kotlin models in SharedPreferences. Compose observes ViewModel state via StateFlow. Saved UI state preserves the selected tab, search input, and detail date during rotation.

| ID | Requirement | Implementation |
|---|---|---|
| W-01 | Resolve city names to location coordinates. | `WeatherRepository.search`, `ForecastParser.openMeteoPlaces`, `ForecastParser.mapsPlaces` |
| W-02 | Accept valid coordinates and reject invalid input. | `Coordinates.parse`, `WeatherViewModel.searchCoordinates` |
| W-03 | Fetch a real forecast off the main thread and parse JSON separately. | `WeatherRepository.forecast`, `ForecastParser.forecast` |
| W-04 | Show current weather, today’s hourly data, and seven temperature and condition summaries in a scrollable view. | `ForecastScreen`, `Forecast.todaysHours`, `DayRow` |
| W-05 | Open a full forecast for the selected day. | `WeatherApp`, `DayScreen` |
| W-06 | Save and revisit favourite places. | `WeatherViewModel.toggleFavourite`, `WeatherStore`, Favourites tab |
| W-07 | Allow users to change refresh frequency and display preferences. | Settings tab, `WeatherViewModel.setForeground`, `WeatherStore` |
| W-08 | Handle offline use, timeouts, HTTP errors, and invalid payloads. | `WeatherViewModel.requestForecast`, `weatherError`, `WeatherStore` |
| W-09 | Support portrait and landscape. | Saveable UI state, activity ViewModel, inset-aware responsive layout and scrollable screens |
| W-10 | Test parsing, data transformation and error states. | `app/src/test`, `app/src/androidTest`, `docs/TEST_REPORT.md` |

## API decision

Open-Meteo serves forecasts. The Maps.co endpoint listed in the lab requires an API key, and the listed SMHI geocoding URL returned HTTP 404 during development. Maps.co is available with a configured key. Open-Meteo is the default geocoder. See the README for setup.

## AI assistance and end-of-session log

| Session | Prompt and work | Student verification |
|---|---|---|
| Initial Android project | “make me a complete fill that i can open via android studios”; ChatGPT generated the Android project, including data, UI, project setup and tests. | Run the manual checks and review the generated logic before presenting. |
