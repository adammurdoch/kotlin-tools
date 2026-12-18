package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.strings.capitalized
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class MultiPlatformComponentBasePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            plugins.apply("org.jetbrains.kotlin.multiplatform")
            plugins.apply(ComponentBasePlugin::class.java)
        }
    }

    companion object {
        fun applyRules(builder: ComponentBasePlugin.Builder): Rules {
            return builder.apply {
                val baseRules = ComponentBasePlugin.applyRules(this)
                baseRules.platforms.forEach(MultiPlatformSourceSets(project.kotlin, SourceSets(project)))

                val kotlin = builder.project.extensions.getByType(KotlinMultiplatformExtension::class.java)
                baseRules.realizedTargets.forEachInstance<RealizedMachineTarget> { target ->
                    val kotlinTargetName = target.kotlin.name
                    val main = kotlin.targets.getByName(kotlinTargetName).compilations.getByName("main")
                    target.incomingCompilations.register(RealizedCompilation(main, target.target, "kspKotlin${kotlinTargetName.capitalized()}"))
                }

                DefaultRules(baseRules.platforms.filter<HasTarget>())
            }
        }

        fun start(project: Project, factory: ComponentBasePlugin.Builder.(Consumer<HasPlatformTarget>) -> Any) {
            ComponentBasePlugin.start(project) { rules ->
                val declaring = MultiPlatformTargets(project.kotlin, rules.incomingPlatforms, rules.incomingRealizedTargets)
                factory(declaring)
            }
        }
    }

    interface Rules {
        val targets: Producer<HasTarget>
    }

    private class DefaultRules(override val targets: Producer<HasTarget>) : Rules
}