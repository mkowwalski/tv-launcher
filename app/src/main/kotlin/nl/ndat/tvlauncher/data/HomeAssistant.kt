package nl.ndat.tvlauncher.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nl.ndat.tvlauncher.util.httpGetText

/** Temperature, humidity and CO2 for one room. */
data class RoomReading(val name: String, val temperature: Double?, val humidity: Double?, val co2: Double?)

/**
 * Reads room sensors from Home Assistant through the Pi's read-only `ha-tv` proxy
 * (home-server `infra/compose/ha-tv.Caddyfile`), which adds the token — the TV holds no secret.
 */
class HomeAssistant(private val config: HomeConfig.HomeAssistantConfig) {
	@Serializable
	private data class EntityState(val state: String)

	private val json = Json { ignoreUnknownKeys = true }

	/** Rooms with at least one reading; empty if Home Assistant can't be reached. Never throws. */
	suspend fun rooms(): List<RoomReading> = try {
		withContext(Dispatchers.IO) {
			coroutineScope {
				// All readings at once, so one slow sensor can't stack up behind the others
				config.rooms.map { room ->
					val temperature = async { number(room.temperature) }
					val humidity = async { number(room.humidity) }
					val co2 = async { number(room.co2) }
					async { RoomReading(room.name, temperature.await(), humidity.await(), co2.await()) }
				}.awaitAll().filter { it.temperature != null || it.humidity != null || it.co2 != null }
			}
		}
	} catch (e: CancellationException) {
		throw e
	} catch (e: Throwable) {
		Log.w(TAG, "Home Assistant unavailable", e)
		emptyList()
	}

	/** One sensor's numeric state; null if it can't be read or isn't a number ("unavailable"), so only that value drops. */
	private fun number(entityId: String): Double? = runCatching {
		json.decodeFromString(EntityState.serializer(), httpGetText("${config.url}/api/states/$entityId"))
			.state.toDoubleOrNull()?.takeIf(Double::isFinite)
	}.onFailure { Log.w(TAG, "Could not read $entityId", it) }.getOrNull()

	companion object {
		private const val TAG = "HomeAssistant"
	}
}
