package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.MutableComponent
import org.gradle.api.Plugin
import org.gradle.api.Project

class MultiPlatformComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            target.extensions.create("multiplatformComponents", MultiPlatformComponentRegistry::class.java)

            componentRegistry.each<MutableComponent> {
                prepare { _ ->
                    multiplatformComponents.createSourceSets()
                }
            }

            componentRegistry.each<HasOsTarget> {
                derive { component ->
                    for (target in component.machines) {
                        register(target)
                    }
                }
            }
        }
    }

    companion object {
        fun start(project: Project, factory: (Consumer<PlatformContribution>) -> Any) {
            ComponentBasePlugin.start(project) { platformContributions ->
                val initializing = JvmComponentBasePlugin.initializeJvmTarget(project, platformContributions)
                val declaring = MultiPlatformContributions(project.kotlin, initializing)
                factory(declaring)
            }
        }
    }
}