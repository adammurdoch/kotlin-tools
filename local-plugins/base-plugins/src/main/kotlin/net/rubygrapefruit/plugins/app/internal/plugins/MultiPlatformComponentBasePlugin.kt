package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.Project

class MultiPlatformComponentBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            builder.apply {
                ComponentBasePlugin.applyRules(this)
                JvmComponentBasePlugin.applyRules(this)
                platforms.forEachInstance<HasOsTarget> { target ->
                    for (machineTarget in target.machines) {
                        componentRegistry.registerNestedIfNotAlready(machineTarget)
                    }
                }
                platforms.forEach(MultiPlatformSourceSets(project.kotlin, SourceSets(project)))
            }
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.(Consumer<HasPlatformTarget>) -> Any) {
            ComponentBasePlugin.start(project) { platformContributions ->
                val declaring = MultiPlatformContributions(project.kotlin, platformContributions)
                factory(declaring)
            }
        }
    }
}