package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.Versions
import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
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

        fun initializeJvmTarget(project: Project): Consumer<HasJvmTarget> {
            return Consumer.forEach { target ->
                target.module.name.convention(toModuleName(project.name))
            }
        }

        fun start(project: Project, factory: Builder.() -> PlatformContribution) {
            ComponentBasePlugin.start(project) { platformContributions ->
                val builder = DefaultBuilder()
                val product = builder.factory()

                builder.applyTo(this)

                platformContributions.register(product)
                product
            }
        }

        interface Builder {
            fun jvmTargets(consumer: Consumer<HasJvmTarget>)
        }

        private class DefaultBuilder : Builder {
            private var jvmTargetsConsumer: Consumer<HasJvmTarget>? = null

            override fun jvmTargets(consumer: Consumer<HasJvmTarget>) {
                jvmTargetsConsumer = consumer
            }

            fun applyTo(builder: ComponentBasePlugin.Builder) {
                val consumer = jvmTargetsConsumer ?: throw IllegalStateException()
                builder.platformContributions(Consumer.forEachInstance<HasJvmTarget>(consumer))
            }
        }
    }

    override fun apply(target: Project) {
        with(target) {
            extensions.create("jvmModules", JvmModuleRegistry::class.java)

            componentRegistry.each<DefaultJvmLibrary> {
                initialize { library ->
                    library.targetJvmVersion.convention(Versions.libs.jvm.version)
                }
            }
            componentRegistry.each<TopLevelJvmComponent> {
                derive { component ->
                    javaVersion(project, component.targetJvmVersion)
                }
            }
            componentRegistry.each<HasGeneratedResources> {
                derive { component ->
                    deriveFromSourceSet(component.sourceSetName) { sourceSet ->
                        sourceSet.resources.srcDir(component.generatedResources)
                    }
                }
            }
            componentRegistry.each<HasJvmSourceSets> {
                derive { component ->
                    component.visitOtherSourceSets { sourceSet ->
                        val jvmTarget = extensions.getByType(KotlinJvmProjectExtension::class.java).target

                        val compilation = jvmTarget.compilations.create(sourceSet.name)
                        compilation.defaultSourceSet.kotlin.setSrcDirs(emptyList<Any>())
                        compilation.defaultSourceSet.generatedKotlin.setSrcDirs(listOf(sourceSet.srcDir))

                        val mainCompilation = jvmTarget.compilations.getByName("main")
                        compilation.defaultSourceSet.dependencies {
                            implementation(mainCompilation.output.classesDirs)
                        }

                        tasks.named("jar", Jar::class.java) {
                            it.from(compilation.output.classesDirs)
                        }
                    }
                }
            }
        }
    }
}