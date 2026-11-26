package se.weatherlab.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastParserTest {
    private val parser = ForecastParser()
    private val place = Place.at(Coordinates(59.3293, 18.0686))

    @Test
    fun decodesWeatherMeasurementsAndSevenDays() {
        val forecast = parser.forecast(forecastJson(), place, 42L)

        assertEquals(place, forecast.place)
        assertEquals("Europe/Stockholm", forecast.timezone)
        assertEquals(42L, forecast.fetchedAt)
        assertEquals(8.5, forecast.current.temperature!!, 0.0)
        assertEquals(Condition.RAIN, Condition.from(forecast.current.code))
        assertEquals(7, forecast.days.size)
        assertEquals(14.0, forecast.days.first().high!!, 0.0)
        assertEquals(4.5, forecast.days.first().rain!!, 0.0)
    }

    @Test
    fun groupsHourlyReadingsAndUsesTheForecastsLocalDate() {
        val forecast = parser.forecast(forecastJson(), place, 42L)

        assertEquals(listOf("2026-11-16T23:00"), forecast.todaysHours.map(Hour::time))
        assertEquals(listOf("2026-11-17T00:00", "2026-11-17T23:00"),
            forecast.days[1].hours.map(Hour::time))
        assertEquals("2026-11-22", forecast.days.last().date)
    }

    @Test
    fun preservesNullsAndHandlesUnknownConditions() {
        val forecast = parser.forecast(
            forecastJson().replace("\"temperature_2m\":8.5", "\"temperature_2m\":null"),
            place, 42L
        )

        assertNull(forecast.current.temperature)
        assertNull(forecast.days.first().hours.first().rainChance)
        assertEquals(Condition.UNKNOWN, Condition.from(999))
    }

    @Test(expected = InvalidWeatherData::class)
    fun rejectsBrokenJson() {
        parser.forecast("{broken", place, 42L)
    }

    @Test(expected = InvalidWeatherData::class)
    fun rejectsMisalignedHourlyArrays() {
        parser.forecast(forecastJson(missingHourlyCode = true), place, 42L)
    }

    @Test
    fun parsesPlaceSearchAndEmptyResponses() {
        val payload = """{"results":[{"id":2673730,"name":"Stockholm","latitude":59.3293,
            "longitude":18.0686,"admin1":"Stockholm County","country":"Sweden"}]}"""
        val result = parser.openMeteoPlaces(payload).single()

        assertEquals("Stockholm", result.name)
        assertEquals("Stockholm County, Sweden", result.region)
        assertEquals(place.coordinates, result.coordinates)
        assertTrue(parser.openMeteoPlaces("{}").isEmpty())
    }

    @Test
    fun parsesMapsCoWithStringCoordinates() {
        val payload = """[{"place_id":123,"display_name":"Stockholm, Sweden","lat":"59.3293","lon":"18.0686"}]"""
        val result = parser.mapsPlaces(payload).single()

        assertEquals("Stockholm", result.name)
        assertEquals("Sweden", result.region)
        assertEquals(place.coordinates, result.coordinates)
    }

    private fun forecastJson(missingHourlyCode: Boolean = false): String {
        val dates = (0L..6L).map { LocalDate.parse("2026-11-16").plusDays(it) }
        val hours = dates.flatMap { listOf("\"${it}T00:00\"", "\"${it}T23:00\"") }.reversed()
        fun values(size: Int, value: String) = List(size) { value }.joinToString(",")
        val hourlyCodes = if (missingHourlyCode) "0" else values(hours.size, "0")
        return """
            {
              "timezone":"Europe/Stockholm",
              "current":{"time":"2026-11-16T23:30","temperature_2m":8.5,"weather_code":61,"wind_speed_10m":12.3},
              "hourly":{
                "time":[${hours.joinToString(",")}],
                "temperature_2m":[${values(hours.size, "8")}],
                "weather_code":[$hourlyCodes],
                "wind_speed_10m":[${values(hours.size, "12")}],
                "precipitation_probability":[${values(hours.size, "null")}]
              },
              "daily":{
                "time":[${dates.joinToString(",") { "\"${it}\"" }}],
                "temperature_2m_min":[${values(dates.size, "3")}],
                "temperature_2m_max":[${values(dates.size, "14")}],
                "weather_code":[${values(dates.size, "61")}],
                "precipitation_sum":[${values(dates.size, "4.5")}],
                "wind_speed_10m_max":[${values(dates.size, "16")}]
              }
            }
        """.trimIndent()
    }
}
