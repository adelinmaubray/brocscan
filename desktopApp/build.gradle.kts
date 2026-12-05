import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
	alias(libs.plugins.kotlinJvm)
	alias(libs.plugins.composeMultiplatform)
	alias(libs.plugins.composeCompiler)
}

dependencies {
	implementation(project(":shared"))
	
	implementation(compose.desktop.currentOs)
	
	implementation(libs.compose.uiToolingPreview)
	implementation(libs.slf4j.nop)
}

compose.desktop {
	application {
		mainClass = "be.ami.maubray.brocscan.MainKt"
		
		nativeDistributions {
			targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
			packageName = "be.ami.maubray.brocscan"
			packageVersion = project.version.toString()

			macOS {
				dmgPackageVersion = project.version.toString().substringBefore('-')
				iconFile.set(project.file("icons/icon.icns"))
			}
			windows {
				msiPackageVersion = project.version.toString().substringBefore('-')
				iconFile.set(project.file("icons/icon.ico"))
			}
			linux {
				iconFile.set(project.file("icons/icon.png"))
			}
		}
	}
}
