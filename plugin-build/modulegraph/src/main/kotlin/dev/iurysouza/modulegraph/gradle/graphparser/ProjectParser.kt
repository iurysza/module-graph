package dev.iurysouza.modulegraph.gradle.graphparser

import dev.iurysouza.modulegraph.ModuleType
import dev.iurysouza.modulegraph.Theme
import dev.iurysouza.modulegraph.gradle.Module
import dev.iurysouza.modulegraph.gradle.RegexMatcher
import dev.iurysouza.modulegraph.gradle.graphparser.model.GradleProjectConfiguration
import dev.iurysouza.modulegraph.gradle.graphparser.model.ProjectPath
import dev.iurysouza.modulegraph.gradle.graphparser.projectquerier.ProjectQuerier
import dev.iurysouza.modulegraph.gradle.matches
import dev.iurysouza.modulegraph.model.GraphConfig
import dev.iurysouza.modulegraph.model.alias.ProjectGraph

internal object ProjectParser {
    internal fun parseProjectGraph(
        allProjectPaths: List<ProjectPath>,
        config: GraphConfig,
        projectQuerier: ProjectQuerier,
    ): ProjectGraph {
        val configExclusionPattern = config.excludedConfigurationsRegex?.let { RegexMatcher(it) }
        val moduleExclusionPattern = config.excludedModulesRegex?.let { RegexMatcher(it) }
        val rootModuleInclusionPattern = config.rootModulesRegex?.let { RegexMatcher(it) }

        val theme = config.theme
        val customModuleTypes = when (theme) {
            is Theme.BASE -> theme.moduleTypes
            else -> emptyList()
        }

        val rootModules = if (rootModuleInclusionPattern == null) {
            allProjectPaths
        } else {
            allProjectPaths.filter { rootModuleInclusionPattern.matches(it) }
        }
        val strictModePrefix = "Graph generation failed in strict mode.\n\n"
        val strictModeSuffix = """
            |Current configuration:
            |$config
            |If you intend to generate a graph without root module restrictions, disable strict mode by setting 'strictMode = false' in your moduleGraphConfig.
        """.trimMargin()

        val commonMessage = """
            |No modules were found matching the 'rootModulesRegex' configuration.
            |In strict mode, at least one root module must be found to generate a graph.
            |Please check your 'rootModulesRegex' configuration in your build file.
        """.trimMargin()

        val errorMsg = if (config.strictMode) {
            strictModePrefix + commonMessage + strictModeSuffix
        } else {
            commonMessage
        }

        if (config.strictMode) {
            require(rootModules.isNotEmpty()) { "\n$errorMsg" }
        } else if (rootModules.isEmpty()) {
            println("\n$errorMsg")
        }
        return parseFromRoots(
            rootModulePaths = rootModules,
            customModuleTypes = customModuleTypes,
            configExclusionPattern = configExclusionPattern,
            moduleExclusionPattern = moduleExclusionPattern,
            projectQuerier = projectQuerier,
            showTransitiveDependencies = config.showTransitiveDependencies,
            includeEmptyIntermediateModules = config.includeEmptyIntermediateModules,
        )
    }

    /** @return the modules which are direct dependencies */
    private fun GradleProjectConfiguration.getDirectDependencies(
        configExclusionPattern: RegexMatcher?,
        moduleExclusionPattern: RegexMatcher?,
    ): List<String> = if (configExclusionPattern.matches(name)) {
        emptyList()
    } else {
        projectPaths.filterNot { moduleExclusionPattern.matches(it) }
    }

    /**
     * To handle root modules we need to parse the dependency tree recursively,
     * starting at the root module nodes.
     * This ensures we include all modules reachable from the root and isolated modules.
     *
     * It can happen that projects have circular dependencies.
     * Gradle will refuse to build such a project, but we can still render it in a graph -
     * in fact, such a graph can be useful to catch circular dependencies.
     * We need to handle these cases to avoid infinite recursion.
     */
    private fun parseFromRoots(
        rootModulePaths: List<ProjectPath>,
        customModuleTypes: List<ModuleType>,
        configExclusionPattern: RegexMatcher?,
        moduleExclusionPattern: RegexMatcher?,
        projectQuerier: ProjectQuerier,
        showTransitiveDependencies: Boolean,
        includeEmptyIntermediateModules: Boolean,
    ): ProjectGraph {
        val projectGraph = hashMapOf<Module, List<Module>>()
        val projectPathsParsed = hashSetOf<ProjectPath>()

        fun includeProject(path: ProjectPath): Boolean = includeEmptyIntermediateModules ||
            projectQuerier.isConcreteModule(path)

        fun parseModuleDeps(sourceProjectPath: ProjectPath) {
            // Don't parse projects more than once -
            // it's a waste of time, and it might lead to infinite recursion
            if (sourceProjectPath in projectPathsParsed) return
            projectPathsParsed.add(sourceProjectPath)

            val sourceIsModule = includeProject(sourceProjectPath)

            // Ensure the source module is present in the graph even if it has no dependencies
            // Skip the Gradle root project path ":" to avoid rendering a stray colon node.
            // Path placeholders (no build script and no applied plugin) are omitted unless
            // includeEmptyIntermediateModules is set. Their dependencies are still walked.
            if (
                sourceIsModule &&
                moduleExclusionPattern.matches(sourceProjectPath).not() &&
                sourceProjectPath != ":"
            ) {
                val sourceModule = Module(
                    path = sourceProjectPath,
                    type = projectQuerier.getProjectType(sourceProjectPath, customModuleTypes),
                )
                projectGraph.putIfAbsent(sourceModule, emptyList())
            }

            projectQuerier.getConfigurations(sourceProjectPath).forEach { config ->
                val deps = config.getDirectDependencies(
                    configExclusionPattern = configExclusionPattern,
                    moduleExclusionPattern = moduleExclusionPattern,
                )
                deps.forEach { targetProject ->
                    if (sourceIsModule && includeProject(targetProject)) {
                        registerDependency(
                            sourceProjectPath = sourceProjectPath,
                            targetProjectPath = targetProject,
                            projectGraph = projectGraph,
                            configName = config.name,
                            customModuleTypes = customModuleTypes,
                            projectQuerier = projectQuerier,
                        )
                    }
                    if (showTransitiveDependencies) {
                        parseModuleDeps(targetProject)
                    }
                }
            }
        }

        rootModulePaths.forEach { rootModule ->
            parseModuleDeps(rootModule)
        }
        return projectGraph
    }

    /** Registers the dependency from [sourceProjectPath] to [targetProjectPath] in [projectGraph] */
    private fun registerDependency(
        sourceProjectPath: ProjectPath,
        targetProjectPath: ProjectPath,
        projectGraph: MutableMap<Module, List<Module>>,
        configName: String,
        customModuleTypes: List<ModuleType>,
        projectQuerier: ProjectQuerier,
    ) {
        val sourceModule = Module(
            path = sourceProjectPath,
            type = projectQuerier.getProjectType(sourceProjectPath, customModuleTypes),
        )
        projectGraph[sourceModule] = projectGraph.getOrDefault(sourceModule, emptyList())
            .plus(
                Module(
                    path = targetProjectPath,
                    configName = configName,
                    type = projectQuerier.getProjectType(targetProjectPath, customModuleTypes),
                ),
            )
    }
}
