package net.rubygrapefruit.plugins.app.internal

/**
 * Represents the inputs for a specific target machine.
 */
interface HasMachineTarget : HasTarget {
    val target: KotlinTargetMachine
}