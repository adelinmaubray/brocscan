package io.heapy.ktc.plugins.sqldelight

import java.nio.file.Path

internal data class CodegenRequest(
    val sourceDir: Path,
    val outputDir: Path,
    val moduleName: String,
    val packageName: String,
    val className: String,
    val dialectArtifactId: String,
) {
    fun toArgs(): List<String> = listOf(
        "sourceDir=$sourceDir",
        "outputDir=$outputDir",
        "moduleName=$moduleName",
        "packageName=$packageName",
        "className=$className",
        "dialectArtifactId=$dialectArtifactId",
    )

    companion object {
        const val RUNNER_MAIN_CLASS = "io.heapy.ktc.plugins.sqldelight.CodegenRunnerKt"

        fun fromArgs(args: Array<String>): CodegenRequest {
            val values = args.associate {
                val separator = it.indexOf('=')
                require(separator > 0) { "Malformed argument: $it" }
                it.substring(0, separator) to it.substring(separator + 1)
            }
            fun value(key: String) = values[key] ?: error("Missing argument: $key")

            return CodegenRequest(
                sourceDir = Path.of(value("sourceDir")),
                outputDir = Path.of(value("outputDir")),
                moduleName = value("moduleName"),
                packageName = value("packageName"),
                className = value("className"),
                dialectArtifactId = value("dialectArtifactId"),
            )
        }
    }
}