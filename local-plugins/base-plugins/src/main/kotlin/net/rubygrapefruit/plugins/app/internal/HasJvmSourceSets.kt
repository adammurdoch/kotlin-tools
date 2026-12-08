package net.rubygrapefruit.plugins.app.internal

import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider

interface HasJvmSourceSets : HasJvmTarget {
    fun visitOtherSourceSets(visitor: (JvmSourceSetDefinition) -> Unit)

    class JvmSourceSetDefinition(val name: String, val srcDir: Provider<Directory>)
}