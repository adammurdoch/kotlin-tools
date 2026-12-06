package net.rubygrapefruit.plugins.app.internal

/**
 * Represents the inputs for a specific operating system.
 */
interface HasOsTarget : HasPlatformTarget {
    val target: OperatingSystem

    val machines: List<HasMachineTarget>
}