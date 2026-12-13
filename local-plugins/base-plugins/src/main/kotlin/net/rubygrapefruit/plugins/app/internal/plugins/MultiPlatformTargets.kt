package net.rubygrapefruit.plugins.app.internal

import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal class MultiPlatformTargets(
    private val kotlin: KotlinMultiplatformExtension,
    private val platformContributions: Consumer<HasPlatformTarget>,
    private val realizedTargets: Consumer<RealizedTarget>
) : Consumer<HasPlatformTarget> {
    override fun register(value: HasPlatformTarget) {
        // Declare the Kotlin targets eagerly at configuration time, so that tasks, source sets, etc. are created
        when (value) {
            is HasOsTarget -> {
                val targets = mutableListOf<RealizedMachineTarget>()
                for (target in value.machines) {
                    val kotlinTarget = when (target.target) {
                        MacOsArm64 -> kotlin.macosArm64()
                        MacOsX64 -> {
                            @Suppress("DEPRECATION")
                            kotlin.macosX64()
                        }

                        LinuxX64 -> kotlin.linuxX64()
                        LinuxArm64 -> kotlin.linuxArm64()
                        WindowsX64 -> kotlin.mingwX64()
                    }
                    targets.add(RealizedMachineTarget(kotlinTarget, target))
                }
                platformContributions.register(value)
                platformContributions.registerAll(value.machines)
                realizedTargets.registerAll(targets)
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
                val target = kotlin.jvm()
                platformContributions.register(value)
                realizedTargets.register(RealizedJvmTarget(target, value))
            }

            // For example, common
            else -> {
                platformContributions.register(value)
            }
        }
    }
}