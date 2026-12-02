package dev.iurysouza.modulegraph

import java.io.File
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * api/impl layout where `:features` and `:features:foo` exist only as path segments.
 * `:core` has its own build script and must stay.
 */
@Suppress("LongMethod")
class EmptyIntermediateModuleFunctionalTest {
    @TempDir
    lateinit var testProjectDir: File
    private lateinit var settingsFile: File
    private lateinit var readmeFile: File

    @BeforeEach
    fun setup() {
        settingsFile = File(testProjectDir, "settings.gradle.kts")
        readmeFile = File(testProjectDir, "README.md")
    }

    @Test
    fun `empty intermediate modules are omitted and path grouping stays`() {
        writeApiImplBuild(includeEmptyIntermediateModules = null)
        readmeFile.writeText("### Dependency Diagram")

        GradleRunner.create()
            .withProjectDir(testProjectDir)
            .withArguments("createModuleGraph")
            .withPluginClasspath()
            .build()

        val content = readmeFile.readText()
        assertTrue(content.contains(":app --> :features:foo:impl"), content)
        assertTrue(content.contains(":features:foo:impl --> :features:foo:api"), content)
        assertTrue(content.contains(":app --> :core:util"), content)
        assertTrue(content.contains(":core[\"core\"]"), content)
        assertTrue(content.contains("subgraph :features"), content)
        assertTrue(content.contains("subgraph :foo"), content)
        assertFalse(edge(content, ":app", ":features"), content)
        assertFalse(edge(content, ":app", ":features:foo"), content)
        assertFalse(content.contains(":features[\"features\"]"), content)
        assertFalse(content.contains(":features:foo[\"foo\"]"), content)
    }

    @Test
    fun `includeEmptyIntermediateModules true restores placeholder nodes and edges`() {
        writeApiImplBuild(includeEmptyIntermediateModules = true)
        readmeFile.writeText("### Dependency Diagram")

        GradleRunner.create()
            .withProjectDir(testProjectDir)
            .withArguments("createModuleGraph")
            .withPluginClasspath()
            .build()

        val content = readmeFile.readText()
        assertTrue(edge(content, ":app", ":features"), content)
        assertTrue(edge(content, ":app", ":features:foo"), content)
        assertTrue(content.contains(":features[\"features\"]"), content)
        assertTrue(content.contains(":features:foo[\"foo\"]"), content)
        assertTrue(content.contains("subgraph :foo"), content)
    }

    @Test
    fun `project with a plugin applied and no build script stays in the graph`() {
        settingsFile.writeText(
            """
                plugins { id("$MODULEGRAPH_PACKAGE.settings") }
                rootProject.name = "applied"
                include(":app")
                include(":configured:leaf")
            """.trimIndent(),
        )
        File(testProjectDir, "build.gradle.kts").writeText(
            """
                moduleGraphConfig {
                    heading.set("### Dependency Diagram")
                    readmePath.set("${readmeFilePath()}")
                    includeIsolatedModules.set(true)
                    showFullPath.set(true)
                }
                project(":configured") {
                    apply(plugin = "java")
                }
            """.trimIndent(),
        )
        writeJavaModule("app", listOf(":configured:leaf"))
        writeJavaModule("configured/leaf", emptyList())
        File(testProjectDir, "configured").mkdirs()
        readmeFile.writeText("### Dependency Diagram")

        GradleRunner.create()
            .withProjectDir(testProjectDir)
            .withArguments("createModuleGraph")
            .withPluginClasspath()
            .build()

        val content = readmeFile.readText()
        assertTrue(content.contains(":configured[\":configured\"]"), content)
        assertTrue(content.contains(":app --> :configured:leaf"), content)
    }

    private fun writeApiImplBuild(includeEmptyIntermediateModules: Boolean?) {
        settingsFile.writeText(
            """
                plugins { id("$MODULEGRAPH_PACKAGE.settings") }
                rootProject.name = "api-impl"
                include(":app")
                include(":core:util")
                include(":features:foo:api")
                include(":features:foo:impl")
            """.trimIndent(),
        )
        val placeholderFlag = includeEmptyIntermediateModules?.let {
            "includeEmptyIntermediateModules.set($it)"
        }.orEmpty()
        File(testProjectDir, "build.gradle.kts").writeText(
            """
                moduleGraphConfig {
                    heading.set("### Dependency Diagram")
                    readmePath.set("${readmeFilePath()}")
                    nestingEnabled.set(true)
                    includeIsolatedModules.set(true)
                    $placeholderFlag
                }
            """.trimIndent(),
        )
        writeJavaModule(
            path = "app",
            projectDeps = listOf(":features", ":features:foo", ":features:foo:impl", ":core:util"),
        )
        writeJavaModule("core", emptyList())
        writeJavaModule("core/util", emptyList())
        writeJavaModule("features/foo/api", emptyList())
        writeJavaModule("features/foo/impl", listOf(":features:foo:api"))
        File(testProjectDir, "features/foo").mkdirs()
    }

    private fun writeJavaModule(path: String, projectDeps: List<String>) {
        val deps = projectDeps.joinToString("\n") {
            "        implementation(project(\"$it\"))"
        }
        File(testProjectDir, "$path/build.gradle.kts").apply {
            parentFile.mkdirs()
            writeText(
                """
                    plugins { java }
                    dependencies {
                $deps
                    }
                """.trimIndent(),
            )
        }
    }

    private fun edge(text: String, from: String, to: String) = text.lines().any { it.trim() == "$from --> $to" }

    private fun readmeFilePath() = readmeFile.absolutePath.replace("\\", "\\\\")
}
