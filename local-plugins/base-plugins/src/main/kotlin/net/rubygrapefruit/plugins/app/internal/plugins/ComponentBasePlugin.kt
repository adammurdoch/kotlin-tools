package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.Schemas
import net.rubygrapefruit.plugins.app.internal.component.collection
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

@OptIn(ExperimentalKotlinGradlePluginApi::class)
class ComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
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
        val schema = Schemas.create()
        val platformContributions = schema.root.collection<PlatformContribution>("platformContributions")
        val sourceSets = schema.root.collection<HasDependencies>("sourceSets")

        init {
            sourceSets.takeAll(platformContributions.mapEach { it.main })
        }
    }
}