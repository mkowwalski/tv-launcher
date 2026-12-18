package nl.ndat.tvlauncher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Co2
import androidx.compose.material.icons.outlined.Dehaze
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import nl.ndat.tvlauncher.data.RoomReading
import nl.ndat.tvlauncher.data.WeatherInfo
import kotlin.math.roundToInt

private val RowGap = 8.dp
private val Dim = Color.White.copy(alpha = 0.7f)
private val Amber = Color(0xFFFFC14D)
private val Red = Color(0xFFFF6B6B)
private val Green = Color(0xFF7BD88F)

/**
 * The info card in the top-left corner: weather and air (Open-Meteo) on the left, each room's climate
 * (Home Assistant) on the right. Not focusable. Parts without data are left out; with none, nothing shows.
 */
@Composable
fun InfoPanel(weather: WeatherInfo?, rooms: List<RoomReading>, modifier: Modifier = Modifier) {
	if (weather == null && rooms.isEmpty()) return

	Row(
		modifier = modifier
			.background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
			.height(IntrinsicSize.Min)
			.padding(horizontal = 24.dp, vertical = 16.dp),
		horizontalArrangement = Arrangement.spacedBy(24.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		weather?.let { w ->
			Row(verticalAlignment = Alignment.CenterVertically) {
				Glyph(weatherIcon(w.code, w.isDay), size = 52.dp)
				Spacer(Modifier.width(10.dp))
				Text(text = "${w.temperature.roundToInt()}°", fontSize = 52.sp, lineHeight = 52.sp, color = Color.White, fontWeight = FontWeight.Light)
			}
			Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
				Cell {
					if (w.high != null && w.low != null) Item(text = "${w.high.roundToInt()}° / ${w.low.roundToInt()}°")
					w.rainChance?.let { Item(Icons.Outlined.Umbrella, "$it%") }
				}
				w.airQuality?.let { Cell { Item(Icons.Outlined.Air, "AQI $it", airColor(it)) } }
			}
		}

		if (weather != null && rooms.isNotEmpty()) {
			Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.25f)))
		}

		if (rooms.isNotEmpty()) RoomTable(rooms)
	}
}

/** One column per reading, so values line up across rooms; a missing reading shows a dash to keep its place. */
@Composable
private fun RoomTable(rooms: List<RoomReading>) {
	Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
		RoomColumn(rooms) { Text(text = it.name, fontSize = 16.sp, color = Dim, maxLines = 1, softWrap = false) }
		RoomColumn(rooms) { room -> Item(Icons.Outlined.Thermostat, room.temperature?.let { "%.1f°".format(it) } ?: "–") }
		RoomColumn(rooms) { room -> Item(Icons.Outlined.WaterDrop, room.humidity?.let { "${it.roundToInt()}%" } ?: "–") }
		RoomColumn(rooms) { room -> Item(Icons.Outlined.Co2, room.co2?.let { "${it.roundToInt()}" } ?: "–", room.co2?.let(::co2Color) ?: Color.White) }
	}
}

@Composable
private fun RoomColumn(rooms: List<RoomReading>, content: @Composable (RoomReading) -> Unit) {
	Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
		rooms.forEach { Cell { content(it) } }
	}
}

/** One line of the card: a fixed height, so weather and room lines sit level with each other. */
@Composable
private fun Cell(content: @Composable () -> Unit) {
	Row(
		modifier = Modifier.height(24.dp),
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalAlignment = Alignment.CenterVertically,
	) { content() }
}

@Composable
private fun Item(icon: ImageVector? = null, text: String, color: Color = Color.White, fontSize: TextUnit = 16.sp) {
	Row(verticalAlignment = Alignment.CenterVertically) {
		if (icon != null) {
			Glyph(icon, size = 18.dp, color = color)
			Spacer(Modifier.width(4.dp))
		}
		Text(text = text, fontSize = fontSize, color = color, maxLines = 1, softWrap = false)
	}
}

@Composable
private fun Glyph(icon: ImageVector, size: Dp, color: Color = Color.White) =
	Image(imageVector = icon, contentDescription = null, colorFilter = ColorFilter.tint(color), modifier = Modifier.size(size))

/** Stuffy air stands out: amber from 1000 ppm, red from 1400 ppm. */
private fun co2Color(ppm: Double) = when {
	ppm >= 1400 -> Red
	ppm >= 1000 -> Amber
	else -> Color.White
}

/** European AQI bands: good/fair green, moderate white, poor amber, very poor and worse red. */
private fun airColor(aqi: Int) = when {
	aqi <= 40 -> Green
	aqi <= 60 -> Color.White
	aqi <= 80 -> Amber
	else -> Red
}

/** WMO weather codes as used by Open-Meteo. */
private fun weatherIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
	0 -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay
	1, 2 -> if (isDay) Icons.Outlined.WbCloudy else Icons.Outlined.NightsStay
	3 -> Icons.Outlined.Cloud
	45, 48 -> Icons.Outlined.Dehaze
	in 51..67, in 80..82 -> Icons.Outlined.Umbrella
	in 71..77, 85, 86 -> Icons.Outlined.AcUnit
	in 95..99 -> Icons.Outlined.Thunderstorm
	else -> Icons.Outlined.Cloud
}
