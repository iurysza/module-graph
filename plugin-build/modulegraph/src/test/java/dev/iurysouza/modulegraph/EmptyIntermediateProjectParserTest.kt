package dev.iurysouza.modulegraph

import dev.iurysouza.modulegraph.gradle.Module
import dev.iurysouza.modulegraph.gradle.graphparser.ProjectParser
import dev.iurysouza.modulegraph.gradle.graphparser.model.GradleProjectConfiguration
import dev.iurysouza.modulegraph.gradle.graphparser.model.ProjectPath
import dev.iurysouza.modulegraph.gradle.graphparser.projectquerier.ProjectQuerier
import dev.iurysouza.modulegraph.graph.getConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Path placeholders such as `:features` and `:features:foo` are omitted.
 * Concrete api/impl leaves stay, and subgraph input is the parser graph.
 */
internal class EmptyIntermediateProjectParserTest {
    private val theme = Theme.NEUTRAL

    @Test
    fun `api impl layout drops empty intermediate modules and keeps real edges`() {
        val actual = ProjectParser.parseProjectGraph(
            allProjectPaths = paths,
            config = getConfig(
                theme = theme,
                includeIsolatedModules = true,
                includeEmptyIntermediateModules = false,
            ),
            projectQuerier = querier,
        )

        assertEquals(
            mapOf(
                source(":app") to listOf(target(":features:foo:impl"), target(":core:util")),
                source(":features:foo:impl") to listOf(target(":features:foo:api")),
                source(":features:foo:api") to emptyList(),
                source(":core") to emptyList(),
                source(":core:util") to emptyList(),
            ),
            actual,
        )
    }

    @Test
    fun `transitive walk through a placeholder still reaches concrete modules`() {
        val throughPlaceholder = querier(
            ":app" to listOf(":features"),
            ":features" to listOf(":features:foo:impl"),
            ":features:foo" to emptyList(),
            ":features:foo:impl" to listOf(":features:foo:api"),
            ":features:foo:api" to emptyList(),
        )
        val actual = ProjectParser.parseProjectGraph(
            allProjectPaths = listOf(":app"),
            config = getConfig(
                theme = theme,
                rootModulesRegex = ":app",
                showTransitiveDependencies = true,
            ),
            projectQuerier = throughPlaceholder,
        )

        assertEquals(
            mapOf(
                source(":app") to emptyList(),
                source(":features:foo:impl") to listOf(target(":features:foo:api")),
                source(":features:foo:api") to emptyList(),
            ),
            actual,
        )
    }

    @Test
    fun `direct-only mode drops a placeholder edge without inventing a replacement`() {
        val throughPlaceholder = querier(
            ":app" to listOf(":features"),
            ":features" to listOf(":features:foo:impl"),
            ":features:foo:impl" to listOf(":features:foo:api"),
            ":features:foo:api" to emptyList(),
        )
        val actual = ProjectParser.parseProjectGraph(
            allProjectPaths = listOf(":app"),
            config = getConfig(
                theme = theme,
                rootModulesRegex = ":app",
                showTransitiveDependencies = false,
            ),
            projectQuerier = throughPlaceholder,
        )

        assertEquals(
            mapOf(source(":app") to emptyList<Module>()),
            actual,
        )
    }

    @Test
    fun `includeEmptyIntermediateModules keeps placeholder projects`() {
        val actual = ProjectParser.parseProjectGraph(
            allProjectPaths = paths,
            config = getConfig(
                theme = theme,
                includeIsolatedModules = true,
                includeEmptyIntermediateModules = true,
            ),
            projectQuerier = querier,
        )

        assertEquals(
            listOf(target(":features"), target(":features:foo"), target(":features:foo:impl"), target(":core:util")),
            actual.getValue(source(":app")),
        )
        assertEquals(emptyList<Module>(), actual.getValue(source(":features")))
        assertEquals(emptyList<Module>(), actual.getValue(source(":features:foo")))
    }

    private val paths = listOf(
        ":app",
        ":features",
        ":features:foo",
        ":features:foo:api",
        ":features:foo:impl",
        ":core",
        ":core:util",
    )

    private val querier = querier(
        ":app" to listOf(":features", ":features:foo", ":features:foo:impl", ":core:util"),
        ":features" to emptyList(),
        ":features:foo" to emptyList(),
        ":features:foo:api" to emptyList(),
        ":features:foo:impl" to listOf(":features:foo:api"),
        ":core" to emptyList(),
        ":core:util" to emptyList(),
    )

    private fun querier(vararg deps: Pair<ProjectPath, List<ProjectPath>>): ProjectQuerier {
        val byPath = deps.toMap()
        val concrete = setOf(":app", ":features:foo:api", ":features:foo:impl", ":core", ":core:util")
        return object : ProjectQuerier {
            override fun getProjectType(
                projectPath: ProjectPath,
                customModuleTypes: List<ModuleType>,
            ): ModuleType = ModuleType.Java()

            override fun getConfigurations(projectPath: ProjectPath): List<GradleProjectConfiguration> = listOf(
                GradleProjectConfiguration(
                    name = "implementation",
                    projectPaths = byPath.getValue(projectPath),
                ),
            )

            override fun isConcreteModule(projectPath: ProjectPath): Boolean = projectPath in concrete
        }
    }

    private fun source(path: String) = Module(path = path, type = ModuleType.Java())

    private fun target(path: String) = Module(
        path = path,
        configName = "implementation",
        type = ModuleType.Java(),
    )
}
