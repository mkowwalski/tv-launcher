package nl.ndat.tvlauncher.ui.toolbar

import android.content.Intent
import android.icu.text.DateTimePatternGenerator
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import androidx.tv.material3.Text
import nl.ndat.tvlauncher.util.composable.SystemBroadcastReceiver
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar

@Composable
fun ToolbarClock() {
	val context = LocalContext.current
	val configuration = LocalConfiguration.current
	val pattern = remember(context, configuration) {
		val locale = requireNotNull(ConfigurationCompat.getLocales(configuration)[0])
		val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
		DateTimePatternGenerator.getInstance(locale).getBestPattern(skeleton)
	}

	val dateFormat = remember(configuration) {
		val locale = requireNotNull(ConfigurationCompat.getLocales(configuration)[0])
		DateTimeFormatter.ofPattern("EEEE, d MMMM", locale) to locale
	}

	fun getTime() = DateFormat.format(pattern, Calendar.getInstance()).toString()
	fun getDate() = LocalDate.now().format(dateFormat.first).replaceFirstChar { it.titlecase(dateFormat.second) }
	var time by remember(pattern) { mutableStateOf(getTime()) }
	var date by remember(dateFormat) { mutableStateOf(getDate()) }

	// Ticks every minute, so the date also turns over at midnight
	SystemBroadcastReceiver(
		Intent.ACTION_TIME_CHANGED,
		Intent.ACTION_TIMEZONE_CHANGED,
		Intent.ACTION_TIME_TICK,
	) {
		time = getTime()
		date = getDate()
	}

	// Time with the date right under it, both right-aligned
	Column(horizontalAlignment = Alignment.End) {
		Text(
			fontSize = 64.sp,
			fontWeight = FontWeight.Light,
			lineHeight = 64.sp,
			maxLines = 1,
			softWrap = false,
			color = Color.White,
			text = time,
		)
		Text(
			fontSize = 18.sp,
			color = Color.White.copy(alpha = 0.8f),
			maxLines = 1,
			softWrap = false,
			text = date,
		)
	}
}
