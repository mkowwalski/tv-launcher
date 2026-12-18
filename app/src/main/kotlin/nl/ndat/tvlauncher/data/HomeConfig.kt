package nl.ndat.tvlauncher.data

import android.content.Context
import android.util.Log
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The home screen as defined in `config/home.json` in the repository (bundled into the APK assets).
 */
@Serializable
data class HomeConfig(
	/** Package names of the apps to show, in display order. */
	val apps: List<String>,
	/** How long each background photo stays on screen. */
	val backgroundIntervalMinutes: Int,
	/** Where the weather and air quality are for (city level); no weather when absent. */
	val location: Location? = null,
	/** Room sensors shown under the weather; no rooms when absent. */
	val homeAssistant: HomeAssistantConfig? = null,
) {
	@Serializable
	data class Location(val latitude: Double, val longitude: Double)

	/** Entity ids must also be allowed in the Pi's read-only proxy (home-server infra/compose/ha-tv.Caddyfile). */
	@Serializable
	data class HomeAssistantConfig(val url: String, val rooms: List<Room>) {
		@Serializable
		data class Room(val name: String, val temperature: String, val humidity: String, val co2: String)
	}

	/** Background photos, as asset paths. */
	fun backgrounds(context: Context): List<String> = context.assets.list(BACKGROUNDS_DIR)
		.orEmpty()
		.filter { it.endsWith(".jpg", ignoreCase = true) }
		.sorted()
		.map { "$BACKGROUNDS_DIR/$it" }

	companion object {
		private const val CONFIG_FILE = "home.json"
		private const val BACKGROUNDS_DIR = "backgrounds"

		/** The build validates home.json, but if it still can't be read, show an empty home (with Settings) rather than crash. */
		fun load(context: Context): HomeConfig = runCatching {
			context.assets.open(CONFIG_FILE).use { stream ->
				Json.decodeFromString(serializer(), stream.reader().readText())
			}
		}.getOrElse {
			Log.e("HomeConfig", "Could not read $CONFIG_FILE; showing an empty home", it)
			HomeConfig(apps = emptyList(), backgroundIntervalMinutes = 10)
		}
	}
}
