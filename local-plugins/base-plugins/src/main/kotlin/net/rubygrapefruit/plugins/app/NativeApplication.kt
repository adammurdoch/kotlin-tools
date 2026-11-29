package net.rubygrapefruit.plugins.app

import org.gradle.api.file.Directory
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty

interface NativeApplication : Application, MultiPlatformComponent<Dependencies> {
    /**
     * The main function for the application.
     */
    val entryPoint: Property<String>

    /**
     * Generated Kotlin source directories for this component.
     */
    val generatedSource: SetProperty<Directory>
}