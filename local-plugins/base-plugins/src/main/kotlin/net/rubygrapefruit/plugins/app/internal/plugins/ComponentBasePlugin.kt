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
            return builder.apply<Rules> {
                val sourceSets = DefaultProducer<HasDependencies>()
                platformContributions.forEachInstance<HasMainSource>() { platform ->
//                    componentRegistry.registerNestedIfNotAlready(platform.main)
                    sourceSets.register(platform.main)
                }
                platformContributions.forEachInstance<HasTests> { platform ->
//                    componentRegistry.registerNestedIfNotAlready(platform.test)
                    sourceSets.register(platform.test)
                }

                val configuredSourceSets = BufferingProducer<HasDependencies>()
                sourceSets.forEach(configuredSourceSets)
                configuredSourceSets.forEach { component ->
                    withSourceSet(component.sourceSetName) { sourceSet ->
                        println("-> add dependencies for ${sourceSet.name}")
                        sourceSet.dependencies {
                            component.dependencies.applyTo(this)
                        }
                    }
                }
                configuredSourceSets.forEachInstance<HasGeneratedSource> { component ->
                    withSourceSet(component.sourceSetName) { sourceSet ->
                        println("-> add generated source for ${sourceSet.name}")
                        sourceSet.generatedKotlin.srcDirs(component.generatedSource)
                    }
                }
                project.afterEvaluate {
                    configuredSourceSets.forward()
                }

                DefaultRules(platformContributions, sourceSets)
            }
        }

        /**
         * Factory should create the main model object for the given project.
         * The model object should push [PlatformContribution] instances to the given consumer as they become available.
         */
        fun start(project: Project, factory: Builder.(Consumer<PlatformContribution>) -> Any) {
            val componentRegistry = project.componentRegistry

            // Use a buffering producer, as creating the model object may produce platform contributions
            // Wait until after the model object is registered before forwarding platform contributions
            val platformContributions = BufferingProducer<PlatformContribution>()
            platformContributions.forEach { value ->
                componentRegistry.registerNestedIfNotAlready(value)
            }

            val builder = DefaultBuilder(project, componentRegistry, platformContributions)
            val product = builder.factory(platformContributions)

            componentRegistry.register(product)

            platformContributions.forward()
        }
    }

    interface Rules {
        val platformContributions: Producer<PlatformContribution>

        val sourceSets: Producer<HasDependencies>
    }

    private class DefaultRules(
        override val platformContributions: Producer<PlatformContribution>,
        override val sourceSets: Producer<HasDependencies>
    ) : Rules

    interface Builder {
        val project: Project

        val componentRegistry: ComponentRegistry

        val platformContributions: Producer<PlatformContribution>

        fun <T : Any> apply(type: Class<T>, factory: Builder.() -> T): T

        /**
         * Runs the given action when the given source set is created or now if the source set already exists
         */
        fun withSourceSet(name: String, action: (KotlinSourceSet) -> Unit)
    }

    private class DefaultBuilder(
        override val project: Project,
        override val componentRegistry: ComponentRegistry,
        override val platformContributions: Producer<PlatformContribution>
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
