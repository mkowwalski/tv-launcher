package nl.ndat.tvlauncher.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

/** An installed app that can be shown on the home screen. */
data class App(
	val packageName: String,
	val displayName: String,
) {
	/** The leanback launch intent, else the regular one; null if the app is gone. */
	fun launchIntent(context: Context): Intent? = context.packageManager.run {
		getLeanbackLaunchIntentForPackage(packageName) ?: getLaunchIntentForPackage(packageName)
	}

	/** The wide TV banner if the app has one, its icon otherwise; null if the app is gone. */
	fun banner(context: Context): Drawable? = runCatching {
		val intent = launchIntent(context) ?: return null
		context.packageManager.run { getActivityBanner(intent) ?: getActivityIcon(intent) }
	}.getOrNull()

	/** Opens the app. Returns false if it can't be started (e.g. uninstalled meanwhile). */
	fun launch(context: Context): Boolean = runCatching {
		context.startActivity(launchIntent(context) ?: return false)
	}.isSuccess

	companion object {
		/**
		 * Resolves the configured package names to installed apps, keeping the configured order.
		 * Missing apps, and apps that disappear while being looked up, are skipped — the home screen must never crash.
		 */
		fun resolve(context: Context, packageNames: List<String>): List<App> {
			val packageManager = context.packageManager
			return packageNames.distinct().mapNotNull { packageName ->
				runCatching {
					val intent = App(packageName, "").launchIntent(context) ?: return@runCatching null
					val label = packageManager.resolveActivity(intent, 0)?.loadLabel(packageManager) ?: return@runCatching null
					App(packageName, label.toString())
				}.getOrNull()
			}
		}
	}
}
