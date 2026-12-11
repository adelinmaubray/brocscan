package io.heapy.ktc.plugins.sqldelight

import org.jetbrains.amper.plugins.Classpath
import org.jetbrains.amper.plugins.Input
import org.jetbrains.amper.plugins.Output
import org.jetbrains.amper.plugins.TaskAction
import java.io.File
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.name

// SQLDelight ships code generation only through Gradle; this Toolchain plugin isolates its compiler
// in a separate JVM to avoid sharing IntelliJ PSI state with the Toolchain runtime.
@TaskAction
fun generateDatabase(
    @Input sourceDir: Path,
    @Output generatedSourceDir: Path,
    @Input compilerClasspath: Classpath,
    packageName: String,
    className: String,
    moduleName: String,
    dialectArtifactId: String,
) {
    runCodegen(
        sourceDir = sourceDir,
        generatedSourceDir = generatedSourceDir,
        compilerFiles = compilerClasspath.resolvedFiles,
        packageName = packageName,
        className = className,
        moduleName = moduleName,
        dialectArtifactId = dialectArtifactId,
    )
}

internal fun runCodegen(
    sourceDir: Path,
    generatedSourceDir: Path,
    compilerFiles: List<Path>,
    packageName: String,
    className: String,
    moduleName: String,
    dialectArtifactId: String,
) {
    require(sourceDir.toFile().isDirectory) { "SQLDelight source directory does not exist: $sourceDir" }
    generatedSourceDir.toFile().deleteRecursively()
    generatedSourceDir.toFile().mkdirs()

    val runnerLocation = CodegenRequest::class.java.protectionDomain?.codeSource?.location
        ?: error("Cannot locate the SQLDelight plugin classes")
    val (compilerEnv, rest) = compilerFiles.partition { it.name.startsWith("compiler-env-") }
    val classpath = (listOf(Path.of(runnerLocation.toURI())) + compilerEnv + rest)
        .distinct()
        .joinToString(File.pathSeparator) { it.absolutePathString() }

    val request = CodegenRequest(
        sourceDir = sourceDir.toAbsolutePath(),
        outputDir = generatedSourceDir.toAbsolutePath(),
        moduleName = moduleName,
        packageName = packageName,
        className = className,
        dialectArtifactId = dialectArtifactId,
    )
    val javaBin = Path.of(System.getProperty("java.home"), "bin", "java").absolutePathString()
    val process = ProcessBuilder(
        listOf(javaBin, "--add-modules", "java.sql", "-cp", classpath, CodegenRequest.RUNNER_MAIN_CLASS) + request.toArgs(),
    )
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().readText()
    val exitCode = process.waitFor()
    if (exitCode != 0) {
        System.err.println(output.trimEnd())
        error("SQLDelight code generation failed (exit code $exitCode):\n${output.trimEnd()}")
    }
}
