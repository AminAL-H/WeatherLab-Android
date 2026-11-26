package se.weatherlab.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class WeatherStore(context: Context) {
    private val storage = context.getSharedPreferences("weather_lab", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun lastForecast(): Forecast? = loadForecast("last_forecast")
    fun forecastFor(place: Place): Forecast? = loadForecast("forecast:${place.id}")

    fun saveForecast(forecast: Forecast) {
        val json = gson.toJson(forecast)
        val cacheKey = "forecast:${forecast.place.id}"
        val recent = (listOf(cacheKey) + storage.getString("cached_places", "").orEmpty()
            .split('|').filter(String::isNotEmpty)).distinct()
        val editor = storage.edit().putString("last_forecast", json).putString(cacheKey, json)
            .putString("cached_places", recent.take(8).joinToString("|"))
        recent.drop(8).forEach(editor::remove)
        editor.apply()
    }

    fun favourites(): List<Place> = runCatching {
        gson.fromJson<List<Place>>(
            storage.getString("favourites", null),
            object : TypeToken<List<Place>>() {}.type
        ).orEmpty()
    }.getOrDefault(emptyList())

    fun saveFavourites(places: List<Place>) {
        storage.edit().putString("favourites", gson.toJson(places)).apply()
    }

    fun preferences(): Preferences = runCatching {
        gson.fromJson(storage.getString("preferences", null), Preferences::class.java) ?: Preferences()
    }.getOrDefault(Preferences())

    fun savePreferences(preferences: Preferences) {
        storage.edit().putString("preferences", gson.toJson(preferences)).apply()
    }

    private fun loadForecast(key: String): Forecast? = runCatching {
        gson.fromJson(storage.getString(key, null), Forecast::class.java)?.takeIf {
            it.days.size == 7 && it.place.name.isNotBlank() && it.current.time.isNotBlank()
        }
    }.getOrNull()
}
