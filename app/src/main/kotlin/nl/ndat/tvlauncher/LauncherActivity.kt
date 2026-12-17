package nl.ndat.tvlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import nl.ndat.tvlauncher.data.App
import nl.ndat.tvlauncher.data.HomeConfig
import nl.ndat.tvlauncher.ui.AppBase
import nl.ndat.tvlauncher.ui.HomeScreen

class LauncherActivity : ComponentActivity() {
	private val config by lazy { HomeConfig.load(this) }
	private val apps = mutableStateOf(emptyList<App>())

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		val backgrounds = config.backgrounds(this)
		setContent {
			AppBase {
				HomeScreen(
					apps = apps.value,
					backgrounds = backgrounds,
					backgroundIntervalMinutes = config.backgroundIntervalMinutes,
				)
			}
		}
	}

	override fun onResume() {
		super.onResume()
		// Re-resolve on every return home so installs/uninstalls show up without a package receiver
		apps.value = App.resolve(this, config.apps)
	}
}
