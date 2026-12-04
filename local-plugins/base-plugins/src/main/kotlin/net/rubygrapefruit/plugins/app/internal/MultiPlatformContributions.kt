package net.rubygrapefruit.plugins.app.internal

import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class MultiPlatformContributions(
    private val kotlin: KotlinMultiplatformExtension,
    private val platformContributions: Consumer<PlatformContribution>,
    private val machineTargets: Consumer<HasMachineTarget>
) : Consumer<PlatformContribution> {
    override fun register(value: PlatformContribution) {
        // Declare the Kotlin targets eagerly at configuration time, so that tasks, source sets, etc. are created
        when (value) {
            is HasOsTarget -> {
                for (target in value.machines) {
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
                platformContributions.register(value)
                for (target in value.machines) {
                    machineTargets.register(target)
                }
            }

            is HasBrowserTarget -> {
                kotlin.js {
                    browser {
                        testTask { task ->
                            task.useMocha()
                        }
                    }
                }
                platformContributions.register(value)
            }

            is HasJvmTarget -> {
                kotlin.jvmToolchain {
                    it.languageVersion.convention(value.targetJvmVersion.map { JavaLanguageVersion.of(it) })
                }
                kotlin.jvm()
                platformContributions.register(value)
            }

            else -> {
                // For example, common
                platformContributions.register(value)
            }
        }
    }
}