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
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            builder.apply {
                platformContributions.forEachInstance<HasOsTarget> { target ->
                    for (machineTarget in target.machines) {
                        componentRegistry.registerNestedIfNotAlready(machineTarget)
                    }
                }
                JvmComponentBasePlugin.applyRules(this)
            }
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.(Consumer<PlatformContribution>) -> Any) {
            ComponentBasePlugin.start(project) { platformContributions ->
                val declaring = MultiPlatformContributions(project.kotlin, platformContributions)
                factory(declaring)
            }
        }
    }
}