package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.Project

class MultiPlatformComponentBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder) {
            builder.apply {
                ComponentBasePlugin.applyRules(this)
                JvmComponentBasePlugin.applyRules(this)
                platformContributions.forEachInstance<HasOsTarget> { target ->
                    for (machineTarget in target.machines) {
                        componentRegistry.registerNestedIfNotAlready(machineTarget)
                    }
                }
                platformContributions.forEach(MultiPlatformSourceSets(project.kotlin, SourceSets(project)))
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