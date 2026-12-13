package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.Consumer
import net.rubygrapefruit.plugins.app.internal.HasEmbeddedJvm
import net.rubygrapefruit.plugins.app.internal.MutableJvmApplication
import net.rubygrapefruit.plugins.app.internal.tasks.EmbeddedJvmLauncher
import org.gradle.api.Project
import org.gradle.api.tasks.TaskProvider
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import kotlin.io.path.pathString

internal class EmbeddedJvmDist(val app: MutableJvmApplication, val project: Project) : Consumer<HasEmbeddedJvm> {
    private var embeddedJvmTask: TaskProvider<EmbeddedJvmLauncher>? = null

    override fun register(value: HasEmbeddedJvm) {
        val jvmImage = embeddedJvmTask().flatMap { task -> task.imageDirectory }
        value.withImage {
            includeDir("jvm", jvmImage)
        }
        value.javaLauncherPath.set("jvm/bin/java")
    }

    private fun embeddedJvmTask(): TaskProvider<EmbeddedJvmLauncher> {
        if (embeddedJvmTask == null) {
            embeddedJvmTask = project.tasks.register("embeddedJvm", EmbeddedJvmLauncher::class.java) { t ->
                t.imageDirectory.set(project.layout.buildDirectory.dir("embedded-jvm"))
                t.module.set(app.module.name)
                t.modulePath.from(app.runtimeModulePath)
                val toolchainService = project.extensions.getByType(JavaToolchainService::class.java)
                val launcher = toolchainService.launcherFor { spec ->
                    spec.languageVersion.set(app.targetJvmVersion.map { JavaLanguageVersion.of(it) })
                }
                t.jlinkPath.set(launcher.map { it.executablePath.asFile.toPath().parent.resolve("jlink").pathString })
            }
        }
        return embeddedJvmTask!!
    }
}