package nl.ndat.tvlauncher.ui.toolbar

import android.content.Intent
import android.icu.text.DateTimePatternGenerator
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import androidx.tv.material3.Text
import nl.ndat.tvlauncher.util.composable.SystemBroadcastReceiver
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

	fun getTime() = DateFormat.format(pattern, Calendar.getInstance()).toString()
	var time by remember(pattern) { mutableStateOf(getTime()) }

	SystemBroadcastReceiver(
		Intent.ACTION_TIME_CHANGED,
		Intent.ACTION_TIMEZONE_CHANGED,
		Intent.ACTION_TIME_TICK,
	) { time = getTime() }

	Text(
		fontSize = 32.sp,
		color = Color.White,
		text = time,
	)
}
