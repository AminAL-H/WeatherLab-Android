package se.weatherlab.app.data

import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherLogicTest {
    @Test
    fun acceptsDecimalsAndNegativeCoordinates() {
        assertEquals(Coordinates(59.3293, -18.0686), Coordinates.parse("59.3293", "-18,0686"))
        assertEquals(Coordinates(90.0, -180.0), Coordinates.parse("90", "-180"))
    }

    @Test
    fun rejectsUnparseableAndOutOfRangeCoordinates() {
        assertNull(Coordinates.parse("abc", "18"))
        assertNull(Coordinates.parse("91", "18"))
        assertNull(Coordinates.parse("59", "181"))
        assertNull(Coordinates.parse("NaN", "18"))
        assertNull(Coordinates.parse("59", "Infinity"))
    }

    @Test
    fun convertsTemperaturesForDisplay() {
        assertEquals("32°F", TemperatureUnit.FAHRENHEIT.format(0.0))
        assertEquals("0°C", TemperatureUnit.CELSIUS.format(0.0))
        assertEquals("—", TemperatureUnit.CELSIUS.format(null))
    }

    @Test
    fun distinguishesTimeoutNetworkHttpAndInvalidData() {
        assertTrue(weatherError(SocketTimeoutException()).contains("timed out"))
        assertTrue(weatherError(UnknownHostException()).contains("internet"))
        assertTrue(weatherError(WeatherHttpException(503)).contains("503"))
        assertTrue(weatherError(WeatherHttpException(429)).contains("too many requests"))
        assertTrue(weatherError(InvalidWeatherData()).contains("unreadable"))
    }
}
