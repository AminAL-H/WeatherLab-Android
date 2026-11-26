package se.weatherlab.app.data

import java.time.LocalDateTime
import java.util.Locale

data class Coordinates(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
    }

    val label: String
        get() = String.format(Locale.US, "%.4f°, %.4f°", latitude, longitude)

    companion object {
        fun parse(latitude: String, longitude: String): Coordinates? {
            val lat = latitude.trim().replace(',', '.').toDoubleOrNull() ?: return null
            val lon = longitude.trim().replace(',', '.').toDoubleOrNull() ?: return null
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
            return Coordinates(lat, lon)
        }
    }
}

data class Place(val id: String, val name: String, val region: String, val coordinates: Coordinates) {
    companion object {
        fun at(coordinates: Coordinates) = Place(
            id = "coordinates:${coordinates.latitude},${coordinates.longitude}",
            name = coordinates.label,
            region = "Coordinates",
            coordinates = coordinates
        )
    }
}

data class Conditions(val time: String, val temperature: Double?, val code: Int?, val wind: Double?)

data class Hour(
    val time: String,
    val temperature: Double?,
    val code: Int?,
    val wind: Double?,
    val rainChance: Double?
)

data class Day(
    val date: String,
    val low: Double?,
    val high: Double?,
    val code: Int?,
    val rain: Double?,
    val wind: Double?,
    val hours: List<Hour>
)

data class Forecast(
    val place: Place,
    val timezone: String,
    val current: Conditions,
    val days: List<Day>,
    val fetchedAt: Long
) {
    val todaysHours: List<Hour>
        get() {
            val currentHour = LocalDateTime.parse(current.time).withMinute(0).withSecond(0).withNano(0)
            return days.firstOrNull { it.date == currentHour.toLocalDate().toString() }
                ?.hours.orEmpty().filter { LocalDateTime.parse(it.time) >= currentHour }
        }
}

enum class TemperatureUnit(val label: String, private val symbol: String) {
    CELSIUS("Celsius (°C)", "°C"),
    FAHRENHEIT("Fahrenheit (°F)", "°F");

    fun format(celsius: Double?): String {
        if (celsius == null) return "—"
        val value = if (this == FAHRENHEIT) celsius * 9 / 5 + 32 else celsius
        return String.format(Locale.getDefault(), "%.0f%s", value, symbol)
    }
}

enum class Appearance(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

data class Preferences(
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val appearance: Appearance = Appearance.SYSTEM,
    val refreshMinutes: Int = 0
)

enum class Condition(val label: String, val symbol: String) {
    CLEAR("Clear", "☀"), PARTLY_CLOUDY("Partly cloudy", "🌤"), CLOUDY("Overcast", "☁"),
    FOG("Fog", "🌫"), DRIZZLE("Drizzle", "🌦"), RAIN("Rain", "🌧"), FREEZING_RAIN("Freezing rain", "🌨"),
    SNOW("Snow", "❄"), SHOWERS("Showers", "🌦"), STORM("Thunderstorm", "⛈"),
    UNKNOWN("Conditions unavailable", "–");

    companion object {
        fun from(code: Int?): Condition = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57, 66, 67 -> FREEZING_RAIN
            61, 63, 65 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            80, 81, 82 -> SHOWERS
            95, 96, 99 -> STORM
            else -> UNKNOWN
        }
    }
}
