package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.ComponentRegistry
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

@OptIn(ExperimentalKotlinGradlePluginApi::class)
class ComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            applyBasePlugin()

            repositories.mavenCentral()

            extensions.create("componentRegistry", ComponentRegistry::class.java)
        }
    }

    companion object {
        fun applyRules(builder: Builder): Rules {
            return builder.apply {
                // Use a buffering producer, as creating the model object may produce platform targets
                // Wait until after the model object is registered before forwarding platform targets
                val platformTargets = BufferingProducer<HasPlatformTarget>()
                platformTargets.forEach { value ->
                    componentRegistry.registerNestedIfNotAlready(value)
                }

                val realizedTargets = BufferingProducer<RealizedTarget>()

                val configuredSourceSets = BufferingProducer<HasDependencies>()
                platformTargets.forEachInstance<HasMainSource> { platform ->
                    configuredSourceSets.register(platform.main)
                }
                platformTargets.forEachInstance<HasTests> { platform ->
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

                product.expect {
                    platformTargets.forward()
                    realizedTargets.forward()
                }
                project.afterEvaluate {
                    configuredSourceSets.forward()
                }

                DefaultRules(platformTargets, configuredSourceSets, realizedTargets)
            }
        }

        /**
         * Factory should create the main model object for the given project.
         * The model object should push [HasPlatformTarget] instances to the given consumer as they become available.
         */
        fun start(project: Project, factory: Builder.(Rules) -> Any) {
            val componentRegistry = project.componentRegistry

            val productProducer = DefaultReference<Any>()

            val builder = DefaultBuilder(project, productProducer, componentRegistry)
            val rules = applyRules(builder)
            val product = builder.factory(rules)

            componentRegistry.register(product)
            productProducer.register(product)
        }
    }

    interface Rules {
        val platforms: Producer<HasPlatformTarget>

        val incomingPlatforms: Consumer<HasPlatformTarget>

        val configuredSourceSets: Producer<HasDependencies>

        val realizedTargets: Producer<RealizedTarget>

        val incomingRealizedTargets: Consumer<RealizedTarget>
    }

    private class DefaultRules(
        override val platforms: BufferingProducer<HasPlatformTarget>,
        override val configuredSourceSets: Producer<HasDependencies>,
        override val realizedTargets: BufferingProducer<RealizedTarget>
    ) : Rules {
        override val incomingPlatforms: Consumer<HasPlatformTarget>
            get() = platforms

        override val incomingRealizedTargets: Consumer<RealizedTarget>
            get() = realizedTargets
    }

    interface Builder : Extensible<Builder> {
        val project: Project

        val product: Reference<Any>

        val componentRegistry: ComponentRegistry

        /**
         * Runs the given action when the given source set is created or now if the source set already exists
         */
        fun withSourceSet(name: String, action: (KotlinSourceSet) -> Unit)
    }

    private class DefaultBuilder(
        override val project: Project,
        override val product: Reference<Any>,
        override val componentRegistry: ComponentRegistry
    ) : DefaultExtensible<Builder>(), Builder {
        private val sourceSets = SourceSets(project)

        override val self: Builder
            get() = this

        override fun withSourceSet(name: String, action: (KotlinSourceSet) -> Unit) {
            sourceSets.withSourceSet(name) { sourceSet, _ -> action(sourceSet) }
        }
    }
}
