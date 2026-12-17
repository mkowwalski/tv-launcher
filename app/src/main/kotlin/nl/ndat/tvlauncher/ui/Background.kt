package nl.ndat.tvlauncher.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * Full-screen photos, changing every [intervalMinutes], shown as the system wallpaper behind the
 * (transparent) home screen window. The system composites the wallpaper as its own layer, so the
 * home screen never repaints the photo: on this TV's GPU, repainting it on every frame made every
 * focus move stutter (≈70 ms frames vs ≈7 ms without it).
 *
 * The photo only changes while the home screen is visible — never during playback in another app.
 */
@Composable
fun Background(photos: List<String>, intervalMinutes: Int) {
	val context = LocalContext.current.applicationContext
	val lifecycle = LocalLifecycleOwner.current.lifecycle

	LaunchedEffect(photos, intervalMinutes) {
		if (photos.isEmpty()) return@LaunchedEffect
		val interval = intervalMinutes.coerceAtLeast(1).minutes
		val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

		lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
			while (true) {
				val current = prefs.getString(KEY_PHOTO, null)
				// Never let a system quirk crash the only home app: unknown id just means "set it again"
				val wallpaperId = runCatching { WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrDefault(-2)
				val stillOurs = current in photos && prefs.getInt(KEY_WALLPAPER_ID, -1) == wallpaperId
				val due = interval - (System.currentTimeMillis() - prefs.getLong(KEY_CHANGED_AT, 0)).milliseconds

				if (!stillOurs) {
					// First run, photo removed from config, or the wallpaper was replaced outside this app
					setWallpaper(context, photos[(photos.indexOf(current) + 1).coerceAtLeast(0) % photos.size])
				} else if (photos.size > 1 && !due.isPositive()) {
					setWallpaper(context, photos[(photos.indexOf(current) + 1) % photos.size])
				} else if (photos.size == 1) {
					break
				}
				// Waits out the rest of the interval; the time is remembered, so short visits home still rotate
				delay(if (due.isPositive() && stillOurs) due else interval)
			}
		}
	}
}

private const val PREFS = "background"
private const val KEY_PHOTO = "photo"
private const val KEY_WALLPAPER_ID = "wallpaperId"
private const val KEY_CHANGED_AT = "changedAt"

/** Sets [photo] (an asset path), darkened at the top and bottom so the clock and tiles stay readable. */
private suspend fun setWallpaper(context: Context, photo: String) = withContext(Dispatchers.IO) {
	runCatching {
		val bitmap = context.assets.open(photo).use {
			BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inMutable = true })
		} ?: error("not a decodable image")
		try {
			val height = bitmap.height.toFloat()
			Canvas(bitmap).drawRect(
				0f, 0f, bitmap.width.toFloat(), height,
				Paint().apply {
					shader = LinearGradient(
						0f, 0f, 0f, height,
						intArrayOf(0x73000000, 0x00000000, 0x00000000, 0xBF000000.toInt()),
						floatArrayOf(0f, 0.25f, 0.55f, 1f),
						Shader.TileMode.CLAMP,
					)
				},
			)
			val id = WallpaperManager.getInstance(context)
				.setBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), true, WallpaperManager.FLAG_SYSTEM)
			check(id != 0) { "system refused the wallpaper" }
			context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
				putString(KEY_PHOTO, photo)
				putInt(KEY_WALLPAPER_ID, id)
				putLong(KEY_CHANGED_AT, System.currentTimeMillis())
			}
		} finally {
			bitmap.recycle()
		}
	}.onFailure { Log.w("Background", "Could not set wallpaper $photo", it) }
}
