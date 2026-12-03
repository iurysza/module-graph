package dev.iurysouza.modulegraph.gradle

import dev.iurysouza.modulegraph.*
import dev.iurysouza.modulegraph.gradle.graphparser.ProjectParser
import dev.iurysouza.modulegraph.gradle.graphparser.projectquerier.SnapshotProjectQuerier
import dev.iurysouza.modulegraph.model.GraphConfig
import dev.iurysouza.modulegraph.model.GraphParseResult
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.logging.LogLevel
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFiles
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.work.DisableCachingByDefault

/**
 * The gradle task for this plugin,
 * which holds all the configuration data that needs to be provided for the work to happen.
 *
 * All the properties defined in this task need to be Serializable -
 * this is a requirement for the Gradle Configuration Cache to work.
 */
@DisableCachingByDefault(
    because = "Reads a build-wide registry that is not a task input, so the build cache cannot key the readme output.",
)
abstract class CreateModuleGraphTask : DefaultTask() {

    @get:Input
    @get:Option(option = "readmePath", description = "The readme file path, for the primary graph")
    @get:Optional
    abstract val readmePath: Property<String>

    @get:Input
    @get:Option(
        option = "heading",
        description = "The heading where the graph will be appended, for the primary graph",
    )
    @get:Optional
    abstract val heading: Property<String>

    @get:Input
    @get:Option(option = "theme", description = "The mermaid theme")
    @get:Optional
    abstract val theme: Property<Theme>

    @get:Input
    @get:Option(
        option = "focusedModulesRegex",
        description = "A Regex to match modules that should be focused.",
    )
    @get:Optional
    abstract val focusedModulesRegex: Property<String>

    @get:Input
    @get:Option(option = "orientation", description = "The flowchart orientation")
    @get:Optional
    abstract val orientation: Property<Orientation>

    @get:Input
    @get:Option(option = "showFullPath", description = "Whether to show the modules full path")
    @get:Optional
    abstract val showFullPath: Property<Boolean>

    @get:Input
    @get:Option(
        option = "linkText",
        description = "Whether to add information as text on links in graph",
    )
    @get:Optional
    abstract val linkText: Property<LinkText>

    @get:Input
    @get:Option(
        option = "excludedConfigurationsRegex",
        description = "A Regex to match configurations that should removed",
    )
    @get:Optional
    abstract val excludedConfigurationsRegex: Property<String>

    @get:Input
    @get:Option(
        option = "excludedModulesRegex",
        description = "A Regex to match modules that should removed",
    )
    @get:Optional
    abstract val excludedModulesRegex: Property<String>

    @get:Input
    @get:Option(option = "rootModulesRegex", description = "A Regex to match root modules")
    @get:Optional
    abstract val rootModulesRegex: Property<String>

    @get:Input
    @get:Option(
        option = "graphConfigs",
        description = "A list of configs, each of which will generate a separate graph",
    )
    @get:Optional
    abstract val graphConfigs: ListProperty<GraphConfig>

    @get:Input
    @get:Option(
        option = "setStyleByModuleType",
        description = "Whether to customize the module by the plugin type",
    )
    @get:Optional
    abstract val setStyleByModuleType: Property<Boolean>

    @get:Input
    @get:Option(
        option = "nestingEnabled",
        description = "Whether to enable nested subgraphs in the generated graph",
    )
    @get:Optional
    abstract val nestingEnabled: Property<Boolean>

    @get:Input
    @get:Option(
        option = "includeIsolatedModules",
        description = "Whether to render modules with no dependencies or dependants",
    )
    @get:Optional
    abstract val includeIsolatedModules: Property<Boolean>

    @get:Input
    @get:Option(
        option = "includeEmptyIntermediateModules",
        description = "Whether to render intermediate folders that have no build script and no applied plugin",
    )
    @get:Optional
    abstract val includeEmptyIntermediateModules: Property<Boolean>

    @get:Input
    @get:Option(
        option = "showTransitiveDependencies",
        description = "Whether to include transitive project dependencies in the graph",
    )
    @get:Optional
    abstract val showTransitiveDependencies: Property<Boolean>

    /** All graph configs (primary + additional) resolved at configuration time. */
    @get:Input
    internal abstract val graphConfigsResolved: ListProperty<GraphConfig>

    /**
     * Registry of every project's contributed
     * [dev.iurysouza.modulegraph.gradle.graphparser.model.ProjectInfo], read at execution time.
     */
    @Suppress("UnstableApiUsage")
    @get:ServiceReference(ModuleGraphRegistry.NAME)
    internal abstract val registry: Property<ModuleGraphRegistry>

    /**
     * Base directory used to resolve each graph config's relative [GraphConfig.readmePath].
     * Not an output — marking it as one made Gradle treat the whole project tree as owned by
     * this task and fail overlapping-output validation when run alongside other tasks.
     */
    @get:Internal
    @get:Option(option = "projectDirectory", description = "The root project directory")
    internal abstract val projectDirectory: DirectoryProperty

    /** The readme files written by this task (one per resolved graph config). */
    @get:OutputFiles
    internal abstract val outputFiles: ConfigurableFileCollection

    @get:Input
    @get:Option(
        option = "strictMode",
        description = "Whether to fail the task if no modules are found matching the specified criteria",
    )
    @get:Optional
    abstract val strictMode: Property<Boolean>

    init {
        group = "Reporting"
        description = "Creates a mermaid dependency graph for the project"
    }

    @TaskAction
    fun execute() {
        runCatching {
            val configs = graphConfigsResolved.get()
            val snapshot = registry.get().snapshot()
            val allProjectPaths = snapshot.keys.toList()
            val projectQuerier = SnapshotProjectQuerier(snapshot)

            val results = configs.map { config ->
                val projectGraph = ProjectParser.parseProjectGraph(
                    allProjectPaths = allProjectPaths,
                    config = config,
                    projectQuerier = projectQuerier,
                )
                GraphParseResult(projectGraph, config)
            }

            results.forEach { result ->
                val config = result.config
                val mermaidGraph = Mermaid.generateGraph(result)

                val root = projectDirectory.orNull ?: error("projectDirectory is not set")
                val readmeFile = root.file(config.readmePath)

                ReadmeWriter.appendOrOverwriteGraph(
                    mermaidGraph = mermaidGraph,
                    readMeSection = config.heading,
                    readmeFile = readmeFile.asFile,
                    logger = logger,
                )
            }
        }.onFailure {
            logger.log(LogLevel.ERROR, it.message, it)
            throw it
        }
    }
}
