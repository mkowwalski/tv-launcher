package nl.ndat.tvlauncher.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import nl.ndat.tvlauncher.util.httpGetText

/** Today's weather and air for the home screen. */
data class WeatherInfo(
	val temperature: Double,
	/** WMO weather code (https://open-meteo.com/en/docs#weather_variable_documentation). */
	val code: Int,
	val isDay: Boolean,
	val high: Double?,
	val low: Double?,
	val rainChance: Int?,
	/** European Air Quality Index (0–20 good … 100+ extremely poor); null if unavailable. */
	val airQuality: Int?,
)

/**
 * Weather and air quality from Open-Meteo: free, no account or key, and independent of Home Assistant.
 * Coordinates come from config/home.json (city level, not the flat).
 */
class Weather(private val location: HomeConfig.Location) {
	@Serializable
	private data class Forecast(val current: Current, val daily: Daily) {
		@Serializable
		data class Current(
			@SerialName("temperature_2m") val temperature: Double,
			@SerialName("weather_code") val code: Int,
			@SerialName("is_day") val isDay: Int,
		)

		@Serializable
		data class Daily(
			@SerialName("temperature_2m_max") val high: List<Double?>,
			@SerialName("temperature_2m_min") val low: List<Double?>,
			@SerialName("precipitation_probability_max") val rainChance: List<Int?>,
		)
	}

	@Serializable
	private data class Air(val current: Current) {
		@Serializable
		data class Current(@SerialName("european_aqi") val aqi: Int? = null)
	}

	private val json = Json { ignoreUnknownKeys = true }

	/** Null if the forecast can't be fetched (air quality alone may be missing). Never throws. */
	suspend fun load(): WeatherInfo? = try {
		withContext(Dispatchers.IO) {
			coroutineScope {
				val where = "latitude=${location.latitude}&longitude=${location.longitude}&timezone=auto"
				val air = async {
					runCatching {
						json.decodeFromString(Air.serializer(), httpGetText("https://air-quality-api.open-meteo.com/v1/air-quality?$where&current=european_aqi")).current.aqi
					}.onFailure { Log.w(TAG, "Air quality unavailable", it) }.getOrNull()
				}
				val forecast = json.decodeFromString(
					Forecast.serializer(),
					httpGetText(
						"https://api.open-meteo.com/v1/forecast?$where&forecast_days=1" +
							"&current=temperature_2m,weather_code,is_day" +
							"&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max"
					),
				)
				WeatherInfo(
					temperature = forecast.current.temperature,
					code = forecast.current.code,
					isDay = forecast.current.isDay == 1,
					high = forecast.daily.high.firstOrNull(),
					low = forecast.daily.low.firstOrNull(),
					rainChance = forecast.daily.rainChance.firstOrNull(),
					airQuality = air.await(),
				).takeIf { it.temperature.isFinite() }
			}
		}
	} catch (e: CancellationException) {
		throw e
	} catch (e: Throwable) {
		Log.w(TAG, "Weather unavailable", e)
		null
	}

	companion object {
		private const val TAG = "Weather"
	}
}
