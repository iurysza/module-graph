package dev.iurysouza.modulegraph.gradle

import dev.iurysouza.modulegraph.snapshotAppliedPluginIds
import java.io.File
import org.gradle.api.Project

/**
 * Plugin ids Gradle applies to every project, including folders that only exist so a nested
 * project path can be addressed.
 *
 * `org.gradle.help-tasks` contributes `help`, `tasks`, and `projects`.
 */
private val gradleBuiltinPluginIds = setOf(
    "org.gradle.help-tasks",
)

/**
 * A project is a real module when it has a build script of its own, or a plugin applied to it.
 *
 * `include(":features:foo:api")` also creates `:features` and `:features:foo`. Those path
 * placeholders have no build script and no plugin of their own. The built-in help-tasks plugin
 * is ignored so it does not make every folder look applied.
 */
internal fun Project.isConcreteModule(): Boolean = hasOwnBuildScript() || hasUserAppliedPlugin()

internal fun Project.hasOwnBuildScript(): Boolean {
    val scripts = listOf(
        buildFile,
        projectDir.resolve("build.gradle"),
        projectDir.resolve("build.gradle.kts"),
    )
    return scripts.any(File::isFile)
}

private fun Project.hasUserAppliedPlugin(): Boolean = snapshotAppliedPluginIds().any { it !in gradleBuiltinPluginIds }
