import java.util.*

plugins {
	// this is necessary to avoid the plugins to be loaded multiple times
	// in each subproject's classloader
	alias(libs.plugins.androidApplication) apply false
	alias(libs.plugins.androidMultiplatformLibrary) apply false
	alias(libs.plugins.composeMultiplatform) apply false
	alias(libs.plugins.composeCompiler) apply false
	alias(libs.plugins.kotlinJvm) apply false
	alias(libs.plugins.kotlinMultiplatform) apply false
	alias(libs.plugins.koinCompiler) apply false
}

val appVersion = Properties().apply {
	rootProject.file("version.xcconfig").inputStream().use { load(it) }
}.getProperty("APP_VERSION") ?: error("APP_VERSION is missing from version.xcconfig")

allprojects {
	version = appVersion
}
