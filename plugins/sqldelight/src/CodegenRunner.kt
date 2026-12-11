package io.heapy.ktc.plugins.sqldelight

import app.cash.sqldelight.core.SqlDelightCompilationUnit
import app.cash.sqldelight.core.SqlDelightDatabaseName
import app.cash.sqldelight.core.SqlDelightDatabaseProperties
import app.cash.sqldelight.core.SqlDelightEnvironment
import app.cash.sqldelight.core.SqlDelightSourceFolder
import app.cash.sqldelight.dialect.api.SqlDelightDialect
import java.io.File
import java.util.ServiceLoader
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    val request = CodegenRequest.fromArgs(args)
    val sourceDir = request.sourceDir.toFile()
    val outputDir = request.outputDir.toFile()
    val compilationUnit = CompilationUnit(sourceDir, outputDir)
    val properties = DatabaseProperties(
        packageName = request.packageName,
        className = request.className,
        compilationUnit = compilationUnit,
        rootDirectory = sourceDir,
    )
    val environment = SqlDelightEnvironment(
        properties = properties,
        compilationUnit = compilationUnit,
        verifyMigrations = false,
        dialect = loadDialect(request.dialectArtifactId),
        moduleName = request.moduleName,
    )

    when (val status = environment.generateSqlDelightFiles { println("[sqldelight-gen] $it") }) {
        is SqlDelightEnvironment.CompilationStatus.Success -> Unit
        is SqlDelightEnvironment.CompilationStatus.Failure -> {
            System.err.println("SQLDelight code generation failed:")
            status.errors.forEach { System.err.println("  $it") }
            exitProcess(1)
        }
    }
}

private fun loadDialect(artifactId: String): SqlDelightDialect {
    val dialects = ServiceLoader.load(SqlDelightDialect::class.java).toList()
    if (dialects.isEmpty()) error("No SQLDelight dialect found on the compiler classpath")
    return dialects.singleOrNull()
        ?: dialects.firstOrNull { dialect ->
            dialect::class.java.protectionDomain?.codeSource?.location?.path?.substringAfterLast('/')
                .orEmpty().startsWith("$artifactId-")
        }
        ?: error("Cannot find dialect '$artifactId' among ${dialects.map { it::class.qualifiedName }}")
}

private data class SourceFolder(
    override val folder: File,
    override val dependency: Boolean = false,
) : SqlDelightSourceFolder

private data class CompilationUnit(
    override val name: String = "main",
    override val sourceFolders: Set<SqlDelightSourceFolder>,
    override val outputDirectoryFile: File,
) : SqlDelightCompilationUnit {
    constructor(sourceDir: File, outputDir: File) : this(
        sourceFolders = setOf(SourceFolder(sourceDir)),
        outputDirectoryFile = outputDir,
    )
}

private class DatabaseProperties(
    override val packageName: String,
    override val className: String,
    compilationUnit: SqlDelightCompilationUnit,
    override val rootDirectory: File,
) : SqlDelightDatabaseProperties {
    override val compilationUnits: List<SqlDelightCompilationUnit> = listOf(compilationUnit)
    override val dependencies: List<SqlDelightDatabaseName> = emptyList()
    override val deriveSchemaFromMigrations: Boolean = false
    override val treatNullAsUnknownForEquality: Boolean = false
    override val generateAsync: Boolean = false
    override val expandSelectStar: Boolean = true
    override val codegenExcludedColumns: Set<String> = emptySet()
}