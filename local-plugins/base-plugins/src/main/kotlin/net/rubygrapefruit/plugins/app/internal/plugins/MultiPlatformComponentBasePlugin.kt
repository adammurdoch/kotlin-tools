package net.rubygrapefruit.plugins.app.internal.plugins

import net.rubygrapefruit.plugins.app.internal.*
import net.rubygrapefruit.plugins.app.internal.component.*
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
        val schema = Schemas.create(ComponentBasePlugin.schema)
        val machineTargets = schema.root.collection<HasMachineTarget>("machineTargets")
        val browserTargets = schema.root.collection<HasBrowserTarget>("browserTargets")

        init {
            ComponentBasePlugin.platformContributions.takeAll(schema.root.project<HasTargets>().stream { it.otherPlatforms })

            machineTargets.takeAll(ComponentBasePlugin.platformContributions.filter<HasOsTarget>().flatMap { it.machines })

            machineTargets.applyToProject { target ->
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
            }

            browserTargets.takeAll(ComponentBasePlugin.platformContributions.filter<HasBrowserTarget>())

            browserTargets.applyToProject {
                kotlin.js {
                    browser {
                        testTask { task ->
                            task.useMocha()
                        }
                    }
                }
            }
        }
    }
}