package se.weatherlab.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import se.weatherlab.app.data.Appearance
import se.weatherlab.app.data.Preferences
import se.weatherlab.app.data.TemperatureUnit

private val lightColors = lightColorScheme(
    primary = Color(0xFF174E76),
    primaryContainer = Color(0xFFD4E8F8), onPrimaryContainer = Color(0xFF102D46),
    secondaryContainer = Color(0xFFD9ECF5), onSecondaryContainer = Color(0xFF123346),
    secondary = Color(0xFF3A667C),
    background = Color(0xFFF3F7FB), surface = Color(0xFFF9FBFE),
    surfaceVariant = Color(0xFFE4EEF5), onSurfaceVariant = Color(0xFF394D5D)
)
private val darkColors = darkColorScheme(
    primary = Color(0xFF9BD1FA), onPrimary = Color(0xFF0A324E),
    primaryContainer = Color(0xFF1B435E), onPrimaryContainer = Color(0xFFECF7FF),
    secondaryContainer = Color(0xFF234454), onSecondaryContainer = Color(0xFFD2EFFB),
    secondary = Color(0xFF8AC8DC),
    background = Color(0xFF101923), surface = Color(0xFF17222E),
    surfaceVariant = Color(0xFF25394B), onSurfaceVariant = Color(0xFFC5D4E1)
)

private enum class Tab(val label: String) {
    FORECAST("Forecast"), FAVOURITES("Favourites"), SETTINGS("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherApp(viewModel: WeatherViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.setForeground(true) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.setForeground(false) }

    val dark = when (state.preferences.appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.LIGHT -> false
        Appearance.DARK -> true
    }
    val view = LocalView.current
    SideEffect {
        val activity = view.context as? Activity
        if (activity != null) {
            val bars = WindowCompat.getInsetsController(activity.window, view)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
        }
    }
    var tab by rememberSaveable { mutableStateOf(Tab.FORECAST) }
    var selectedDate by rememberSaveable { mutableStateOf<String?>(null) }
    var mode by rememberSaveable { mutableStateOf(SearchMode.CITY) }
    var query by rememberSaveable { mutableStateOf("") }
    var latitude by rememberSaveable { mutableStateOf("") }
    var longitude by rememberSaveable { mutableStateOf("") }
    val day = state.forecast?.days?.firstOrNull { it.date == selectedDate }

    BackHandler(selectedDate != null || tab != Tab.FORECAST) {
        if (selectedDate != null) selectedDate = null else tab = Tab.FORECAST
    }

    MaterialTheme(colorScheme = if (dark) darkColors else lightColors) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
            ),
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(if (day != null) "Day forecast" else "Weather Lab", fontWeight = FontWeight.SemiBold)
                    },
                    navigationIcon = {
                        if (selectedDate != null) {
                            IconButton(onClick = { selectedDate = null }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (selectedDate == null) {
                    NavigationBar {
                        Tab.entries.forEach { entry ->
                            NavigationBarItem(
                                selected = tab == entry,
                                onClick = { tab = entry },
                                icon = {
                                    val icon = when (entry) {
                                        Tab.FORECAST -> Icons.Filled.DateRange
                                        Tab.FAVOURITES -> Icons.Filled.Star
                                        Tab.SETTINGS -> Icons.Filled.Settings
                                    }
                                    Icon(icon, contentDescription = null)
                                },
                                label = { Text(entry.label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val body = Modifier.widthIn(max = 760.dp).fillMaxWidth().weight(1f)
                val forecast = state.forecast
                when {
                    day != null && forecast != null -> DayScreen(day, forecast.place, state.preferences.unit, body)
                    selectedDate != null -> Column(body.padding(20.dp)) {
                        Text("This forecast day is unavailable.")
                        TextButton(onClick = { selectedDate = null }) { Text("Back to forecast") }
                    }
                    tab == Tab.FORECAST -> ForecastScreen(
                        state = state,
                        input = SearchInput(mode, query, latitude, longitude),
                        onInputChange = { next ->
                            mode = next.mode
                            query = next.query
                            latitude = next.latitude
                            longitude = next.longitude
                            viewModel.clearSearch()
                        },
                        onSearch = {
                            if (mode == SearchMode.CITY) viewModel.searchCity(query)
                            else viewModel.searchCoordinates(latitude, longitude)
                        },
                        onPlace = viewModel::selectPlace,
                        onFavourite = viewModel::toggleFavourite,
                        onRefresh = viewModel::refresh,
                        onDay = { selectedDate = it },
                        modifier = body
                    )
                    tab == Tab.FAVOURITES -> LazyColumn(
                        modifier = body,
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { SectionTitle("Favourites") }
                        if (state.favourites.isEmpty()) item {
                            Text("Save a place from its forecast to find it here.")
                        }
                        items(state.favourites, key = { it.id }) { place ->
                            Card(onClick = {
                                viewModel.selectPlace(place)
                                tab = Tab.FORECAST
                            }) {
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(place.name, fontWeight = FontWeight.SemiBold)
                                        if (place.region.isNotBlank()) {
                                            Text(place.region, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    TextButton(onClick = { viewModel.toggleFavourite(place) }) { Text("Remove") }
                                }
                            }
                        }
                    }
                    else -> SettingsScreen(state.preferences, viewModel::setPreferences, body)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    preferences: Preferences,
    update: ((Preferences) -> Preferences) -> Unit,
    modifier: Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { SectionTitle("Settings") }
        item {
            ChoiceGroup("Temperature", TemperatureUnit.entries, preferences.unit, { it.label }) { unit ->
                update { it.copy(unit = unit) }
            }
        }
        item { HorizontalDivider() }
        item {
            ChoiceGroup("Appearance", Appearance.entries, preferences.appearance, { it.label }) { appearance ->
                update { it.copy(appearance = appearance) }
            }
        }
        item { HorizontalDivider() }
        item {
            ChoiceGroup("Auto-refresh", listOf(0, 5, 15, 30, 60), preferences.refreshMinutes,
                { if (it == 0) "Off" else "$it min" }) { minutes ->
                update { it.copy(refreshMinutes = minutes) }
            }
            Text(
                "Auto-refresh runs while the app is open.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
