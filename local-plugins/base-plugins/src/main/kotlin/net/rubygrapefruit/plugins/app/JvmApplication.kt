package net.rubygrapefruit.plugins.app

import org.gradle.api.provider.Property

/**
 * An application that runs on the JVM.
 */
interface JvmApplication : Application, JvmComponent<Dependencies> {
    /**
     * The name of the main class for this application.
     */
    val mainClass: Property<String>
}
