package nl.ndat.tvlauncher.ui

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Shapes
import androidx.tv.material3.darkColorScheme

@Composable
fun AppBase(content: @Composable () -> Unit) {
	MaterialTheme(
		colorScheme = darkColorScheme(
			background = Color.Black,
			surface = Color.Black,
		),
		shapes = Shapes(
			small = RoundedCornerShape(4.dp),
			medium = RoundedCornerShape(8.dp),
			large = RoundedCornerShape(12.dp)
		),
	) {
		CompositionLocalProvider(
			LocalOverscrollFactory provides null,
			content = content,
		)
	}
}
