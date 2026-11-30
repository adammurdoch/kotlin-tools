package net.rubygrapefruit.plugins.app.internal

/**
 * A component with more than one target.
 */
interface HasTargets {
    /**
     * Returns platforms that have not been registered already.
     */
    fun otherPlatforms(): List<PlatformContribution>
}