package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.strings.capitalized
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class MultiPlatformComponentBasePlugin {
    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                val baseRules = ComponentBasePlugin.applyRules(this)
                baseRules.platforms.forEach(MultiPlatformSourceSets(project.kotlin, SourceSets(project)))

                val jvmRules = JvmComponentBasePlugin.applyRules(this)
                val kotlin = builder.project.extensions.getByType(KotlinMultiplatformExtension::class.java)
                baseRules.platforms.forEachInstance<HasJvmTarget> { target ->
                    jvmRules.realizedTargets.register(RealizedJvmTarget(kotlin.jvm(), target))
                }
                baseRules.platforms.forEachInstance<HasMachineTarget> { target ->
                    val kotlinTargetName = target.target.kotlinTarget
                    val main = kotlin.targets.getByName(kotlinTargetName).compilations.getByName("main")
                    baseRules.incomingRealizedCompilations.register(RealizedCompilation(main, target, "kspKotlin${kotlinTargetName.capitalized()}"))
                }

                DefaultRules(baseRules.platforms.filter<HasTarget>())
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