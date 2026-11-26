# Appendix A — Weather Lab B:2 test report

Record your Android device or AVD model, API level, date, and project version with your results.

## Automated logic tests

Development verification ran the 11 logic cases on the JVM and parsed a live Stockholm forecast. Use the table below for your own Android emulator or device results.

The Android instrumented test build includes the same 11 JUnit logic cases plus one Compose UI case. Attach the source files under `app/src/test` and `app/src/androidTest`.

| Test | Logic | Actual result |
|---|---|---|
| decodesWeatherMeasurementsAndSevenDays | Forecast fields and seven-day count | |
| groupsHourlyReadingsAndUsesTheForecastsLocalDate | Ordering, midnight grouping, current local hour | |
| preservesNullsAndHandlesUnknownConditions | Nullable measurements, unknown condition code | |
| rejectsBrokenJson | Malformed JSON | |
| rejectsMisalignedHourlyArrays | Mismatched time and weather arrays | |
| parsesPlaceSearchAndEmptyResponses | Open-Meteo geocoding and empty results | |
| parsesMapsCoWithStringCoordinates | Maps.co place name and coordinates | |
| acceptsDecimalsAndNegativeCoordinates | Coordinate parsing and boundaries | |
| rejectsUnparseableAndOutOfRangeCoordinates | Invalid coordinates | |
| convertsTemperaturesForDisplay | Celsius, Fahrenheit, and unavailable display | |
| distinguishesTimeoutNetworkHttpAndInvalidData | Error-state messages | |
| showsFailureAndRetryIsActionable | Visible failure in Compose and retry button action | |

## Android Emulator or physical-device scenarios

| ID | Starting state | Action | Expected result | Actual result |
|---|---|---|---|---|
| UX-01 | Online, Forecast tab | Search Stockholm and tap the Swedish result | Current conditions and seven forecast days appear | |
| UX-02 | Stockholm forecast open | Search Malmö and select its result | Location and weather update to Malmö | |
| UX-03 | Online, city field open | Search `zzzznotacity123` | No-results message and search stays available | |
| UX-04 | City field empty | Tap Search | City input message appears | |
| UX-05 | Coordinates selected | Enter latitude `59.3293`, longitude `18.0686` and search | Forecast for those coordinates loads | |
| UX-06 | Coordinates selected | Submit `abc` and longitude `18` | Input error shown | |
| UX-07 | Coordinates selected | Submit latitude `91` and longitude `18` | Out-of-range latitude is rejected | |
| UX-08 | Coordinates selected | Submit latitude `59` and longitude `181` | Out-of-range longitude is rejected | |
| UX-09 | Forecast loaded | Scroll to the final day | Seven summaries have temperature and condition | |
| UX-10 | Forecast loaded | Swipe horizontally through Today by hour | Today’s hours are shown in time order | |
| UX-11 | Seven-day list visible | Open a future day | Date, conditions, temperatures, wind, and precipitation appear | |
| UX-12 | Day detail open | Use Android Back | Same place’s forecast reappears | |
| UX-13 | Favourite list empty | Add Stockholm and open Favourites | Stockholm is listed | |
| UX-14 | Stockholm is a favourite, Malmö is displayed | Open Stockholm from Favourites | Stockholm’s forecast loads | |
| UX-15 | Stockholm is a favourite | Remove Stockholm from Favourites | Stockholm disappears from the list | |
| UX-16 | Settings open | Select a 5-minute refresh interval, switch tabs, and return | The interval remains selected | |
| UX-17 | Forecast loaded in Celsius | Select Fahrenheit and return to Forecast | Temperatures display in °F | |
| UX-18 | Light appearance selected | Select Dark and visit all tabs | Colours update and labels remain readable | |
| UX-19 | Online forecast loaded | Pull down at the top or tap Refresh | Request completes and the forecast stays usable | |
| UX-20 | Forecast open in portrait | Rotate to landscape, scroll to the seventh day | Content stays readable and reachable | |
| UX-21 | Day detail open in landscape | Rotate to portrait | The same day remains open | |
| UX-22 | Stockholm forecast loaded online | Turn on airplane mode, turn Wi-Fi off, and refresh | Offline/failure message and saved Stockholm forecast appear | |
| UX-23 | Stockholm is cached and device is offline | Force-stop the app and open it again | The previously saved Stockholm forecast is available | |
| UX-24 | Device offline | Try coordinates you’ve never requested | Clear error for the new location; any cached forecast keeps its own place label | |
| UX-25 | Uncached forecast request failed offline | Reconnect and tap Retry | The new forecast loads and the error clears | |
| UX-26 | New app install with no cache, offline | Open the app and try a city search | Offline or network failure message, no fabricated weather, search remains available | |
| UX-27 | Settings changed and a place favourited | Force-stop and reopen the app | Preferences and favourite are restored | |
| UX-28 | Auto-refresh set to 5 minutes, forecast open online | Keep app open for 5 minutes and check the timestamp | A fresh request completes and the timestamp advances | |
