package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.ComponentRegistry
import net.rubygrapefruit.plugins.app.internal.plugins.ComponentBasePlugin.Builder
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

@OptIn(ExperimentalKotlinGradlePluginApi::class)
class ComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val componentRegistry = extensions.create("componentRegistry", ComponentRegistry::class.java)

//            componentRegistry.each<HasTests> {
//                derive { component ->
//                    register(component.test)
//                }
//            }
//            componentRegistry.each<HasDependencies> {
//                derive { component ->
//                    deriveFromSourceSet(component.sourceSetName) { sourceSet ->
//                        sourceSet.dependencies {
//                            component.dependencies.applyTo(this)
//                        }
//                    }
//                }
//            }
            componentRegistry.each<HasGeneratedSource> {
                derive { component ->
                    deriveFromSourceSet(component.sourceSetName) { sourceSet ->
                        sourceSet.generatedKotlin.srcDirs(component.generatedSource)
                    }
                }
            }
        }
    }

    companion object {
        fun applyRules(builder: Builder): Rules {
            return builder.apply<Rules> {
                val sourceSets = BufferingProducer<HasDependencies>()
                platformContributions.forEach { platform ->
                    componentRegistry.registerNestedIfNotAlready(platform.main)
                    sourceSets.register(platform.main)
                }
                platformContributions.forEachInstance<HasTests> { platform ->
                    componentRegistry.registerNestedIfNotAlready(platform.test)
                    sourceSets.register(platform.test)
                }
                sourceSets.forEach { component ->
                    println("-> add dependencies for ${component.sourceSetName}")
                    SourceSets(project).withSourceSet(component.sourceSetName) { sourceSet, _ ->
                        sourceSet.dependencies {
                            component.dependencies.applyTo(this)
                        }
                    }
                }
                project.afterEvaluate {
                    println("-> after evaluate")
                    sourceSets.forward()
                }

                DefaultRules(platformContributions)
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
    }

    private class DefaultRules(override val platformContributions: Producer<PlatformContribution>) : Rules {
    }

    interface Builder {
        val project: Project

        val componentRegistry: ComponentRegistry

        val platformContributions: Producer<PlatformContribution>

        fun <T : Any> apply(type: Class<T>, factory: Builder.() -> T): T
    }

    private class DefaultBuilder(
        override val project: Project,
        override val componentRegistry: ComponentRegistry,
        override val platformContributions: Producer<PlatformContribution>
    ) : Builder {
        private val applied = mutableMapOf<Class<*>, Any>()

        override fun <T : Any> apply(type: Class<T>, factory: Builder.() -> T): T {
            return applied.getOrPut(type) { factory() } as T
        }
    }
}

inline fun <reified T : Any> Builder.apply(noinline factory: Builder.() -> T): T {
    return apply(T::class.java, factory)
}
