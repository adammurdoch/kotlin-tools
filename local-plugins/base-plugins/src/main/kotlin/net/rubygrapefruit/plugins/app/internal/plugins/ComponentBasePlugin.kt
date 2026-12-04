package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.ComponentRegistry
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

@OptIn(ExperimentalKotlinGradlePluginApi::class)
class ComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val componentRegistry = extensions.create("componentRegistry", ComponentRegistry::class.java)

            componentRegistry.each<PlatformContribution> {
                derive { component ->
                    register(component.main)
                }
            }
            componentRegistry.each<HasTests> {
                derive { component ->
                    register(component.test)
                }
            }
            componentRegistry.each<HasDependencies> {
                derive { component ->
                    deriveFromSourceSet(component.sourceSetName) { sourceSet ->
                        println("-> add $component dependencies for ${sourceSet.name}")
                        sourceSet.dependencies {
                            component.dependencies.applyTo(this)
                        }
                    }
                }
            }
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
        /**
         * Factory should create the main model object for the given project. This model object should push [PlatformContribution] instances to the given consumer as they
         * become available.
         */
        fun start(project: Project, factory: (Consumer<PlatformContribution>) -> Any) {
            val buffer = BufferingProducer<PlatformContribution>()
            val product = factory(buffer)
            val componentRegistry = project.componentRegistry
            componentRegistry.register(product)
            buffer.forEach(object : Consumer<PlatformContribution> {
                override fun register(value: PlatformContribution) {
                    println("-> register $value")
                    componentRegistry.registerNestedIfNotAlready(value)
                }
            })
            project.afterEvaluate {
                println("-> after evaluate")
                buffer.forward()
            }
        }
    }
}