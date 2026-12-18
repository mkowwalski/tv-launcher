package nl.ndat.tvlauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.unit.dp
import nl.ndat.tvlauncher.data.App
import nl.ndat.tvlauncher.data.RoomReading
import nl.ndat.tvlauncher.data.WeatherInfo
import nl.ndat.tvlauncher.ui.toolbar.ToolbarClock
import nl.ndat.tvlauncher.ui.toolbar.ToolbarSettingsButton

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
	apps: List<App>,
	weather: WeatherInfo?,
	rooms: List<RoomReading>,
	backgrounds: List<String>,
	backgroundIntervalMinutes: Int,
) {
	Box(modifier = Modifier.fillMaxSize()) {
		Background(photos = backgrounds, intervalMinutes = backgroundIntervalMinutes)

		Column(modifier = Modifier.fillMaxSize()) {
			// Top bar: weather + rooms card on the left, clock + date with settings below on the right
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 32.dp, start = 48.dp, end = 48.dp),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.Top,
			) {
				// The card takes only the room the clock leaves, never squeezing it
				InfoPanel(weather = weather, rooms = rooms, modifier = Modifier.weight(1f, fill = false).padding(end = 24.dp))
				// Only when the card is hidden does something else have to push the clock to the right edge
				if (weather == null && rooms.isEmpty()) Spacer(modifier = Modifier.weight(1f))
				Column(
					horizontalAlignment = Alignment.End,
					verticalArrangement = Arrangement.spacedBy(10.dp),
				) {
					ToolbarClock()
					ToolbarSettingsButton()
				}
			}

			Spacer(modifier = Modifier.weight(1f))

			// A plain scrollable Row: the list is short, and unlike a LazyRow every tile exists right away,
			// so focusing the first one can't fail
			val firstApp = remember { FocusRequester() }
			val hasApps = apps.isNotEmpty()
			LaunchedEffect(hasApps) {
				if (hasApps) firstApp.requestFocus()
			}
			Row(
				horizontalArrangement = Arrangement.spacedBy(16.dp),
				modifier = Modifier
					.fillMaxWidth()
					.focusRestorer(firstApp)
					.horizontalScroll(rememberScrollState())
					.padding(start = 48.dp, end = 48.dp, top = 24.dp, bottom = 56.dp),
			) {
				apps.forEachIndexed { index, app ->
					key(app.packageName) {
						AppTile(
							app = app,
							modifier = if (index == 0) Modifier.focusRequester(firstApp) else Modifier,
						)
					}
				}
			}
		}
	}
}
