package se.weatherlab.app.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ForecastParser {
    fun forecast(payload: String, place: Place, fetchedAt: Long): Forecast = parse {
        val root = JsonParser.parseString(payload).asJsonObject
        val timezone = root.get("timezone").asString
        ZoneId.of(timezone)
        val current = root.getAsJsonObject("current")
        val currentTime = LocalDateTime.parse(current.get("time").asString)
        val hourly = root.getAsJsonObject("hourly")
        val hoursByDate = hourly.rows(
            "temperature_2m", "weather_code", "wind_speed_10m", "precipitation_probability"
        ) { index, time ->
            LocalDateTime.parse(time)
            Hour(
                time, hourly.number("temperature_2m", index), hourly.number("weather_code", index)?.toInt(),
                hourly.number("wind_speed_10m", index), hourly.number("precipitation_probability", index)
            )
        }.sortedBy(Hour::time).groupBy { LocalDateTime.parse(it.time).toLocalDate().toString() }

        val daily = root.getAsJsonObject("daily")
        val days = daily.rows(
            "temperature_2m_min", "temperature_2m_max", "weather_code",
            "precipitation_sum", "wind_speed_10m_max"
        ) { index, date ->
            LocalDate.parse(date)
            Day(
                date, daily.number("temperature_2m_min", index), daily.number("temperature_2m_max", index),
                daily.number("weather_code", index)?.toInt(), daily.number("precipitation_sum", index),
                daily.number("wind_speed_10m_max", index), hoursByDate[date].orEmpty()
            )
        }.sortedBy(Day::date)
        require(days.size == 7 && days.map(Day::date) == (0L..6L).map {
            currentTime.toLocalDate().plusDays(it).toString()
        } && days.all { it.hours.isNotEmpty() })
        Forecast(
            place, timezone,
            Conditions(currentTime.toString(), current.number("temperature_2m"),
                current.number("weather_code")?.toInt(), current.number("wind_speed_10m")),
            days, fetchedAt
        )
    }

    fun openMeteoPlaces(payload: String): List<Place> = parse {
        val root = JsonParser.parseString(payload).asJsonObject
        root.getAsJsonArray("results")?.map {
            val item = it.asJsonObject
            val region = listOfNotNull(item.text("admin1"), item.text("country"))
                .distinct().joinToString(", ")
            Place(
                "openmeteo:" + item.get("id").asString,
                item.get("name").asString,
                region,
                Coordinates(item.get("latitude").asDouble, item.get("longitude").asDouble)
            )
        }.orEmpty()
    }

    fun mapsPlaces(payload: String): List<Place> = parse {
        JsonParser.parseString(payload).asJsonArray.map {
            val item = it.asJsonObject
            val address = item.get("display_name").asString
            Place(
                "maps:" + item.get("place_id").asString, address.substringBefore(", "),
                address.substringAfter(", ", ""), Coordinates(item.get("lat").asDouble, item.get("lon").asDouble)
            )
        }
    }

    private fun JsonObject.text(key: String): String? =
        get(key)?.takeUnless { it.isJsonNull }?.asString?.takeIf(String::isNotBlank)

    private fun JsonObject.number(key: String, index: Int? = null): Double? {
        val element = if (index == null) get(key) else getAsJsonArray(key)[index]
        if (element == null || element.isJsonNull) return null
        return element.asDouble.also { require(it.isFinite()) }
    }

    private fun <T> JsonObject.rows(
        vararg keys: String, convert: (Int, String) -> T
    ): List<T> {
        val times = getAsJsonArray("time")
        require(keys.all { getAsJsonArray(it).size() == times.size() })
        return times.mapIndexed { index, time -> convert(index, time.asString) }
    }

    private inline fun <T> parse(block: () -> T): T {
        try {
            return block()
        } catch (error: RuntimeException) {
            throw InvalidWeatherData(error)
        }
    }
}

class InvalidWeatherData(cause: Throwable? = null) : Exception("Invalid weather data", cause)
