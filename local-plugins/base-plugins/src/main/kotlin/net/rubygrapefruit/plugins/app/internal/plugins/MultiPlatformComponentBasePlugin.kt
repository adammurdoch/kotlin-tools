package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.MutableComponent
import net.rubygrapefruit.plugins.app.internal.component.Schemas
import net.rubygrapefruit.plugins.app.internal.component.project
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

            componentRegistry.each<HasTargets> {
                derive { component ->
                    component.visitOtherPlatforms { contribution ->
                        register(contribution)
                    }
                }
            }

            componentRegistry.each<HasOsTarget> {
                initialize { component ->
                    component.visitTargets { target ->
                        // Declare the Kotlin targets eagerly at configuration time, so that these are in the appropriate state to allow
                        // executables to be declared on the target later
                        when (target.target) {
                            MacOsArm64 -> kotlin.macosArm64()
                            MacOsX64 -> {
                                @Suppress("DEPRECATION")
                                kotlin.macosX64()
                            }

                            LinuxX64 -> kotlin.linuxX64()
                            LinuxArm64 -> kotlin.linuxArm64()
                            WindowsX64 -> kotlin.mingwX64()
                        }
                        register(target)
                    }
                }
            }
        }
    }

    companion object {
        val schema = Schemas.create(ComponentBasePlugin.schema)

        init {
            ComponentBasePlugin.platformContributions.takeAll(schema.root.project<HasTargets>().map {
                val targets = mutableListOf<PlatformContribution>()
                it.visitOtherPlatforms(targets::add)
                targets
            })
        }
    }
}