package net.rubygrapefruit.plugins.app

import org.gradle.api.file.ConfigurableFileCollection

interface NativeUIApplication : NativeApplication, UiApplication {
    /**
     * Adds macOS as a target, if not already, and configures it.
     */
    fun macOS(config: NativeComponent<Dependencies>.() -> Unit = {})

    /**
     * Font files to include in the bundle for this component.
     */
    val fontFiles: ConfigurableFileCollection
}
