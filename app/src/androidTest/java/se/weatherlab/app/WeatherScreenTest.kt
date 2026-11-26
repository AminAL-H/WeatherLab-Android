package se.weatherlab.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import se.weatherlab.app.ui.ForecastScreen
import se.weatherlab.app.ui.SearchInput
import se.weatherlab.app.ui.SearchMode
import se.weatherlab.app.ui.WeatherState

class WeatherScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun showsFailureAndRetryIsActionable() {
        var retried = false
        compose.setContent {
            MaterialTheme {
                ForecastScreen(
                    state = WeatherState(forecastError = "The service returned HTTP 503. Try again."),
                    input = SearchInput(SearchMode.CITY, "", "", ""),
                    onInputChange = {},
                    onSearch = {},
                    onPlace = {},
                    onFavourite = {},
                    onRefresh = { retried = true },
                    onDay = {}
                )
            }
        }
        compose.onNodeWithText("The service returned HTTP 503. Try again.").assertIsDisplayed()
        compose.onNodeWithText("Retry").performClick()
        compose.runOnIdle { assertTrue(retried) }
    }
}
