package nl.ndat.tvlauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import nl.ndat.tvlauncher.data.App

/** A 16:9 app banner; opens the app when selected. */
@Composable
fun AppTile(app: App, modifier: Modifier = Modifier) {
	val context = LocalContext.current
	// Reloaded each time the home screen gets a fresh app list, so app updates show their new banner
	val banner = remember(app) { app.banner(context) }

	Card(
		onClick = { app.launch(context) },
		modifier = modifier
			.height(84.dp)
			.aspectRatio(16f / 9f),
		scale = CardDefaults.scale(focusedScale = 1.1f),
		border = CardDefaults.border(
			focusedBorder = Border(border = BorderStroke(3.dp, Color.White)),
		),
	) {
		if (banner != null) {
			AsyncImage(
				model = banner,
				contentDescription = app.displayName,
				contentScale = ContentScale.Crop,
				modifier = Modifier.fillMaxSize(),
			)
		} else {
			Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
				Text(text = app.displayName)
			}
		}
	}
}
