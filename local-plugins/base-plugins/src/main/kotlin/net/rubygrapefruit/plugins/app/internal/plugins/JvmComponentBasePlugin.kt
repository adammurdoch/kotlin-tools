package net.rubygrapefruit.plugins.app.internal.plugins

import com.google.devtools.ksp.gradle.KspAATask
import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.strings.capitalized
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import kotlin.math.max

@OptIn(ExperimentalKotlinGradlePluginApi::class)
class JvmComponentBasePlugin : Plugin<Project> {
    companion object {
        private fun javaVersion(project: Project, version: Provider<Int>) {
            project.run {
                plugins.withId("java") {
                    val java = extensions.getByType(JavaPluginExtension::class.java)
                    java.toolchain.languageVersion.set(version.map { JavaLanguageVersion.of(it) })
                }
            }
        }

        fun addApiConstraints(project: Project, apiConfiguration: String) {
            project.dependencies.constraints.add(apiConfiguration, "org.jetbrains:annotations") {
                it.version { it.require("16.0.3") }
                it.because("Automatic module name is not defined for earlier versions")
            }
        }

        fun parallelTests(project: Project) {
            // Run tests in parallel
            project.tasks.named("test", Test::class.java) {
                it.maxParallelForks = max(1, Runtime.getRuntime().availableProcessors() / 3)
            }
        }

        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                val baseRules = ComponentBasePlugin.applyRules(this)
                baseRules.configuredSourceSets.forEachInstance<HasGeneratedResources> { component ->
                    withSourceSet(component.sourceSetName) { sourceSet ->
                        sourceSet.resources.srcDir(component.generatedResources)
                    }
                }

                val jvmTargets = baseRules.platforms.filter<HasJvmTarget>()
                jvmTargets.forEach { target ->
                    target.module.name.convention(toModuleName(project.name))
                }

                val realizedJvmTargets = DefaultProducer<RealizedJvmTarget>()
                realizedJvmTargets.forEach { target ->
                    println("-> jvm target: ${target.target}")
                    val mainCompilation = target.kotlin.compilations.getByName("main")
                    baseRules.incomingRealizedCompilations.register(RealizedCompilation(mainCompilation, target.target, "kspKotlin${target.kotlin.targetName.capitalized()}"))
                    if (target.target is HasJvmSourceSets) {
                        builder.project.afterEvaluate {
                            target.target.visitOtherSourceSets { sourceSet ->
                                println("-> define source set $sourceSet")
                                val compilation = target.kotlin.compilations.create(sourceSet.name)
                                compilation.defaultSourceSet.kotlin.setSrcDirs(emptyList<Any>())
                                compilation.defaultSourceSet.generatedKotlin.setSrcDirs(listOf(sourceSet.srcDir))

                                val mainCompilation = target.kotlin.compilations.getByName("main")
                                compilation.defaultSourceSet.dependencies {
                                    implementation(mainCompilation.output.classesDirs)
                                }

                                builder.project.tasks.named("jar", Jar::class.java) {
                                    it.from(compilation.output.classesDirs)
                                }

                                val realizedCompilation = RealizedCompilation(
                                    compilation,
                                    target.target,
                                    "ksp${sourceSet.name.capitalized()}Kotlin${target.kotlin.targetName.capitalized()}"
                                )

                                val config = project.configurations.create("ksp${sourceSet.name.capitalized()}${target.kotlin.targetName.capitalized()}Incoming")
                                config.extendsFrom(builder.project.configurations.getByName(target.target.kspConfigurationName))

                                builder.project.afterEvaluate {
                                    val kspTask = project.tasks.named(realizedCompilation.kspTaskName, KspAATask::class.java)
                                    kspTask.configure { task ->
                                        task.dependsOn(sourceSet.srcDir)
                                        task.kspConfig.sourceRoots.from(sourceSet.srcDir)
                                        task.kspConfig.processorClasspath.from(config)
                                    }
                                }

                                baseRules.incomingRealizedCompilations.register(realizedCompilation)
                            }
                        }
                    }
                }
                DefaultRules(jvmTargets, realizedJvmTargets)
            }
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.() -> HasJvmTarget) {
            ComponentBasePlugin.start(project) { platformContributions ->
                val product = factory()
                platformContributions.register(product)
                product
            }
        }

        interface Rules {
            val jvmTargets: Producer<HasJvmTarget>

            val realizedTargets: Consumer<RealizedJvmTarget>
        }

        private class DefaultRules(override val jvmTargets: Producer<HasJvmTarget>, override val realizedTargets: Consumer<RealizedJvmTarget>) : Rules
    }

    override fun apply(target: Project) {
        with(target) {
            extensions.create("jvmModules", JvmModuleRegistry::class.java)

            componentRegistry.each<TopLevelJvmComponent> {
                derive { component ->
                    javaVersion(project, component.targetJvmVersion)
                }
            }
        }
    }
}