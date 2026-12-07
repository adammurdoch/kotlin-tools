package net.rubygrapefruit.plugins.app.internal

/**
 * Represents the inputs for a specific Kotlin target
 */
interface HasTarget : HasPlatformTarget {
    val kspConfigurationName: String
}