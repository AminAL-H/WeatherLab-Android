package se.weatherlab.app.data

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface WeatherApi {
    @GET("https://geocoding-api.open-meteo.com/v1/search?count=10&language=en")
    suspend fun citySearch(@Query("name") name: String): Response<ResponseBody>

    @GET("https://geocode.maps.co/search?limit=10")
    suspend fun mapsSearch(@Query("q") name: String, @Query("api_key") apiKey: String): Response<ResponseBody>

    @GET(
        "forecast?current=temperature_2m,weather_code,wind_speed_10m" +
            "&hourly=temperature_2m,weather_code,wind_speed_10m,precipitation_probability" +
            "&daily=temperature_2m_min,temperature_2m_max,weather_code,precipitation_sum,wind_speed_10m_max" +
            "&timezone=auto&forecast_days=7"
    )
    suspend fun forecast(
        @Query("latitude") latitude: Double, @Query("longitude") longitude: Double
    ): Response<ResponseBody>
}

class WeatherRepository(
    private val api: WeatherApi = productionApi(),
    private val parser: ForecastParser = ForecastParser(),
    private val mapsApiKey: String = ""
) {
    suspend fun search(query: String): List<Place> = withContext(Dispatchers.IO) {
        if (mapsApiKey.isBlank()) {
            parser.openMeteoPlaces(api.citySearch(query).bodyText())
        } else {
            parser.mapsPlaces(api.mapsSearch(query, mapsApiKey).bodyText())
        }
    }

    suspend fun forecast(place: Place): Forecast = withContext(Dispatchers.IO) {
        val coordinates = place.coordinates
        val payload = api.forecast(coordinates.latitude, coordinates.longitude).bodyText()
        parser.forecast(payload, place, System.currentTimeMillis())
    }

    private fun Response<ResponseBody>.bodyText(): String {
        if (!isSuccessful) {
            errorBody()?.close()
            throw WeatherHttpException(code())
        }
        return body()?.use { it.string() } ?: throw InvalidWeatherData()
    }

    companion object {
        private fun productionApi(): WeatherApi = Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build())
            .build().create(WeatherApi::class.java)
    }
}

class WeatherHttpException(val status: Int) : IOException("HTTP $status")

fun weatherError(error: Exception): String = when (error) {
    is InterruptedIOException -> "The request timed out. Try again."
    is UnknownHostException, is ConnectException -> "Couldn’t connect. Check your internet connection."
    is WeatherHttpException -> when (error.status) {
        401, 403 -> "The provider denied access. Check the geocoding API key if configured."
        429 -> "The service is receiving too many requests. Try again shortly."
        else -> "The service returned HTTP ${error.status}. Try again."
    }
    is InvalidWeatherData -> "The service sent an incomplete or unreadable response."
    is IOException -> "The network request failed. Check your connection and try again."
    else -> "Weather data couldn’t be loaded. Try again."
}
