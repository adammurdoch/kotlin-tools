package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.ComponentRegistry
import net.rubygrapefruit.plugins.app.internal.plugins.ComponentBasePlugin.Builder
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

@OptIn(ExperimentalKotlinGradlePluginApi::class)
class ComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            extensions.create("componentRegistry", ComponentRegistry::class.java)
        }
    }

    companion object {
        fun applyRules(builder: Builder): Rules {
            return builder.apply {
                val configuredSourceSets = BufferingProducer<HasDependencies>()
                platforms.forEachInstance<HasMainSource> { platform ->
                    configuredSourceSets.register(platform.main)
                }
                platforms.forEachInstance<HasTests> { platform ->
                    configuredSourceSets.register(platform.test)
                }

                configuredSourceSets.forEach { component ->
                    withSourceSet(component.sourceSetName) { sourceSet ->
                        sourceSet.dependencies {
                            component.dependencies.applyTo(this)
                        }
                    }
                }
                configuredSourceSets.forEachInstance<HasGeneratedSource> { component ->
                    withSourceSet(component.sourceSetName) { sourceSet ->
                        sourceSet.generatedKotlin.srcDirs(component.generatedSource)
                    }
                }
                project.afterEvaluate {
                    println("-> after evaluate")
                    configuredSourceSets.forward()
                }

                val realizedCompilations = DefaultProducer<RealizedCompilation>()

                DefaultRules(platforms, configuredSourceSets, realizedTargets, realizedCompilations)
            }
        }

        /**
         * Factory should create the main model object for the given project.
         * The model object should push [HasPlatformTarget] instances to the given consumer as they become available.
         */
        fun start(project: Project, factory: Builder.(Consumer<HasPlatformTarget>, Consumer<RealizedTarget>) -> Any) {
            val componentRegistry = project.componentRegistry

            // Use a buffering producer, as creating the model object may produce platform targets
            // Wait until after the model object is registered before forwarding platform targets
            val platformTargets = BufferingProducer<HasPlatformTarget>()
            platformTargets.forEach { value ->
                componentRegistry.registerNestedIfNotAlready(value)
            }
            val realizedTargets = BufferingProducer<RealizedTarget>()
            realizedTargets.forEach {
                println("-> realized target: $it")
            }

            val builder = DefaultBuilder(project, componentRegistry, platformTargets, realizedTargets)
            val product = builder.factory(platformTargets, realizedTargets)

            componentRegistry.register(product)

            platformTargets.forward()
            realizedTargets.forward()
        }
    }

    interface Rules {
        val platforms: Producer<HasPlatformTarget>

        val configuredSourceSets: Producer<HasDependencies>

        val incomingRealizedCompilations: Consumer<RealizedCompilation>

        val realizedTargets: Producer<RealizedTarget>

        val realizedCompilations: Producer<RealizedCompilation>
    }

    private class DefaultRules(
        override val platforms: Producer<HasPlatformTarget>,
        override val configuredSourceSets: Producer<HasDependencies>,
        override val realizedTargets: Producer<RealizedTarget>,
        override val realizedCompilations: DefaultProducer<RealizedCompilation>
    ) : Rules {
        override val incomingRealizedCompilations: Consumer<RealizedCompilation>
            get() = realizedCompilations
    }

    interface Builder {
        val project: Project

        val componentRegistry: ComponentRegistry

        val platforms: Producer<HasPlatformTarget>

        val realizedTargets: Producer<RealizedTarget>

        fun <T : Any> apply(type: Class<T>, factory: Builder.() -> T): T

        /**
         * Runs the given action when the given source set is created or now if the source set already exists
         */
        fun withSourceSet(name: String, action: (KotlinSourceSet) -> Unit)
    }

    private class DefaultBuilder(
        override val project: Project,
        override val componentRegistry: ComponentRegistry,
        override val platforms: Producer<HasPlatformTarget>,
        override val realizedTargets: Producer<RealizedTarget>
    ) : Builder {
        private val applied = mutableMapOf<Class<*>, Any>()
        private val sourceSets = SourceSets(project)

        override fun <T : Any> apply(type: Class<T>, factory: Builder.() -> T): T {
            return applied.getOrPut(type) { factory() } as T
        }

        override fun withSourceSet(name: String, action: (KotlinSourceSet) -> Unit) {
            sourceSets.withSourceSet(name) { sourceSet, _ -> action(sourceSet) }
        }
    }
}

inline fun <reified T : Any> Builder.apply(noinline factory: Builder.() -> T): T {
    return apply(T::class.java, factory)
}
