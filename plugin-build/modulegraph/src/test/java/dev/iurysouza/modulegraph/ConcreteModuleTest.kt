package dev.iurysouza.modulegraph

import dev.iurysouza.modulegraph.gradle.hasOwnBuildScript
import dev.iurysouza.modulegraph.gradle.isConcreteModule
import dev.iurysouza.modulegraph.snapshotAppliedPluginIds
import java.io.File
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/** Build-script and applied-plugin checks that decide which projects are modules. */
class ConcreteModuleTest {
    @TempDir
    lateinit var projectDir: File

    @Test
    fun `folder with no build script and no applied plugin is not a module`() {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()

        assertFalse(project.hasOwnBuildScript())
        assertFalse(
            project.isConcreteModule(),
            "plugins=${project.snapshotAppliedPluginIds()}",
        )
    }

    @Test
    fun `build gradle kts makes the project a module`() {
        File(projectDir, "build.gradle.kts").writeText("// leaf module\n")
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()

        assertTrue(project.hasOwnBuildScript())
        assertTrue(project.isConcreteModule())
    }

    @Test
    fun `plugin applied without a build script makes the project a module`() {
        val project = ProjectBuilder.builder().withProjectDir(projectDir).build()
        project.pluginManager.apply("java")

        assertFalse(project.hasOwnBuildScript())
        assertTrue(project.isConcreteModule())
    }
}
