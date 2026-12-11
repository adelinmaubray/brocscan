package io.heapy.ktc.plugins.desktoppackaging

import org.jetbrains.amper.plugins.ExecutionAvoidance
import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID

@TaskAction(executionAvoidance = ExecutionAvoidance.Disabled)
fun copyExecutableJar(
    projectRootDir: String,
    @Input versionFile: Path,
    @Output outputDir: Path,
    jarBaseName: String,
) {
    val executableJar = buildExecutableJar(projectRootDir)
    require(Files.isRegularFile(executableJar)) { "Executable JAR is missing: $executableJar" }
    val version = readVersions(versionFile)["APP_VERSION"]
        ?: error("APP_VERSION is missing from $versionFile")
    outputDir.toFile().deleteRecursively()
    Files.createDirectories(outputDir)
    val (os, architecture) = hostPlatform()
    val destination = outputDir.resolve("$jarBaseName-$os-$architecture-$version.jar")
    try {
        Files.createLink(destination, executableJar)
    } catch (_: IOException) {
        Files.copy(executableJar, destination, StandardCopyOption.REPLACE_EXISTING)
    } catch (_: UnsupportedOperationException) {
        Files.copy(executableJar, destination, StandardCopyOption.REPLACE_EXISTING)
    }
    println("Runnable JAR: $destination")
}

@TaskAction(executionAvoidance = ExecutionAvoidance.Disabled)
fun packageDesktop(
    projectRootDir: String,
    moduleRootDir: String,
    @Input versionFile: Path,
    @Output outputDir: Path,
    appName: String,
    packageName: String,
    packageType: String,
) {
    val executableJar = buildExecutableJar(projectRootDir)
    require(Files.isRegularFile(executableJar)) { "Executable JAR is missing: $executableJar" }
    require(packageType in setOf("app-image", "deb", "dmg", "msi")) {
        "Unsupported jpackage type '$packageType'"
    }
    val versions = readVersions(versionFile)
    val appVersion = versions["MARKETING_VERSION"]
        ?: error("MARKETING_VERSION is missing from $versionFile")
    require(Regex("\\d+(\\.\\d+){1,2}").matches(appVersion)) {
        "jpackage requires a numeric MARKETING_VERSION, found '$appVersion'"
    }

    val operatingSystem = System.getProperty("os.name").lowercase()
    val (iconName, hostPackageArguments) = when {
        operatingSystem.contains("mac") -> {
            if (packageType == "msi" || packageType == "deb") unsupportedHost(packageType, operatingSystem)
            "icon.icns" to if (packageType == "dmg") listOf("--mac-package-identifier", packageName) else emptyList()
        }
        operatingSystem.contains("win") -> {
            if (packageType == "dmg" || packageType == "deb") unsupportedHost(packageType, operatingSystem)
            "icon.ico" to if (packageType == "msi") {
                listOf("--win-upgrade-uuid", UUID.nameUUIDFromBytes(packageName.toByteArray()).toString())
            } else {
                emptyList()
            }
        }
        operatingSystem.contains("linux") -> {
            if (packageType == "dmg" || packageType == "msi") unsupportedHost(packageType, operatingSystem)
            "icon.png" to if (packageType == "deb") listOf("--linux-package-name", packageName) else emptyList()
        }
        else -> error("Unsupported jpackage host: $operatingSystem")
    }

    val icon = Path.of(moduleRootDir).resolve("icons").resolve(iconName)
    require(Files.isRegularFile(icon)) { "Desktop icon is missing: $icon" }
    if (packageType == "deb") {
        check(commandAvailable("dpkg-deb")) {
            "DEB packaging requires dpkg-deb; build on Debian/Ubuntu or install the Debian packaging tools"
        }
    }
    outputDir.toFile().deleteRecursively()
    Files.createDirectories(outputDir)

    val command = listOf(
        findJpackage().toString(),
        "--input", executableJar.parent.toString(),
        "--dest", outputDir.toString(),
        "--name", appName,
        "--app-version", appVersion,
        "--main-jar", executableJar.fileName.toString(),
        "--type", packageType,
        "--icon", icon.toString(),
        "--vendor", "be.ami.maubray",
        "--description", "$appName desktop application",
    ) + hostPackageArguments

    val process = ProcessBuilder(command).redirectErrorStream(true).start()
    val output = process.inputStream.bufferedReader().use { it.readText() }
    val exitCode = process.waitFor()
    if (output.isNotBlank()) println(output.trimEnd())
    check(exitCode == 0) { "jpackage failed with exit code $exitCode for type '$packageType'" }
    println("Created $packageType distribution in $outputDir")
}

