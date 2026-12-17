package nl.ndat.tvlauncher.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes

/** Full-screen photos that crossfade to the next one every [intervalMinutes]. */
@Composable
fun Background(photos: List<String>, intervalMinutes: Int) {
	var index by rememberSaveable { mutableIntStateOf(0) }

	LaunchedEffect(photos, intervalMinutes) {
		while (photos.size > 1) {
			delay(intervalMinutes.coerceAtLeast(1).minutes)
			index = (index + 1) % photos.size
		}
	}

	Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
		Crossfade(
			targetState = photos.getOrNull(index % photos.size.coerceAtLeast(1)),
			animationSpec = tween(durationMillis = 2_000),
			label = "background",
		) { photo ->
			if (photo != null) {
				AsyncImage(
					model = "file:///android_asset/$photo",
					contentDescription = null,
					contentScale = ContentScale.Crop,
					modifier = Modifier.fillMaxSize(),
				)
			}
		}

		// Darken the bottom (app row) and top (clock) so text and tiles stay readable on any photo
		Box(
			modifier = Modifier
				.fillMaxSize()
				.background(
					Brush.verticalGradient(
						0f to Color.Black.copy(alpha = 0.45f),
						0.25f to Color.Transparent,
						0.55f to Color.Transparent,
						1f to Color.Black.copy(alpha = 0.75f),
					)
				)
		)
	}
}
