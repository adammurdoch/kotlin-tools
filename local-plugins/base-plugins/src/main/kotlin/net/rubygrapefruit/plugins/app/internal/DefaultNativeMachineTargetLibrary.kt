package net.rubygrapefruit.plugins.app.internal

import net.rubygrapefruit.strings.capitalized

class DefaultNativeMachineTargetLibrary(override val target: KotlinTargetMachine) : HasMachineTarget {
    override val kspConfigurationName: String
        get() = "ksp${target.kotlinTarget.capitalized()}"
}
