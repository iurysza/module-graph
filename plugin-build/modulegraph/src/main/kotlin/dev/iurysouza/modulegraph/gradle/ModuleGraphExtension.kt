package dev.iurysouza.modulegraph.gradle

import dev.iurysouza.modulegraph.LinkText
import dev.iurysouza.modulegraph.Orientation
import dev.iurysouza.modulegraph.Theme
import dev.iurysouza.modulegraph.model.GraphConfig
import javax.inject.Inject
import org.gradle.api.Project
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property

/**
 * The ModuleGraphExtension is used for configuring the module graph generation in a project.
 *
 * There are 2 ways to specify the config for a graph:
 * - The primary graph, where the config is applied directly to the properties in this extension.
 *   This is needed for convenience when only a single graph is needed,
 *   and for backwards compatibility.
 *
 * - Additional graphs, stored in [graphConfigs].
 *   Consumers can add a [graph] block for every graph required,
 *   which will add a config to [graphConfigs].
 *   There is no limit on how many additional graphs can be added.
 *   It is possible to use this plugin without setting up the primary graph -
 *   all configs can be set up as Additional graphs.
 */
open class ModuleGraphExtension @Inject constructor(project: Project) {

    private val objects = project.objects

    /**
     * The mermaid theme to be used for the generated graph.
     * This is an optional input. Defaults to [Theme.NEUTRAL].
     */
    val theme: Property<Theme> = objects.property(Theme::class.java)

    /**
     * The orientation of the flowchart in the generated graph.
     * This is an optional input. Defaults to [Orientation.LEFT_TO_RIGHT].
     */
    val orientation: Property<Orientation> = objects.property(Orientation::class.java)

    /**
     * The Pattern (Regex) to match nodes in the graph (project names) that should be highlighted and focused.
     * The graph will only show nodes that either point to the matched nodes or originate from them.
     *
     * The Value needs to be a string in regex format.
     */
    val focusedModulesRegex: Property<String> = objects.property(String::class.java)

    /**
     * The path of the readme file where the graph will be appended.
     * This is an optional input. Defaults to "README.md".
     */
    val readmePath: Property<String> = objects.property(String::class.java)

    /**
     * The heading under which the graph will be appended in the readme file.
     * This is an optional input. Defaults to "Module Graph".
     */
    val heading: Property<String> = objects.property(String::class.java)

    /**
     * Whether to add information as text on links in the graph.
     * This is an optional input. Defaults to [LinkText.NONE].
     */
    val linkText: Property<LinkText> = objects.property(LinkText::class.java)

    /**
     * Whether to use custom styling for module nodes based on the plugin type.
     */
    val setStyleByModuleType: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * A Regex to match configurations that should be ignored.
     */
    val excludedConfigurationsRegex: Property<String> = objects.property(String::class.java)

    /**
     * A Regex to match modules that should be excluded from the graph.
     */
    val excludedModulesRegex: Property<String> = objects.property(String::class.java)

    /**
     * A Regex to match modules that should be used as root modules.
     * If this value is supplied,
     * the generated graph will only include dependencies (direct and transitive) of root modules.
     */
    val rootModulesRegex: Property<String> = objects.property(String::class.java)

    /**
     * Whether to show the full path of the module in the graph.
     * Use this if you have modules with the same name in different folders.
     * Note: when using this option, the graph generated won't use the subgraph feature mermaid provides.
     */
    val showFullPath: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * Whether to fail the task if no modules are found matching the specified criteria
     * (e.g., focusedModulesRegex, rootModulesRegex or single module project).
     * If set to `false`, the task will no-op if no modules are found.
     * Defaults to `false`.
     */
    val strictMode: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * Whether to enable nested subgraphs in the generated graph.
     * When enabled, modules will be grouped into subgraphs based on their path structure.
     * For example, modules under ":libs:feature1" and ":libs:feature2" will be nested under a ":libs" subgraph.
     * Note: This option is ignored if [showFullPath] is true.
     */
    val nestingEnabled: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * Whether to include modules that have no dependencies and no dependants.
     * Disabled by default.
     */
    val includeIsolatedModules: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * Whether to include path-placeholder projects Gradle creates for intermediate folders.
     *
     * Folders with no build script and no applied plugin are omitted by default. They still
     * group nested and flat subgraphs. Set this to `true` to draw them as modules.
     */
    val includeEmptyIntermediateModules: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * Whether to follow transitive project dependencies when building the graph.
     * Defaults to `true` (full dependency closure). Set to `false` to show only
     * direct dependencies of root modules — useful for large multi-module projects.
     */
    val showTransitiveDependencies: Property<Boolean> = objects.property(Boolean::class.java)

    /**
     * A list of additional graph configs to generate graphs for.
     */
    val graphConfigs: ListProperty<GraphConfig> =
        objects.listProperty(GraphConfig::class.java)

    /**
     * Creates a new [GraphConfig] based on the configuration block,
     * and adds it to [graphConfigs].
     * This function provides a DSL for adding graphs.
     * The parameters of this function are the required parameters for every graph,
     * and in the [setupConfig] block optional parameters can be set up.
     */
    fun graph(
        readmePath: String,
        heading: String,
        setupConfig: GraphConfig.Builder.() -> Unit = {},
    ) {
        val configBuilder = GraphConfig.Builder(readmePath, heading)
        configBuilder.setupConfig()
        val newConfig = configBuilder.build()
        val existingList = graphConfigs.get()
        val newList = existingList + newConfig
        graphConfigs.set(newList)
    }
}
