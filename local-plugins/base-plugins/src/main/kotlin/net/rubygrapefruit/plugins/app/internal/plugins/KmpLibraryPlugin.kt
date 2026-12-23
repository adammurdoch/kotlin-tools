package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.MultiPlatformLibrary
import net.rubygrapefruit.plugins.app.internal.DefaultMultiPlatformLibrary
import net.rubygrapefruit.plugins.app.internal.JvmModuleRegistry
import net.rubygrapefruit.plugins.app.internal.RealizedJvmTarget
import net.rubygrapefruit.plugins.app.internal.forEachInstance
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import kotlin.math.max

@Suppress("unused")
class KmpLibraryPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply(MultiPlatformComponentBasePlugin::class.java)

            MultiPlatformComponentBasePlugin.start(project) { platformContributions ->
                val baseRules = ComponentBasePlugin.applyRules(this)
                MultiPlatformComponentBasePlugin.applyRules(this)
                JvmLibraryBasePlugin.applyRules(this)

                baseRules.realizedTargets.forEachInstance<RealizedJvmTarget> { target ->
                    JvmComponentBasePlugin.addApiConstraints(project, "commonMainApi")

                    val jvmTarget = target.kotlin as KotlinJvmTarget
                    val apiConfig = configurations.getByName("jvmCompileClasspath")
                    val runtimeClasspath = configurations.getByName("jvmRuntimeClasspath")

                    val apiClasspath = configurations.create("apiClasspath")
                    apiClasspath.extendsFrom(apiConfig)

                    val compilation = jvmTarget.compilations.first()

                    val classesDir = files(compilation.compileTaskProvider.flatMap { (it as KotlinJvmCompile).destinationDirectory })

                    val moduleInfoCp = extensions.getByType(JvmModuleRegistry::class.java)
                        .inspectClassPathsFor(target.target.module, classesDir, apiClasspath, runtimeClasspath)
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

                extensions.create(
                    MultiPlatformLibrary::class.java,
                    "library",
                    DefaultMultiPlatformLibrary::class.java,
                    objects,
                    platformContributions,
                ) as DefaultMultiPlatformLibrary
            }
        }
    }
}