private fun readVersions(path: Path): Map<String, String> = Files.readAllLines(path)
    .map(String::trim)
    .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("//") }
    .mapNotNull { line ->
        val separator = line.indexOf('=')
        if (separator <= 0) null else line.substring(0, separator).trim() to line.substring(separator + 1).trim()
    }
    .toMap()

private fun buildExecutableJar(projectRootDir: String): Path {
    val projectRoot = Path.of(projectRootDir)
    val wrapper = System.getenv("KOTLIN_CLI_WRAPPER_PATH")
        ?.takeIf(String::isNotBlank)
        ?.let(Path::of)
        ?: projectRoot.resolve(if (System.getProperty("os.name").lowercase().contains("win")) "kotlin.bat" else "kotlin")
    val arguments = listOf(wrapper.toString(), "package", "--module", "desktopApp", "--format", "executable-jar")
    val command = if (System.getProperty("os.name").lowercase().contains("win")) {
        listOf("cmd.exe", "/c", arguments.joinToString(" ") { "\"$it\"" })
    } else {
        arguments
    }
    val process = ProcessBuilder(command)
        .directory(projectRoot.toFile())
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText() }
    val exitCode = process.waitFor()
    if (output.isNotBlank()) println(output.trimEnd())
    check(exitCode == 0) { "Kotlin Toolchain executable-JAR packaging failed with exit code $exitCode" }

    return projectRoot.resolve("build/tasks/_desktopApp_executableJarJvm/desktopApp-jvm-executable.jar")
}

private fun findJpackage(): Path {
    val executableName = if (System.getProperty("os.name").lowercase().contains("win")) {
        "jpackage.exe"
    } else {
        "jpackage"
    }
    val javaHome = Path.of(System.getProperty("java.home"))
    val candidates = listOf(javaHome.resolve("bin").resolve(executableName)) +
        System.getenv("PATH").orEmpty().split(File.pathSeparator).map { Path.of(it).resolve(executableName) }
    return candidates.firstOrNull { Files.isRegularFile(it) && Files.isExecutable(it) }
        ?: error("jpackage is not available; install a full JDK and add its bin directory to PATH")
}

private fun commandAvailable(name: String): Boolean = System.getenv("PATH").orEmpty()
    .split(File.pathSeparator)
    .any { directory -> Files.isExecutable(Path.of(directory).resolve(name)) }

private fun hostPlatform(): Pair<String, String> {
    val os = when {
        System.getProperty("os.name").lowercase().contains("mac") -> "macos"
        System.getProperty("os.name").lowercase().contains("win") -> "windows"
        System.getProperty("os.name").lowercase().contains("linux") -> "linux"
        else -> error("Unsupported desktop host: ${System.getProperty("os.name")}")
    }
    val architecture = when (System.getProperty("os.arch").lowercase()) {
        "x86_64", "amd64" -> "x64"
        "aarch64", "arm64" -> "arm64"
        "x86", "i386", "i686" -> "x86"
        else -> error("Unsupported desktop architecture: ${System.getProperty("os.arch")}")
    }
    return os to architecture
}

private fun unsupportedHost(packageType: String, operatingSystem: String): Nothing =
    error("jpackage type '$packageType' must be built on its supported host; current host is $operatingSystem")