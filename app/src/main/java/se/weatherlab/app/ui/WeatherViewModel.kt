package se.weatherlab.app.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import se.weatherlab.app.BuildConfig
import se.weatherlab.app.data.Coordinates
import se.weatherlab.app.data.Forecast
import se.weatherlab.app.data.Place
import se.weatherlab.app.data.Preferences
import se.weatherlab.app.data.WeatherRepository
import se.weatherlab.app.data.WeatherStore
import se.weatherlab.app.data.weatherError

data class WeatherState(
    val forecast: Forecast? = null,
    val networkAvailable: Boolean = true,
    val requestedPlace: Place? = null,
    val forecastLoading: Boolean = false,
    val forecastError: String? = null,
    val usingCache: Boolean = false,
    val searchLoading: Boolean = false,
    val searchMessage: String? = null,
    val results: List<Place> = emptyList(),
    val favourites: List<Place> = emptyList(),
    val preferences: Preferences = Preferences()
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val store = WeatherStore(application)
    private val connectivity = application.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = updateNetworkStatus()
        override fun onLost(network: Network) = updateNetworkStatus()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = updateNetworkStatus()
    }
    private val repository = WeatherRepository(mapsApiKey = BuildConfig.MAPS_CO_API_KEY)
    private val initialForecast = store.lastForecast()
    private val mutableState = MutableStateFlow(
        WeatherState(
            forecast = initialForecast,
            networkAvailable = hasNetwork(),
            requestedPlace = initialForecast?.place,
            usingCache = initialForecast != null,
            favourites = store.favourites(),
            preferences = store.preferences()
        )
    )
    val state = mutableState.asStateFlow()

    private var searchJob: Job? = null
    private var forecastJob: Job? = null
    private var refreshJob: Job? = null

    init {
        connectivity.registerDefaultNetworkCallback(networkCallback)
        initialForecast?.place?.let(::requestForecast)
    }

    override fun onCleared() {
        connectivity.unregisterNetworkCallback(networkCallback)
        super.onCleared()
    }

    private fun updateNetworkStatus() {
        val available = hasNetwork()
        mutableState.update { it.copy(networkAvailable = available) }
    }

    private fun hasNetwork(): Boolean = connectivity.getNetworkCapabilities(connectivity.activeNetwork)
        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

    fun setForeground(inForeground: Boolean) {
        refreshJob?.cancel()
        refreshJob = null
        if (!inForeground) return
        refreshJob = viewModelScope.launch {
            state.map { it.preferences.refreshMinutes }.distinctUntilChanged().collectLatest { minutes ->
                if (minutes > 0) {
                    while (true) {
                        delay(minutes * 60_000L)
                        val current = state.value
                        if (!current.forecastLoading && !current.searchLoading && current.results.isEmpty()) {
                            current.requestedPlace?.let(::requestForecast)
                        }
                    }
                }
            }
        }
    }

    fun searchCity(input: String) {
        clearSearch()
        val query = input.trim()
        if (query.length < 2) {
            mutableState.update { it.copy(searchMessage = "Enter at least two characters for a city.") }
            return
        }
        mutableState.update { it.copy(searchLoading = true) }
        searchJob = viewModelScope.launch {
            try {
                val places = repository.search(query)
                mutableState.update {
                    it.copy(searchLoading = false, results = places,
                        searchMessage = if (places.isEmpty()) "No places found for “$query”." else null)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableState.update { it.copy(searchLoading = false, searchMessage = weatherError(error)) }
            }
        }
    }

    fun searchCoordinates(latitude: String, longitude: String): Boolean {
        clearSearch()
        val coordinates = Coordinates.parse(latitude, longitude)
        if (coordinates == null) {
            mutableState.update {
                it.copy(searchMessage = "Enter a latitude from −90 to 90 and a longitude from −180 to 180.")
            }
            return false
        }
        requestForecast(Place.at(coordinates))
        return true
    }

    fun clearSearch() {
        searchJob?.cancel()
        mutableState.update { it.copy(searchLoading = false, searchMessage = null, results = emptyList()) }
    }

    fun selectPlace(place: Place) {
        clearSearch()
        requestForecast(place)
    }

    fun refresh() {
        state.value.requestedPlace?.let(::requestForecast)
    }

    fun toggleFavourite(place: Place) {
        val current = state.value.favourites
        val updated = if (current.any { it.id == place.id }) {
            current.filterNot { it.id == place.id }
        } else {
            current + place
        }
        store.saveFavourites(updated)
        mutableState.update { it.copy(favourites = updated) }
    }

    fun setPreferences(update: (Preferences) -> Preferences) {
        val preferences = update(state.value.preferences)
        store.savePreferences(preferences)
        mutableState.update { it.copy(preferences = preferences) }
    }

    private fun requestForecast(place: Place) {
        forecastJob?.cancel()
        mutableState.update {
            val existing = it.forecast?.takeIf { current -> current.place.id == place.id }
            it.copy(
                forecast = existing,
                requestedPlace = place,
                forecastLoading = true,
                forecastError = null,
                usingCache = existing != null && it.usingCache
            )
        }
        forecastJob = viewModelScope.launch {
            try {
                val forecast = repository.forecast(place)
                store.saveForecast(forecast)
                mutableState.update { it.copy(forecast = forecast, forecastLoading = false, usingCache = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val cached = state.value.forecast?.takeIf { it.place.id == place.id }
                    ?: store.forecastFor(place)
                    ?: store.lastForecast()
                mutableState.update {
                    it.copy(
                        forecast = cached,
                        forecastLoading = false,
                        forecastError = weatherError(error),
                        usingCache = cached != null
                    )
                }
            }
        }
    }
}
