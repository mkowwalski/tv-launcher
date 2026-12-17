package nl.ndat.tvlauncher.util.composable

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/** Registers [onBroadcastReceive] for [actions] while in composition (registered once, not on every recomposition). */
@Composable
fun SystemBroadcastReceiver(
	vararg actions: String,
	onBroadcastReceive: (intent: Intent?) -> Unit,
) {
	val context = LocalContext.current
	val onReceive by rememberUpdatedState(onBroadcastReceive)
	val key = actions.toList()

	DisposableEffect(context, key) {
		val receiver = object : BroadcastReceiver() {
			override fun onReceive(context: Context?, intent: Intent?) = onReceive(intent)
		}
		val filter = IntentFilter().apply { key.forEach(::addAction) }

		ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
		onDispose { context.unregisterReceiver(receiver) }
	}
}
