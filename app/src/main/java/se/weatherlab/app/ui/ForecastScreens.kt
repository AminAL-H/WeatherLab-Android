package se.weatherlab.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import se.weatherlab.app.data.Condition
import se.weatherlab.app.data.Day
import se.weatherlab.app.data.Forecast
import se.weatherlab.app.data.Hour
import se.weatherlab.app.data.Place
import se.weatherlab.app.data.TemperatureUnit

enum class SearchMode(val label: String) { CITY("City"), COORDINATES("Coordinates") }

data class SearchInput(val mode: SearchMode, val query: String, val latitude: String, val longitude: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForecastScreen(
    state: WeatherState,
    input: SearchInput,
    onInputChange: (SearchInput) -> Unit,
    onSearch: () -> Unit,
    onPlace: (Place) -> Unit,
    onFavourite: (Place) -> Unit,
    onRefresh: () -> Unit,
    onDay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val unit = state.preferences.unit
    val forecast = state.forecast
    PullToRefreshBox(
        isRefreshing = state.forecastLoading && forecast != null,
        onRefresh = onRefresh,
        modifier = modifier
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SearchCard(input, onInputChange, onSearch)
            }
            if (!state.networkAvailable && state.forecastError == null && state.searchMessage == null) item {
                MessageCard("You’re offline. Connect to the internet to get new forecasts.")
            }
            if (state.searchLoading) item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Searching for places…", Modifier.padding(top = 6.dp))
            }
            state.searchMessage?.let { message ->
                item { MessageCard(message) }
            }
            items(state.results.distinctBy(Place::id), key = { "search:${it.id}" }) { place ->
                Card(onClick = { onPlace(place) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(place.name, fontWeight = FontWeight.SemiBold)
                        if (place.region.isNotBlank()) Text(place.region, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (state.forecastLoading && forecast == null) item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Loading weather for ${state.requestedPlace?.name.orEmpty()}…", Modifier.padding(top = 6.dp))
            }
            state.forecastError?.let { message ->
                item {
                    val title = state.requestedPlace?.name?.let { "Weather for $it: " }.orEmpty()
                    MessageCard(title + message, onRetry = onRefresh)
                }
            }
            if (forecast == null && !state.forecastLoading && state.forecastError == null) item {
                Text("Search for a city or enter coordinates to see the forecast.")
            }
            if (forecast != null) {
                item {
                    CurrentCard(
                        forecast, unit, state.usingCache,
                        state.favourites.any { it.id == forecast.place.id },
                        state.forecastLoading, { onFavourite(forecast.place) },
                        if (forecast.place.id == state.requestedPlace?.id) onRefresh else null
                    )
                }
                item { SectionTitle("Today by hour") }
                val todayHours = forecast.todaysHours
                if (todayHours.isEmpty()) item {
                    Text("Hourly data for the rest of today is unavailable.")
                } else item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(todayHours) { hour ->
                            HourCard(hour, unit)
                        }
                    }
                }
                item { SectionTitle("7-day forecast") }
                items(forecast.days, key = Day::date) { day ->
                    DayRow(day, forecast.current.time.substringBefore('T'), unit) { onDay(day.date) }
                }
                item {
                    Text(
                        "Forecast data from Open-Meteo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchCard(input: SearchInput, onChange: (SearchInput) -> Unit, onSearch: () -> Unit) {
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        onSearch()
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceGroup("Find a place", SearchMode.entries, input.mode, { it.label }) {
                onChange(input.copy(mode = it))
            }
            if (input.mode == SearchMode.CITY) {
                OutlinedTextField(
                    value = input.query,
                    onValueChange = { onChange(input.copy(query = it)) },
                    label = { Text("City name") },
                    placeholder = { Text("Stockholm") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() })
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = input.latitude,
                        onValueChange = { onChange(input.copy(latitude = it)) },
                        label = { Text("Latitude") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next)
                    )
                    OutlinedTextField(
                        value = input.longitude,
                        onValueChange = { onChange(input.copy(longitude = it)) },
                        label = { Text("Longitude") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submit() })
                    )
                }
            }
            Button(onClick = submit) { Text("Search") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentCard(
    forecast: Forecast,
    unit: TemperatureUnit,
    cached: Boolean,
    favourite: Boolean,
    refreshing: Boolean,
    onFavourite: () -> Unit,
    onRefresh: (() -> Unit)?
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(forecast.place.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (forecast.place.region.isNotBlank()) Text(forecast.place.region)
            Text(unit.format(forecast.current.temperature), style = MaterialTheme.typography.displayMedium)
            ConditionText(forecast.current.code)
            Text("Wind ${number(forecast.current.wind, "km/h")}")
            val localTime = Instant.ofEpochMilli(forecast.fetchedAt).atZone(ZoneId.of(forecast.timezone))
            val label = if (cached) "Saved forecast" else "Updated"
            Text(
                "$label · ${localTime.format(DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.getDefault()))}",
                style = MaterialTheme.typography.bodySmall
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onFavourite) {
                    Text(if (favourite) "Remove favourite" else "Add favourite")
                }
                if (onRefresh != null) {
                    TextButton(onClick = onRefresh, enabled = !refreshing) { Text("Refresh") }
                }
            }
        }
    }
}

@Composable
private fun HourCard(hour: Hour, unit: TemperatureUnit) {
    Card {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(LocalDateTime.parse(hour.time).format(DateTimeFormatter.ofPattern("HH:mm")))
            ConditionText(hour.code)
            Text(unit.format(hour.temperature), fontWeight = FontWeight.Bold)
            Text("Rain ${number(hour.rainChance, "%")}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DayRow(day: Day, today: String, unit: TemperatureUnit, onClick: () -> Unit) {
    Card(onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (day.date == today) "Today" else dateLabel(day.date), fontWeight = FontWeight.SemiBold)
                ConditionText(day.code)
            }
            Text("${unit.format(day.low)} / ${unit.format(day.high)}")
        }
    }
}

@Composable
fun DayScreen(day: Day, place: Place, unit: TemperatureUnit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(dateLabel(day.date), style = MaterialTheme.typography.headlineSmall)
                    Text(place.name)
                    ConditionText(day.code)
                    Text("Low ${unit.format(day.low)}   High ${unit.format(day.high)}")
                    Text("Precipitation ${number(day.rain, "mm")}   Max wind ${number(day.wind, "km/h")}")
                }
            }
        }
        item { SectionTitle("Hourly forecast") }
        items(day.hours) { hour ->
            Card {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val time = LocalDateTime.parse(hour.time).format(DateTimeFormatter.ofPattern("HH:mm"))
                    Text("$time   ${unit.format(hour.temperature)}", fontWeight = FontWeight.Bold)
                    ConditionText(hour.code)
                    Text("Rain chance ${number(hour.rainChance, "%")} · Wind ${number(hour.wind, "km/h")}")
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceGroup(title: String, values: List<T>, selected: T, label: (T) -> String, select: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            FilterChip(selected = value == selected, onClick = { select(value) }, label = { Text(label(value)) })
        }
    }
}

@Composable
private fun MessageCard(message: String, onRetry: (() -> Unit)? = null) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onErrorContainer)
            if (onRetry != null) TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

@Composable
private fun ConditionText(code: Int?) {
    val condition = Condition.from(code)
    Text("${condition.symbol} ${condition.label}", style = MaterialTheme.typography.bodyMedium)
}

private fun dateLabel(date: String): String = LocalDate.parse(date)
    .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))

private fun number(value: Double?, unit: String): String =
    if (value == null) "—" else String.format(Locale.getDefault(), "%.1f %s", value, unit)
