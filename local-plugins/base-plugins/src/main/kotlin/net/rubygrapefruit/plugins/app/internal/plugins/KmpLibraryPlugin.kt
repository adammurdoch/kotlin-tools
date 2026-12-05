package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.MultiPlatformLibrary
import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import kotlin.math.max

@Suppress("unused")
class KmpLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.multiplatform")
            plugins.apply(ComponentBasePlugin::class.java)
            plugins.apply(LibraryBasePlugin::class.java)
            plugins.apply(MultiPlatformComponentBasePlugin::class.java)
            plugins.apply(JvmComponentBasePlugin::class.java)

            JvmComponentBasePlugin.addApiConstraints(project, "commonMainApi")

            componentRegistry.each<DefaultJvmLibrary> {
                derive { component ->
                    val jvmTarget = target.kotlin.jvm()
                    val apiConfig = configurations.getByName("jvmCompileClasspath")
                    val runtimeClasspath = configurations.getByName("jvmRuntimeClasspath")

                    val apiClasspath = configurations.create("apiClasspath")
                    apiClasspath.extendsFrom(apiConfig)

                    val compilation = jvmTarget.compilations.first()

                    val classesDir = files(compilation.compileTaskProvider.flatMap { (it as KotlinJvmCompile).destinationDirectory })

                    val moduleInfoCp = extensions.getByType(JvmModuleRegistry::class.java)
                        .inspectClassPathsFor(component.module, classesDir, apiClasspath, runtimeClasspath)
                        .moduleInfoClasspath

                    tasks.named(jvmTarget.artifactsTaskName, Jar::class.java) { task ->
                        task.from(moduleInfoCp)
                    }

                    jvmTarget.testRuns.configureEach { testRun ->
                        // Run tests in parallel
                        testRun.executionTask.configure { jvmTest ->
                            jvmTest.maxParallelForks = max(1, Runtime.getRuntime().availableProcessors() / 3)
                        }
                    }
                }
            }

            MultiPlatformComponentBasePlugin.start(project) { platformContributions ->
                MultiPlatformComponentBasePlugin.run { applyRules() }
                JvmLibraryBasePlugin.run { applyRules() }
                extensions.create(
                    MultiPlatformLibrary::class.java,
                    "library",
                    DefaultMultiPlatformLibrary::class.java,
                    multiplatformComponents,
                    objects,
                    platformContributions,
                ) as DefaultMultiPlatformLibrary
            }
        }
    }
}