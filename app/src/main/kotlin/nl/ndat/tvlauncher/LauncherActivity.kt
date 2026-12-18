package nl.ndat.tvlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import nl.ndat.tvlauncher.data.App
import nl.ndat.tvlauncher.data.HomeAssistant
import nl.ndat.tvlauncher.data.HomeConfig
import nl.ndat.tvlauncher.data.RoomReading
import nl.ndat.tvlauncher.data.Weather
import nl.ndat.tvlauncher.data.WeatherInfo
import nl.ndat.tvlauncher.ui.AppBase
import nl.ndat.tvlauncher.ui.HomeScreen

class LauncherActivity : ComponentActivity() {
	private val config by lazy { HomeConfig.load(this) }
	private val apps = mutableStateOf(emptyList<App>())
	private val weather = mutableStateOf<WeatherInfo?>(null)
	private val rooms = mutableStateOf(emptyList<RoomReading>())

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		val backgrounds = config.backgrounds(this)
		// Refreshed on every return home, then periodically — only while home is visible
		config.location?.let { Weather(it) }?.let { source -> refreshWhileVisible(15.minutes) { weather.value = source.load() } }
		config.homeAssistant?.let { HomeAssistant(it) }?.let { source -> refreshWhileVisible(1.minutes) { rooms.value = source.rooms() } }

		setContent {
			AppBase {
				HomeScreen(
					apps = apps.value,
					weather = weather.value,
					rooms = rooms.value,
					backgrounds = backgrounds,
					backgroundIntervalMinutes = config.backgroundIntervalMinutes,
				)
			}
		}
	}

	private fun refreshWhileVisible(every: Duration, load: suspend () -> Unit) {
		lifecycleScope.launch {
			repeatOnLifecycle(Lifecycle.State.STARTED) {
				while (true) {
					load()
					delay(every)
				}
			}
		}
	}

	override fun onResume() {
		super.onResume()
		// Re-resolve on every return home so installs/uninstalls show up without a package receiver
		apps.value = App.resolve(this, config.apps)
	}
}
