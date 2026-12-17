plugins {
	alias(libs.plugins.android.app)
	alias(libs.plugins.kotlin.compose)
	alias(libs.plugins.kotlin.serialization)
}

kotlin {
	jvmToolchain(libs.versions.java.jdk.get().toInt())
}

android {
	namespace = "nl.ndat.tvlauncher"

	compileSdk {
		val levels = libs.versions.android.compileSdk.get().split('.', limit = 2)
		val major = levels.first().toInt()
		val minor = levels.getOrNull(1)?.toInt()

		version = release(major) {
			minorApiLevel = minor?.takeIf { it != 0 }
		}
	}

	defaultConfig {
		minSdk = libs.versions.android.minSdk.get().toInt()
		targetSdk = libs.versions.android.targetSdk.get().toInt()

		applicationId = "nl.ndat.tvlauncher"
		versionCode = 1_00_00
		versionName = "1.0.0"
	}

	buildFeatures {
		compose = true
	}

	// The home screen is defined in the repository's config/ folder (home.json + backgrounds/),
	// which is bundled as-is into the app's assets.
	sourceSets["main"].assets.directories.add(rootProject.file("config").path)
}

dependencies {
	implementation(libs.androidx.core)
	implementation(libs.kotlinx.serialization.json)

	implementation(libs.bundles.androidx.compose)
	implementation(libs.androidx.activity)
	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.tv.material)
	implementation(libs.coil.compose)
	debugImplementation(libs.androidx.compose.ui.tooling)
}

// Fail the build (before anything reaches the TV) if config/home.json is malformed: the TV has no other home app to fall back to.
val validateHomeConfig by tasks.registering {
	val configFile = rootProject.file("config/home.json")
	inputs.file(configFile)
	doLast {
		@Suppress("UNCHECKED_CAST")
		val config = groovy.json.JsonSlurper().parse(configFile) as? Map<String, Any?>
			?: throw GradleException("config/home.json must be a JSON object")
		val unknown = config.keys - setOf("apps", "backgroundIntervalMinutes")
		if (unknown.isNotEmpty()) throw GradleException("config/home.json: unknown keys $unknown")
		val apps = config["apps"] as? List<*> ?: throw GradleException("config/home.json: \"apps\" must be a list")
		if (apps.any { it !is String || it.isBlank() }) throw GradleException("config/home.json: \"apps\" must be package names")
		if (apps.size != apps.toSet().size) throw GradleException("config/home.json: duplicate apps")
		val interval = config["backgroundIntervalMinutes"] as? Int
		if (interval == null || interval < 1) throw GradleException("config/home.json: \"backgroundIntervalMinutes\" must be a whole number >= 1")
	}
}
tasks.named("preBuild") { dependsOn(validateHomeConfig) }
