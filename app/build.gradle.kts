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

	buildTypes {
		// What runs on the TV: optimised with R8 (Compose is several times slower in debug builds).
		// Signed with the debug key on purpose: it's sideloaded to one TV, and keeping the key lets each
		// deploy update the app in place — a key change would mean uninstalling the TV's only home screen.
		release {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
			signingConfig = signingConfigs.getByName("debug")
		}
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
	// Weather and room icons (R8 keeps only the ones used)
	implementation(libs.androidx.compose.material.icons.extended)
	// Installs the libraries' baseline profiles on a sideloaded app, so Compose code is precompiled
	implementation(libs.androidx.profileinstaller)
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
		val unknown = config.keys - setOf("apps", "backgroundIntervalMinutes", "location", "homeAssistant")
		if (unknown.isNotEmpty()) throw GradleException("config/home.json: unknown keys $unknown")
		val apps = config["apps"] as? List<*> ?: throw GradleException("config/home.json: \"apps\" must be a list")
		if (apps.any { it !is String || it.isBlank() }) throw GradleException("config/home.json: \"apps\" must be package names")
		if (apps.size != apps.toSet().size) throw GradleException("config/home.json: duplicate apps")
		val interval = config["backgroundIntervalMinutes"] as? Int
		if (interval == null || interval < 1) throw GradleException("config/home.json: \"backgroundIntervalMinutes\" must be a whole number >= 1")
		if ("location" in config) {
			val location = config["location"] as? Map<*, *>
			val latitude = (location?.get("latitude") as? Number)?.toDouble()
			val longitude = (location?.get("longitude") as? Number)?.toDouble()
			if (location?.keys != setOf("latitude", "longitude") || latitude == null || longitude == null ||
				latitude !in -90.0..90.0 || longitude !in -180.0..180.0
			) throw GradleException("config/home.json: \"location\" must be { \"latitude\": number, \"longitude\": number }")
		}
		if ("homeAssistant" in config) {
			fun fail(): Nothing = throw GradleException(
				"config/home.json: \"homeAssistant\" must be { \"url\": \"http://host:port\", " +
					"\"rooms\": [{ \"name\", \"temperature\", \"humidity\", \"co2\" }] }"
			)
			val ha = config["homeAssistant"] as? Map<*, *> ?: fail()
			if (ha.keys != setOf("url", "rooms")) fail()
			if (!Regex("^https?://[^/\\s]+$").matches(ha["url"] as? String ?: fail())) fail()
			val entityId = Regex("^[a-z_]+\\.[a-z0-9_]+$")
			val rooms = ha["rooms"] as? List<*> ?: fail()
			rooms.forEach { room ->
				val r = room as? Map<*, *> ?: fail()
				if (r.keys != setOf("name", "temperature", "humidity", "co2") || (r["name"] as? String).isNullOrBlank()) fail()
				listOf("temperature", "humidity", "co2").forEach { if (!entityId.matches(r[it] as? String ?: fail())) fail() }
			}
		}
	}
}
tasks.named("preBuild") { dependsOn(validateHomeConfig) }
