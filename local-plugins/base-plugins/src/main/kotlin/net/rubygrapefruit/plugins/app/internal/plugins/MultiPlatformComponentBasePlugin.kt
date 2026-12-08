package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import org.gradle.api.Project

class MultiPlatformComponentBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                val rules = ComponentBasePlugin.applyRules(this)
                JvmComponentBasePlugin.applyRules(this)
                rules.platforms.forEach(MultiPlatformSourceSets(project.kotlin, SourceSets(project)))
                DefaultRules(rules.platforms.filter<HasTarget>())
            }
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.(Consumer<HasPlatformTarget>) -> Any) {
            ComponentBasePlugin.start(project) { platformContributions ->
                val declaring = MultiPlatformTargets(project.kotlin, platformContributions)
                factory(declaring)
            }
        }
    }

    interface Rules {
        val targets: Producer<HasTarget>
    }

    private class DefaultRules(override val targets: Producer<HasTarget>) : Rules
}