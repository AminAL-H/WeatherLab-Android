# Weather Lab B:2 for Android

A native Android weather app written in Kotlin with Jetpack Compose. It shows current conditions, today’s hourly weather, a seven-day forecast, day details, and saved favourites.

## Open and run in Android Studio

1. Extract the ZIP to a normal folder.
2. In Android Studio select **File → Open**, then choose the extracted **WeatherLab-Android** folder containing `settings.gradle.kts`.
3. Let Gradle sync. Install **Android SDK Platform 35** if prompted. Set **Gradle JDK** to **JDK 21** (or JDK 17) in **Settings → Build, Execution, Deployment → Build Tools → Gradle**. If your Android Studio comes with JetBrains Runtime 25, use **Download JDK** in that menu and choose 21. The included Gradle 8.13 wrapper needs a compatible runtime. Keep the Kotlin Compose Compiler plugin enabled.
4. In **Device Manager**, start an Android Virtual Device on API 26 or later, then choose it from the toolbar and click **Run ▶** with the `app` configuration.
5. In **Forecast**, search for **Stockholm**, then tap the Stockholm result in Sweden. Alternatively, select **Coordinates** and enter latitude **59.3293** and longitude **18.0686**.

The first Gradle sync needs internet access to download the build tools and libraries. The app also needs internet for a fresh search or forecast.

## Data providers

Forecasts use the public Open-Meteo forecast API. City search uses Open-Meteo geocoding by default so a fresh project works without credentials. Maps.co is one of the geocoders named in the lab handout. To use it, put your own `MAPS_CO_API_KEY=your_key` in your user Gradle properties file (typically `%USERPROFILE%\.gradle\gradle.properties` on Windows) and rebuild. The key is embedded in that build and is suitable only for a personal lab build. Keep it out of submitted source and shared APKs. Open-Meteo is credited in the app. Maps.co and Open-Meteo geocoding are sourced from OpenStreetMap/Nominatim and GeoNames respectively.

## Code structure

| File or folder | Responsibility |
|---|---|
| `MainActivity.kt` | Starts the Compose UI and owns the Android ViewModel. |
| `data/WeatherRepository.kt` | Calls the real forecast and geocoding services over HTTPS using Retrofit/OkHttp, decodes on the IO dispatcher, and handles HTTP errors. |
| `data/ForecastParser.kt` | Maps JSON to Kotlin models, checks parallel array lengths and forecast dates, and groups hourly observations by their local dates. |
| `data/WeatherModels.kt` | Defines coordinates, forecasts, weather condition labels, and preferences. |
| `data/WeatherStore.kt` | Persists parsed forecasts, favourites, and settings. Keeps the latest forecast and up to eight location entries. |
| `ui/WeatherViewModel.kt` | Publishes immutable UI state, handles search and refresh, and restores cached forecasts after a failed request. |
| `ui/WeatherApp.kt`, `ui/ForecastScreens.kt` | Compose navigation, search, weather, day detail, favourites, and settings. |
| `app/src/test`, `app/src/androidTest` | Fixture-driven logic tests and a Compose retry test. |

The screen sends an action to the ViewModel. The ViewModel launches a coroutine and calls the repository. The repository calls the API and passes the response through the parser. The ViewModel saves the parsed forecast and updates its StateFlow, which Compose observes. New submissions cancel older requests so delayed results do not replace the current selection.

## Run the tests

- **Emulator or device** — In Android Studio, right-click the instrumented test source set and select **Run**, or use the Windows terminal command `gradlew.bat connectedDebugAndroidTest` (PowerShell: `.\gradlew.bat connectedDebugAndroidTest`). The instrumented source set includes the logic tests and the Compose retry test.
- **Quick JVM checks** — Run `.\gradlew.bat testDebugUnitTest` on Windows (or `./gradlew testDebugUnitTest` on macOS/Linux).
- **Manual scenarios** — Run and record the rows in [docs/TEST_REPORT.md](docs/TEST_REPORT.md) on the Android Emulator or a physical device. Try phone portrait, phone landscape, and a tablet emulator.

See [SPEC.md](SPEC.md) for the requirement mapping. The test report is a working record you can fill in with the results from your run.
